#!/usr/bin/env python3
"""Build a content pack (pack.json) from approved word files and a wordlist.

Usage:
    build_pack.py --wordlist content/wordlist.csv --words content/words \\
        --out shared/src/commonMain/composeResources/files/content/pack.json --launch-date 2027-01-01 \\
        [--allow-missing]
"""

from __future__ import annotations

import argparse
import csv
import json
import pathlib
import sys
from datetime import datetime, timezone
from typing import Any

import jsonschema
import referencing

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import content_rules  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent
SCHEMA_DIR = ROOT / "content" / "schema"


def _load_json(path: pathlib.Path) -> dict:
    """Load a JSON file."""
    return json.loads(path.read_text(encoding="utf-8"))


def _make_registry() -> referencing.Registry:
    """Build a jsonschema registry with the project schemas."""
    word_schema = _load_json(SCHEMA_DIR / "word.schema.json")
    pack_schema = _load_json(SCHEMA_DIR / "pack.schema.json")
    return (
        referencing.Registry()
        .with_resource(
            "content/schema/word.schema.json",
            referencing.Resource.from_contents(word_schema),
        )
        .with_resource(
            "content/schema/pack.schema.json",
            referencing.Resource.from_contents(pack_schema),
        )
    )


REGISTRY = _make_registry()
WORD_SCHEMA = _load_json(SCHEMA_DIR / "word.schema.json")
PACK_SCHEMA = _load_json(SCHEMA_DIR / "pack.schema.json")
WORD_VALIDATOR = jsonschema.Draft202012Validator(WORD_SCHEMA, registry=REGISTRY)
PACK_VALIDATOR = jsonschema.Draft202012Validator(PACK_SCHEMA, registry=REGISTRY)


def validate_word(data: dict, require_approved: bool) -> list[str]:
    """Validate a single word dict. Return list of failure reason strings."""
    failures: list[str] = []

    # Schema validation
    errors = list(WORD_VALIDATOR.iter_errors(data))
    for e in errors:
        failures.append(f"schema: {'.'.join(str(c) for c in e.path) or 'root'}: {e.message}")

    failures.extend(content_rules.problems(data))

    # review.status check
    if require_approved:
        review_status = data.get("review", {}).get("status", "")
        if review_status != "approved":
            failures.append(f"review.status is '{review_status}', expected 'approved'")

    return failures


def validate_pack(data: dict) -> list[str]:
    """Validate a pack dict against schema. Return list of failure reason strings."""
    failures: list[str] = []
    errors = list(PACK_VALIDATOR.iter_errors(data))
    for e in errors:
        failures.append(f"schema: {'.'.join(str(c) for c in e.path) or 'root'}: {e.message}")
    return failures


def main() -> int:
    parser = argparse.ArgumentParser(description="Build content pack from approved words.")
    parser.add_argument("--wordlist", required=True, type=pathlib.Path, help="Path to wordlist CSV")
    parser.add_argument("--words", required=True, type=pathlib.Path, help="Directory containing word JSON files")
    parser.add_argument("--out", required=True, type=pathlib.Path, help="Output pack.json path")
    parser.add_argument("--launch-date", required=True, type=str, help="Launch date (YYYY-MM-DD)")
    parser.add_argument("--allow-missing", action="store_true", help="Skip non-approved words instead of failing")
    args = parser.parse_args()

    # Load wordlist CSV
    wordlist_path = args.wordlist
    if not wordlist_path.exists():
        print(f"ERROR: wordlist not found: {wordlist_path}", file=sys.stderr)
        return 1

    entries: list[tuple[str, int]] = []
    with open(wordlist_path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            entries.append((row["id"], int(row["day"])))

    # Sort by day (ascending)
    entries.sort(key=lambda x: x[1])

    # Load word files
    words_dir = args.words
    if not words_dir.is_dir():
        print(f"ERROR: words directory not found: {words_dir}", file=sys.stderr)
        return 1

    approved_words: list[dict] = []
    for word_id, day in entries:
        word_file = words_dir / f"{word_id}.json"
        if not word_file.exists():
            if args.allow_missing:
                continue
            print(f"ERROR: word file not found: {word_file}", file=sys.stderr)
            return 1

        data = _load_json(word_file)

        # Check review.status
        review_status = data.get("review", {}).get("status", "")
        if review_status != "approved":
            if args.allow_missing:
                continue
            print(
                f"ERROR: word '{word_id}' has review.status='{review_status}', expected 'approved'",
                file=sys.stderr,
            )
            return 1

        # Validate word via validate.py functions
        failures = validate_word(data, require_approved=True)
        if failures:
            print(f"ERROR: word '{word_id}' failed validation:", file=sys.stderr)
            for f in failures:
                print(f"  {f}", file=sys.stderr)
            return 1

        approved_words.append(data)

    # Determine pack_version
    out_path = args.out
    pack_version = 1
    if out_path.exists():
        prev = _load_json(out_path)
        pack_version = prev.get("pack_version", 0) + 1

    # Build pack
    generated_at = datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")
    pack = {
        "pack_version": pack_version,
        "generated_at": generated_at,
        "launch_date": args.launch_date,
        "license": "CC BY-SA 4.0",
        "attribution": "Word content adapted from Wiktionary and Wikipedia contributors, CC BY-SA 4.0.",
        "schedule": [wid for wid, _ in entries],
        "words": approved_words,
    }

    # Validate the pack itself
    pack_failures = validate_pack(pack)
    if pack_failures:
        print("ERROR: generated pack failed validation:", file=sys.stderr)
        for f in pack_failures:
            print(f"  {f}", file=sys.stderr)
        return 1

    # Write output
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(
        json.dumps(pack, ensure_ascii=False, sort_keys=False, separators=(",", ":")),
        encoding="utf-8",
    )

    print(f"Wrote {out_path} (pack_version={pack_version}, {len(approved_words)} words)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
