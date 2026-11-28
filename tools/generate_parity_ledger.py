#!/usr/bin/env python3
"""Generate the machine-readable 1.7.10 -> 1.20.1 parity ledger.

Automatic discovery is deliberately conservative: matching registry IDs only
earn ``registered-only`` and matching files only earn ``partial``. Promotion to
``behavior-complete`` or ``verified`` requires an entry in the reviewed override
file with concrete evidence.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
from collections import Counter
from pathlib import Path

STATES = {"missing", "registered-only", "partial", "behavior-complete", "verified"}
CRACKING_ROW_PATTERN = re.compile(r"^\s*cracking\.put\s*\(\s*Fluids\.")
COKER_ROW_PATTERN = re.compile(r"^\s*register(?:Auto|SFAuto|Recipe)\(\s*(?:Fluids\.)?[A-Z][A-Z0-9_]*\s*,")
MIXER_ROW_PATTERN = re.compile(r"^\s*register\s*\(\s*Fluids\.")
BLAST_ROW_PATTERN = re.compile(r"^\s*addRecipe\s*\(\s*(?:[A-Z][A-Z0-9_]*(?=\s*[,.)])|ModItems\.|new\s+ComparableStack\s*\()")
PRESS_ROW_PATTERN = re.compile(r"^\s*makeRecipe\s*\(\s*StampType\.")
JAVA_MECHANIC_PARTS = {
    "api", "commands", "entity", "event", "explosion", "handler", "hazard",
    "missile", "radiation", "reactor", "satellite", "world",
}


def text(path: Path) -> str:
    return path.read_text(encoding="utf-8", errors="replace")


def slug(value: str) -> str:
    return re.sub(r"[^a-z0-9_.:/-]+", "_", value.lower()).strip("_")


def entry(category: str, item_id: str, source: Path, legacy_root: Path,
          state: str = "missing", matches: list[str] | None = None) -> dict:
    return {
        "key": f"{category}:{item_id}",
        "category": category,
        "legacy_id": item_id,
        "state": state,
        "legacy_source": str(source.relative_to(legacy_root)),
        "modern_matches": matches or [],
        "evidence": [],
        "notes": "",
    }


def registry_ids(source: Path, call: str) -> list[str]:
    # Newer legacy content uses ModBlocks.register(field), not just direct
    # GameRegistry calls. Exclude comments/string examples and helper-local
    # parameters (e.g. registerBlock(b, ...)) rather than inventing content IDs.
    code = re.sub(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\n]*|/\*[\s\S]*?\*/', " ", text(source))
    fields = set(re.findall(r"\b(?:public|protected|private)\s+static\s+(?:final\s+)?[\w.<>?]+(?:\[\])?\s+(\w+)\s*(?=[=;,])", code))
    direct = re.findall(rf"GameRegistry\.{call}\s*\(\s*([A-Za-z0-9_]+)", code)
    helpers = re.findall(r"(?<![.\w])register\s*\(\s*([A-Za-z0-9_]+)\s*(?=[,)])", code)
    return sorted((set(direct) | set(helpers)) & fields)


def modern_registry_ids(modern_root: Path, kind: str) -> set[str]:
    source = modern_root / "src/main/java/com/hbm_m" / ("block/ModBlocks.java" if kind == "block" else "item/ModItems.java")
    if not source.exists():
        return set()
    patterns = [
        r'\.register\(\s*"([^"]+)"',
        r'registerBlock(?:WithoutItem)?\(\s*"([^"]+)"',
        r'registerBomb\(\s*"([^"]+)"',
    ]
    value = text(source)
    ids = {match for pattern in patterns for match in re.findall(pattern, value)}
    if kind == "item":
        ids.update("particle_" + capsule for capsule in re.findall(
            r'(?m)^\s*public static final RegistrySupplier<Item> \w+\s*=\s*registerParticleCapsule\(\s*"([a-z0-9_]+)"\s*\)',
            value))
    return ids


def call_entries(legacy_root: Path, source_roots: list[Path], category: str,
                 patterns: list[re.Pattern[str]]) -> list[dict]:
    result: list[dict] = []
    for root in source_roots:
        if not root.exists():
            continue
        for source in ([root] if root.is_file() else sorted(root.rglob("*.java"))):
            for number, line in enumerate(text(source).splitlines(), 1):
                if any(pattern.search(line) for pattern in patterns):
                    digest = hashlib.sha1(line.strip().encode()).hexdigest()[:10]
                    item_id = slug(f"{source.stem}:{number}:{digest}")
                    result.append(entry(category, item_id, source, legacy_root))
    return result


def file_entries(legacy_root: Path, modern_root: Path, category: str,
                 files: list[Path], modern_files: list[Path]) -> list[dict]:
    by_name: dict[str, list[Path]] = {}
    for candidate in modern_files:
        by_name.setdefault(candidate.name.lower(), []).append(candidate)
    result = []
    for source in sorted(files):
        item_id = slug(str(source.relative_to(legacy_root)))
        matches = [str(path.relative_to(modern_root)) for path in by_name.get(source.name.lower(), [])]
        result.append(entry(category, item_id, source, legacy_root,
                            "partial" if matches else "missing", matches))
    return result


def load_overrides(path: Path) -> dict[str, dict]:
    if not path.exists():
        return {}
    raw = json.loads(text(path))
    overrides = raw.get("overrides", {})
    for key, value in overrides.items():
        state = value.get("state")
        if state not in STATES:
            raise ValueError(f"Invalid parity state for {key}: {state}")
        if state in {"behavior-complete", "verified"} and not value.get("evidence"):
            raise ValueError(f"Parity promotion for {key} requires evidence")
    return overrides


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--legacy-root", type=Path, default=Path("../Hbm-s-Nuclear-Tech-GIT"))
    parser.add_argument("--modern-root", type=Path, default=Path("."))
    parser.add_argument("--overrides", type=Path, default=Path("docs/parity-overrides.json"))
    parser.add_argument("--output", type=Path, default=Path("docs/parity-ledger.json"))
    args = parser.parse_args()
    legacy = args.legacy_root.resolve()
    modern = args.modern_root.resolve()
    if not (legacy / "src/main/java/com/hbm").exists():
        raise SystemExit(f"Legacy source checkout not found: {legacy}")

    entries: list[dict] = []
    legacy_blocks = legacy / "src/main/java/com/hbm/blocks/ModBlocks.java"
    legacy_items = legacy / "src/main/java/com/hbm/items/ModItems.java"
    for category, source, call in (("block", legacy_blocks, "registerBlock"),
                                   ("item", legacy_items, "registerItem")):
        modern_ids = modern_registry_ids(modern, category)
        for legacy_id in sorted(set(registry_ids(source, call))):
            matches = [f"hbm_m:{legacy_id}"] if legacy_id in modern_ids else []
            entries.append(entry(category, legacy_id, source, legacy,
                                 "registered-only" if matches else "missing", matches))

    java = legacy / "src/main/java/com/hbm"
    entries += call_entries(legacy, [java], "entity", [
        re.compile(r"EntityRegistry\.(?:registerModEntity|registerGlobalEntityID)"),
    ])
    entries += call_entries(legacy, [java / "crafting", java / "inventory/recipes"], "recipe", [
        re.compile(r"GameRegistry\.(?:addRecipe|addShapelessRecipe|addSmelting)"),
        re.compile(r"\b(?:recipes|recipeMap|recipeList|outputs?)\.(?:put|add)\s*\("),
        CRACKING_ROW_PATTERN,
    ])
    # Coker defaults use three typed registration helpers, not recipes.put.
    # Restrict this transcription to its audited source file; do not count the
    # lowercase helper/config insertions as another default conversion.
    entries += call_entries(legacy, [java / "inventory/recipes/CokerRecipes.java"], "recipe", [COKER_ROW_PATTERN])
    entries += call_entries(legacy, [java / "inventory/recipes/MixerRecipes.java"], "recipe", [MIXER_ROW_PATTERN])
    # These audited source families also register through typed helpers.
    # Dynamic lowercase config/helper calls are not independent defaults.
    entries += call_entries(legacy, [java / "inventory/recipes/BlastFurnaceRecipes.java"], "recipe", [BLAST_ROW_PATTERN])
    entries += call_entries(legacy, [java / "inventory/recipes/PressRecipes.java"], "recipe", [PRESS_ROW_PATTERN])

    legacy_assets = legacy / "src/main/resources/assets/hbm"
    modern_assets = list((modern / "src/main/resources/assets/hbm_m").rglob("*"))
    entries += file_entries(legacy, modern, "sound", list((legacy_assets / "sounds").rglob("*.ogg")), modern_assets)
    model_files = [path for path in (legacy_assets / "models").rglob("*") if path.suffix.lower() in {".obj", ".json", ".mtl"}]
    entries += file_entries(legacy, modern, "model", model_files, modern_assets)

    modern_java = list((modern / "src/main/java/com/hbm_m").rglob("*.java"))
    gui_files = list((java / "inventory/gui").glob("*.java"))
    command_files = list((java / "commands").glob("*.java"))
    entries += file_entries(legacy, modern, "gui", gui_files, modern_java)
    entries += file_entries(legacy, modern, "command", command_files, modern_java)
    mechanic_files = [path for path in java.rglob("*.java")
                      if any(part in JAVA_MECHANIC_PARTS for part in path.relative_to(java).parts[:-1])]
    entries += file_entries(legacy, modern, "mechanic", mechanic_files, modern_java)

    unique = {item["key"]: item for item in entries}
    overrides = load_overrides((modern / args.overrides).resolve())
    for key, override in overrides.items():
        if key not in unique:
            raise ValueError(f"Parity override does not match a discovered entry: {key}")
        unique[key].update(override)

    ordered = sorted(unique.values(), key=lambda item: item["key"])
    counts = Counter(item["state"] for item in ordered)
    document = {
        "schema_version": 1,
        "target": "minecraft-1.20.1-forge-47.4.20",
        "legacy_specification": "HBM Nuclear Tech 1.7.10 sibling checkout",
        "allowed_states": sorted(STATES),
        "summary": {state: counts.get(state, 0) for state in sorted(STATES)},
        "entries": ordered,
    }
    output = (modern / args.output).resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(document, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
