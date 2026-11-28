#!/usr/bin/env python3
"""Generate the built-in 1.20.1 custom-missile part catalog from the legacy spec.

The generated JSON is runtime data, not a build-time dependency on the sibling
1.7.10 checkout.  Keeping this extractor in-tree makes every inherited cosmetic
variant and its canonical legacy registry ID auditable and reproducible.
"""

from __future__ import annotations

import json
import re
from dataclasses import dataclass, replace
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
LEGACY = ROOT.parent / "Hbm-s-Nuclear-Tech-GIT" / "src/main/java/com/hbm/items/ModItems.java"
LEGACY_RENDER = ROOT.parent / "Hbm-s-Nuclear-Tech-GIT" / "src/main/java/com/hbm/render/util/MissilePart.java"
LEGACY_RESOURCES = ROOT.parent / "Hbm-s-Nuclear-Tech-GIT" / "src/main/java/com/hbm/main/ResourceManager.java"
LEGACY_MODELS = ROOT.parent / "Hbm-s-Nuclear-Tech-GIT" / "src/main/resources/assets/hbm"
OUT = ROOT / "src/main/resources/data/hbm_m/hbm_missile_parts"
JAVA_OUT = ROOT / "src/main/java/com/hbm_m/missile/part/MissilePartIds.java"
RENDER_JAVA_OUT = ROOT / "src/main/java/com/hbm_m/missile/part/MissilePartRenderCatalog.java"


@dataclass(frozen=True)
class Part:
    field_id: str
    registry_id: str
    type: str
    top: str
    bottom: str
    fuel: str = "none"
    capacity: float = 0.0
    consumption: float = 0.0
    lift: float = 0.0
    weight: float = 0.0
    strength: float = 0.0
    inaccuracy: float = 0.0
    health: float = 1.0
    payload: str = "none"
    rarity: str = "common"
    title: str = ""
    author: str = ""
    witty: str = ""
    hidden: bool = False


@dataclass(frozen=True)
class RenderSpec:
    registry_id: str
    type: str
    height: float
    gui_height: float
    model: str
    texture: str
    components: tuple[str, ...]


def number(value: str) -> float:
    return float(value.strip().rstrip("FfDd"))


def size(value: str) -> str:
    return value.strip().removeprefix("PartSize.").lower().replace("size_", "")


def enum(value: str, prefix: str) -> str:
    return value.strip().removeprefix(prefix).lower()


def string_call(line: str, method: str) -> str:
    match = re.search(rf"\.{method}\(\"((?:\\.|[^\"])*)\"\)", line)
    if not match:
        return ""
    return bytes(match.group(1), "utf-8").decode("unicode_escape")


def decorate(part: Part, line: str) -> Part:
    registry = string_call(line, "setUnlocalizedName") or part.field_id
    health_match = re.search(r"\.setHealth\(([-+0-9.]+[FfDd]?)\)", line)
    rarity_match = re.search(r"\.setRarity\(Rarity\.([A-Z0-9_]+)\)", line)
    rarity = part.rarity
    if rarity_match:
        legacy = rarity_match.group(1).lower()
        rarity = legacy if legacy in {"common", "uncommon", "rare", "epic", "legendary"} else "strange"
    return replace(
        part,
        registry_id=registry,
        health=number(health_match.group(1)) if health_match else part.health,
        rarity=rarity,
        title=string_call(line, "setTitle") or part.title,
        author=string_call(line, "setAuthor") or part.author,
        witty=string_call(line, "setWittyText") or part.witty,
        hidden=".setCreativeTab(null)" in line,
    )


