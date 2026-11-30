#!/usr/bin/env python3
"""Fetch Wiktionary and Wikipedia data for candidate words.

Usage:
    fetch.py --wordlist FILE --out DIR [--ids a,b] [--force]

Reads a candidate CSV (or the full wordlist with an extra ``day`` column).
For each row (skips output files unless --force) it fetches:
  - Wiktionary parse data (sections, etymology, pronunciation, definitions, usage notes)
  - Wikipedia language article extract
  - Wikipedia word article extract (null when not found)

All output is written to ``DIR/<id>.json``.
"""
from __future__ import annotations

import csv
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from html.parser import HTMLParser

API = "https://en.wiktionary.org/w/api.php"
WIKI_API = "https://en.wikipedia.org/w/api.php"
UA = "WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-77/word-of-the-world-android)"
MAX_TEXT_LEN = 4000


# ---------------------------------------------------------------------------
# HTML -> plain text
# ---------------------------------------------------------------------------

class _HTMLToText(HTMLParser):
    """Strip HTML tags, keep text, drop style/script/reference elements."""

    def __init__(self) -> None:
        super().__init__()
        self._parts: list[str] = []
        self._skip: int = 0
        self._skip_stack: list[tuple[str, dict]] = []

    def handle_starttag(
        self, tag: str, attrs: list[tuple[str, str | None]]
    ) -> None:
        if tag in ("style", "script"):
            self._skip += 1
            self._skip_stack.append((tag, dict(attrs)))
        elif tag == "sup":
            cls_attr = dict(attrs).get("class", "") or ""
            if "reference" in cls_attr:
                self._skip += 1
                self._skip_stack.append((tag, dict(attrs)))
        elif tag == "br":
            self._parts.append("\n")

    def handle_endtag(self, tag: str) -> None:
        if self._skip_stack and self._skip_stack[-1][0] == tag:
            self._skip -= 1
            self._skip_stack.pop()

    def handle_data(self, data: str) -> None:
        if self._skip <= 0:
            self._parts.append(data)

    def get_text(self) -> str:
        return "".join(self._parts).strip()


def html_to_text(html: str) -> str:
    """Convert an HTML fragment to plain text, dropping unwanted elements."""
    t = _HTMLToText()
    t.feed(html)
    return t.get_text()


def truncate(text: str) -> str:
    """Truncate *text* to MAX_TEXT_LEN characters."""
    if len(text) > MAX_TEXT_LEN:
        return text[:MAX_TEXT_LEN]
    return text


# ---------------------------------------------------------------------------
# HTTP helpers
# ---------------------------------------------------------------------------

def _get(url: str, params: dict, attempt: int = 0) -> dict | None:
    """GET a JSON endpoint; retry 3x with exponential backoff."""
    q = urllib.parse.urlencode(params)
    req = urllib.request.Request(f"{url}?{q}", headers={"User-Agent": UA})
    try:
        with urllib.request.urlopen(req, timeout=20) as r:
            data = json.load(r)
        if "error" in data:
            return None
        return data
    except Exception:
        if attempt >= 2:
            return None
        time.sleep(0.5 * (attempt + 1))
        return _get(url, params, attempt + 1)


def _get_page(url: str, title: str, params: dict, attempt: int = 0) -> dict | None:
    """GET with retry, for pages that might not exist."""
    p = dict(params, titles=title)
    data = _get(url, p, attempt)
    if data is None:
        return None
    pages = data.get("query", {}).get("pages", {})
    first = next(iter(pages.values()), None)
    if first is None or first.get("missing") or first.get("title") is None:
        return None
    return first


def sleep_and_maybe_die() -> None:
    """Be polite: 0.2 s between requests; kill on 429."""
    time.sleep(0.2)


# ---------------------------------------------------------------------------
# Wiktionary fetch
# ---------------------------------------------------------------------------

