#!/usr/bin/env python3
"""Tests for fetch.py — no network, uses local fixtures."""
from __future__ import annotations

import json
import os
import sys
import unittest
from unittest.mock import patch

# Ensure the parent directory is on sys.path so we can import fetch
sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

import fetch  # noqa: E402

FIXTURES_DIR = os.path.join(os.path.dirname(__file__), "fixtures")


def _load_fixture(name: str) -> dict:
    with open(os.path.join(FIXTURES_DIR, name)) as f:
        return json.load(f)


# ---------------------------------------------------------------------------
# Monkeypatch the HTTP layer
# ---------------------------------------------------------------------------

class _FakeResponse:
    """Minimal file-like object that mimics urllib response."""

    def __init__(self, data: dict) -> None:
        self._data = json.dumps(data).encode("utf-8")

    def read(self) -> bytes:
        return self._data

    def __enter__(self) -> "_FakeResponse":
        return self

    def __exit__(self, *exc: object) -> None:
        pass


# Track which fixtures were requested
_fixture_requests: list[str] = []


def _fake_urlopen(req: object, timeout: int = 20) -> _FakeResponse:
    """Route API requests to local fixtures."""
    # Get URL from the request object
    url = getattr(req, "url", "") or getattr(req, "full_url", "")
    _fixture_requests.append(url)

    if "wiktionary.org" in url:
        if "prop=sections" in url or "prop=tocdata" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_sections.json"))
        if "section=9" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_etymology.json"))
        if "section=8" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_pronunciation.json"))
        if "section=10" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_pronunciation.json"))
        if "section=11" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_noun.json"))
        if "section=7" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_usage_notes.json"))
        if "section=6" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_noun.json"))
        if "prop=text" in url:
            return _FakeResponse({"parse": {"text": {"*": ""}}})
        return _FakeResponse({"parse": {"sections": [], "revid": 0}})

    if "wikipedia.org" in url:
        if "Danish" in url and ("language" in url or "+language" in url or "%7Blanguage" in url.lower()):
            return _FakeResponse(_load_fixture("hygge_wikipedia_language.json"))
        return _FakeResponse({"query": {"pages": {}}})

    return _FakeResponse({"error": "unknown"})


# ---------------------------------------------------------------------------
# Tests
# ---------------------------------------------------------------------------

class TestFetchWiktionary(unittest.TestCase):
    """Test Wiktionary data extraction."""

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_etymology_non_empty(self) -> None:
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        wt: dict = result  # type: ignore
        self.assertIn("etymology", wt)
        self.assertGreater(len(wt["etymology"]), 0)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_definitions_at_least_one(self) -> None:
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        wt: dict = result  # type: ignore
        self.assertGreaterEqual(len(wt["definitions"]), 1)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_ipa_list(self) -> None:
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        wt: dict = result  # type: ignore
        self.assertIsInstance(wt["ipa"], list)
        self.assertGreater(len(wt["ipa"]), 0)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_url_and_revid_set(self) -> None:
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        wt: dict = result  # type: ignore
        self.assertIn("https://en.wiktionary.org/wiki/hygge#Danish", wt["url"])
        self.assertGreater(wt["revid"], 0)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_usage_notes_present(self) -> None:
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        wt: dict = result  # type: ignore
        self.assertIn("usage_notes", wt)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_pronunciation_present(self) -> None:
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        wt: dict = result  # type: ignore
        self.assertIn("pronunciation", wt)


class TestFetchWikipedia(unittest.TestCase):
    """Test Wikipedia data extraction."""

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_language(self) -> None:
        result = fetch.fetch_wikipedia_language("Danish")
        self.assertIsNotNone(result)
        wiki: dict = result  # type: ignore
        self.assertIn("Danish language", wiki["title"])
        self.assertGreater(len(wiki.get("extract", "")), 0)
        self.assertGreater(wiki["revid"], 0)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_null_when_no_match(self) -> None:
        # "Hygge" (capitalised) might not match the Danish word in Wikipedia
        result = fetch.fetch_wikipedia_word("Hygge", "hygge")
        # The fixture returns the Danish language article, which doesn't contain "Hygge"
        # so it should be null
        self.assertIsNone(result)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_null_when_missing(self) -> None:
        result = fetch.fetch_wikipedia_word("NonExistentWord12345", "test")
        self.assertIsNone(result)


class TestTruncate(unittest.TestCase):
    """Test text truncation."""

    def test_truncate_short(self) -> None:
        self.assertEqual(fetch.truncate("hello"), "hello")

    def test_truncate_long(self) -> None:
        long_text = "a" * 5000
        result = fetch.truncate(long_text)
        self.assertEqual(len(result), 4000)


class TestHTMLToText(unittest.TestCase):
    """Test HTML to plain text conversion."""

    def test_strip_tags(self) -> None:
        html = "<p>Hello <b>world</b></p>"
        self.assertEqual(fetch.html_to_text(html), "Hello world")

    def test_drop_style(self) -> None:
        html = "<style>.x{}</style><p>text</p>"
        self.assertEqual(fetch.html_to_text(html), "text")

    def test_drop_reference_sup(self) -> None:
        html = "text<sup class='reference'>[1]</sup>more"
        self.assertEqual(fetch.html_to_text(html), "textmore")

    def test_br_to_newline(self) -> None:
        html = "line1<br/>line2"
        self.assertEqual(fetch.html_to_text(html), "line1\nline2")


if __name__ == "__main__":
    unittest.main()
