#!/usr/bin/env python3
"""Audit ingredient reachability; standard library only, no Minecraft/world writes.

Reachable means a dependency path exists under the declared source assumptions.
It is not proof of machine behavior, sufficient power, JEI visibility or survival balance.
JSON recipes are loaded with pack precedence; optional runtime data adds Java recipes.
"""
from __future__ import annotations

import argparse
from collections import Counter, defaultdict
from dataclasses import dataclass, field
import json
import re
from pathlib import Path
import sys
from zipfile import ZipFile

WORKING_HEAT_SOURCES = ("hbm_m:heatex", "hbm_m:electric_heater", "hbm_m:firebox", "hbm_m:heating_oven")


@dataclass
class Requirement:
    choices: set[str]
    label: str
    count: int = 1
    kind: str = "item"


@dataclass
class Recipe:
    id: str
    type: str
    source: str
    inputs: list[Requirement] = field(default_factory=list)
    outputs: dict[str, int] = field(default_factory=dict)
    output_slots: list[tuple[str, int]] = field(default_factory=list)
    issues: list[str] = field(default_factory=list)
    status: str = "pending"
    machine: str | None = None
    weighted_outcomes: bool = False
    whole_batch_outputs: bool = False


def node(kind: str, value: str, pressure: int = 0) -> str:
    if ":" not in value:
        value = "minecraft:" + value
    if kind == "fluid" and "@pressure=" in value:
        value, encoded = value.rsplit("@pressure=", 1)
        if pressure != 0:
            raise ValueError("Ambiguous fluid pressure")
        pressure = int(encoded)
    if isinstance(pressure, bool) or not isinstance(pressure, int) or pressure < 0 or pressure > 5:
        raise ValueError("Invalid native fluid pressure")
    if kind != "fluid" and pressure:
        raise ValueError("Pressure is only valid for fluids")
    if kind == "fluid" and value in {"hbm_m:water", "hbm_m:lava"}:
        value = "minecraft:" + value.split(":", 1)[1]
    if kind == "fluid" and pressure:
        value += "@pressure=" + str(pressure)
    return kind + ":" + value


def fluid_registry_id(resource_node: str) -> str:
    return resource_node[6:].split("@pressure=", 1)[0]


