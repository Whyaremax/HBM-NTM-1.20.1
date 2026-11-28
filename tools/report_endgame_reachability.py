#!/usr/bin/env python3
"""Summarize a fresh, machine-required audit for bombs/RBMK/nuclear engineering.

Reports are generated artifacts, not recipes. Reachability does not prove a
playable facility, enough power, or behavior for unfinished registered content.
"""
import argparse
from collections import Counter, defaultdict
import csv
import json
from pathlib import Path

BOMBS = {
    "gadget": "nuke_gadget", "little_boy": "nuke_boy", "fat_man": "nuke_fat_man",
    "ivy_mike": "nuke_mike", "tsar_bomba": "nuke_tsar", "prototype": "nuke_prototype",
    "custom_nuke": "nuke_custom", "fleija": "nuke_fleija", "solinium": "nuke_solinium",
    "n2_mine": "nuke_n2", "balefire_bomb": "nuke_fstbmb",
}
ENGINEERING = {
    "cyclotron", "centrifuge", "gas_centrifuge", "crystallizer", "chemical_plant",
    "machine_assembler", "arc_furnace", "arc_welder", "soldering_station", "blast_furnace",
    "mixer", "crucible", "foundry_basin", "machine_reactor_small", "reactor_small",
    "reactor_core", "reactor_sensor", "zirnox", "iter", "machine_radgen", "radgen",
    "steam_turbine", "industrial_turbine", "turbine", "steam_condenser", "condenser_powered",
    "heatex", "turbinegas", "industrial_boiler", "machine_purex", "refinery", "fraction_tower", "silex", "fel", "intake",
    "machine_storage_drum", "cracking_tower", "steel_scaffold", "catalytic_reformer", "catalytic_converter", "coker", "coke_petroleum", "coke_coal", "coke_lignite", "combination_oven",
    "vacuum_distill", "hydrotreater",
    "machine_chungus", "machine_large_turbine",
    "solar_boiler", "solar_mirrors", "mirror_tool", "rotary_furnace", "struct_watz_core",
    "compressor", "klystron", "collector", "coupler", "boiler_fusion", "mhdt", "breeder_fusion",
    "plasma_forge", "quantum_computer", "heavy_duty_element", "plate_cast_schrabidate",
    "icf", "struct_icf_core", "icf_controller", "machine_icf_press", "pyrooven",
    "icf_component", "icf_component_vessel", "icf_component_vessel_welded",
    "icf_component_structure", "icf_component_structure_bolted",
    "icf_laser_casing", "icf_laser_port", "icf_laser_cell", "icf_laser_emitter",
    "icf_laser_capacitor", "icf_laser_turbocharger", "cft_ingot", "soot_powder",
    "fullerene_ash", "coal_tar", "icf_pellet_empty", "icf_pellet", "icf_pellet_depleted",
    "solidifier", "chimney_industrial", "ashpit", "piston_pneumatic", "fly_ash_powder",
    "electric_heater", "firebox", "heating_oven", "wood_ash_powder", "coal_ash_powder", "misc_ash_powder",
    "mud_ingot", "combine_steel_ingot", "plate_cast_cmb", "boltgun", "blowtorch", "acetylene_torch",
    "ore_oil_sand", "crude_tar", "crack_tar", "wood_tar", "paraffin_tar",
    "solid_fuel", "solid_fuel_bf", "nugget_mercury", "nugget_mercury_tiny",
}

# Parts and resources used by the first Deuterium–Oxygen Torus, including
# infrastructure that can be missing even when the structural core is reachable.
FUSION_STARTER_ITEMS = {
    "fusion_component", "fusion_component_bscco_welded", "fusion_component_blanket",
    "fusion_component_motor", "struct_torus_core", "boiler_fusion", "klystron",
    "wire_dense_bscco", "compressor", "intake", "chemical_plant", "machine_large_turbine",
    "steam_condenser", "barrel_steel", "fluid_duct", "fluid_identifier", "wire_coated",
    "acetylene_torch", "inf_water", "inf_water_mk2", "machine_battery",
}
FUSION_STARTER_FLUIDS = {
    "air", "heavywater", "deuterium", "oxygen", "perfluoromethyl",
    "perfluoromethyl@pressure=1", "perfluoromethyl_cold",
}


def fusion_starter(reachable, producers):
    nodes = sorted("item:hbm_m:" + item for item in FUSION_STARTER_ITEMS)
    nodes += sorted("fluid:hbm_m:" + fluid for fluid in FUSION_STARTER_FLUIDS)
    return {
        "complete_dependency_path": all(node in reachable for node in nodes),
        "resources": {
            node: {"status": ("reachable" if node in reachable else "blocked" if producers.get(node)
                              else "no_audited_recipe"),
                   "obtainable_via": reachable.get(node)}
            for node in nodes
        },
    }


