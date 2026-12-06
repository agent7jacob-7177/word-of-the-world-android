"""Tests for tools/content/draft.py — fake HTTP, no network."""
from __future__ import annotations

import csv
import json
import os
import sys

# ---------------------------------------------------------------------------
# Fake HTTP: module-level state and patch helper
# ---------------------------------------------------------------------------

_FAKE_RESPONSES: list[str] = []
_FAKE_IDX: int = 0


class FakeResp:
    """Minimal urllib response."""
    def __init__(self, body: str):
        self._body = body

    def read(self) -> bytes:
        return self._body.encode("utf-8")

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        pass


def fake_urlopen(req, timeout=60):
    global _FAKE_IDX
    idx = _FAKE_IDX
    _FAKE_IDX += 1
    body = _FAKE_RESPONSES[idx]
    return FakeResp(body)


def _patch_urlopen():
    """Patch urllib.request.urlopen with our fake."""
    import urllib.request
    urllib.request.urlopen = fake_urlopen


def _unpatch_urlopen():
    """Restore original urllib.request.urlopen."""
    import urllib.request
    # Restore by reimporting — in practice pytest handles cleanup
    pass


def _enqueue(content: str) -> None:
    _FAKE_RESPONSES.append(content)


def _reset() -> None:
    global _FAKE_IDX
    _FAKE_RESPONSES.clear()
    _FAKE_IDX = 0


# ---------------------------------------------------------------------------
# Fixtures
# ---------------------------------------------------------------------------

_RAW_KOMOREBI = {
    "id": "komorebi-jpn",
    "fetched_at": "2026-11-30T12:00:00Z",
    "wiktionary": {
        "title": "木漏れ日",
        "language": "Japanese",
        "url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese",
        "revid": 123456,
        "ipa": ["[ko̞mo̞ɾe̞bʲi]"],
        "definitions": ["sunlight filtering through the leaves of trees"],
    },
    "wikipedia_word": {
        "title": "Komorebi",
        "url": "https://en.wikipedia.org/wiki/Komorebi",
        "revid": 999,
        "extract": "Japanese aesthetic concept",
    },
}

_CSV_ROW = {
    "id": "komorebi-jpn",
    "word": "木漏れ日",
    "wiktionary_title": "木漏れ日",
    "wiktionary_language": "Japanese",
    "transliteration": "komorebi",
    "language": "Japanese",
    "iso639_3": "jpn",
    "country_iso2": "JP",
    "continent": "Asia",
    "script": "Hiragana, Kanji",
    "category": "nature",
    "why_interesting": "Beautiful untranslatable word",
}


