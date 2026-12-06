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
UA = "WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-7177/word-of-the-world-android)"
MAX_TEXT_LEN = 4000


# ---------------------------------------------------------------------------
# HTML -> plain text
# ---------------------------------------------------------------------------

_VOID_TAGS = {"area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "source",
              "track", "wbr"}


class _HTMLToText(HTMLParser):
    """Strip HTML tags, keep text, drop unwanted elements."""

    def __init__(self) -> None:
        super().__init__()
        self._parts: list[str] = []
        self._skip: int = 0
        self._skip_stack: list[tuple[str, dict]] = []

    def _is_skip_tag(self, tag: str, attrs: dict) -> bool:
        """Return True if this tag should be skipped entirely."""
        cls = attrs.get("class", "") or ""
        # Style and script
        if tag in ("style", "script"):
            return True
        # Reference superscripts
        if tag == "sup" and "reference" in cls:
            return True
        # Reference list (ol.references)
        if tag == "ol" and "references" in cls:
            return True
        # Lua error text
        if tag in ("strong", "span") and "error" in cls:
            return True
        if tag == "span" and "scribunto-error" in cls:
            return True
        # mw-editsection span (edit links next to headings)
        if tag == "span" and "mw-editsection" in cls:
            return True
        # mw-heading div — start skipping heading content
        if tag == "div" and "mw-heading" in cls:
            return True
        # Table (inflection tables, etc.)
        if tag == "table":
            return True
        # NavFrame
        if tag == "div" and "NavFrame" in cls:
            return True
        # Etymology tree
        if tag == "div" and "etytree" in cls:
            return True
        return False

    def handle_starttag(
        self, tag: str, attrs: list[tuple[str, str | None]]
    ) -> None:
        attr_dict = dict(attrs)
        if tag in _VOID_TAGS:
            if tag == "br" and self._skip <= 0:
                self._parts.append("\n")
            return
        if self._skip > 0:
            # inside a skipped element: track nesting so the matching close tag ends the skip
            self._skip += 1
            return
        if self._is_skip_tag(tag, attr_dict):
            self._skip = 1

    def handle_endtag(self, tag: str) -> None:
        if tag in _VOID_TAGS:
            return
        if self._skip > 0:
            self._skip -= 1

    def handle_data(self, data: str) -> None:
        if self._skip <= 0:
            self._parts.append(data)

    def get_text(self) -> str:
        text = "".join(self._parts)
        # Collapse excessive whitespace but preserve newlines from <br>
        # Use a sentinel to protect <br> newlines
        text = text.replace("\n", "\x00BR\x00")
        text = re.sub(r'\s+', ' ', text)
        # Restore <br> newlines from sentinel
        text = text.replace("\x00BR\x00", "\n")
        return text.strip()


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
    # The API marks a missing page with "missing": "" (an empty string), so test the key, not its value.
    if first is None or "missing" in first or "invalid" in first or first.get("title") is None:
        return None
    return first


def sleep_and_maybe_die() -> None:
    """Be polite: 0.2 s between requests; kill on 429."""
    time.sleep(0.2)


# ---------------------------------------------------------------------------
# Wiktionary fetch
# ---------------------------------------------------------------------------

def _get_language_section_indices(sections: list[dict],
                                  wiktionary_language: str) -> tuple[int, int]:
    """Return (start_list_index, end_list_index) for the language section's descendants.

    The start is the list position of the level-2 heading matching
    *wiktionary_language*.  The end is the next level-2 heading's list
    position (or len(sections) if none).  Only sections whose ``index``
    field value is >= the language section's ``index`` are considered
    descendants.
    """
    lang_start = None
    lang_end = len(sections)
    lang_index = 0
    for i, s in enumerate(sections):
        if int(s["level"]) == 2 and s["line"].strip() == wiktionary_language:
            lang_start = i
            lang_index = int(s["index"])
            break
    if lang_start is None:
        return (-1, len(sections))

    # Find the end: next level-2 heading
    for i in range(lang_start + 1, len(sections)):
        if int(sections[i]["level"]) == 2:
            lang_end = i
            break

    return (lang_start, lang_end, lang_index)


