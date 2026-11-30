"""Tests for tools/content/factcheck.py.

Uses a fake HTTP function (no network) to cover:
- claim splitting count
- all-supported -> status becomes "checked"
- one unsupported -> flag added, stays "draft"
- malformed model JSON -> retry once then raise
"""

import json
import pathlib
import sys
from typing import Any
from unittest.mock import patch

import pytest

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent.parent
EXAMPLES_DIR = ROOT / "content" / "schema" / "examples"


def _load_example(name: str) -> dict:
    """Load an example JSON file."""
    return json.loads((EXAMPLES_DIR / name).read_text(encoding="utf-8"))


def _write_json(tmp_dir: pathlib.Path, name: str, data: dict) -> pathlib.Path:
    """Write JSON data to a file in tmp_dir."""
    p = tmp_dir / name
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    return p


def _make_raw(data: dict) -> dict:
    """Wrap a word dict as a raw file."""
    return {
        "id": data["id"],
        "fetched_at": "2026-11-30T00:00:00Z",
        "wiktionary": {
            "title": data.get("word", "test"),
            "language": "English",
            "url": "https://en.wiktionary.org/wiki/test",
            "revid": 123456,
            "etymology": data.get("etymology", [{}])[0].get("note", "") if data.get("etymology") else "",
            "pronunciation": "",
            "ipa": [],
            "definitions": [data.get("meaning", "")],
            "usage_notes": "",
        },
        "wikipedia_language": None,
        "wikipedia_word": None,
    }


def _make_fake_http(responses: list[dict]) -> Any:
    """Create a fake _http_post that returns pre-built responses.

    Each response is a dict matching the OpenAI /chat/completions shape.
    """
    call_count = 0

    def fake(endpoint: str, payload: dict, model: str, timeout: int = 120) -> dict:
        nonlocal call_count
        call_count += 1
        idx = min(call_count - 1, len(responses) - 1)
        return responses[idx]

    return fake


# ── Tests ───────────────────────────────────────────────────────────────


class TestClaimSplitting:
    """Test that _split_claims produces the right number of claims."""

    def test_basic_claims(self, tmp_path: pathlib.Path) -> None:
        """A word with all fields should produce multiple claims."""
        base = _load_example("komorebi-jpn.json")

        # Import the function
        sys.path.insert(0, str(ROOT / "tools" / "content"))
        from factcheck import _split_claims

        claims = _split_claims(base)
        # We expect: meaning(1) + literal_meaning(1) + etymology note(1)
        # + culture sentences(~10) + facts(2) + family_path(3) + speakers(1) + regions(1)
        assert len(claims) >= 10, f"Expected at least 10 claims, got {len(claims)}"
        assert claims[0][1] == "meaning"
        assert claims[1][1] == "literal_meaning"

    def test_empty_fields(self, tmp_path: pathlib.Path) -> None:
        """A word with minimal fields should produce few claims."""
        data: dict = {
            "id": "minimal-eng",
            "word": "test",
            "transliteration": "test",
            "meaning": "A test word",
            "literal_meaning": None,
            "part_of_speech": "noun",
            "example": None,
            "language": {
                "name": "English",
                "native_name": "English",
                "iso639_3": "eng",
                "family_path": [],
                "script": "Latin",
                "speakers_approx": None,
            },
            "regions": [{"country_iso2": "US", "name": "United States", "lat": 39.0, "lon": -98.0}],
            "continent": "North America",
            "category": "everyday",
            "etymology": [],
            "culture": "",
            "facts": [],
            "related_english": [],
            "sources": [],
            "review": {"status": "draft", "flags": []},
        }

        sys.path.insert(0, str(ROOT / "tools" / "content"))
        from factcheck import _split_claims

        claims = _split_claims(data)
        assert len(claims) == 2  # meaning + regions name


class TestAllSupported:
    """When all claims are supported, status should become 'checked'."""

    def test_all_supported_becomes_checked(self, tmp_path: pathlib.Path) -> None:
        """All supported claims -> status = 'checked', no flags."""
        base = _load_example("komorebi-jpn.json")
        base["review"]["status"] = "draft"
        del base["review"]["checked_by"]
        del base["review"]["approved_by"]

        word_path = _write_json(tmp_path, f"{base['id']}.json", base)
        raw_path = _write_json(tmp_path, f"{base['id']}-raw.json", _make_raw(base))

        # Fake: all claims supported
        fake_http = _make_fake_http([
            {
                "choices": [
                    {
                        "message": {
                            "content": json.dumps({
                                "claims": [
                                    {"n": i + 1, "verdict": "supported", "evidence": "Direct quote in source."}
                                    for i in range(3)
                                ]
                            })
                        }
                    }
                ]
            }
        ])

        sys.path.insert(0, str(ROOT / "tools" / "content"))
        import factcheck

        with patch.object(factcheck, "_http_post", fake_http):
            factcheck._process_word(
                word_path,
                tmp_path,
                tmp_path / "review",
                "http://localhost:8338/v1",
                "test-model",
            )

        # Check word file
        updated = json.loads(word_path.read_text(encoding="utf-8"))
        assert updated["review"]["status"] == "checked"
        assert updated["review"]["checked_by"] == "factcheck:test-model"
        assert updated["review"]["flags"] == []

        # Check review file
        review_path = tmp_path / "review" / f"{base['id']}.json"
        assert review_path.exists()
        review = json.loads(review_path.read_text(encoding="utf-8"))
        assert review["unsupported"] == 0
        assert review["model"] == "test-model"


