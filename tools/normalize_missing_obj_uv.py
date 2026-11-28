#!/usr/bin/env python3
"""Preserve legacy v//normal geometry while making absent UVs explicit for Forge.

Forge 1.20.1 parses an absent UV into -1 then indexes the UV list whenever the
file contains any vt entries. These explicit coordinates are exactly Forge's
DEFAULT_COORDS fallback; no vertex, normal, material, or face is removed.
"""
from __future__ import annotations

import argparse
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
MODELS = (
    "src/main/resources/assets/hbm_m/models/block/liquefactor.obj",
    "src/main/resources/assets/hbm_m/models/block/machines/solidifier.obj",
    "src/main/resources/assets/hbm_m/models/block/machines/radgen.obj",
)
FALLBACK_UVS = ("vt 0 0", "vt 0 1", "vt 1 1", "vt 1 0")


def normalize(text: str) -> tuple[str, int]:
    lines = text.splitlines()
    count = sum(line.startswith("vt ") for line in lines)
    affected = 0
    output = []
    for line in lines:
        if line.startswith("f ") and "//" in line:
            fields = line.split()
            for index, field in enumerate(fields[1:]):
                parts = field.split("/")
                if len(parts) >= 2 and parts[1] == "":
                    parts[1] = str(count + 1 + min(index, 3))
                    fields[index + 1] = "/".join(parts)
                    affected += 1
            line = " ".join(fields)
        output.append(line)
    if not affected:
        return text, 0
    output.extend(("# Explicit Forge DEFAULT_COORDS for legacy untextured faces.", *FALLBACK_UVS))
    return "\n".join(output) + "\n", affected


def validate(text: str) -> None:
    lines = text.splitlines()
    limits = [sum(line.startswith(prefix) for line in lines) for prefix in ("v ", "vt ", "vn ")]
    for number, line in enumerate(lines, 1):
        if not line.startswith("f "):
            continue
        for vertex in line.split()[1:]:
            parts = vertex.split("/")
            for kind, part in enumerate(parts[:3]):
                if not part:
                    raise ValueError(f"line {number}: absent OBJ index would become -1 in Forge")
                index = int(part)
                if index <= 0 or index > limits[kind]:
                    raise ValueError(f"line {number}: invalid OBJ index {index} (limit {limits[kind]})")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--write", action="store_true", help="Perform this bounded mechanical asset normalization")
    mode.add_argument("--check", action="store_true", help="Fail if any of the known models need normalization")
    args = parser.parse_args()
    failures = 0
    for model in MODELS:
        path = ROOT / model
        text = path.read_text(encoding="utf-8")
        fixed, vertices = normalize(text)
        validate(fixed)
        if vertices:
            print(f"{model}: {vertices} missing vertex UVs" + (" normalized" if args.write else " need normalization"))
            if args.write:
                path.write_text(fixed, encoding="utf-8")
            else:
                failures += 1
        else:
            validate(text)
            print(f"{model}: explicit valid indices")
    return int(failures > 0)


if __name__ == "__main__":
    raise SystemExit(main())