def fetch_wiktionary(wiktionary_title: str, wiktionary_language: str) -> dict | None:
    """Return the parsed Wiktionary entry for *title* under *language*."""
    # Step 1: get sections
    data = _get(API, {
        "action": "parse",
        "page": wiktionary_title,
        "prop": "sections|revid",
        "redirects": "1",
        "format": "json",
    })
    if data is None:
        return None
    parse = data.get("parse", {})
    revid = parse.get("revid", 0)
    sections = parse.get("sections", [])
    if not sections:
        return None

    # Find the level-2 section for the language
    lang_section = None
    for s in sections:
        if int(s["level"]) == 2 and s["line"].strip() == wiktionary_language:
            lang_section = s
            break

    if lang_section is None:
        return None

    lang_index = lang_section["index"]
    url = f"https://en.wiktionary.org/wiki/{wiktionary_title}#{wiktionary_language}"

    # Step 2: fetch each relevant section
    etymology_parts: list[str] = []
    pronunciation_text = ""
    ipa_list: list[str] = []
    definitions: list[str] = []
    usage_notes_parts: list[str] = []

    # Sections to fetch: Etymology*, Pronunciation, PoS sections, Usage notes
    target_prefixes = ("Etymology", "Pronunciation", "Usage notes")
    pos_tags = ("Noun", "Verb", "Adjective", "Adverb", "Interjection", "Phrase")

    for prefix in target_prefixes:
        for s in sections:
            line = s["line"].strip()
            if line.startswith(prefix) and int(s["level"]) > 2:
                idx = s["index"]
                sec_data = _get(API, {
                    "action": "parse",
                    "page": wiktionary_title,
                    "section": idx,
                    "prop": "text",
                    "format": "json",
                })
                if sec_data is None:
                    continue
                sec_text = sec_data["parse"].get("text", {}).get("*", "")
                plain = html_to_text(sec_text)
                if prefix == "Etymology":
                    etymology_parts.append(plain)
                elif prefix == "Pronunciation":
                    if plain:  # Only keep non-empty pronunciation
                        pronunciation_text = plain
                    # Extract IPA from <span class="IPA">
                    # Re-parse just the pronunciation section for IPA spans
                    _extract_ipa(sec_text, ipa_list)
                elif prefix == "Usage notes":
                    usage_notes_parts.append(plain)

    # Part-of-speech sections
    for pos in pos_tags:
        for s in sections:
            line = s["line"].strip()
            if line == pos and int(s["level"]) > 2:
                idx = s["index"]
                sec_data = _get(API, {
                    "action": "parse",
                    "page": wiktionary_title,
                    "section": idx,
                    "prop": "text",
                    "format": "json",
                })
                if sec_data is None:
                    continue
                sec_text = sec_data["parse"].get("text", {}).get("*", "")
                # Definitions are the <li> items of the first <ol> in the section
                defs = _extract_definitions(sec_text)
                definitions.extend(defs)

    result: dict = {
        "title": wiktionary_title,
        "language": wiktionary_language,
        "url": url,
        "revid": revid,
    }
    if etymology_parts:
        result["etymology"] = truncate("\n\n".join(etymology_parts))
    result["pronunciation"] = truncate(pronunciation_text)
    result["ipa"] = ipa_list
    result["definitions"] = definitions
    if usage_notes_parts:
        result["usage_notes"] = truncate("\n\n".join(usage_notes_parts))
    else:
        result["usage_notes"] = ""

    return result


def _extract_ipa(html: str, out: list[str]) -> None:
    """Extract IPA strings from <span class=\"IPA\" ...>...</span> in HTML."""
    for m in re.finditer(r'<span class="IPA[^"]*"[^>]*>([^<]+)</span>', html):
        val = m.group(1).strip()
        if val and val not in out:
            out.append(val)


def _extract_definitions(html: str) -> list[str]:
    """Extract <li> items from the first <ol> in the HTML."""
    # Find first <ol> and collect <li> contents
    m = re.search(r'<ol[^>]*>', html, re.IGNORECASE)
    if not m:
        return []
    ol_start = m.end()
    # Find the matching </ol>
    depth = 1
    pos = ol_start
    nxt_close = len(html)
    while pos < len(html) and depth > 0:
        nxt_open = html.find('<', pos)
        nxt_close = html.find('</', pos)
        if nxt_close == -1:
            break
        if nxt_open != -1 and nxt_open < nxt_close:
            tag = html[nxt_open:nxt_open + 2].lower().strip('<')
            if tag in ('ol', 'ul'):
                depth += 1
            pos = nxt_open + 1
        elif nxt_open == nxt_close:
            # Both point to same position: </...> — only close if </ol or </ul>
            tag = html[nxt_close:nxt_close + 4].lower()
            if tag in ('</ol ', '</ol>', '</ol\n'):
                depth -= 1
                if depth == 0:
                    break
            pos = nxt_close + 2
        else:
            # </ found before < — only close if </ol or </ul>
            tag = html[nxt_close:nxt_close + 4].lower()
            if tag in ('</ol ', '</ol>', '</ol\n'):
                depth -= 1
                if depth == 0:
                    break
            pos = nxt_close + 2
    ol_content = html[ol_start:nxt_close] if depth == 0 else html[ol_start:]

    defs: list[str] = []
    for li_m in re.finditer(r'<li[^>]*>(.*?)</li>', ol_content, re.DOTALL | re.IGNORECASE):
        li_text = html_to_text(li_m.group(1))
        li_text = li_text.strip()
        if li_text:
            defs.append(truncate(li_text))
    return defs