def parse() -> dict[str, Part]:
    source = LEGACY.read_text(encoding="utf-8", errors="replace")
    lines = [line.strip() for line in source.splitlines() if line.strip().startswith("mp_")]
    parts: dict[str, Part] = {}
    copies: list[tuple[str, str, str]] = []

    for line in lines:
        field_match = re.match(r"(mp_[a-zA-Z0-9_]+)\s*=", line)
        if not field_match:
            continue
        field = field_match.group(1)
        copy_match = re.search(r"ItemCustomMissilePart\)\s*(mp_[a-zA-Z0-9_]+)\)\.copy\(\)", line)
        if copy_match:
            copies.append((field, copy_match.group(1), line))
            continue

        made = re.search(r"\.make(Chip|Warhead|Fuselage|Stability|Thruster)\(([^)]*)\)", line)
        if not made:
            continue
        kind, raw_args = made.group(1).lower(), [arg.strip() for arg in made.group(2).split(",")]
        base = Part(field, field, kind, "any", "any")
        if kind == "chip":
            base = replace(base, type="chip", inaccuracy=number(raw_args[0]))
        elif kind == "warhead":
            base = replace(base, type="warhead", top="none", bottom=size(raw_args[3]),
                           payload=enum(raw_args[0], "WarheadType."), strength=number(raw_args[1]),
                           weight=number(raw_args[2]))
        elif kind == "fuselage":
            base = replace(base, type="fuselage", fuel=enum(raw_args[0], "FuelType."),
                           capacity=number(raw_args[1]), top=size(raw_args[2]), bottom=size(raw_args[3]))
        elif kind == "stability":
            base = replace(base, type="fins", top=size(raw_args[1]), bottom=size(raw_args[1]),
                           inaccuracy=number(raw_args[0]))
        elif kind == "thruster":
            base = replace(base, type="thruster", top=size(raw_args[3]), bottom="none",
                           fuel=enum(raw_args[0], "FuelType."), consumption=number(raw_args[1]),
                           lift=number(raw_args[2]))
        parts[field] = decorate(base, line)

    pending = copies[:]
    while pending:
        progressed = False
        for entry in pending[:]:
            field, parent, line = entry
            if parent not in parts:
                continue
            parts[field] = decorate(replace(parts[parent], field_id=field, registry_id=field), line)
            pending.remove(entry)
            progressed = True
        if not progressed:
            unresolved = ", ".join(f"{field}->{parent}" for field, parent, _ in pending)
            raise RuntimeError(f"Unresolved copied missile parts: {unresolved}")

    if len(parts) != 122:
        raise RuntimeError(f"Expected 122 legacy missile parts, parsed {len(parts)}")
    registry_ids = [part.registry_id for part in parts.values()]
    if len(set(registry_ids)) != len(registry_ids):
        raise RuntimeError("Legacy missile part registry IDs are not unique")
    return parts


def parse_render_specs(parts: dict[str, Part]) -> dict[str, RenderSpec]:
    """Resolve the legacy item -> OBJ -> texture table without runtime legacy dependencies."""
    resource_source = LEGACY_RESOURCES.read_text(encoding="utf-8", errors="replace")
    model_vars = dict(re.findall(
        r"IModelCustom\s+([a-zA-Z0-9_]+)\s*=.*?\"(models/missile_parts/[^\"]+\.obj)\"",
        resource_source,
    ))
    texture_vars = dict(re.findall(
        r"ResourceLocation\s+([a-zA-Z0-9_]+)\s*=\s*new ResourceLocation\([^;]*?\"(textures/[^\"]+\.png)\"\)",
        resource_source,
    ))

    entry_pattern = re.compile(
        r"MissilePart\.registerPart\(ModItems\.([a-zA-Z0-9_]+),\s*"
        r"PartType\.([A-Z]+),\s*([-+0-9.]+),\s*([-+0-9.]+),\s*"
        r"ResourceManager\.([a-zA-Z0-9_]+),\s*ResourceManager\.([a-zA-Z0-9_]+)\);"
    )
    render_source = LEGACY_RENDER.read_text(encoding="utf-8", errors="replace")
    specs: dict[str, RenderSpec] = {}
    for field, kind, height, gui_height, model_var, texture_var in entry_pattern.findall(render_source):
        if field not in parts:
            raise RuntimeError(f"Rendered missile part has no item definition: {field}")
        if model_var not in model_vars:
            raise RuntimeError(f"Unknown missile-part model variable: {model_var}")
        if texture_var not in texture_vars:
            raise RuntimeError(f"Unknown missile-part texture variable: {texture_var}")
        model_path = model_vars[model_var]
        # Modern ResourceLocation paths are lowercase; legacy accepted one mixed-case universal texture.
        texture_path = texture_vars[texture_var].lower()
        obj_path = LEGACY_MODELS / model_path
        if not obj_path.is_file():
            raise RuntimeError(f"Missing legacy missile-part OBJ: {obj_path}")
        components = tuple(dict.fromkeys(re.findall(
            r"^o\s+(.+?)\s*$", obj_path.read_text(encoding="utf-8", errors="replace"), re.MULTILINE
        )))
        if not components:
            raise RuntimeError(f"Missile-part OBJ has no object components: {obj_path}")
        registry_id = parts[field].registry_id
        if registry_id in specs:
            raise RuntimeError(f"Duplicate missile-part render entry: {registry_id}")
        specs[registry_id] = RenderSpec(
            registry_id=registry_id,
            type=kind.lower(),
            height=number(height),
            gui_height=number(gui_height),
            model=model_path,
            texture=texture_path,
            components=components,
        )

    physical_parts = {part.registry_id for part in parts.values() if part.type != "chip"}
    if set(specs) != physical_parts:
        missing = sorted(physical_parts - set(specs))
        extra = sorted(set(specs) - physical_parts)
        raise RuntimeError(f"Expected renders for all 117 physical parts; missing={missing}, extra={extra}")
    return specs


