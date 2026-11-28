#!/usr/bin/env python3
"""Validate the checked-in modernization parity ledger without legacy sources."""

from __future__ import annotations

import argparse
import json
from collections import Counter
from pathlib import Path


REQUIRED_STATES = {
    "missing",
    "registered-only",
    "partial",
    "behavior-complete",
    "verified",
}
REQUIRED_FIELDS = {
    "key",
    "category",
    "legacy_id",
    "state",
    "legacy_source",
    "modern_matches",
    "evidence",
    "notes",
}


def fail(message: str) -> None:
    raise SystemExit(f"Parity ledger validation failed: {message}")


def load_json(path: Path) -> dict:
    try:
        value = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        fail(f"cannot read {path}: {error}")
    if not isinstance(value, dict):
        fail(f"{path} must contain a JSON object")
    return value


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--ledger", type=Path, default=Path("docs/parity-ledger.json"))
    parser.add_argument("--overrides", type=Path, default=Path("docs/parity-overrides.json"))
    args = parser.parse_args()

    ledger = load_json(args.ledger)
    if ledger.get("schema_version") != 1:
        fail("unsupported or missing ledger schema_version")
    if ledger.get("target") != "minecraft-1.20.1-forge-47.4.20":
        fail("target must remain minecraft-1.20.1-forge-47.4.20")
    if set(ledger.get("allowed_states", [])) != REQUIRED_STATES:
        fail("allowed_states does not match the version-1 schema")

    entries = ledger.get("entries")
    if not isinstance(entries, list) or not entries:
        fail("entries must be a non-empty array")

    keys: set[str] = set()
    counts: Counter[str] = Counter()
    for index, entry in enumerate(entries):
        if not isinstance(entry, dict):
            fail(f"entry {index} is not an object")
        missing = REQUIRED_FIELDS - entry.keys()
        if missing:
            fail(f"entry {index} is missing fields: {sorted(missing)}")
        key = entry["key"]
        if not isinstance(key, str) or key != f"{entry['category']}:{entry['legacy_id']}":
            fail(f"entry {index} has an invalid key")
        if key in keys:
            fail(f"duplicate entry key: {key}")
        keys.add(key)

        state = entry["state"]
        if state not in REQUIRED_STATES:
            fail(f"{key} has invalid state: {state}")
        if not isinstance(entry["modern_matches"], list):
            fail(f"{key} modern_matches must be an array")
        if not isinstance(entry["evidence"], list):
            fail(f"{key} evidence must be an array")
        if state in {"behavior-complete", "verified"} and not entry["evidence"]:
            fail(f"{key} cannot be promoted to {state} without evidence")
        counts[state] += 1

    expected_summary = {state: counts[state] for state in sorted(REQUIRED_STATES)}
    if ledger.get("summary") != expected_summary:
        fail(f"summary mismatch: expected {expected_summary}")

    overrides_document = load_json(args.overrides)
    if overrides_document.get("schema_version") != 1:
        fail("unsupported or missing override schema_version")
    overrides = overrides_document.get("overrides")
    if not isinstance(overrides, dict):
        fail("overrides must be an object")
    for key, override in overrides.items():
        if key not in keys:
            fail(f"override does not match a ledger entry: {key}")
        if not isinstance(override, dict) or override.get("state") not in REQUIRED_STATES:
            fail(f"override for {key} has an invalid state")
        if override["state"] in {"behavior-complete", "verified"} and not override.get("evidence"):
            fail(f"override for {key} requires evidence")

    print(f"Validated {len(entries)} parity entries for {ledger['target']}: {expected_summary}")


if __name__ == "__main__":
    main()