def walk(value):
    """Yield nested JSON objects, for source discovery only (not recipe parsing)."""
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from walk(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk(child)


class Audit:
    def __init__(self, manifest: dict, runtime: dict | None = None, require_machines=False):
        self.manifest = manifest
        self.runtime = runtime
        self.require_machines = require_machines
        self.mods = set((runtime or {}).get("mods", ["minecraft", "forge", "hbm_m"]))
        self.documents: dict[str, tuple[dict, str]] = {}
        self.tags: dict[str, list] = defaultdict(list)
        self.tag_cache: dict[str, tuple[set[str], set[str]]] = {}
        self.recipes: list[Recipe] = []
        self.seeds: dict[str, str] = {}
        self.reachable: dict[str, str] = {}
        self.warnings: set[str] = set()
        self.catalog = (runtime or {}).get("items", {})
        self.fluid_catalog = set((runtime or {}).get("fluids", []))

    def load_pack(self, path: Path):
        """Last pack wins for recipes; item tags merge unless replace=true."""
        if path.is_dir():
            entries = ((p.relative_to(path).as_posix(), p.read_text(encoding="utf-8"))
                       for p in sorted((path / "data").rglob("*.json")))
            self._load_entries(entries, str(path))
        elif path.is_file():
            with ZipFile(path) as archive:
                self._load_entries(((name, archive.read(name).decode("utf-8"))
                                    for name in sorted(archive.namelist())
                                    if name.startswith("data/") and name.endswith(".json")), str(path))
        else:
            raise ValueError(f"Pack does not exist: {path}")

    def _load_entries(self, entries, source):
        self.tag_cache.clear()
        for name, text in entries:
            try:
                data = json.loads(text)
            except (ValueError, UnicodeError) as error:
                self.warnings.add(f"Invalid JSON: {source}!{name}: {error}")
                continue
            self.documents[name] = (data, source + "!" + name)
            parts = name.split("/")
            if len(parts) > 4 and parts[2:4] == ["tags", "items"]:
                tag = parts[1] + ":" + "/".join(parts[4:])[:-5]
                if data.get("replace", False):
                    self.tags[tag] = []
                self.tags[tag].extend(data.get("values", []))

    def resolve_tag(self, tag: str, active=frozenset()) -> tuple[set[str], set[str]]:
        if self.runtime and tag in self.runtime.get("tags", {}):
            return {node("item", item) for item in self.runtime["tags"][tag]}, set()
        if tag in active:
            return set(), {"cyclic tag: #" + tag}
        if tag in self.tag_cache:
            return self.tag_cache[tag]
        if tag not in self.tags:
            return set(), {"missing tag: #" + tag}
        found, errors = set(), set()
        for entry in self.tags[tag]:
            value = entry.get("id") if isinstance(entry, dict) else entry
            required = entry.get("required", True) if isinstance(entry, dict) else True
            if not isinstance(value, str):
                errors.add("malformed tag entry: #" + tag)
            elif value.startswith("#"):
                options, problems = self.resolve_tag(value[1:], active | {tag})
                found.update(options)
                if required:
                    errors.update(problems)
            elif not self.catalog or value in self.catalog:
                found.add(node("item", value))
            elif required:
                errors.add("unregistered tag member: " + value)
        # Don't cache a partial resolution obtained inside a cyclic traversal.
        if not active:
            self.tag_cache[tag] = found, errors
        return found, errors

    def condition(self, value: dict) -> bool | None:
        typ = value.get("type")
        if typ == "forge:mod_loaded":
            return value.get("modid") in self.mods
        if typ in {"forge:true", "forge:false"}:
            return typ == "forge:true"
        if typ == "forge:not":
            result = self.condition(value.get("value", {}))
            return None if result is None else not result
        if typ in {"forge:and", "forge:or"}:
            results = [self.condition(x) for x in value.get("values", [])]
            if typ == "forge:and":
                return False if False in results else (None if None in results else True)
            return True if True in results else (None if None in results else False)
        if typ == "forge:tag_empty":
            if self.runtime:
                return not self.runtime.get("tags", {}).get(value.get("tag"), [])
            options, errors = self.resolve_tag(value.get("tag", ""))
            return None if errors else not options
        if typ == "forge:item_exists" and self.runtime:
            return value.get("item") in self.catalog
        return None

    def ingredient(self, value, count=1) -> Requirement:
        if isinstance(value, list):
            parts = [self.ingredient(x, count) for x in value]
            return Requirement(set().union(*(p.choices for p in parts)),
                               " OR ".join(p.label for p in parts), count)
        if not isinstance(value, dict):
            raise ValueError("Ingredient must be an object or alternative array")
        # Forge serializes a new damageable item with exactly {Damage:0}.
        # These exact clean stacks can be supplied by normal recipes. Never
        # collapse other item state or capability requirements into an ID.
        if (value.get("type") == "forge:nbt" and isinstance(value.get("item"), str)
                and set(value) <= {"type", "item", "count", "nbt"}
                and value.get("nbt") in (None, "{Damage:0}")):
            return Requirement({node("item", value["item"])}, value["item"], int(value.get("count", count)))
        if "nbt" in value or value.get("type", "forge:default") != "forge:default":
            raise ValueError("NBT/custom ingredient needs an explicit adapter")
        count = int(value.get("count", count))
        if "items" in value:
            return self.ingredient(value["items"], count)
        if "item" in value:
            return Requirement({node("item", value["item"])}, value["item"], count)
        if "tag" in value:
            options, errors = self.resolve_tag(value["tag"])
            self.warnings.update(errors)
            return Requirement(options, "#" + value["tag"], count)
        raise ValueError("Unsupported ingredient: " + json.dumps(value, sort_keys=True))

    def parse_recipe(self, rid: str, data: dict, source: str) -> Recipe:
        recipe = Recipe(rid, data.get("type", "missing:type"), source)
        conditions = [self.condition(c) for c in data.get("conditions", [])]
        if False in conditions:
            recipe.status = "disabled"
            return recipe
        if None in conditions:
            recipe.status = "unsupported"
            recipe.issues.append("unsupported condition")
            return recipe
        if recipe.type == "forge:conditional":
            for candidate in data.get("recipes", []):
                answers = [self.condition(c) for c in candidate.get("conditions", [])]
                if False in answers:
                    continue
                if None in answers:
                    recipe.status = "unsupported"
                    recipe.issues.append("unsupported conditional branch")
                    return recipe
                return self.parse_recipe(rid, candidate["recipe"], source)
            recipe.status = "disabled"
            return recipe

        def item_output(value):
            if isinstance(value, dict) and "output_tag" in value and set(value) != {"output_tag", "count"}:
                raise ValueError("Tagged output must specify only output_tag and count")
            if isinstance(value, str):
                key, amount = node("item", value), 1
            elif isinstance(value, dict) and "item" in value:
                key = node("item", value["item"])
                amount = int(value.get("count", 1))
            elif isinstance(value, dict) and "output_tag" in value:
                members, problems = self.resolve_tag(value["output_tag"])
                if not members or problems:
                    raise ValueError("Empty output tag: " + value["output_tag"])
                # PUREX resolves against pending Forge bindings and publishes
                # one deterministic concrete output, never every tag member.
                key = sorted(members)[0]
                amount = int(value["count"])
            else:
                raise ValueError("Unsupported item output")
            recipe.outputs[key] = recipe.outputs.get(key, 0) + amount
            recipe.output_slots.append((key, amount))

        def fluid_input(value):
            recipe.inputs.append(Requirement({node("fluid", value["fluid"], value.get("pressure", 0))}, value["fluid"], int(value["amount"]), "fluid"))

        def fluid_output(value):
            key = node("fluid", value["fluid"], value.get("pressure", 0))
            recipe.outputs[key] = recipe.outputs.get(key, 0) + int(value["amount"])
            recipe.output_slots.append((key, int(value["amount"])))

        try:
            typ = recipe.type
            if typ == "minecraft:crafting_shaped":
                pattern = data["pattern"]
                used = Counter(char for row in pattern for char in row if char != " ")
                if len(pattern) > 3 or any(len(row) > 3 for row in pattern):
                    recipe.issues.append("crafting pattern exceeds 3x3")
                # Repeated cells are separate slots, not one oversized stack.
                recipe.inputs = [self.ingredient(data["key"][char]) for char in used]
                item_output(data["result"])
            elif typ in {"minecraft:crafting_shapeless", "hbm_m:ajro_recolor", "hbm_m:assembler", "hbm_m:press", "hbm_m:blast_furnace", "hbm_m:boxcars"}:
                recipe.inputs = [self.ingredient(v) for v in data["ingredients"]]
                if typ in {"minecraft:crafting_shapeless", "hbm_m:ajro_recolor"} and len(recipe.inputs) > 9:
                    recipe.issues.append("crafting recipe exceeds 9 slots")
                item_output(data.get("output", data.get("result")))
            elif typ in {"minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking", "minecraft:stonecutting",
                         "hbm_m:shredding", "hbm_m:centrifuge", "hbm_m:arc_furnace", "hbm_m:combination_oven", "hbm_m:rbmk_irradiation"}:
                recipe.inputs = [self.ingredient(data["ingredient"], data.get("count", 1) if typ.startswith("hbm_m:") else 1)]
                if "results" in data:
                    for value in data["results"]:
                        item_output(value)
                if "result" in data:
                    value = data["result"]
                    if isinstance(value, str) and "count" in data:
                        value = {"item": value, "count": data["count"]}
                    item_output(value)
                if "fluid" in data:
                    if typ == "hbm_m:combination_oven":
                        fluid_input(data["fluid"])  # Published compatibility rows consume this field.
                    else:
                        fluid_output(data["fluid"])
                if typ == "hbm_m:combination_oven":
                    mode = data.get("mode", "thermal" if "fluid_output" in data or "heat" in data else "fluid_input_compat")
                    if mode not in {"thermal", "fluid_input_compat"}:
                        recipe.issues.append("unknown combination processing mode")
                    if "fluid_output" in data:
                        fluid_output(data["fluid_output"])
                    if mode == "thermal":
                        if "fluid" in data:
                            recipe.issues.append("combination thermal mode cannot consume compatibility fluid input")
                        if not 1 <= data.get("heat", 20000) <= 1000000:
                            recipe.issues.append("invalid pyrolysis heat work")
                        if self.require_machines:
                            recipe.inputs.append(Requirement({node("item", source) for source in WORKING_HEAT_SOURCES},
                                "physical heat source below oven: HeatEx OR Electric Heater OR Firebox OR Heating Oven; real hot fluid, electricity or solid-fuel supply still requires runtime verification",
                                1, "facility"))
                    elif "fluid_output" in data or "result" not in data:
                        recipe.issues.append("combination compatibility mode requires an item output and no fluid coproduct")
                for key in ("fluid1", "fluid2"):
                    if key in data:
                        fluid_output(data[key])
            elif typ == "hbm_m:anvil":
                # Serializer combines both hands and BOTH inventory aliases;
                # original construction recipes use inventory_inputs/output.
                recipe.inputs = [self.ingredient(data[key]) for key in ("input_a", "input_b") if key in data]
                recipe.inputs.extend(self.ingredient(value) for key in ("required_items", "inventory_inputs") for value in data.get(key, []))
                for value in data.get("requirements", []):
                    count = int(value.get("count", 1))
                    if count < 1 or count > 1_000_000:
                        raise ValueError("Invalid counted anvil requirement")
                    recipe.inputs.append(self.ingredient(value["ingredient"], count))
                for value in data.get("outputs", [data["output"]] if "output" in data else []):
                    item_output(value)
                if self.require_machines:
                    recipe.inputs.append(self.anvil_tier_requirement(data))
            elif typ in {"hbm_m:chemical_plant", "hbm_m:purex"}:
                recipe.inputs = [self.ingredient(v) for v in data.get("item_inputs", [])]
                for value in data.get("fluid_inputs", []):
                    fluid_input(value)
                for value in data.get("item_outputs", []):
                    item_output(value)
                for value in data.get("fluid_outputs", []):
                    fluid_output(value)
            elif typ == "hbm_m:rbmk_fuel_cycle":
                # Published mixed rods and new provenance-bearing original rods
                # share an item ID, but MUST NOT share isotope recovery state.
                baseline = {"meu": ("leu235", "uranium_fuel"), "heu235": ("heu235", "u235"),
                            "lep": ("lep", "plutonium_fuel"), "hep239": ("hep239", "pu239"), "mox": ("mox", "mox_fuel")}
                fuel = data["fuel"].lower()
                catalog = (self.runtime or {}).get("rbmk_fuel_cycles")
                if catalog is not None:
                    cycle = catalog[fuel]
                    rod, billet, pellet = (cycle[key] for key in ("rod", "billet", "legacy_pellet"))
                    if any(not value.startswith("hbm_m:") for value in (rod, billet, pellet)):
                        raise ValueError("RBMK fuel catalog must identify HBM-owned items")
                else:
                    # Historical snapshots and source-only audits know only
                    # the original five implemented families. Unknown future
                    # rods need a fresh runtime catalog, not a naming heuristic.
                    rod_suffix, billet_suffix = baseline[fuel]
                    rod = "hbm_m:rbmk_fuel_" + rod_suffix
                    billet = "hbm_m:billet_" + billet_suffix
                    pellet = "hbm_m:rbmk_pellet_" + rod_suffix
                mode = data["mode"].lower()
                if catalog is not None and mode == "legacy_assemble" and not cycle.get("supports_legacy_assembly", True):
                    recipe.issues.append("RBMK family has no legacy raw-pellet assembly")
                if mode in {"assemble", "legacy_assemble"}:
                    recipe.inputs = [self.ingredient({"item": "hbm_m:rbmk_fuel_empty"})]
                    recipe.inputs.append(self.ingredient({"item": billet}, 8) if mode == "assemble"
                                         else self.ingredient({"item": pellet}))
                    item_output({"item": rod})
                    recipe.outputs[node("state", "hbm_m:rbmk_" + ("proven_fresh_" if mode == "assemble" else "unmarked_") + fuel)] = 1
                elif mode == "upgrade" and fuel == "drx":
                    recipe.inputs = [
                        Requirement({node("state", "hbm_m:rbmk_proven_fresh_balefire")}, "fresh proven Balefire rod", kind="state"),
                        self.ingredient({"item": "hbm_m:particle_digamma"}),
                    ]
                    item_output({"item": rod})
                    recipe.outputs[node("state", "hbm_m:rbmk_proven_fresh_drx")] = 1
                elif mode == "legacy_recycle":
                    recipe.inputs = [Requirement({node("state", "hbm_m:rbmk_unmarked_" + fuel)}, "unmarked mixed legacy rod", kind="state")]
                    item_output({"item": "hbm_m:nuclear_waste_tiny", "count": 36})
                    item_output({"item": "hbm_m:rbmk_fuel_empty"})
                elif mode == "disassemble":
                    required_states = {"hbm_m:rbmk_proven_spent_" + fuel + "_" + str(stage) + suffix
                                       for stage in range(5) for suffix in (("", "_xenon") if catalog is None
                                                                             or cycle.get("supports_xenon", True) else ("",))}
                    adapted_states = {state for entry in (self.runtime or {}).get("recipes", [])
                                      if entry.get("type") == "hbm_m:rbmk_cycle_recovery"
                                      for req in entry.get("inputs", []) if req.get("kind") == "state"
                                      for state in req.get("alternatives", [])}
                    recipe.status = "runtime_adapter" if required_states <= adapted_states else "unsupported"
                    recipe.issues.append("burnup/Xe/provenance-dependent: explicit runtime recovery edges required")
                    return recipe
                else:
                    raise ValueError("Unknown RBMK fuel-cycle mode")
            elif typ == "hbm_m:silex":
                # Each output is an obtainable cursor outcome, NOT a guaranteed
                # simultaneous coproduct. Physical laser/crystal prerequisites
                # are reusable facility state rather than consumed input slots.
                recipe.weighted_outcomes = True
                inputs = data.get("item_inputs", [])
                direct = data.get("fluid_input")
                dissolved = int(data["dissolved_amount"])
                consumed = int(data["consumed_amount"])
                if bool(inputs) == bool(direct) or len(inputs) > 1:
                    recipe.issues.append("SILEX needs exactly one solid or direct-fluid feed")
                if not 0 < consumed <= 16000 or not 0 < dissolved <= 16000:
                    recipe.issues.append("SILEX solution amount exceeds buffer or is nonpositive")
                if inputs:
                    recipe.inputs = [self.ingredient(v) for v in inputs]
                    if any(req.count != 1 for req in recipe.inputs):
                        recipe.issues.append("SILEX dissolves exactly one item at a time")
                    fluid_input({"fluid": "hbm_m:peroxide", "amount": dissolved})
                if direct:
                    fluid_input({"fluid": direct, "amount": consumed})
                crystals = ["co2", "bismuth", "cmb", "dnt", "digamma"]
                wavelengths = ["IR", "VISIBLE", "UV", "GAMMA", "DRX"]
                wavelength = str(data["wavelength"]).upper()
                if wavelength not in wavelengths:
                    recipe.issues.append("SILEX has an invalid wavelength")
                elif self.require_machines:
                    choices = {node("item", "hbm_m:laser_crystal_" + c) for c in crystals[wavelengths.index(wavelength):]}
                    recipe.inputs.append(Requirement(choices, "SILEX compatible laser crystal", kind="facility"))
                if self.require_machines:
                    recipe.inputs.append(Requirement({node("item", "hbm_m:fel")}, "Free Electron Laser", kind="facility"))
                total_weight = 0
                for value in data["outputs"]:
                    weight = int(value["weight"])
                    if weight <= 0:
                        recipe.issues.append("SILEX outcome weight must be positive")
                    total_weight += weight
                    item_output(value)
                if not data["outputs"] or total_weight > 1000000 or total_weight % 137 == 0:
                    recipe.issues.append("SILEX cursor cannot traverse all outcome weights")
            elif typ in {"tconstruct:melting", "tconstruct:ore_melting"}:
                recipe.inputs = [self.ingredient(data["ingredient"])]
                fluid_output(data["result"])
            elif typ in {"minecraft:smithing_transform", "minecraft:smithing_trim"}:
                recipe.inputs = [self.ingredient(data[k]) for k in ("template", "base", "addition")]
                if "result" in data:
                    item_output(data["result"])
                else:
                    recipe.status = "unsupported"
                    recipe.issues.append("NBT-only smithing trim: no new resource node")
            else:
                recipe.status = "unsupported"
                recipe.issues.append("unsupported recipe serializer")
                return recipe
            self.validate(recipe, data.get("power", 0))
        except (KeyError, TypeError, ValueError) as error:
            recipe.status = "unsupported"
            recipe.issues.append(str(error))
        return recipe

    def anvil_tier_requirement(self, data: dict) -> Requirement:
        """Mirror AnvilRecipe.canCraftOn, without seeding a free controller.

        Stable owned registrations live in the manifest and are compared with
        the Java enum/registrations by the Python contract suite. A caller's
        incomplete strict manifest must fail closed, not assume an iron anvil.
        """
        tiers = self.manifest.get("anvil_tiers")
        if not isinstance(tiers, dict) or not tiers:
            raise ValueError("strict anvil audit requires the explicit anvil_tiers registration mapping")
        for name, tier in tiers.items():
            if (not isinstance(name, str) or not isinstance(tier, dict)
                    or type(tier.get("legacy_id")) is not int or tier["legacy_id"] < 1
                    or not isinstance(tier.get("items"), list) or not tier["items"]
                    or any(not isinstance(item, str) or not item.startswith("hbm_m:") for item in tier["items"])):
                raise ValueError("malformed anvil tier registration mapping")

        def bound(key, default=None):
            value = data.get(key, default)
            if not isinstance(value, str):
                raise ValueError("malformed anvil " + key + ": expected a named tier")
            name = value.lower()  # The actual serializer is case-insensitive, not numeric or whitespace-trimmed.
            if name not in tiers:
                raise ValueError("unknown anvil " + key + ": " + value)
            return name, tiers[name]["legacy_id"]

        minimum_name, minimum = bound("tier", "iron")
        maximum_name, maximum = bound("tier_upper") if "tier_upper" in data else (None, float("inf"))
        if maximum < minimum:
            raise ValueError("anvil tier_upper is below required tier; no usable anvil exists")
        choices = {node("item", item) for tier in tiers.values() if minimum <= tier["legacy_id"] <= maximum
                   for item in tier["items"]}
        label = "usable anvil tier " + minimum_name + ".." + (maximum_name or "any higher tier")
        return Requirement(choices, label, 1, "facility")

    def validate(self, recipe: Recipe, power=0):
        profile = self.manifest.get("machines", {}).get(recipe.type, {})
        recipe.machine = profile.get("item")
        if self.require_machines:
            for item, count in profile.get("facility_items", {}).items():
                # Reusable physical construction, not a process inventory slot
                # or a fictional consumable output from a finished controller.
                recipe.inputs.append(Requirement({node("item", item)}, "facility: " + item, count, "facility"))
            for alternatives in profile.get("facility_item_alternatives", []):
                # Each group is ONE reusable physical requirement satisfied by
                # any listed working source, not an AND bill or a process slot.
                recipe.inputs.append(Requirement({node("item", item) for item in alternatives},
                    "physical facility alternative: " + " OR ".join(alternatives), 1, "facility"))
        if recipe.machine and self.catalog and recipe.machine not in self.catalog:
            recipe.issues.append("unregistered machine: " + recipe.machine)
        for req in recipe.inputs:
            if not req.choices:
                recipe.issues.append("empty ingredient: " + req.label)
            if req.count <= 0:
                recipe.issues.append("nonpositive input amount: " + req.label)
            if req.kind in {"item", "facility"} and self.catalog:
                req.choices = {n for n in req.choices if n[5:] in self.catalog}
                if not req.choices:
                    recipe.issues.append("unregistered ingredient: " + req.label)
            if req.kind == "fluid" and self.runtime and not any(fluid_registry_id(n) in self.fluid_catalog for n in req.choices):
                recipe.issues.append("unregistered fluid: " + req.label)
            if req.kind == "fluid" and req.count > profile.get("tank_capacity", float("inf")):
                recipe.issues.append("input exceeds tank capacity: " + req.label)
            if req.kind == "item" and profile.get("single_stack_inputs"):
                limit = max((self.catalog.get(n[5:], 64) for n in req.choices), default=64)
                if req.count > limit:
                    recipe.issues.append("input exceeds one stack: " + req.label)
        for kind, key in (("item", "item_inputs"), ("fluid", "fluid_inputs")):
            if sum(req.kind == kind for req in recipe.inputs) > profile.get(key, float("inf")):
                recipe.issues.append("too many " + key)
        for kind, key in (("item", "item_outputs"), ("fluid", "fluid_outputs")):
            if sum(n.startswith(kind + ":") for n, _ in recipe.output_slots) > profile.get(key, float("inf")):
                recipe.issues.append("too many " + key)
        for n, amount in recipe.output_slots:
            if amount <= 0 or n in {"item:minecraft:air", "fluid:minecraft:empty"}:
                recipe.issues.append("invalid output: " + n)
            if n.startswith("item:"):
                if self.catalog and n[5:] not in self.catalog:
                    recipe.issues.append("unregistered output: " + n)
                # The strictly checked single-fuel ash adapter records a whole
                # sequential drawer-recovery batch, not one physical output slot.
                if amount > self.catalog.get(n[5:], 64) and not recipe.whole_batch_outputs:
                    recipe.issues.append("output exceeds one stack: " + n)
            if n.startswith("fluid:") and amount > profile.get("output_tank_capacity", profile.get("tank_capacity", float("inf"))):
                recipe.issues.append("output exceeds tank capacity: " + n)
            if n.startswith("fluid:") and self.runtime and fluid_registry_id(n) not in self.fluid_catalog:
                recipe.issues.append("unregistered output fluid: " + n)
        if profile.get("functional") is False:
            recipe.issues.append("machine is an unfinished placeholder")
        if not profile.get("dynamic_energy", False) and power > profile.get("energy_capacity", float("inf")):
            recipe.issues.append("per-tick power exceeds energy buffer")

    def validate_single_fuel_ash(self, recipe: Recipe, data: dict):
        """Validate the actual export's complete one-fuel invoice, never seed ash."""
        base, threshold = data.get("fuel_base_time"), data.get("ash_threshold")
        expected_threshold = self.manifest.get("solid_fuel_ash_threshold")
        if (type(base) is not int or type(threshold) is not int or type(expected_threshold) is not int
                or threshold < 1 or threshold != expected_threshold or base < threshold
                or len(recipe.inputs) != 1 or recipe.inputs[0].kind != "item"
                or recipe.inputs[0].count != 1 or len(recipe.inputs[0].choices) != 1):
            recipe.issues.append("invalid single-fuel full-ash source invoice")
            return
        ash = {"wood": "hbm_m:wood_ash_powder", "coal": "hbm_m:coal_ash_powder", "misc": "hbm_m:misc_ash_powder"}.get(data.get("ash_kind"))
        full, remainder = divmod(base, threshold)
        if (ash is None or type(data.get("ash_full_items")) is not int or data["ash_full_items"] != full
                or type(data.get("ash_remainder_units")) is not int or data["ash_remainder_units"] != remainder
                or data.get("sequential_ashpit_recovery") is not True or data.get("ash_output_is_guaranteed_minimum") is not True):
            recipe.issues.append("invalid full-ash quantity or banked remainder metadata")
            return
        expected = Counter({node("item", ash): full})
        container, count = data.get("container_item", ""), data.get("container_count", 0)
        if not isinstance(container, str) or type(count) is not int or count < 0 or bool(container) != (count > 0):
            recipe.issues.append("invalid single-fuel container remainder")
            return
        if container:
            expected[node("item", container)] += count
        if Counter(recipe.outputs) != expected:
            recipe.issues.append("full-ash/container outputs do not match complete one-fuel source batch")
        else:
            recipe.whole_batch_outputs = True

    def collect(self):
        for name, (data, source) in sorted(self.documents.items()):
            parts = name.split("/")
            if len(parts) > 3 and parts[2] == "recipes":
                rid = parts[1] + ":" + "/".join(parts[3:])[:-5]
                recipe = self.parse_recipe(rid, data, source)
                if self.runtime and rid not in self.runtime.get("loaded_recipe_ids", []) and recipe.status in {"pending", "runtime_adapter"}:
                    recipe.status = "not_loaded"
                    recipe.issues.append("recipe absent from loaded server; inspect runtime load errors or pack differences")
                self.recipes.append(recipe)
        if self.runtime:
            for data in self.runtime.get("recipes", []):
                recipe = Recipe(data["id"], data["type"], "runtime:" + data.get("source", "Java registry"))
                recipe.inputs = [Requirement({node("item" if v["kind"] == "facility" else v["kind"], x, v.get("pressure", 0)) for x in v["alternatives"]},
                                             v.get("label", " | ".join(v["alternatives"])), int(v.get("count", 1)), v["kind"])
                                 for v in data.get("inputs", [])]
                for value in data.get("outputs", []):
                    key, count = node(value["kind"], value["id"], value.get("pressure", 0)), int(value.get("count", 1))
                    recipe.outputs[key] = recipe.outputs.get(key, 0) + count
                    recipe.output_slots.append((key, count))
                if data.get("enabled", True):
                    if recipe.type == "hbm_m:solid_fuel_ash":
                        self.validate_single_fuel_ash(recipe, data)
                    self.validate(recipe, data.get("power", 0))
                else:
                    recipe.status = "disabled"
                    recipe.issues.append(data.get("disabled_reason", "disabled runtime recipe"))
                self.recipes.append(recipe)
            known = {recipe.id for recipe in self.recipes}
            for rid in sorted(set(self.runtime.get("loaded_recipe_ids", [])) - known):
                self.recipes.append(Recipe(rid, "runtime:unexported", "loaded server", status="unsupported",
                                           issues=["loaded recipe has no supplied JSON or runtime adapter"]))
        # A reduced registry fixture may deliberately omit vanilla buckets or
        # fluids; only export world actions whose ingredients are in scope.
        if self.manifest.get("vanilla_water_bucket_action") is True and (
                not self.runtime or {"minecraft:bucket", "minecraft:water_bucket"} <= self.catalog.keys()
                and "minecraft:water" in self.fluid_catalog):
            filled = node("item", "minecraft:water_bucket")
            action = Recipe("audit:fill_water_bucket", "audit:world_interaction", "vanilla bucket use on a water source",
                            inputs=[Requirement({node("item", "minecraft:bucket")}, "empty bucket"),
                                    Requirement({node("fluid", "minecraft:water")}, "source water", 1000, "fluid")],
                            outputs={filled: 1}, output_slots=[(filled, 1)])
            self.validate(action)
            self.recipes.append(action)
        for value in self.manifest.get("sources", []):
            self.seeds[value["node"]] = value["reason"]
        self.discover_worldgen_sources()

    def discover_worldgen_sources(self):
        # Natural ore drops are roots; ordinary machine/storage loot tables are
        # not roots. Declared feature placement is an explicit default-world assumption.
        if self.runtime and self.runtime.get("worldgen_settings", {}).get("ancient_tomb_harvest") is True:
            # The live registry export checks the owned piece, placed structure set, desert
            # biome and tool tag. Still require the loot table shipped with this report's data.
            loot = self.documents.get("data/hbm_m/loot_tables/blocks/ancient_scrap.json")
            if loot and any(entry.get("type") == "minecraft:item" and entry.get("name") == "hbm_m:ancient_scrap"
                            for entry in walk(loot[0])):
                self.seeds["state:hbm_m:natural_ancient_tomb"] = "possible desert Ancient Tomb; its scrap requires a diamond-tier tool"
        if self.runtime:
            if self.runtime.get("worldgen_settings", {}).get("rbmk_fuel_salvage") is True:
                fuel, debris = "hbm_m:rbmk_fuel_leu235", "hbm_m:debris_fuel"
                channels = {"hbm_m:rbmk_element", "hbm_m:rbmk_element_mod"} & self.catalog.keys()
                if fuel in self.catalog and debris in self.catalog and channels:
                    result = node("item", debris)
                    salvage = Recipe("audit:rbmk_fuel_salvage", "audit:world_interaction", "enabled fueled RBMK meltdown; channel and fuel are lost",
                                     inputs=[Requirement({node("item", channel) for channel in channels}, "RBMK fuel channel"),
                                             Requirement({node("item", fuel)}, "RBMK fuel (LEU example)")],
                                     outputs={result: 1}, output_slots=[(result, 1)])
                    self.validate(salvage)
                    self.recipes.append(salvage)
            if (self.runtime.get("worldgen_settings", {}).get("weaponsmith_armor_polish") is True
                    and "hbm_m:armor_polish" in self.catalog):
                self.seeds["item:hbm_m:armor_polish"] = "possible natural village weaponsmith chest loot; observed HBM polish pool"
            settings = self.runtime.get("worldgen_settings", {})
            if "hbm_m:heart_piece" in self.catalog:
                if settings.get("heart_piece_chest_loot") is True:
                    self.seeds["item:hbm_m:heart_piece"] = "rare dungeon, desert pyramid, or jungle temple chest loot"
                elif settings.get("heart_piece_hostile_loot") is True:
                    self.seeds["item:hbm_m:heart_piece"] = "1/1,000 from hostile mobs killed by a player (mob loot enabled)"
            coin, emitter = "hbm_m:coin_creeper", "hbm_m:polonium210_block"
            if settings.get("nuclear_creeper_coin") is True and {coin, emitter} <= self.catalog.keys():
                result = node("item", coin)
                hunt = Recipe("audit:nuclear_creeper_coin", "audit:world_interaction",
                              "Defeat a Nuclear Creeper (1/3 coin roll); one route is irradiating an ordinary creeper near a placed emitter",
                              inputs=[Requirement({node("item", emitter)}, "a Polonium-210 emitter (reusable world source)")],
                              outputs={result: 1}, output_slots=[(result, 1)])
                self.validate(hunt)
                self.recipes.append(hunt)
            if settings.get("meteor_vault_cyber_crab_drop") is True and "hbm_m:wd40" in self.catalog:
                self.seeds["state:hbm_m:new_meteor_vault"] = "locate a new Meteor Vault with a Cyber Crab side bay"
                result = node("item", "hbm_m:wd40")
                hunt = Recipe("audit:cyber_crab_vt40_drop", "audit:world_interaction", "1/500 on a player kill in the new Meteor Vault crab bay",
                              inputs=[Requirement({"state:hbm_m:new_meteor_vault"}, "Cyber Crab assembler encounter", kind="state")],
                              outputs={result: 1}, output_slots=[(result, 1)])
                self.validate(hunt)
                self.recipes.append(hunt)
            furnace, raw_iron, lodestone = "minecraft:furnace", "minecraft:raw_iron", "hbm_m:lodestone"
            if settings.get("furnace_lodestone_find") is True and {furnace, raw_iron, lodestone} <= self.catalog.keys():
                result = node("item", lodestone)
                find = Recipe("audit:furnace_lodestone_find", "audit:world_interaction",
                              "1/64 bonus when manually taking a smelted iron ingot; ordinary fuel also required",
                              inputs=[Requirement({node("item", furnace)}, "vanilla furnace"),
                                      Requirement({node("item", raw_iron)}, "raw iron to smelt")],
                              outputs={result: 1}, output_slots=[(result, 1)])
                self.validate(find)
                self.recipes.append(find)
            if settings.get("soapy_water_loot") is True and "hbm_m:bathwater" in self.catalog:
                self.seeds["item:hbm_m:bathwater"] = "rare chest loot; observed HBM Toxic Soapy Water pool"
            if settings.get("scrumpy_chest_loot") is True and "hbm_m:scrumpy" in self.catalog:
                self.seeds["item:hbm_m:scrumpy"] = "rare dungeon or desert pyramid chest loot"
            if settings.get("medical_armor_mob_loot") is True and "hbm_m:bandaid" in self.catalog:
                self.seeds["item:hbm_m:bandaid"] = "rare drop from animals killed by a player when mob loot is enabled"
            if "hbm_m:serum" in self.catalog:
                if settings.get("mineshaft_armor_serum") is True:
                    self.seeds["item:hbm_m:serum"] = "mineshaft chest loot; observed HBM serum pool"
                elif settings.get("medical_armor_mob_loot") is True:
                    self.seeds["item:hbm_m:serum"] = "rare drop from cave spiders killed by a player when mob loot is enabled"
            if settings.get("medical_armor_mob_loot") is True and "hbm_m:spider_milk" in self.catalog:
                self.seeds["item:hbm_m:spider_milk"] = "rare drop from spiders killed by a player when mob loot is enabled"
            key = "hbm_m:key_red_cracked"
            if settings.get("expedition_cracked_key") is True and key in self.catalog:
                self.seeds[node("item", key)] = "Cracked Key in a natural HBM Military Gear Cache"
                self.seeds["state:hbm_m:unopened_red_room"] = "possible new underground Red Room"
                allowed = {"hbm_m:quartz_plutonium", "hbm_m:morning_glory", "hbm_m:spider_milk", "hbm_m:scrumpy",
                           "hbm_m:wild_p", "hbm_m:broadcaster_pc", "hbm_m:card_qos"}
                for item in sorted(allowed.intersection(settings.get("red_room_armor_rewards", []), self.catalog)):
                    result = node("item", item)
                    reward = Recipe("audit:red_room_reward_" + item.split(":")[1], "audit:world_interaction",
                                    "one possible reward from a fresh Red Room; opening spends one Cracked Key",
                                    inputs=[Requirement({"state:hbm_m:unopened_red_room"}, "unopened Red Room", kind="state"),
                                            Requirement({node("item", key)}, "Cracked Key")],
                                    outputs={result: 1}, output_slots=[(result, 1)])
                    self.validate(reward)
                    self.recipes.append(reward)
            for item in self.runtime.get("worldgen_settings", {}).get("meteor_vault_loot", []):
                if item in self.catalog and re.fullmatch(r"hbm_m:(book_of_|stamp_book_[1-8])", item):
                    self.seeds[node("item", item)] = "possible Overworld Meteor Vault treasure; several vaults may be needed"
            if (self.runtime.get("worldgen_settings", {}).get("meteor_vault_polished_meteor") is True
                    and "hbm_m:meteor_polished" in self.catalog):
                source = "state:hbm_m:natural_meteor_vault_walls"
                self.seeds[source] = "harvestable floors and walls in a possible Overworld Meteor Vault"
                output = node("item", "hbm_m:meteor_polished")
                mining = Recipe("audit:harvest_meteor_vault_wall", "audit:world_interaction", "mine with a suitable pickaxe",
                                inputs=[Requirement({source}, "natural Meteor Vault wall", kind="state"),
                                        Requirement({node("item", "minecraft:iron_pickaxe")}, "iron pickaxe", kind="facility")],
                                outputs={output: 1}, output_slots=[(output, 1)])
                self.validate(mining)
                self.recipes.append(mining)
            if settings.get("meteor_vault_marker_meteor") is True and "hbm_m:meteor" in self.catalog:
                source = "state:hbm_m:natural_meteor_vault_markers"
                self.seeds[source] = "two Meteor Blocks mark the shaft of a possible Overworld Meteor Vault"
                output = node("item", "hbm_m:meteor")
                mining = Recipe("audit:harvest_meteor_vault_marker", "audit:world_interaction", "mine a Meteor Vault surface marker",
                                inputs=[Requirement({source}, "natural Meteor Vault marker", kind="state"),
                                        Requirement({node("item", "minecraft:iron_pickaxe")}, "iron pickaxe", kind="facility")],
                                outputs={output: 1}, output_slots=[(output, 1)])
                self.validate(mining)
                self.recipes.append(mining)
        for name, (data, source) in self.documents.items():
            # A declared natural leaf source can be harvested/placed and broken
            # without shears for its ordinary sapling drop. Only use the actual
            # matching vanilla sapling entry; never turn arbitrary storage loot
            # or finished HBM materials into invented natural roots.
            leaf = re.fullmatch(r"data/minecraft/loot_tables/blocks/([a-z_]+)_leaves\.json", name)
            if leaf and node("item", "minecraft:" + leaf[1] + "_leaves") in self.seeds:
                sapling = "minecraft:" + leaf[1] + "_sapling"
                if (not self.catalog or sapling in self.catalog) and any(
                        entry.get("type") == "minecraft:item" and entry.get("name") == sapling
                        for entry in walk(data)):
                    self.seeds[node("item", sapling)] = "possible matching sapling loot from declared natural leaves: " + source
            if name.startswith("data/minecraft/loot_tables/entities/") or name.startswith("data/minecraft/loot_tables/gameplay/fishing/"):
                for entry in walk(data):
                    if entry.get("type") == "minecraft:item" and entry.get("name"):
                        n = node("item", entry["name"])
                        if not self.catalog or n[5:] in self.catalog:
                            self.seeds[n] = "possible vanilla mob/fishing loot: " + source
            if "/worldgen/configured_feature/" not in name:
                continue
            feature_type = data.get("type")
            if feature_type == "hbm_m:ore_bedrock_mineral":
                if self.feature_is_placed(name, feature_type):
                    self.seeds["state:hbm_m:natural_bedrock_mineral"] = "possible natural tier-one deposit; requires paid drill, bit and strict NBT sample: " + source
                continue
            if feature_type == "hbm_m:depth_deposit":
                config = data.get("config", {})
                radius, fill = config.get("radius"), config.get("fill")
                if (not isinstance(radius, int) or isinstance(radius, bool) or not 1 <= radius <= 8
                        or not isinstance(fill, (int, float)) or not 0 < fill <= 1
                        or not self.feature_is_placed(name, feature_type)):
                    continue
                states = [config.get("ore", {})]
            elif feature_type in {"minecraft:ore", "minecraft:scattered_ore"}:
                states = [value.get("state", {}) for value in walk(data.get("config", {}))]
            else:
                continue
            for state in states:
                block = state.get("Name")
                if not block:
                    continue
                namespace, path = block.split(":", 1)
                loot = self.documents.get(f"data/{namespace}/loot_tables/blocks/{path}.json")
                if loot:
                    for entry in walk(loot[0]):
                        if entry.get("type") == "minecraft:item" and entry.get("name"):
                            n = node("item", entry["name"])
                            if not self.catalog or n[5:] in self.catalog:
                                self.seeds[n] = "possible ore loot: " + source
                # With no loot definition, don't invent a drop from the block ID.

    def feature_is_placed(self, configured_name, feature_type):
        """Custom roots require real placement, not an inert configured JSON."""
        namespace, feature_path = configured_name[5:].split("/worldgen/configured_feature/", 1)
        configured_id = namespace + ":" + feature_path.removesuffix(".json")
        placed = set()
        for name, (data, _) in self.documents.items():
            if "/worldgen/placed_feature/" not in name or data.get("feature") != configured_id:
                continue
            ns, path = name[5:].split("/worldgen/placed_feature/", 1)
            placed.add(ns + ":" + path.removesuffix(".json"))
        if self.runtime is not None:
            return ((feature_type != "hbm_m:depth_deposit" or self.runtime.get("worldgen_settings", {}).get("enable_depth_deposits") is True)
                    and feature_type in self.runtime.get("feature_types", [])
                    and bool(placed & set(self.runtime.get("default_overworld_placed_features", []))))
        for name, (data, _) in self.documents.items():
            if "/forge/biome_modifier/" not in name or data.get("type") != "forge:add_features":
                continue
            features = data.get("features", [])
            if isinstance(features, str):
                features = [features]
            biomes = data.get("biomes")
            if isinstance(biomes, str) and biomes in {"#minecraft:is_overworld", "minecraft:plains"} and placed.intersection(features):
                return True
        return False

    def solve(self):
        self.reachable = dict(self.seeds)
        while True:
            changed = False
            for recipe in self.recipes:
                if recipe.status != "pending" or recipe.issues:
                    continue
                if self.require_machines and recipe.machine and node("item", recipe.machine) not in self.reachable:
                    continue
                if all(req.choices & self.reachable.keys() for req in recipe.inputs):
                    recipe.status = "reachable"
                    for output in recipe.outputs:
                        if output not in self.reachable:
                            self.reachable[output] = recipe.id
                    changed = True
            if not changed:
                break
        for recipe in self.recipes:
            if recipe.status == "pending":
                recipe.status = "invalid" if recipe.issues else "unresolved"

    def report(self) -> dict:
        producers = defaultdict(list)
        for recipe in self.recipes:
            if recipe.status not in {"disabled", "unsupported"}:
                for output in recipe.outputs:
                    producers[output].append(recipe.id)
        rows, root_counts = [], Counter()
        graph = defaultdict(set)
        for recipe in self.recipes:
            missing = [req for req in recipe.inputs if not req.choices & self.reachable.keys()]
            rows.append({"id": recipe.id, "type": recipe.type, "source": recipe.source, "status": recipe.status,
                         "issues": recipe.issues, "outputs": recipe.outputs, "weighted_outcomes": recipe.weighted_outcomes,
                         "missing": [{"ingredient": req.label, "amount": req.count, "alternatives": sorted(req.choices),
                                      "producer_recipes": sorted({p for n in req.choices for p in producers[n]})}
                                     for req in missing],
                         "missing_machine": recipe.machine if self.require_machines and recipe.machine and node("item", recipe.machine) not in self.reachable else None})
            if recipe.status in {"invalid", "unresolved"}:
                for req in missing:
                    if not req.choices or not any(producers[n] for n in req.choices):
                        root_counts[req.label] += 1
                    for output in recipe.outputs:
                        graph[output].update(n for n in req.choices if n not in self.reachable)
        return {"schema_version": 1, "scope": "ingredient dependency audit, not runtime proof",
                "runtime_snapshot": (self.runtime or {}).get("generated_at"),
                "assumptions": self.manifest.get("assumptions", []) + ["machine construction " + ("required" if self.require_machines else "assumed available")],
                "summary": dict(sorted(Counter(r.status for r in self.recipes).items())),
                "hbm_summary": dict(sorted(Counter(r.status for r in self.recipes if r.id.startswith("hbm_m:") or r.type.startswith("hbm_m:")
                                                    or any(":hbm_m:" in n for n in r.outputs)).items())),
                "recipe_types": dict(sorted(Counter(r.type for r in self.recipes).items())),
                "reachable_resources": len(self.reachable), "source_roots": len(self.seeds),
                "obtainable_via": dict(sorted(self.reachable.items())),
                "machine_contracts": self.manifest.get("machines", {}),
                "sources": dict(sorted(self.seeds.items())),
                "root_blockers": [{"ingredient": k, "directly_affected_recipes": v} for k, v in root_counts.most_common()],
                "unseeded_cycles": strongly_connected_cycles(graph),
                "warnings": sorted(self.warnings), "recipes": rows}


def strongly_connected_cycles(graph) -> list[list[str]]:
    """Iterative Kosaraju: handles long chains without Python recursion limits."""
    vertices = set(graph) | {n for edges in graph.values() for n in edges}
    visited, order = set(), []
    for start in sorted(vertices):
        if start in visited:
            continue
        stack = [(start, False)]
        while stack:
            vertex, finish = stack.pop()
            if finish:
                order.append(vertex)
            elif vertex not in visited:
                visited.add(vertex)
                stack.append((vertex, True))
                stack.extend((child, False) for child in sorted(graph.get(vertex, set()), reverse=True) if child not in visited)
    reverse = defaultdict(set)
    for vertex, edges in graph.items():
        for child in edges:
            reverse[child].add(vertex)
    visited, result = set(), []
    for start in reversed(order):
        if start in visited:
            continue
        component, stack = [], [start]
        while stack:
            vertex = stack.pop()
            if vertex in visited:
                continue
            visited.add(vertex)
            component.append(vertex)
            stack.extend(reverse[vertex] - visited)
        if len(component) > 1 or start in graph.get(start, set()):
            result.append(sorted(component))
    return sorted(result)


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    repo_default = Path(__file__).resolve().parents[1]
    parser.add_argument("--repo", type=Path, default=repo_default)
    parser.add_argument("--manifest", type=Path, help="Explicit source and machine assumptions")
    parser.add_argument("--pack", type=Path, action="append", default=[], help="Extra datapack directory or JAR, highest precedence last")
    parser.add_argument("--runtime", type=Path, help="Loaded-server registry/Java-recipe export")
    parser.add_argument("--target", help="Explain an item ID, or fluid:<namespace>:<id>")
    parser.add_argument("--depth", type=int, default=3, help="Target explanation depth (default: 3)")
    parser.add_argument("--require-machines", action="store_true", help="Include machine items as crafting prerequisites")
    parser.add_argument("--json-out", type=Path, help="Write the complete report (otherwise no files are written)")
    parser.add_argument("--fail-on-invalid", action="store_true", help="Exit 1 for invalid recipes; unresolved paths alone are not proof of breakage")
    args = parser.parse_args(argv)
    try:
        manifest = json.loads((args.manifest or args.repo / "tools/recipe_audit_sources.json").read_text())
        runtime = json.loads(args.runtime.read_text()) if args.runtime else None
        if runtime and runtime.get("schema_version") != 1:
            raise ValueError("Unsupported runtime snapshot schema")
        audit = Audit(manifest, runtime, args.require_machines)
        # Existing version-matched local vanilla/Forge resources, then project data.
        artifacts = args.repo / "versions/1.20.1-forge/build/moddev/artifacts"
        for name in ("client-extra-1.20.1-47.4.20.jar", "forge-1.20.1-47.4.20.jar"):
            if (artifacts / name).is_file():
                audit.load_pack(artifacts / name)
            else:
                audit.warnings.add("Missing baseline resource JAR: " + name)
        for pack in [args.repo / "src/main/resources", args.repo / "src/generated/resources", *args.pack]:
            audit.load_pack(pack)
        audit.collect()
        audit.solve()
        report = audit.report()
        print("Recipe audit:", json.dumps(report["summary"], sort_keys=True))
        print("HBM recipes:", json.dumps(report["hbm_summary"], sort_keys=True))
        print(f"{len(audit.recipes)} recipes; {len(audit.reachable)} reachable resources; {len(audit.seeds)} declared/discovered roots")
        print(f"{len(report['unseeded_cycles'])} unseeded cycle groups; {len(report['warnings'])} warnings")
        if not runtime:
            print("No runtime snapshot: Java recipe registries, registry validity and optional integrations are incomplete.")
        invalid = [r for r in report["recipes"] if r["status"] == "invalid"]
        if invalid:
            print("Invalid recipes (constraint violations):")
            for row in invalid[:15]:
                print("  " + row["id"] + ": " + "; ".join(row["issues"]))
        print("Top unresolved source ingredients:")
        for value in report["root_blockers"][:15]:
            print(f"  {value['directly_affected_recipes']:4} recipes: {value['ingredient']}")
        if args.target:
            target = args.target if args.target.startswith(("item:", "fluid:", "material:", "process:")) else node("item", args.target)
            print("Target:", target, "via", audit.reachable.get(target, "UNRESOLVED"))
            pending, seen = [(target, 0)], set()
            while pending:
                resource, depth = pending.pop(0)
                if resource in seen or depth > max(0, args.depth):
                    continue
                seen.add(resource)
                candidates = [row for row in report["recipes"] if resource in row["outputs"]]
                for row in candidates[:8]:
                    print("  " * (depth + 1) + f"{row['id']} [{row['status']}] " + "; ".join(row["issues"]))
                    for missing in row["missing"]:
                        print("  " * (depth + 2) + missing["ingredient"] + " unavailable")
                        pending.extend((n, depth + 1) for n in missing["alternatives"])
                if len(candidates) > 8:
                    print("  " * (depth + 1) + f"{len(candidates) - 8} additional producers in JSON report")
        if args.json_out:
            args.json_out.parent.mkdir(parents=True, exist_ok=True)
            args.json_out.write_text(json.dumps(report, indent=2, sort_keys=True) + "\n")
            print("Report:", args.json_out)
        return int(args.fail_on_invalid and bool(report["summary"].get("invalid")))
    except (OSError, ValueError, KeyError) as error:
        print("Recipe audit failed:", error, file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