def json_payload(part: Part) -> dict[str, object]:
    payload: dict[str, object] = {
        "format_version": 1,
        "type": part.type,
        "top": part.top,
        "bottom": part.bottom,
        "health": part.health,
        "rarity": part.rarity,
        "legacy_field": part.field_id,
    }
    for key in ("fuel", "payload"):
        value = getattr(part, key)
        if value != "none":
            payload[key] = value
    for key in ("capacity", "consumption", "lift", "weight", "strength", "inaccuracy"):
        value = getattr(part, key)
        if value != 0:
            payload[key] = value
    for key in ("title", "author", "witty"):
        value = getattr(part, key)
        if value:
            payload[key] = value
    if part.hidden:
        payload["hidden"] = True
    return payload


def write(parts: dict[str, Part], render_specs: dict[str, RenderSpec]) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    expected = set()
    for part in sorted(parts.values(), key=lambda p: p.registry_id):
        path = OUT / f"{part.registry_id}.json"
        expected.add(path)
        path.write_text(json.dumps(json_payload(part), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    for stale in OUT.glob("*.json"):
        if stale not in expected:
            stale.unlink()

    ids = sorted(part.registry_id for part in parts.values())
    aliases = sorted((part.field_id, part.registry_id) for part in parts.values() if part.field_id != part.registry_id)
    java = [
        "package com.hbm_m.missile.part;",
        "",
        "import java.util.List;",
        "import java.util.Map;",
        "",
        "/** Generated by tools/generate_missile_part_catalog.py from the LGPL legacy specification. */",
        "public final class MissilePartIds {",
        "    private MissilePartIds() {}",
        "",
        "    public static final List<String> ALL = List.of(",
    ]
    java.extend(f'            "{value}"{"," if i < len(ids) - 1 else ""}' for i, value in enumerate(ids))
    java.extend(["    );", "", "    public static final Map<String, String> LEGACY_FIELD_ALIASES = Map.ofEntries("])
    java.extend(
        f'            Map.entry("{field}", "{registry}"){"," if i < len(aliases) - 1 else ""}'
        for i, (field, registry) in enumerate(aliases)
    )
    java.extend(["    );", "}", ""])
    JAVA_OUT.parent.mkdir(parents=True, exist_ok=True)
    JAVA_OUT.write_text("\n".join(java), encoding="utf-8")

    render_java = [
        "package com.hbm_m.missile.part;",
        "",
        "import net.minecraft.resources.ResourceLocation;",
        "",
        "import java.util.List;",
        "import java.util.Map;",
        "import java.util.Optional;",
        "",
        "/** Generated legacy visual metadata. Gameplay never depends on this client-facing catalog. */",
        "public final class MissilePartRenderCatalog {",
        "    private MissilePartRenderCatalog() {}",
        "",
        "    public record RenderInfo(MissilePartDefinition.PartType type, float height, float guiHeight,",
        "                             ResourceLocation model, ResourceLocation texture, List<String> components) {}",
        "",
        "    private static ResourceLocation hbm(String path) {",
        "        return ResourceLocation.fromNamespaceAndPath(\"hbm_m\", path);",
        "    }",
        "",
        "    private static final Map<ResourceLocation, RenderInfo> BY_ID = Map.ofEntries(",
    ]
    sorted_specs = sorted(render_specs.values(), key=lambda value: value.registry_id)
    for index, spec in enumerate(sorted_specs):
        model = spec.model
        texture = spec.texture.removeprefix("textures/").removesuffix(".png")
        components = ", ".join(json.dumps(value) for value in spec.components)
        comma = "," if index < len(sorted_specs) - 1 else ""
        render_java.append(
            f'            Map.entry(hbm("{spec.registry_id}"), new RenderInfo('
            f'MissilePartDefinition.PartType.{spec.type.upper()}, {spec.height}F, {spec.gui_height}F, '
            f'hbm("{model}"), hbm("{texture}"), List.of({components}))){comma}'
        )
    render_java.extend([
        "    );",
        "",
        "    public static Optional<RenderInfo> find(ResourceLocation id) {",
        "        return Optional.ofNullable(BY_ID.get(id));",
        "    }",
        "",
        "    public static Map<ResourceLocation, RenderInfo> all() {",
        "        return BY_ID;",
        "    }",
        "}",
        "",
    ])
    RENDER_JAVA_OUT.write_text("\n".join(render_java), encoding="utf-8")


if __name__ == "__main__":
    catalog = parse()
    renders = parse_render_specs(catalog)
    write(catalog, renders)
    print(f"Generated {len(catalog)} versioned missile part definitions and {len(renders)} render entries")