class TestOneUnsupported:
    """When one claim is unsupported, status stays 'draft' with flags."""

    def test_one_unsupported_stays_draft(self, tmp_path: pathlib.Path) -> None:
        """One unsupported claim -> status = 'draft', flag added."""
        base = _load_example("komorebi-jpn.json")
        base["review"]["status"] = "draft"
        del base["review"]["checked_by"]
        del base["review"]["approved_by"]

        word_path = _write_json(tmp_path, f"{base['id']}.json", base)
        raw_path = _write_json(tmp_path, f"{base['id']}-raw.json", _make_raw(base))

        # Fake: one unsupported, rest supported
        fake_http = _make_fake_http([
            {
                "choices": [
                    {
                        "message": {
                            "content": json.dumps({
                                "claims": [
                                    {"n": 1, "verdict": "supported", "evidence": "Quote 1."},
                                    {"n": 2, "verdict": "unsupported", "evidence": "Not in source."},
                                    {"n": 3, "verdict": "supported", "evidence": "Quote 3."},
                                ]
                            })
                        }
                    }
                ]
            }
        ])

        sys.path.insert(0, str(ROOT / "tools" / "content"))
        import factcheck

        with patch.object(factcheck, "_http_post", fake_http):
            factcheck._process_word(
                word_path,
                tmp_path,
                tmp_path / "review",
                "http://localhost:8338/v1",
                "test-model",
            )

        # Check word file
        updated = json.loads(word_path.read_text(encoding="utf-8"))
        assert updated["review"]["status"] == "draft"
        assert updated["review"]["checked_by"] == "factcheck:test-model"
        assert len(updated["review"]["flags"]) == 1
        assert "unsupported" in updated["review"]["flags"][0]

        # Check review file
        review_path = tmp_path / "review" / f"{base['id']}.json"
        review = json.loads(review_path.read_text(encoding="utf-8"))
        assert review["unsupported"] == 1
        assert review["unclear"] == 0


class TestMalformedJSON:
    """When the model returns malformed JSON, retry once then raise."""

    def test_malformed_json_retries_once(self, tmp_path: pathlib.Path) -> None:
        """Malformed JSON -> retry once; if still bad, raise."""
        base = _load_example("komorebi-jpn.json")
        base["review"]["status"] = "draft"
        del base["review"]["checked_by"]
        del base["review"]["approved_by"]

        word_path = _write_json(tmp_path, f"{base['id']}.json", base)
        raw_path = _write_json(tmp_path, f"{base['id']}-raw.json", _make_raw(base))

        # Fake: first call returns bad JSON, second call returns good
        fake_http = _make_fake_http([
            {
                "choices": [
                    {"message": {"content": "not valid json at all"}}
                ]
            },
            {
                "choices": [
                    {
                        "message": {
                            "content": json.dumps({
                                "claims": [
                                    {"n": 1, "verdict": "supported", "evidence": "Quote."},
                                ]
                            })
                        }
                    }
                ]
            },
        ])

        sys.path.insert(0, str(ROOT / "tools" / "content"))
        import factcheck

        with patch.object(factcheck, "_http_post", fake_http):
            factcheck._process_word(
                word_path,
                tmp_path,
                tmp_path / "review",
                "http://localhost:8338/v1",
                "test-model",
            )

        # Should succeed after retry
        updated = json.loads(word_path.read_text(encoding="utf-8"))
        assert updated["review"]["status"] == "checked"

    def test_malformed_json_still_fails_after_retry(self, tmp_path: pathlib.Path) -> None:
        """Double malformed JSON -> raises RuntimeError."""
        base = _load_example("komorebi-jpn.json")
        base["review"]["status"] = "draft"
        del base["review"]["checked_by"]
        del base["review"]["approved_by"]

        word_path = _write_json(tmp_path, f"{base['id']}.json", base)
        raw_path = _write_json(tmp_path, f"{base['id']}-raw.json", _make_raw(base))

        fake_http = _make_fake_http([
            {
                "choices": [
                    {"message": {"content": "bad json 1"}}
                ]
            },
            {
                "choices": [
                    {"message": {"content": "bad json 2"}}
                ]
            },
        ])

        sys.path.insert(0, str(ROOT / "tools" / "content"))
        import factcheck

        with patch.object(factcheck, "_http_post", fake_http):
            with pytest.raises(RuntimeError) as exc_info:
                factcheck._process_word(
                    word_path,
                    tmp_path,
                    tmp_path / "review",
                    "http://localhost:8338/v1",
                    "test-model",
                )
            assert "malformed JSON" in str(exc_info.value)


class TestNonDraftSkipped:
    """Words not in draft status should be skipped."""

    def test_non_draft_skipped(self, tmp_path: pathlib.Path) -> None:
        """A checked word should not be processed."""
        base = _load_example("komorebi-jpn.json")
        base["review"]["status"] = "checked"

        word_path = _write_json(tmp_path, f"{base['id']}.json", base)

        fake_http = _make_fake_http([
            {
                "choices": [
                    {"message": {"content": '{"claims": []}'}}
                ]
            }
        ])

        sys.path.insert(0, str(ROOT / "tools" / "content"))
        import factcheck

        with patch.object(factcheck, "_http_post", fake_http):
            factcheck._process_word(
                word_path,
                tmp_path,
                tmp_path / "review",
                "http://localhost:8338/v1",
                "test-model",
            )

        # Word file should be unchanged (no checked_by added)
        updated = json.loads(word_path.read_text(encoding="utf-8"))
        assert updated["review"]["status"] == "checked"
        # Ensure no new checked_by was added by factcheck
        assert updated["review"].get("checked_by") == "jacob"

def test_sentences_keep_decimals_together():
    from factcheck import _sentences

    text = "There are approximately 2.8 million speakers. It is official in Lithuania.\nA third line"
    assert _sentences(text) == [
        "There are approximately 2.8 million speakers",
        "It is official in Lithuania",
        "A third line",
    ]
