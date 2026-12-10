"""Validate word and pack JSON files against schema and business rules.

Usage:
    validate.py [--require-approved] PATH...

PATH can be a word file, a directory of word files, or a pack.json file.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sys
from typing import Dict, List, Set, Tuple

import jsonschema
import referencing

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import content_rules  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent
SCHEMA_DIR = ROOT / "content" / "schema"


def _load_json(path: pathlib.Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def _make_registry() -> referencing.Registry:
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


def _is_word_file(path: pathlib.Path) -> bool:
    return path.is_file() and path.suffix == ".json" and not path.name.endswith(".schema.json")


def _is_pack_file(path: pathlib.Path) -> bool:
    """A pack is any JSON file whose top level has a `schedule` key (e.g. pack.json, pack-fixture.json)."""
    if not (path.is_file() and path.suffix == ".json"):
        return False
    if path.name == "pack.json":
        return True
    try:
        data = _load_json(path)
    except (OSError, ValueError):
        return False
    return isinstance(data, dict) and "schedule" in data


def collect_files(paths: List[pathlib.Path]) -> Tuple[List[pathlib.Path], List[pathlib.Path], List[str]]:
    """Resolve PATH arguments into word files, pack files, and errors."""
    words: List[pathlib.Path] = []
    packs: List[pathlib.Path] = []
    errors: List[str] = []

    for p in paths:
        if p.is_dir():
            for child in sorted(p.rglob("*.json")):
                if "schema" in str(child) and child.name.endswith(".schema.json"):
                    continue
                if _is_pack_file(child):
                    packs.append(child)
                elif _is_word_file(child):
                    words.append(child)
        elif p.is_file():
            if _is_pack_file(p):
                packs.append(p)
            elif _is_word_file(p):
                words.append(p)
            else:
                errors.append(f"unrecognised file: {p}")
        else:
            errors.append(f"path not found: {p}")

    return words, packs, errors


def validate_word(path: pathlib.Path, data: dict, require_approved: bool, seen_ids: Dict[str, pathlib.Path]) -> List[str]:
    """Return a list of failure reason strings."""
    failures: List[str] = []

    # Schema validation
    errors = list(WORD_VALIDATOR.iter_errors(data))
    for e in errors:
        failures.append(f"schema: {'.'.join(str(c) for c in e.path) or 'root'}: {e.message}")

    # File name == id
    expected_name = data.get("id", "<missing>") + ".json"
    if path.name != expected_name:
        failures.append(f"filename mismatch: {path.name} != {expected_name}")

    # Every facts[].source_url in sources[].url
    sources_urls = {s["url"] for s in data.get("sources", [])}
    for i, fact in enumerate(data.get("facts", [])):
        if fact["source_url"] not in sources_urls:
            failures.append(f"facts[{i}].source_url not in sources: {fact['source_url']}")

    # Regions country_iso2 upper-case
    for i, region in enumerate(data.get("regions", [])):
        iso = region.get("country_iso2", "")
        if iso != iso.upper():
            failures.append(f"regions[{i}].country_iso2 not uppercase: {iso}")

    # Etymology stages strictly ascending from 1
    stages = [e["stage"] for e in data.get("etymology", [])]
    if stages and stages[0] != 1:
        failures.append(f"etymology stage does not start at 1: {stages[0]}")
    for i in range(1, len(stages)):
        if stages[i] <= stages[i - 1]:
            failures.append(f"etymology stage {i} not strictly ascending: {stages[i-1]} -> {stages[i]}")

    failures.extend(content_rules.problems(data))

    # No duplicate ids
    word_id = data.get("id")
    if word_id is None:
        pass
    elif word_id in seen_ids:
        failures.append(f"duplicate id '{word_id}': first at {seen_ids[word_id]}, also at {path}")
    else:
        seen_ids[word_id] = path

    # --require-approved
    if require_approved:
        review_status = data.get("review", {}).get("status", "")
        if review_status != "approved":
            failures.append(f"review.status is '{review_status}', expected 'approved'")

    return failures


def _assets_dir(pack_path: pathlib.Path) -> pathlib.Path | None:
    """The bundled files directory when the pack is the bundled one, else None.

    That is `composeResources/files/content/pack.json` in :shared (or an `assets/content/pack.json` layout).
    """
    pack_path = pack_path.resolve()
    root = pack_path.parent.parent
    if pack_path.parent.name != "content":
        return None
    if root.name == "assets" or (root.name == "files" and root.parent.name == "composeResources"):
        return root
    return None


def audio_asset_problems(path: pathlib.Path, data: dict) -> List[str]:
    """For a bundled pack: every clip a word names exists and is not empty."""
    assets = _assets_dir(path)
    if assets is None:
        return []
    failures: List[str] = []
    for w in data.get("words", []):
        audio = w.get("audio")
        if not isinstance(audio, dict) or not audio.get("file"):
            continue
        clip = assets / audio["file"]
        if not clip.is_file() or clip.stat().st_size == 0:
            failures.append(f"word '{w.get('id')}': audio file missing or empty: {clip}")
    return failures


def audio_asset_warnings(path: pathlib.Path, data: dict) -> List[str]:
    """For a bundled pack: clips in assets/audio that no word uses (they only add to the APK)."""
    assets = _assets_dir(path)
    if assets is None or not (assets / content_rules.AUDIO_DIR).is_dir():
        return []
    used = {w["audio"]["file"] for w in data.get("words", []) if isinstance(w.get("audio"), dict) and w["audio"].get("file")}
    return [f"audio file not used by any word: {f}"
            for f in sorted(p.relative_to(assets).as_posix() for p in (assets / content_rules.AUDIO_DIR).iterdir())
            if f not in used]


def validate_pack(path: pathlib.Path, data: dict, require_approved: bool, seen_ids: Dict[str, pathlib.Path]) -> List[str]:
    """Return a list of failure reason strings for a pack file."""
    failures: List[str] = []

    # Schema validation
    errors = list(PACK_VALIDATOR.iter_errors(data))
    for e in errors:
        failures.append(f"schema: {'.'.join(str(c) for c in e.path) or 'root'}: {e.message}")

    schedule_ids = set(data.get("schedule", []))
    word_ids = {w["id"] for w in data.get("words", [])}

    # Every schedule id has a word
    for sid in schedule_ids:
        if sid not in word_ids:
            failures.append(f"schedule id '{sid}' has no matching word in words[]")

    # Every word is in schedule
    for wid in word_ids:
        if wid not in schedule_ids:
            failures.append(f"word id '{wid}' not in schedule[]")

    for w in data.get("words", []):
        failures.extend(f"word '{w.get('id')}': {p}" for p in content_rules.problems(w))

    failures.extend(audio_asset_problems(path, data))

    # No duplicate ids across all inputs
    for wid in word_ids:
        if wid in seen_ids:
            failures.append(f"duplicate id '{wid}': first at {seen_ids[wid]}, also in pack {path}")
        else:
            seen_ids[wid] = path

    # --require-approved
    if require_approved:
        for w in data.get("words", []):
            if w.get("review", {}).get("status", "") != "approved":
                failures.append(f"word '{w['id']}' review.status is '{w['review']['status']}', expected 'approved'")

    return failures


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate word and pack JSON files.")
    parser.add_argument("--require-approved", action="store_true",
                        help="Require review.status == 'approved' for all words.")
    parser.add_argument("paths", nargs="+", type=pathlib.Path,
                        help="Files or directories to validate.")
    args = parser.parse_args()

    word_files, pack_files, path_errors = collect_files(args.paths)
    failures_count = 0
    total_files = len(word_files) + len(pack_files)
    all_failures: List[Tuple[str, List[str]]] = []
    all_warnings: List[Tuple[str, str]] = []  # printed, but do not fail the run

    # Path-level errors
    for err in path_errors:
        print(f"FAIL: {err}")
        failures_count += 1

    seen_ids: Dict[str, pathlib.Path] = {}

    # Validate word files
    for wf in word_files:
        try:
            data = _load_json(wf)
        except Exception as e:
            print(f"FAIL {wf}: could not parse JSON: {e}")
            failures_count += 1
            continue

        reasons = validate_word(wf, data, args.require_approved, seen_ids)
        if reasons:
            all_failures.append((str(wf), reasons))
            failures_count += 1
        all_warnings.extend((str(wf), w) for w in content_rules.warnings(data))

    # Validate pack files
    for pf in pack_files:
        try:
            data = _load_json(pf)
        except Exception as e:
            print(f"FAIL {pf}: could not parse JSON: {e}")
            failures_count += 1
            continue

        reasons = validate_pack(pf, data, args.require_approved, seen_ids)
        if reasons:
            all_failures.append((str(pf), reasons))
            failures_count += 1
        for word in data.get("words", []):
            all_warnings.extend((str(pf), f"word '{word.get('id')}': {w}") for w in content_rules.warnings(word))
        all_warnings.extend((str(pf), w) for w in audio_asset_warnings(pf, data))

    # Print results
    for path, reasons in all_failures:
        for reason in reasons:
            print(f"FAIL {path}: {reason}")
    for path, warning in all_warnings:
        print(f"WARN {path}: {warning}")

    print(f"checked {total_files} files, {failures_count} failed")

    return 1 if failures_count > 0 else 0


if __name__ == "__main__":
    sys.exit(main())