def summarize(report, runtime, definitions):
    if not runtime.get("generated_at") or report.get("runtime_snapshot") != runtime["generated_at"]:
        raise ValueError("Report/runtime timestamps differ; regenerate the audit first")
    if "machine construction required" not in report.get("assumptions", []):
        raise ValueError("Endgame report requires an audit run with --require-machines")
    reachable = report["obtainable_via"]
    registered = set(runtime["items"])
    producers = defaultdict(list)
    for recipe in report["recipes"]:
        if recipe["status"] in {"disabled", "not_loaded"}:
            continue
        for output in recipe["outputs"]:
            producers[output].append(recipe)
    groups = {
        "bomb_shells": ["hbm_m:" + shell for shell in BOMBS.values()],
        "rbmk": sorted(i for i in registered if i.startswith("hbm_m:rbmk_") and "debris" not in i),
        "nuclear_engineering": sorted(i for i in registered if i.startswith("hbm_m:") and
            (i.split(":", 1)[1] in ENGINEERING or i.startswith(tuple("hbm_m:" + prefix for prefix in
                ("hadron_coil_", "pwr_", "fusion_", "struct_icf_", "struct_torus_", "watz_"))))),
    }
    components = set()
    bombs = {}
    for name, shell in BOMBS.items():
        data = definitions[name]
        slots = [s if isinstance(s, list) else [s] for s in data.get("components", [])]
        if not slots:
            slots = [[s["item"]] for s in data["kit_components"]]
        components.update(i for slot in slots for i in slot)
        missing = [slot for slot in slots if not any("item:" + item in reachable for item in slot)]
        shell_ok = "item:hbm_m:" + shell in reachable
        bombs[name] = {
            "shell": "hbm_m:" + shell, "shell_obtainable": shell_ok,
            "loadout_scope": "fixed slots" if data.get("components") else "reference kit configuration, not every possible loadout",
            "missing_slots": missing, "complete_dependency_path": shell_ok and not missing,
        }
    groups["bomb_loadout_components"] = sorted(components)
    rows = []
    for group, items in groups.items():
        for item in items:
            status = ("not_registered" if item not in registered else "reachable" if "item:" + item in reachable
                      else "blocked" if producers.get("item:" + item) else "no_audited_recipe")
            rows.append({"group": group, "item": item, "status": status,
                         "producer_routes": producers.get("item:" + item, [])})
    return {
        "schema_version": 1, "runtime_snapshot": runtime["generated_at"], "loaded_mods": runtime["mods"],
        "scope": "Machine-required dependency paths; not a complete survival run or proof of unfinished Java behavior",
        "caveats": ["No audited recipe includes deliberately unfinished, creative and internal entries.",
                    "Non-recipe world sources, power infrastructure and NBT-specific progression are not fully modeled."],
        "group_summary": {group: dict(Counter(row["status"] for row in rows if row["group"] == group)) for group in groups},
        "bombs": bombs, "fusion_starter": fusion_starter(reachable, producers), "targets": rows,
    }


def main():
    repo = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--runtime", type=Path, default=repo / "build/reports/recipe-audit/runtime.json")
    parser.add_argument("--report", type=Path, default=repo / "build/reports/recipe-audit/with-machines.json")
    parser.add_argument("--json-out", type=Path, default=repo / "build/reports/recipe-audit/endgame/targets.json")
    parser.add_argument("--require-fusion-starter", action="store_true",
                        help="Fail if any machine-required starter Torus dependency is missing")
    args = parser.parse_args()
    try:
        result = summarize(json.loads(args.report.read_text()), json.loads(args.runtime.read_text()), {
            name: json.loads((repo / "src/main/resources/data/hbm_m/hbm_bombs" / (name + ".json")).read_text())
            for name in BOMBS})
    except (ValueError, KeyError, OSError) as error:
        parser.error(str(error))
    args.json_out.parent.mkdir(parents=True, exist_ok=True)
    args.json_out.write_text(json.dumps(result, indent=2, sort_keys=True) + "\n")
    with args.json_out.with_suffix(".csv").open("w", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=["group", "item", "status"])
        writer.writeheader()
        writer.writerows({key: row[key] for key in writer.fieldnames} for row in result["targets"])
    print(json.dumps(result["group_summary"], indent=2))
    print(f"Bomb reference loadouts: {sum(b['complete_dependency_path'] for b in result['bombs'].values())}/11")
    fusion = result["fusion_starter"]
    blocked = [name for name, data in fusion["resources"].items() if data["status"] != "reachable"]
    print("Fusion starter dependency path: " + (", ".join(blocked) if blocked else "complete"))
    print(f"Report: {args.json_out}")
    return int(args.require_fusion_starter and bool(blocked))


if __name__ == "__main__":
    raise SystemExit(main())