def _fetch_section_text(page_title: str, section_index: int) -> str:
    """Fetch a single section by index and return plain text."""
    sec_data = _get(API, {
        "action": "parse",
        "page": page_title,
        "section": section_index,
        "prop": "text",
        "format": "json",
    })
    if sec_data is None:
        return ""
    return html_to_text(sec_data["parse"].get("text", {}).get("*", ""))


_HEADING_RE = re.compile(
    r'<div class="mw-heading mw-heading(\d)"[^>]*>\s*<h\d[^>]*>(.*?)</h\d>', re.DOTALL)


def _split_sections(html: str) -> list[tuple[str, int, str]]:
    """Split rendered section HTML into (heading, level, body_html) chunks.

    Each body runs to the next heading of ANY level, so a part-of-speech chunk never
    contains its Declension/Descendants/Translations subsections.
    """
    out: list[tuple[str, int, str]] = []
    matches = list(_HEADING_RE.finditer(html))
    for i, m in enumerate(matches):
        end = matches[i + 1].start() if i + 1 < len(matches) else len(html)
        title = html_to_text(m.group(2))
        body = html[m.end():end]
        # drop the "[edit]" link that follows the <hN> inside the heading div
        body = re.sub(r'^\s*<span class="mw-editsection">.*?</div>', "", body, count=1,
                      flags=re.DOTALL)
        out.append((title, int(m.group(1)), body))
    return out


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

    # Find the level-2 section for the language and its descendant range
    lang_pos, lang_end, lang_index = _get_language_section_indices(
        sections, wiktionary_language)
    if lang_pos < 0:
        return None

    page_title = parse.get("title", wiktionary_title)

    # Build set of valid indices for this language section's descendants
    valid_indices: set[int] = set()
    for s in sections[lang_pos:lang_end]:
        sidx = int(s["index"])
        if sidx >= lang_index:
            valid_indices.add(sidx)

    url = f"https://en.wiktionary.org/wiki/{wiktionary_title}#{wiktionary_language}"

    # Step 2: fetch each relevant section within the language scope
    etymology_parts: list[str] = []
    pronunciation_text = ""
    ipa_list: list[str] = []
    definitions: list[str] = []
    usage_notes_parts: list[str] = []

    # Sections to use: Etymology*, Pronunciation, PoS sections, Usage notes
    pos_tags = ("Noun", "Proper noun", "Pronoun", "Verb", "Adjective", "Adverb", "Interjection", "Phrase",
                "Definitions", "Numeral", "Particle")

    # Render the whole language (L2) section in ONE request. Rendering a subsection on its
    # own loses the L2 context and Wiktionary's etymology templates then emit Lua errors
    # instead of the language/term names ("From <error>, from <error>").
    # Even rendering just the L2 section loses context, so render the full page once and
    # slice out the language block (from its level-2 heading to the next level-2 heading).
    page_data = _get(API, {
        "action": "parse",
        "page": page_title,
        "prop": "text",
        "format": "json",
    })
    if page_data is None:
        return None
    page_html = page_data["parse"].get("text", {}).get("*", "")
    chunks = _split_sections(page_html)
    in_lang = False
    lang_chunks: list[tuple[str, int, str]] = []
    for line, level, sec_text in chunks:
        if level == 2:
            in_lang = line.strip() == wiktionary_language
            continue
        if in_lang:
            lang_chunks.append((line, level, sec_text))

    for line, level, sec_text in lang_chunks:
        line = line.strip()
        if level <= 2:
            continue
        if line.startswith("Etymology"):
            plain = html_to_text(sec_text)
            if plain:
                etymology_parts.append(plain)
        elif line.startswith("Pronunciation"):
            plain = html_to_text(sec_text)
            if plain:
                pronunciation_text = plain
            _extract_ipa(sec_text, ipa_list)
        elif line.startswith("Usage notes"):
            plain = html_to_text(sec_text)
            if plain:
                usage_notes_parts.append(plain)
        elif line in pos_tags:
            definitions.extend(_extract_definitions(sec_text))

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
    """Extract <li> items from the first <ol> in the HTML.

    Only the li's OWN text is returned — nested <ul>, <dl>, <ol> children
    (quotes, examples, synonyms) are excluded.
    """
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

    # Helper: strip nested <ul>/<dl>/<ol>/<div> blocks from a string
    def strip_nested(block: str) -> str:
        """Remove nested list/definition blocks, keeping top-level text."""
        changed = True
        while changed:
            changed = False
            for tag in ('ul', 'dl', 'ol', 'div'):
                pattern = re.compile(
                    r'<' + tag + r'(?:\s[^>]*)?>.*?</(?:' + tag + r')>',
                    re.DOTALL | re.IGNORECASE)
                if pattern.search(block):
                    block = pattern.sub('', block)
                    changed = True
                    break
        return block

    # Use HTML-aware parsing to find top-level <li> elements
    # We need to handle nested <li> inside <ul>/<ol> correctly
    defs: list[str] = []
    # Find all top-level <li> tags (not nested inside other <li>)
    li_depth = 0
    li_start = None
    li_end = None
    pos = 0
    while pos < len(ol_content):
        # Find next <li or </li>
        li_open = ol_content.find('<li', pos)
        li_close = ol_content.find('</li', pos)
        if li_close == -1 and li_open == -1:
            break
        if li_open != -1 and (li_close == -1 or li_open < li_close):
            # Found <li
            if li_depth == 0:
                li_start = li_open
            li_depth += 1
            pos = li_open + 4
        elif li_close != -1 and (li_open == -1 or li_close < li_open):
            # Found </li
            li_depth -= 1
            if li_depth == 0 and li_start is not None:
                li_end = li_close + 6
                li_content = ol_content[li_start + 4:li_end - 6]
                # Strip nested blocks
                li_content = strip_nested(li_content)
                li_text = html_to_text(li_content)
                li_text = li_text.strip()
                if li_text:
                    defs.append(truncate(li_text))
                li_start = None
            pos = li_close + 6
        else:
            pos += 1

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

    Returns null if no article is found.
    Queries titles in order and takes the first hit whose extract contains
    the word or transliteration (case-insensitive).
    Follows redirects. Skips disambiguation pages.
    """
    if not transliteration:
        return None

    # Build title candidates in strict priority order
    titles: list[str] = []
    # 1. Transliteration capitalised
    titles.append(transliteration.capitalize())
    # 2. Word (capitalised)
    if word:
        titles.append(word.capitalize())
    # 3. "<Transliteration> (philosophy)"
    titles.append(f"{transliteration.capitalize()} (philosophy)")
    # 4. "<Transliteration> (concept)"
    titles.append(f"{transliteration.capitalize()} (concept)")

    # Deduplicate while preserving order
    seen: set[str] = set()
    unique_titles: list[str] = []
    for t in titles:
        if t and t not in seen:
            seen.add(t)
            unique_titles.append(t)

    # Search terms to check in extract
    search_terms = [t for t in [transliteration, word] if t]
    if not search_terms:
        return None

    for title in unique_titles:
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
            continue

        # Check for disambiguation
        extract = page.get("extract", "") or ""
        if extract and "may refer to" in extract.lower():
            continue

        # Check if extract contains the word or transliteration (case-insensitive),
        # OR if the page title itself is the transliteration/word (handles
        # non-Latin scripts where the extract may not contain the Romanised form)
        extract_lower = extract.lower()
        title_lower = page.get("title", "").lower()
        title_matches = any(
            term.lower() == title_lower or
            term.lower() in title_lower or
            title_lower in term.lower()
            for term in search_terms)
        extract_matches = any(term.lower() in extract_lower for term in search_terms)
        if not (extract_matches or title_matches):
            continue

        result = {
            "title": page["title"],
            "url": f"https://en.wikipedia.org/wiki/{page['title']}",
            "extract": truncate(html_to_text(extract)),
        }
        rev = page.get("revisions", [{}])[0]
        result["revid"] = rev.get("revid", 0)
        return result

    return None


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