def _write_raw(tmpdir: str, raw_data: dict) -> str:
    path = os.path.join(tmpdir, "raw", "komorebi-jpn.json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(raw_data, f, ensure_ascii=False)
    return path


def _write_wordlist(tmpdir: str) -> str:
    path = os.path.join(tmpdir, "wordlist.csv")
    with open(path, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=[
            "id", "word", "wiktionary_title", "wiktionary_language",
            "transliteration", "language", "iso639_3", "country_iso2",
            "continent", "script", "category", "why_interesting",
        ])
        w.writeheader()
        w.writerow(_CSV_ROW)
    return path


# ---------------------------------------------------------------------------
# Tests
# ---------------------------------------------------------------------------

def test_forced_fields_overwrite_model_output(tmp_path):
    """Forced fields (id, word, transliteration, etc.) must overwrite model output."""
    _reset()
    _patch_urlopen()

    inner = {
        "id": "wrong-id",
        "word": "wrong-word",
        "transliteration": "wrong-trans",
        "ipa": "wrong-ipa",
        "part_of_speech": "noun",
        "meaning": "A meaningful description that is long enough to pass the 10 character minimum",
        "literal_meaning": None,
        "example": {"text": "test", "translation": "test"},
        "language": {
            "name": "Japanese", "native_name": "日本語",
            "iso639_3": "wrong", "family_path": ["Japonic"],
            "script": "Hiragana", "speakers_approx": "100M",
        },
        "regions": [{"country_iso2": "JP", "name": "Japan", "lat": 36, "lon": 140}],
        "continent": "wrong-continent",
        "category": "wrong-cat",
        "etymology": [{"stage": 1, "form": "木", "language": "Japanese", "era": "Edo", "note": "x"}],
        "culture": "This word reflects a cultural practice that has been observed in many communities around the world. It represents a shared understanding of how people interact with their environment and with each other. The concept is deeply rooted in the history of the region and continues to be relevant in modern times.",
        "facts": [
            {"text": "Fact 1", "source_url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese"},
            {"text": "Fact 2", "source_url": "https://en.wikipedia.org/wiki/Komorebi"},
        ],
        "related_english": [],
        "sources": [{"title": "x", "url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese", "license": "CC BY-SA 4.0", "revid": 0}],
        "review": {"status": "draft", "drafted_by": "x", "checked_by": None, "approved_by": None, "flags": []},
    }
    outer = json.dumps({"choices": [{"message": {"content": json.dumps(inner)}}]})
    _enqueue(outer)

    _write_raw(str(tmp_path), _RAW_KOMOREBI)
    wl_path = _write_wordlist(str(tmp_path))
    out_dir = str(tmp_path / "out")

    import tools.content.draft as draft_mod
    rc = draft_mod.main([
        "--wordlist", wl_path, "--raw", os.path.join(str(tmp_path), "raw"),
        "--out", out_dir, "--force",
    ])
    assert rc == 0

    out_path = os.path.join(out_dir, "komorebi-jpn.json")
    assert os.path.isfile(out_path), "Output file should exist"

    with open(out_path, encoding="utf-8") as f:
        data = json.load(f)

    # Verify forced fields
    assert data["id"] == "komorebi-jpn"
    assert data["word"] == "木漏れ日"
    assert data["transliteration"] == "komorebi"
    assert data["ipa"] == "[ko̞mo̞ɾe̞bʲi]"
    assert data["language"]["iso639_3"] == "jpn"
    assert data["continent"] == "Asia"
    assert data["category"] == "nature"
    assert data["review"]["status"] == "draft"
    assert data["review"]["drafted_by"] .startswith("draft:") and data["review"]["drafted_by"] != "draft:<model>"


def test_fenced_json_parsed(tmp_path):
    """Model output wrapped in ```json ... ``` should be parsed correctly."""
    _reset()
    _patch_urlopen()

    inner = {
        "id": "komorebi-jpn", "word": "木漏れ日", "transliteration": "komorebi",
        "ipa": "[ko.mo]", "part_of_speech": "noun", "meaning": "Sunlight through trees on a warm day",
        "literal_meaning": None, "example": {"text": "test", "translation": "test"},
        "language": {"name": "Japanese", "native_name": "日本語", "iso639_3": "jpn",
                     "family_path": ["Japonic"], "script": "Hiragana", "speakers_approx": "100M"},
        "regions": [{"country_iso2": "JP", "name": "Japan", "lat": 36, "lon": 140}],
        "continent": "Asia", "category": "nature",
        "etymology": [{"stage": 1, "form": "x", "language": "Japanese", "era": "Edo", "note": "x"}],
        "culture": "This word reflects a cultural practice that has been observed in many communities around the world. It represents a shared understanding of how people interact with their environment and with each other. The concept is deeply rooted in the history of the region and continues to be relevant in modern times.",
        "facts": [
            {"text": "Fact 1", "source_url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese"},
            {"text": "Fact 2", "source_url": "https://en.wikipedia.org/wiki/Komorebi"},
        ],
        "related_english": [],
        "sources": [{"title": "Wiktionary", "url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese",
                     "license": "CC BY-SA 4.0", "revid": 123456},
                    {"title": "Wikipedia", "url": "https://en.wikipedia.org/wiki/Komorebi",
                     "license": "CC BY-SA 4.0", "revid": 999}],
        "review": {"status": "draft", "drafted_by": "x", "checked_by": None, "approved_by": None, "flags": []},
    }
    fenced = "```json\n" + json.dumps(inner) + "\n```"
    outer = json.dumps({"choices": [{"message": {"content": fenced}}]})
    _enqueue(outer)

    _write_raw(str(tmp_path), _RAW_KOMOREBI)
    wl_path = _write_wordlist(str(tmp_path))
    out_dir = str(tmp_path / "out")

    import tools.content.draft as draft_mod
    rc = draft_mod.main([
        "--wordlist", wl_path, "--raw", os.path.join(str(tmp_path), "raw"),
        "--out", out_dir, "--force",
    ])
    assert rc == 0

    out_path = os.path.join(out_dir, "komorebi-jpn.json")
    assert os.path.isfile(out_path), "Output file should exist"


def test_invalid_then_skip(tmp_path):
    """Model output fails schema → retry → still fails → SKIP (no file written)."""
    _reset()
    _patch_urlopen()

    bad = {
        "id": "komorebi-jpn", "word": "木漏れ日", "transliteration": "komorebi",
        "ipa": "[ko.mo]", "part_of_speech": "noun", "meaning": "Sunlight through trees on a warm day",
        "literal_meaning": None, "example": {"text": "test", "translation": "test"},
        "language": {"name": "Japanese", "native_name": "日本語", "iso639_3": "jpn",
                     "family_path": ["Japonic"], "script": "Hiragana", "speakers_approx": "100M"},
        "regions": [{"country_iso2": "JP", "name": "Japan", "lat": 36, "lon": 140}],
        "continent": "Asia", "category": "nature",
        "etymology": [{"stage": 1, "form": "x", "language": "Japanese", "era": "Edo", "note": "x"}],
        "culture": "Short",  # Too short — fails schema
        "facts": [
            {"text": "Fact 1", "source_url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese"},
            {"text": "Fact 2", "source_url": "https://en.wikipedia.org/wiki/Komorebi"},
        ],
        "related_english": [],
        "sources": [{"title": "Wiktionary", "url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese",
                     "license": "CC BY-SA 4.0", "revid": 123456},
                    {"title": "Wikipedia", "url": "https://en.wikipedia.org/wiki/Komorebi",
                     "license": "CC BY-SA 4.0", "revid": 999}],
        "review": {"status": "draft", "drafted_by": "x", "checked_by": None, "approved_by": None, "flags": []},
    }
    outer1 = json.dumps({"choices": [{"message": {"content": json.dumps(bad)}}]})
    outer2 = json.dumps({"choices": [{"message": {"content": json.dumps(bad)}}]})
    _enqueue(outer1)
    _enqueue(outer2)  # Retry also fails

    _write_raw(str(tmp_path), _RAW_KOMOREBI)
    wl_path = _write_wordlist(str(tmp_path))
    out_dir = str(tmp_path / "out")

    import tools.content.draft as draft_mod
    rc = draft_mod.main([
        "--wordlist", wl_path, "--raw", os.path.join(str(tmp_path), "raw"),
        "--out", out_dir, "--force",
    ])
    assert rc == 0

    # Should have skipped (not written)
    out_path = os.path.join(out_dir, "komorebi-jpn.json")
    assert not os.path.isfile(out_path), "File should NOT exist after SKIP"


def test_skip_no_raw_file(tmp_path):
    """If no raw file exists, the word should be silently skipped."""
    wl_path = _write_wordlist(str(tmp_path))
    out_dir = str(tmp_path / "out")

    import tools.content.draft as draft_mod
    rc = draft_mod.main([
        "--wordlist", wl_path, "--raw", os.path.join(str(tmp_path), "raw"),
        "--out", out_dir,
    ])
    assert rc == 0

    out_path = os.path.join(out_dir, "komorebi-jpn.json")
    assert not os.path.isfile(out_path), "No output without raw file"


def test_no_force_skip_existing(tmp_path):
    """Without --force, existing output files should be skipped."""
    _write_raw(str(tmp_path), _RAW_KOMOREBI)
    wl_path = _write_wordlist(str(tmp_path))
    out_dir = str(tmp_path / "out")
    os.makedirs(out_dir, exist_ok=True)

    # Pre-existing output
    with open(os.path.join(out_dir, "komorebi-jpn.json"), "w", encoding="utf-8") as f:
        json.dump({"id": "existing", "word": "x"}, f)

    import tools.content.draft as draft_mod
    rc = draft_mod.main([
        "--wordlist", wl_path, "--raw", os.path.join(str(tmp_path), "raw"),
        "--out", out_dir,
    ])
    assert rc == 0

    with open(os.path.join(out_dir, "komorebi-jpn.json"), encoding="utf-8") as f:
        data = json.load(f)
    assert data["id"] == "existing", "File should not have been overwritten"


def test_fact_url_spelling_mapped_to_source():
    """A fact citing 'Spanish_language' (or a percent-encoded URL) keeps the fact with the exact source URL."""
    raw = {"wiktionary": {"url": "https://en.wiktionary.org/wiki/chamuyar#Spanish", "revid": 1},
           "wikipedia_language": {"title": "Spanish language", "url": "https://en.wikipedia.org/wiki/Spanish language",
                                  "revid": 2},
           "wikipedia_word": None}
    row = {"id": "chamuyar-spa", "word": "chamuyar", "transliteration": "chamuyar", "language": "Spanish",
           "iso639_3": "spa", "country_iso2": "AR", "continent": "South America", "category": "social"}
    data = {"facts": [
        {"text": "a", "source_url": "https://en.wikipedia.org/wiki/Spanish_language"},
        {"text": "b", "source_url": "https://en.wiktionary.org/wiki/chamuyar#Spanish"},
        {"text": "c", "source_url": "https://en.wikipedia.org/wiki/Chamuyar"},
    ]}
    import tools.content.draft as draft_mod
    out = draft_mod.force_fields(data, raw, row, "m")
    assert [(f["text"], f["source_url"]) for f in out["facts"]] == [
        ("a", "https://en.wikipedia.org/wiki/Spanish language"),
        ("b", "https://en.wiktionary.org/wiki/chamuyar#Spanish")]


def test_row_country_always_in_regions():
    """Model regions in other countries never replace the list row's country (e.g. FM for Pohnpeian)."""
    import tools.content.draft as draft_mod
    raw = {"wiktionary": {"url": "https://en.wiktionary.org/wiki/sakau#Pohnpeian", "revid": 1},
           "wikipedia_language": None, "wikipedia_word": None}
    row = {"id": "sakau-pon", "word": "sakau", "transliteration": "sakau", "language": "Pohnpeian",
           "iso639_3": "pon", "country_iso2": "FM", "continent": "Oceania", "category": "food"}
    out = draft_mod.force_fields({"regions": [{"country_iso2": "US", "name": "Hawaii"}]}, raw, row, "m")
    assert [r["country_iso2"] for r in out["regions"]] == ["FM", "US"]
    assert out["regions"][0]["name"] == "Micronesia"


def test_fiji_centroid_is_not_the_antimeridian_average():
    import tools.content.draft as draft_mod

    lon, lat = draft_mod._centroid("FJ")
    assert 177 < lon < 179 and -19 < lat < -17
