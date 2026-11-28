#!/usr/bin/env python3
"""Validate Forge datagen output before runtime tests or release packaging."""

from __future__ import annotations

import argparse
import json
from pathlib import Path


MINIMUM_COUNTS = {
    "data/hbm_m/recipes": 900,
    "data/hbm_m/loot_tables": 900,
    "data/hbm_m/tags": 20,
    "assets/hbm_m/blockstates": 850,
    "assets/hbm_m/models": 4_000,
}


def fail(message: str) -> None:
    raise SystemExit(f"Generated-resource validation failed: {message}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path, default=Path("src/generated/resources"))
    args = parser.parse_args()
    root = args.root.resolve()
    if not root.is_dir():
        fail(f"datagen output does not exist: {root}")

    counts: dict[str, int] = {}
    for relative, minimum in MINIMUM_COUNTS.items():
        directory = root / relative
        count = sum(1 for path in directory.rglob("*.json") if path.is_file()) if directory.is_dir() else 0
        counts[relative] = count
        if count < minimum:
            fail(f"{relative} has {count} JSON files; expected at least {minimum}")

    json_files = sorted(root.rglob("*.json"))
    for path in json_files:
        try:
            json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as error:
            fail(f"invalid JSON in {path.relative_to(root)}: {error}")

    minimum_translations = {"en_us": 3_800, "ru_ru": 2_200}
    languages: dict[str, dict[str, str]] = {}
    for locale, minimum in minimum_translations.items():
        path = root / f"assets/hbm_m/lang/{locale}.json"
        if not path.is_file():
            fail(f"missing generated language file: {locale}")
        language = json.loads(path.read_text(encoding="utf-8"))
        languages[locale] = language
        if len(language) < minimum:
            fail(f"{locale} has only {len(language)} translations")

    repo = root.parents[2]
    main_resources = repo / "src/main/resources"
    sounds = json.loads((main_resources / "assets/hbm_m/sounds.json").read_text(encoding="utf-8"))
    subtitle_keys = {
        definition["subtitle"]
        for definition in sounds.values()
        if isinstance(definition, dict) and isinstance(definition.get("subtitle"), str)
    }
    for locale, language in languages.items():
        missing = sorted(subtitle_keys - language.keys())
        if missing:
            fail(f"{locale} is missing {len(missing)} sound subtitles: {missing[:8]}")

    required_translation_keys = {
        "container.hbm_m.fracking_tower",
        "screen.hbm_m.flash_warning.title",
        "screen.hbm_m.flash_warning.no_flash",
        "screen.hbm_m.flash_warning.yes",
        "option.hbm_m.nuclear_flashes",
        "tooltip.hbm_m.paa_battle_set",
        "tooltip.hbm_m.paa_mining_set",
        "tooltip.hbm_m.paa_plate_source",
        "jei.hbm_m.paa_battle_guide",
        "tooltip.hbm_m.bandaid",
        "tooltip.hbm_m.serum",
        "jei.hbm_m.bandaid_source",
        "jei.hbm_m.serum_source",
    }
    required_translation_keys.update(f"tooltip.hbm_m.paa_seal.{part}" for part in (
        "active", "missing", "helmet", "chestplate", "leggings", "boots",
    ))
    required_translation_keys.update(f"tooltip.hbm_m.jetpack.{key}" for key in (
        "fly", "break", "vector", "boost", "controls", "fuel", "fit", "reserve",
    ))
    required_translation_keys.update(("jei.hbm_m.mercury_bottle", "jei.hbm_m.armor_lodestone",
        "key.hbm_m.armor_magnet", "tooltip.hbm_m.armor_magnet", "item.hbm_m.wire_dense_mingrade",
        "message.hbm_m.armor_magnet.on", "message.hbm_m.armor_magnet.off", "tooltip.hbm_m.vt40_health",
        "tooltip.hbm_m.vt40_wear", "jei.hbm_m.vt40_source", "entity.hbm_m.entity_cyber_crab",
        "tooltip.hbm_m.armor_health_bonus", "tooltip.hbm_m.armor_health_fit", "tooltip.hbm_m.armor_health_nostalgia",
        "jei.hbm_m.heart_piece_source", "jei.hbm_m.coin_creeper_source", "tooltip.hbm_m.armor_revive_fit",
        "tooltip.hbm_m.armor_revive", "tooltip.hbm_m.armor_revive_charges", "tooltip.hbm_m.shackles",
        "tooltip.hbm_m.shackles_next_cost", "message.hbm_m.armor_revived", "jei.hbm_m.scrumpy_source", "jei.hbm_m.wild_p_source",
        "tooltip.hbm_m.charm.deflect", "tooltip.hbm_m.charm.prevent", "tooltip.hbm_m.charm.half", "tooltip.hbm_m.charm.immune",
        "tooltip.hbm_m.charm.area", "jei.hbm_m.charm_pedestal",
        "tooltip.hbm_m.gold_cutter.worn", "tooltip.hbm_m.gold_cutter.pedestal", "tooltip.hbm_m.creeper_defuser.hand",
        "item.hbm_m.capacitor_gold_pack", "item.hbm_m.capacitor_niobium_pack", "item.hbm_m.capacitor_tantalum_pack",
        "jei.hbm_m.armor_battery_install",
        "block.hbm_m.ore_australium", "item.hbm_m.australium_iii", "jei.hbm_m.australium_deposit",
        "tooltip.hbm_m.life_extender.shield", "tooltip.hbm_m.life_extender.recharge",
        "tooltip.hbm_m.neutrino_lens.link", "tooltip.hbm_m.neutrino_lens.use",
        "tooltip.hbm_m.back_tesla.set", "tooltip.hbm_m.back_tesla.range", "jei.hbm_m.tesla_coil",
        "tooltip.hbm_m.queen_of_spades.fit", "tooltip.hbm_m.queen_of_spades.effect", "jei.hbm_m.queen_of_spades.source",
        "message.hbm_m.tesla.energy", "subtitles.hbm_m.tesla",
        "block.hbm_m.machine_transformer", "block.hbm_m.meteor_battery",
        *(f"marker.hbm_m.neutrino.{target}" for target in ("alexandrite", "oil", "bedrock_oil", "coltan", "schist",
            "australium", "end_portal", "volcano", "pink_log", "treasure", "crate", "bedrock_ore")),
        "jei.hbm_m.corrupted_broadcaster", "entity.hbm_m.natural_meteor", "death.attack.broadcast", "death.attack.meteorite"))
    for item in ("quartz_plutonium", "morning_glory", "spider_milk", "ink", "bathwater", "bathwater_mk2"):
        required_translation_keys.update((f"tooltip.hbm_m.{item}", f"jei.hbm_m.{item}_source"))
    required_translation_keys.update(
        f"item.hbm_m.plate_{form}_{material}"
        for form, materials in {
            "cast": (
                "iron", "steel", "copper", "gold", "titanium", "aluminium", "tungsten",
                "zirconium", "osmiridium", "alloy", "dura_steel", "desh", "star_metal",
                "tcalloy", "cdalloy", "cmb", "schrabidium", "bbronze", "abronze", "saturnite",
            ),
            "welded": (
                "iron", "steel", "copper", "titanium", "aluminium", "tungsten", "zirconium",
                "osmiridium", "tcalloy", "cdalloy", "cmb",
            ),
        }.items()
        for material in materials
    )
    for locale, language in languages.items():
        missing = sorted(required_translation_keys - language.keys())
        if missing:
            fail(f"{locale} is missing reported runtime translations: {missing}")
    if languages["en_us"].get("block.hbm_m.bat9000") != "Large Cylindrical Tank ZE-9000":
        fail("BAT9000 still has its inappropriate legacy display name")

    bomb_gui_textures = {
        "bomb_generic_large.png", "gadget_schematic.png", "fat_man_schematic.png",
        "little_boy_schematic.png", "ivy_mike_schematic.png", "tsar_bomba_schematic.png",
        "custom_nuke_schematic.png", "fleija_schematic.png", "balefire_schematic.png",
        "n2_schematic.png", "gui_prototype.png", "solinium_schematic.png",
    }
    gui_root = main_resources / "assets/hbm_m/textures/gui/weapon"
    missing_gui = sorted(name for name in bomb_gui_textures if not (gui_root / name).is_file())
    if missing_gui:
        fail(f"bomb component GUI textures are missing: {missing_gui}")

    # N2's OBJ occupies a 2x2x7 block envelope around the controller. Keep the
    # resource bounds coupled to the multiblock hitbox regression test.
    n2_obj = main_resources / "assets/hbm_m/models/block/bomb/nuke_n2.obj"
    vertices: list[tuple[float, float, float]] = []
    for line in n2_obj.read_text(encoding="utf-8").splitlines():
        if line.startswith("v "):
            x, y, z = line.split()[1:4]
            vertices.append((float(x), float(y), float(z)))
    bounds = tuple((min(v[axis] for v in vertices), max(v[axis] for v in vertices)) for axis in range(3))
    if bounds != ((-1.0, 1.0), (-0.0, 7.0), (-1.0, 1.0)):
        fail(f"N2 OBJ bounds changed without its hitbox: {bounds}")

    recipe_root = root / "data/hbm_m/recipes"
    legacy_water_recipes = [
        path.relative_to(root).as_posix()
        for path in recipe_root.rglob("*.json")
        if '"hbm_m:water"' in path.read_text(encoding="utf-8")
    ]
    if legacy_water_recipes:
        fail(f"recipes still require the noncanonical hbm_m:water fluid: {legacy_water_recipes[:8]}")

    n2_recipe = json.loads((recipe_root / "crafting/n2_charge.json").read_text(encoding="utf-8"))
    if n2_recipe.get("result", {}).get("item") != "hbm_m:n2_charge":
        fail("the N2 charge survival recipe is missing or has the wrong output")

    expected_wires = {
        "copper": "hbm_m:wire_copper",
        "gold": "hbm_m:wire_gold",
        "aluminum": "hbm_m:wire_aluminium",
        "tungsten": "hbm_m:wire_tungsten",
    }
    for material, item in expected_wires.items():
        tag_path = root / f"data/forge/tags/items/wires/{material}.json"
        if not tag_path.is_file() or item not in json.loads(tag_path.read_text(encoding="utf-8")).get("values", []):
            fail(f"{item} is missing from forge:wires/{material}")

    print(f"Validated {len(json_files)} generated JSON resources: {counts}")


if __name__ == "__main__":
    main()