# ---------------------------------------------------------------------------
# Wikipedia fetch
# ---------------------------------------------------------------------------

def fetch_wikipedia_language(language: str) -> dict | None:
    """Fetch the Wikipedia article about a language."""
    # Try "<language> language" first, fall back to "<language>"
    title = f"{language} language"
    page = _get_page(WIKI_API, title, {
        "action": "query",
        "prop": "extracts|revisions",
        "exintro": "1",
        "explaintext": "1",
        "rvprop": "ids",
        "redirects": "1",
        "format": "json",
    })
    if page is None:
        title = language
        page = _get_page(WIKI_API, title, {
            "action": "query",
            "prop": "extracts|revisions",
            "exintro": "1",
            "explaintext": "1",
            "rvprop": "ids",
            "redirects": "1",
            "format": "json",
        })
    if page is None:
        return None
    result = {
        "title": page["title"],
        "url": f"https://en.wikipedia.org/wiki/{page['title']}",
        "extract": truncate(html_to_text(page.get("extract", ""))),
    }
    rev = page.get("revisions", [{}])[0]
    result["revid"] = rev.get("revid", 0)
    return result


def fetch_wikipedia_word(transliteration: str, word: str) -> dict | None:
    """Fetch the Wikipedia article about the word/concept.

    Returns null if the article doesn't mention the word or transliteration.
    """
    # Capitalise the transliteration for the title
    title = transliteration.capitalize() if transliteration else None
    if not title:
        return None

    page = _get_page(WIKI_API, title, {
        "action": "query",
        "prop": "extracts|revisions",
        "exintro": "1",
        "explaintext": "1",
        "rvprop": "ids",
        "redirects": "1",
        "format": "json",
    })
    if page is None:
        return None

    extract = page.get("extract", "")
    # Check if the extract mentions the word or transliteration (case-insensitive)
    search_terms = [t for t in [word, transliteration] if t]
    if search_terms:
        combined = f"{word} {transliteration}".lower()
        if combined not in extract.lower():
            return None

    result = {
        "title": page["title"],
        "url": f"https://en.wikipedia.org/wiki/{page['title']}",
        "extract": truncate(html_to_text(page.get("extract", ""))),
    }
    rev = page.get("revisions", [{}])[0]
    result["revid"] = rev.get("revid", 0)
    return result


# ---------------------------------------------------------------------------
# CSV reading
# ---------------------------------------------------------------------------

def read_wordlist(path: str) -> list[dict]:
    """Read a CSV with a header row; return list of dicts."""
    with open(path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        return list(reader)


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------

def main(argv: list[str]) -> int:
    args: list[str] = []
    wordlist: str | None = None
    out_dir: str | None = None
    force: bool = False
    ids_filter: set[str] | None = None

    i = 0
    while i < len(argv):
        a = argv[i]
        if a == "--wordlist":
            i += 1
            wordlist = argv[i]
        elif a == "--out":
            i += 1
            out_dir = argv[i]
        elif a == "--ids":
            i += 1
            ids_filter = set(v.strip() for v in argv[i].split(","))
        elif a == "--force":
            force = True
        args.append(a)
        i += 1

    if not wordlist or not out_dir:
        print("Usage: fetch.py --wordlist FILE --out DIR [--ids a,b] [--force]")
        return 2

    os.makedirs(out_dir, exist_ok=True)

    rows = read_wordlist(wordlist)
    if ids_filter:
        rows = [r for r in rows if r.get("id", "").strip() in ids_filter]

    for row in rows:
        row_id = row.get("id", "").strip()
        wiktionary_title = row.get("wiktionary_title", "").strip()
        wiktionary_language = row.get("wiktionary_language", "").strip()
        language = row.get("language", "").strip()
        transliteration = row.get("transliteration", "").strip()
        word = row.get("word", "").strip()

        out_path = os.path.join(out_dir, f"{row_id}.json")

        # Skip if output exists unless --force
        if os.path.exists(out_path) and not force:
            print(f"SKIP {row_id} (exists)")
            continue

        print(f"FETCH {row_id}")

        # Wiktionary
        wt = fetch_wiktionary(wiktionary_title, wiktionary_language)

        # Wikipedia language
        wiki_lang = fetch_wikipedia_language(language)

        # Wikipedia word
        wiki_word = fetch_wikipedia_word(transliteration, word)

        record = {
            "id": row_id,
            "fetched_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "wiktionary": wt,
            "wikipedia_language": wiki_lang,
            "wikipedia_word": wiki_word,
        }

        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(record, f, ensure_ascii=False, indent=2)
            f.write("\n")

        print(f"  DONE -> {out_path}")

    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
