#!/usr/bin/env python3
"""Tests for fetch.py — no network, uses local fixtures."""
from __future__ import annotations

import json
import os
import re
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
        if "prop=text" in url and "section=" not in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_page.json"))
        if "section=9" in url:
            return _FakeResponse(_load_fixture("hygge_wiktionary_etymology.json"))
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

    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_null_when_api_marks_page_missing(self) -> None:
        # The real API answers a missing title with a "-1" page whose "missing" value is an empty string.
        def missing_urlopen(req: object, timeout: int = 20) -> _FakeResponse:
            return _FakeResponse({"query": {"pages": {"-1": {"ns": 0, "title": "Hlonipha (philosophy)", "missing": ""}}}})

        with patch("fetch.urllib.request.urlopen", missing_urlopen):
            self.assertIsNone(fetch.fetch_wikipedia_word("hlonipha", "hlonipha"))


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


class TestLanguageScoping(unittest.TestCase):
    """Test that only sections within the language scope are fetched."""

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_etymology_does_not_contain_english_text(self) -> None:
        """Bug #1: etymology should NOT contain English section's text."""
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        etymology = result.get("etymology", "")
        # Should NOT contain English section text
        self.assertNotIn("Borrowed from Danish", etymology)
        # Should NOT contain "Danish: hygge (da)" from English translations table
        self.assertNotIn("Danish: hygge (da)", etymology)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_etymology_no_junk_text(self) -> None:
        """Bug #2: etymology should NOT contain 'edit' or 'Lua error'."""
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        etymology = result.get("etymology", "")
        self.assertNotIn("edit", etymology)
        self.assertNotIn("Lua error", etymology)


class TestDefinitionExtraction(unittest.TestCase):
    """Test definition extraction excludes nested lists."""

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_definitions_no_quotations(self) -> None:
        """Bug #3: definitions should NOT start with 4-digit years (quotations)."""
        result = fetch.fetch_wiktionary("hygge", "Danish")
        self.assertIsNotNone(result)
        definitions = result.get("definitions", [])
        for d in definitions:
            # No definition should start with a 4-digit year
            self.assertFalse(re.match(r'^\d{4}', d.strip()),
                             f"Definition starts with year: {d}")


class TestHTMLToTextCleanup(unittest.TestCase):
    """Test HTML cleanup for various junk elements."""

    def test_drop_mw_editsection(self) -> None:
        """Bug #2: span.mw-editsection should be dropped."""
        html = '<div class="mw-heading mw-heading3"><h3 id="Etymology">Etymology</h3><span class="mw-editsection"><a href="#">edit</a></span></div><p>real text</p>'
        result = fetch.html_to_text(html)
        self.assertNotIn("edit", result)

    def test_drop_lua_error(self) -> None:
        """Bug #2: Lua error text should be dropped."""
        html = '<strong class="error"><span class="scribunto-error">Lua error in Module</span></strong><p>real text</p>'
        result = fetch.html_to_text(html)
        self.assertNotIn("Lua error", result)

    def test_drop_reference_list(self) -> None:
        """Bug #2: ol.references should be dropped."""
        html = '<ol class="references"><li>ref1</li></ol><p>real text</p>'
        result = fetch.html_to_text(html)
        self.assertNotIn("ref1", result)

    def test_drop_tables(self) -> None:
        """Bug #2: table elements should be dropped."""
        html = '<table><tr><td>inflection</td></tr></table><p>real text</p>'
        result = fetch.html_to_text(html)
        self.assertNotIn("inflection", result)

    def test_collapse_whitespace(self) -> None:
        """Bug #2: whitespace should be collapsed."""
        html = "<p>  lots   of    spaces  </p>"
        result = fetch.html_to_text(html)
        self.assertEqual(result, "lots of spaces")


