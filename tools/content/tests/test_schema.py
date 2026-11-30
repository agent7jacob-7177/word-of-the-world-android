"""Tests for content JSON schemas (word and pack).

Validates example files against Draft 2020-12 schemas and checks six
negative cases that must each fail validation.
"""

import json
import pathlib

import jsonschema
import referencing
from jsonschema import Draft202012Validator

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent.parent
SCHEMA_DIR = ROOT / "content" / "schema"
EXAMPLES_DIR = SCHEMA_DIR / "examples"


def _load_json(name: str) -> dict:
    return json.loads((SCHEMA_DIR / name).read_text(encoding="utf-8"))


def _load_example(name: str) -> dict:
    return json.loads((EXAMPLES_DIR / name).read_text(encoding="utf-8"))


# ── Registry that resolves $ref from the filesystem ──────────────────

def _make_registry() -> referencing.Registry:
    word_schema = _load_json("word.schema.json")
    pack_schema = _load_json("pack.schema.json")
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
WORD_VALIDATOR = Draft202012Validator(_load_json("word.schema.json"), registry=REGISTRY)
PACK_VALIDATOR = Draft202012Validator(_load_json("pack.schema.json"), registry=REGISTRY)


# ── Positive: examples validate ──────────────────────────────────────

def test_example_word_validates():
    data = _load_example("komorebi-jpn.json")
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert not errors, [e.message for e in errors]


def test_example_pack_validates():
    data = _load_example("pack.json")
    errors = list(PACK_VALIDATOR.iter_errors(data))
    assert not errors, [e.message for e in errors]


# ── Negative cases ───────────────────────────────────────────────────

def _make_base_word() -> dict:
    """Return a minimal valid word dict (deep-copied from the example)."""
    import copy
    base = _load_example("komorebi-jpn.json")
    return copy.deepcopy(base)


def test_extra_field_fails():
    """An extra top-level field should be rejected."""
    data = _make_base_word()
    data["unexpected_field"] = "nope"
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert any("unexpected_field" in str(e.message) for e in errors), errors


def test_bad_id_pattern_fails():
    """id must match ^[a-z0-9]+(-[a-z0-9]+)*$."""
    data = _make_base_word()
    data["id"] = "KOMOREBI_JPN"
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert any("KOMOREBI_JPN" in str(e.message) for e in errors), errors


def test_one_fact_fails():
    """facts must have 2–4 items; 1 is too few."""
    data = _make_base_word()
    data["facts"] = data["facts"][:1]
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert any("too short" in str(e.message) for e in errors), errors


def test_five_facts_fails():
    """facts must have 2–4 items; 5 is too many."""
    data = _make_base_word()
    extra = dict(text="extra fact", source_url="https://example.com")
    data["facts"] = data["facts"] + [extra, extra, extra, extra]
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert any("too long" in str(e.message) for e in errors), errors


def test_antarctica_continent_fails():
    """continent must be one of the allowed enum values."""
    data = _make_base_word()
    data["continent"] = "Antarctica"
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert any("Antarctica" in str(e.message) for e in errors), errors


def test_lat_out_of_range_fails():
    """region lat must be between -90 and 90."""
    data = _make_base_word()
    data["regions"][0]["lat"] = 95
    errors = list(WORD_VALIDATOR.iter_errors(data))
    assert any("95" in str(e.message) for e in errors), errors