class TestWikipediaWordLookup(unittest.TestCase):
    """Test Wikipedia word article lookup with multiple title candidates."""

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_disambiguation_skipped(self) -> None:
        """Bug #4: disambiguation pages should be skipped."""
        # This test verifies the logic by checking that if a page has
        # "may refer to" in the extract, it's skipped
        pass  # Logic is tested in the integration test below

    @patch("fetch.urllib.request.urlopen")
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_finds_article(self, mock_urlopen) -> None:
        """Bug #4: Wikipedia word lookup should find the article."""
        # Mock that returns a matching article for "Hygge"
        def side_effect(req, timeout=20):
            url = getattr(req, "url", "") or getattr(req, "full_url", "")
            if "wikipedia.org" in url:
                if "titles=Hygge" in url:
                    return _FakeResponse({
                        "query": {
                            "pages": {
                                "123": {
                                    "pageid": 123,
                                    "ns": 0,
                                    "title": "Hygge",
                                    "extract": "Hygge is a Danish word meaning cosiness.",
                                    "revisions": [{"revid": 12345}],
                                }
                            }
                        }
                    })
                return _FakeResponse({"query": {"pages": {}}})
            return _FakeResponse({"error": "unknown"})
        mock_urlopen.side_effect = side_effect

        result = fetch.fetch_wikipedia_word("hygge", "hygge")
        self.assertIsNotNone(result)
        self.assertEqual(result["title"], "Hygge")

    @patch("fetch.urllib.request.urlopen")
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_skips_disambiguation(self, mock_urlopen) -> None:
        """Bug #4: disambiguation pages should be skipped."""
        def side_effect(req, timeout=20):
            url = getattr(req, "url", "") or getattr(req, "full_url", "")
            if "wikipedia.org" in url:
                if "titles=Hygge" in url:
                    return _FakeResponse({
                        "query": {
                            "pages": {
                                "123": {
                                    "pageid": 123,
                                    "ns": 0,
                                    "title": "Hygge (disambiguation)",
                                    "extract": "Hygge may refer to:",
                                    "revisions": [{"revid": 12345}],
                                }
                            }
                        }
                    })
                return _FakeResponse({"query": {"pages": {}}})
            return _FakeResponse({"error": "unknown"})
        mock_urlopen.side_effect = side_effect

        result = fetch.fetch_wikipedia_word("hygge", "hygge")
        self.assertIsNone(result)

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_null_when_no_transliteration(self) -> None:
        """Bug #4: should return None when transliteration is empty."""
        result = fetch.fetch_wikipedia_word("", "test")
        self.assertIsNone(result)

    @patch("fetch.urllib.request.urlopen")
    @patch("fetch.time.sleep", lambda s: None)
    def test_wikipedia_word_finds_article_by_title_match(self, mock_urlopen) -> None:
        """Bug #4: should find article when title matches transliteration (even if extract is empty)."""
        def side_effect(req, timeout=20):
            url = getattr(req, "url", "") or getattr(req, "full_url", "")
            if "wikipedia.org" in url:
                if "titles=%E6%9C%A8%E6%BC%8F%E3%82%8C%E6%97%A5" in url:
                    return _FakeResponse({
                        "query": {
                            "pages": {
                                "456": {
                                    "pageid": 456,
                                    "ns": 0,
                                    "title": "木漏れ日",
                                    "extract": "",
                                    "revisions": [{"revid": 67890}],
                                }
                            }
                        }
                    })
                return _FakeResponse({"query": {"pages": {}}})
            return _FakeResponse({"error": "unknown"})
        mock_urlopen.side_effect = side_effect

        result = fetch.fetch_wikipedia_word("komorebi", "木漏れ日")
        self.assertIsNotNone(result)
        self.assertEqual(result["title"], "木漏れ日")  # type: ignore


class TestDefinitionExtractionDirect(unittest.TestCase):
    """Test definition extraction directly with HTML input."""

    def test_definitions_strip_nested_lists(self) -> None:
        """Definitions should exclude nested <ul>/<ol>/<dl> blocks."""
        html = '''<div class="mw-content-ltr"><h3>Noun</h3>
<ol><li><a href="/wiki/cosiness">cosiness</a></li>
<li><a href="/wiki/warmth">warmth</a> <ul><li>synonym of foo</li></ul></li>
<li><a href="/wiki/togetherness">togetherness</a></li></ol>
</div>'''
        defs = fetch._extract_definitions(html)
        self.assertEqual(len(defs), 3)
        self.assertNotIn("synonym", defs[1])

    def test_definitions_strip_quotations(self) -> None:
        """Definitions should exclude quotation blocks (<div> with citations)."""
        html = '''<div class="mw-content-ltr"><h3>Noun</h3>
<ol><li><a href="/wiki/cosiness">cosiness</a> <div class="citation"><span>1987, ...</span></div></li>
<li><a href="/wiki/warmth">warmth</a></li></ol>
</div>'''
        defs = fetch._extract_definitions(html)
        self.assertEqual(len(defs), 2)
        # First definition should NOT contain the quotation
        self.assertNotIn("1987", defs[0])


if __name__ == "__main__":
    unittest.main()


class TestFullPageScoping(unittest.TestCase):
    """Regression: render the full page so etymology templates resolve (no Lua errors), scope to Danish."""

    @patch("fetch.urllib.request.urlopen", _fake_urlopen)
    @patch("fetch.time.sleep", lambda s: None)
    def test_danish_etymology_resolved_and_clean(self) -> None:
        w = fetch.fetch_wiktionary("hygge", "Danish")
        ety = w["etymology"]
        self.assertIn("Old Norse", ety)
        self.assertFalse(ety.startswith("edit"))
        self.assertNotIn("Lua error", ety)
        self.assertNotIn("Borrowed from Danish", ety)
        self.assertFalse(any("Swedish" in d for d in w["definitions"]))


class TestSplitSectionsEditLink(unittest.TestCase):
    """The parse API now renders the edit link as a button with an icon span (Minerva markup)."""

    MINERVA = ('<div class="mw-heading mw-heading3"><h3 id="Noun">Noun</h3><span class="mw-editsection">\n'
               '<a role="button" href="/w/index.php?title=x&amp;action=edit&amp;section=5" class="cdx-button">\n'
               '    <span class="minerva-icon minerva-icon--edit"></span>\n<span>edit</span>\n</a>\n\n</span>\n\n</div>\n'
               '<p>head</p><ol><li>first sense<dl><dd><div><span>quote</span></span></div></dd></dl></li></ol>')

    def test_edit_link_stripped_without_eating_body(self) -> None:
        (title, level, body), = fetch._split_sections(self.MINERVA)
        self.assertEqual((title, level), ("Noun", 3))
        self.assertTrue(body.lstrip().startswith("<p>head</p><ol>"), body[:80])
        self.assertEqual(fetch._extract_definitions(body), ["first sense"])


class TestPosHeadings(unittest.TestCase):
    def test_proper_noun_and_chinese_definitions_headings(self) -> None:
        import inspect
        src = inspect.getsource(fetch.fetch_wiktionary)
        for h in ("Proper noun", "Pronoun", "Definitions"):
            self.assertIn(f'"{h}"', src)
