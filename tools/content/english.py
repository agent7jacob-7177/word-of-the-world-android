#!/usr/bin/env python3
"""The optional `english` block: words that are also used in English (tasks 552 and 553).

A word gets the block only when en.wiktionary has an ==English== section for its headword (the native word, or its
transliteration) and that section is about this word, i.e. it names the word's language as a source (a `bor`/`der`/...
template or the plain language name). See docs/CONTENT_FORMAT.md, "English usage".

    python3 tools/content/english.py fetch --wordlist content/wordlist.csv --words content/words --out CACHE.json
    python3 tools/content/english.py draft --cache CACHE.json --words content/words [--endpoint URL --model NAME]

`fetch` reads Wiktionary (50 pages per request, paced) and stores the English sections it found in CACHE.json.
`draft` writes the block into the word files: the example is the English section's own usage example when it has one
(Wiktionary text, CC BY-SA), otherwise one plain sentence drafted by the local model. Book and newspaper quotations are
never copied: they belong to their authors, not to Wiktionary's licence. Words without English usage lose the block.
"""
from __future__ import annotations

import argparse
import csv
import json
import os
import pathlib
import re
import sys
import time
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from content_rules import sentence_problems  # noqa: E402
from fetch import UA  # noqa: E402

API = "https://en.wiktionary.org/w/api.php"
CODES_PAGE = "Module:languages/code_to_canonical_name"
BATCH = 50
PAUSE_S = 1.0
MODEL = "qwen3.6-35b-a3b"

_LANG_HEADING = re.compile(r"^==\s*([^=].*?)\s*==\s*$", re.M)
# Etymology templates whose second parameter is the source language: {{bor|en|ja|...}}.
_SOURCE_TEMPLATE = re.compile(
    r"\{\{\s*(?:bor\+?|lbor|slbor|obor|ubor|der\+?|uder|inh\+?|cal|calque|clq|psm|translit|tl|sl|semantic loan)"
    r"\s*\|\s*en\s*\|\s*([a-z][a-zA-Z0-9,-]*)",
)
# The newer forms: {{ety|en|:bor|pt:saudade}}, {{etymon|en|:bor<conj:and>|tn:pula|nso:pula}}.
_ETY_TEMPLATE = re.compile(r"\{\{\s*(?:ety|etymon)\s*\|\s*en\s*\|((?:[^{}]|\{\{[^{}]*\}\})*)\}\}")
_ETY_SOURCE = re.compile(r"\|\s*([a-z][a-zA-Z0-9-]*):")
# Any template quoting a form in a language, except cognates: {{lbor|en|sa|नमस्ते}}, {{m+|ga|craic}}.
_FORM_TEMPLATE = re.compile(r"\{\{\s*([\w+ -]+?)\s*\|\s*(?:en\s*\|\s*)?([a-z][a-zA-Z0-9,-]*)\s*\|\s*([^|{}]+)")
_NOT_A_SOURCE = {"cog", "ncog", "cognate", "noncog", "doublet", "dbt", "anagrams", "rhymes", "IPA", "audio", "lb",
                 "t", "t+", "tt", "tt+", "t-check", "t+check", "desc", "desctree", "alt", "alter", "syn", "ant"}
_ENGLISH_LINE = {"en", "enm", "ang"}  # English and its ancestors: an inherited form is not a borrowing
_UX = re.compile(r"\{\{\s*uxi?\s*\|\s*en\s*\|([^{}]*(?:\{\{[^{}]*\}\}[^{}]*)*)\}\}")
_ITALIC_EXAMPLE = re.compile(r"^#+:\s*''(.+?)''\s*$", re.M)


def english_section(wikitext: str) -> str | None:
    """The ==English== section of a page's wikitext, or None."""
    heads = list(_LANG_HEADING.finditer(wikitext))
    for i, m in enumerate(heads):
        if m.group(1) == "English":
            end = heads[i + 1].start() if i + 1 < len(heads) else len(wikitext)
            return wikitext[m.end():end]
    return None


def _norm(name: str) -> str:
    return re.sub(r"\s+", " ", name.strip().lower())


def _names_language(code: str, code_names: dict[str, str], wanted: set[str]) -> bool:
    """[code] is one of the [wanted] languages; a regional code counts as its base (fr-CA, pt-BR) and a
    macrolanguage as its standard forms (Norwegian for Norwegian Bokmål)."""
    name = _norm(code_names.get(code) or code_names.get(code.split("-")[0], ""))
    return bool(name) and any(w == name or w.startswith(name + " ") for w in wanted)


def related(section: str, language: dict, code_names: dict[str, str], forms: tuple[str, ...] = ()) -> bool:
    """True when the English section is about this word: it names the word's language (or the last step of its
    family path) as a source, or quotes the word's own form ([forms]: native word, transliteration) in a template
    other than a cognate. An English word's own English section always is."""
    if language.get("iso639_3") == "eng":
        return True
    wanted = {_norm(language["name"])}
    wanted |= {_norm(f) for f in language.get("family_path", [])[-1:]}
    codes = _SOURCE_TEMPLATE.findall(section)
    for args in _ETY_TEMPLATE.findall(section):
        codes += _ETY_SOURCE.findall(args)
    for code in (c for group in codes for c in group.split(",")):
        if code == language.get("iso639_3") or _names_language(code, code_names, wanted):
            return True
    # A template quoting the word's own form counts when it names the word's language ({{m+|ga|craic}}) or the form
    # is in a non-Latin script ({{lbor|en|sa|नमस्ते}}); a same-spelled Latin form in another language does not.
    wanted_forms = {_norm(f) for f in forms if f}
    for name, code, form in _FORM_TEMPLATE.findall(section):
        if name in _NOT_A_SOURCE or code in _ENGLISH_LINE or _norm(form) not in wanted_forms:
            continue
        same_language = _names_language(code, code_names, wanted)
        if same_language or not re.fullmatch(r"[A-Za-zÀ-ɏ'’ -]+", form.strip()):
            return True
    text = re.sub(r"\{\{[^{}]*\}\}", " ", section)
    text = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]*)\]\]", r"\1", text)
    return re.search(rf"\b(?:from|of|in)\s+(?:the\s+)?{re.escape(language['name'])}\b", text) is not None


_ETYMOLOGY_HEADING = re.compile(r"^===\s*Etymology(?:\s+\d+)?\s*===\s*$", re.M)


def related_part(
    section: str, language: dict, code_names: dict[str, str], forms: tuple[str, ...] = ()
) -> str | None:
    """The part of the English section about this word: the related etymology when the headword has several
    (English "supra" from Latin, and "supra" the Georgian feast), the whole section when it has one; or None."""
    starts = [m.start() for m in _ETYMOLOGY_HEADING.finditer(section)]
    if len(starts) < 2:
        return section if related(section, language, code_names, forms) else None
    parts = [section[a:b] for a, b in zip(starts, starts[1:] + [len(section)])]
    matching = [part for part in parts if related(part, language, code_names, forms)]
    return "".join(matching) or None


_FORM_OF = re.compile(
    r"^#\s*(?:\{\{lb\|[^{}]*\}\}\s*)*\{\{\s*(?:alt form|alt sp|alternative form of|alternative spelling of|"
    r"archaic form of|archaic spelling of|obsolete form of|obsolete spelling of|alt form of|alt sp of)"
    r"\s*\|\s*en\s*\|\s*([^|}]+)",
    re.M,
)


def form_of_target(section: str) -> str | None:
    """The main English headword when every definition in [section] is "alternative form of" it (flâneur ->
    flaneur), else None."""
    definitions = re.findall(r"^#(?![*:]).*$", section, re.M)
    targets = {m.strip() for m in _FORM_OF.findall(section)}
    return targets.pop() if definitions and len(targets) == 1 and len(definitions) == len(_FORM_OF.findall(section)) else None


def clean_wikitext(text: str) -> str:
    """Plain text from a line of wikitext: links, bold/italic, simple templates and HTML go."""
    text = re.sub(r"<[^>]+>", "", text)
    text = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]*)\]\]", r"\1", text)
    text = re.sub(r"\{\{\s*(?:w|l|m)\s*\|(?:[a-z-]+\|)?([^|}]*)[^}]*\}\}", r"\1", text)
    text = re.sub(r"\{\{[^{}]*\}\}", "", text)
    text = text.replace("'''", "").replace("''", "")
    return re.sub(r"\s+", " ", text).strip()


def usage_example(section: str, word: str) -> str | None:
    """The English section's own usage example (not a quotation) that uses [word], cleaned; or None. Only for a
    section with one sense, so the example can't be about another sense of the headword ("all this jazz")."""
    if len(re.findall(r"^#(?![*:#])", section, re.M)) != 1:
        return None
    found = [m.group(1).split("|")[0] for m in _UX.finditer(section)]
    found += [m.group(1) for m in _ITALIC_EXAMPLE.finditer(section)]
    for raw in found:
        text = clean_wikitext(raw)
        if text and text[0].islower():
            text = text[0].upper() + text[1:]
        if text and text[-1] not in ".!?":
            text += "."
        if not sentence_problems(text, word):
            return text
    return None


def candidate_titles(word: dict) -> list[str]:
    """Headwords to try, in order: the word itself when it is in Latin script, then its transliteration."""
    out: list[str] = []
    for t in (word["word"], word["transliteration"], word["transliteration"].lower()):
        t = t.strip()
        if t and re.fullmatch(r"[A-Za-zÀ-ɏ'’ -]+", t) and t not in out:
            out.append(t)
    return out


# ── network ────────────────────────────────────────────────────────────────────


def _get(params: dict) -> dict:
    q = urllib.parse.urlencode({**params, "format": "json", "formatversion": "2"})
    req = urllib.request.Request(f"{API}?{q}", headers={"User-Agent": UA})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except OSError:
            time.sleep(5 * (attempt + 1))
    raise RuntimeError(f"Wiktionary request failed: {params.get('titles', '')[:80]}")


def fetch_code_names() -> dict[str, str]:
    url = "https://en.wiktionary.org/w/index.php?" + urllib.parse.urlencode({"title": CODES_PAGE, "action": "raw"})
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=60) as resp:
        lua = resp.read().decode("utf-8")
    return dict(re.findall(r'\["([^"]+)"\]\s*=\s*"([^"]*)"', lua))


def fetch_pages(titles: list[str]) -> dict[str, dict]:
    """title -> {"revid", "wikitext"} for the pages that exist, BATCH per request, PAUSE_S apart."""
    pages: dict[str, dict] = {}
    for i in range(0, len(titles), BATCH):
        chunk = titles[i:i + BATCH]
        data = _get({"action": "query", "prop": "revisions", "rvprop": "ids|content", "rvslots": "main",
                     "titles": "|".join(chunk)})
        for page in data.get("query", {}).get("pages", []):
            revs = page.get("revisions")
            if page.get("missing") or not revs:
                continue
            pages[page["title"]] = {"revid": revs[0]["revid"], "wikitext": revs[0]["slots"]["main"]["content"]}
        print(f"fetched {min(i + BATCH, len(titles))}/{len(titles)} titles", file=sys.stderr)
        time.sleep(PAUSE_S)
    return pages


def page_url(title: str) -> str:
    return "https://en.wiktionary.org/wiki/" + urllib.parse.quote(title.replace(" ", "_")) + "#English"


# ── commands ───────────────────────────────────────────────────────────────────


def _read_words(wordlist: pathlib.Path, words_dir: pathlib.Path) -> list[dict]:
    with wordlist.open(encoding="utf-8") as f:
        ids = [row["id"] for row in csv.DictReader(f)]
    return [json.loads((words_dir / f"{i}.json").read_text(encoding="utf-8")) for i in ids]


def find_english(
    words: list[dict], pages: dict[str, dict], code_names: dict[str, str]
) -> tuple[dict[str, dict], dict[str, list[str]]]:
    """(found, rejected). found: id -> {"word", "url", "revid", "section"} for words whose headword has an English
    section about this word ("section" is the related part). rejected: id -> titles whose English section is not."""
    found: dict[str, dict] = {}
    rejected: dict[str, list[str]] = {}
    for w in words:
        for title in candidate_titles(w):
            page = pages.get(title)
            section = english_section(page["wikitext"]) if page else None
            forms = (w["word"], w["transliteration"])
            target = form_of_target(section) if section else None
            if target and target in pages:  # judged by the main entry, spoken and linked as our headword
                section = english_section(pages[target]["wikitext"])
                forms += (target,)
            part = related_part(section, w["language"], code_names, forms) if section else None
            if part:
                found[w["id"]] = {"word": title, "url": page_url(title), "revid": page["revid"], "section": part}
                break
            if section:
                rejected.setdefault(w["id"], []).append(title)
        if w["id"] in found:
            rejected.pop(w["id"], None)
    return found, rejected


def cmd_fetch(args: argparse.Namespace) -> int:
    words = _read_words(args.wordlist, args.words)
    titles = sorted({t for w in words for t in candidate_titles(w)})
    if args.pages and args.pages.exists():
        cached = json.loads(args.pages.read_text(encoding="utf-8"))
        code_names, pages = cached["code_names"], cached["pages"]
    else:
        code_names, pages = fetch_code_names(), fetch_pages(titles)
        targets = {form_of_target(english_section(p["wikitext"]) or "") for p in pages.values()} - {None}
        pages.update(fetch_pages(sorted(t for t in targets if t not in pages)))
        if args.pages:
            args.pages.write_text(json.dumps({"code_names": code_names, "pages": pages}, ensure_ascii=False),
                                  encoding="utf-8")
    found, rejected = find_english(words, pages, code_names)
    args.out.write_text(json.dumps(found, ensure_ascii=False, indent=1), encoding="utf-8")
    for word_id, titles in sorted(rejected.items()):
        print(f"not about this word: {word_id} ({', '.join(titles)})", file=sys.stderr)
    print(f"{len(found)} of {len(words)} words have English usage", file=sys.stderr)
    return 0


PROMPT = """Write one natural English sentence that uses the English word "{word}".
Use it literally, in exactly this sense: {meaning}
Rules: 8 to 18 words. Use "{word}" exactly as written, as an ordinary English word, not in quotes, not as a metaphor.
Describe a small everyday moment. Make no factual claim: no history, places, dates, numbers, famous people or
statements about a culture or a country. Reply with the sentence only."""


def draft_sentence(endpoint: str, model: str, word: str, meaning: str) -> str | None:
    """One sentence from the local model that passes sentence_problems, or None after three tries."""
    for _ in range(3):
        body = json.dumps({"model": model, "temperature": 0.7, "max_tokens": 200,
                           "chat_template_kwargs": {"enable_thinking": False},
                           "messages": [{"role": "user", "content": PROMPT.format(word=word, meaning=meaning)}]})
        req = urllib.request.Request(f"{endpoint}/chat/completions", data=body.encode("utf-8"),
                                     headers={"Content-Type": "application/json"})
        try:
            with urllib.request.urlopen(req, timeout=180) as resp:
                text = json.loads(resp.read())["choices"][0]["message"]["content"]
        except OSError:  # a slow or busy model: try again
            continue
        text = re.sub(r"<think>.*?</think>", "", text, flags=re.S).strip().strip('"').strip()
        if not sentence_problems(text, word):
            return text
    return None


def cmd_draft(args: argparse.Namespace) -> int:
    cache = json.loads(args.cache.read_text(encoding="utf-8"))
    failed = []
    for path in sorted(args.words.glob("*.json")):
        text = path.read_text(encoding="utf-8")
        data = json.loads(text)
        newline = "\n" if text.endswith("\n") else ""  # keep each file's own ending
        hit = cache.get(data["id"])
        if hit is None:
            if data.pop("english", None) is not None:
                path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + newline, encoding="utf-8")
            continue
        old = data.get("english")
        if old and old.get("word") == hit["word"] and not args.force:
            continue
        example = usage_example(hit["section"], hit["word"])
        example_from = "wiktionary"
        if example is None:
            example = draft_sentence(args.endpoint, args.model, hit["word"], data["meaning"])
            example_from = f"draft:{args.model}"
        if example is None:
            failed.append(data["id"])
            continue
        data["english"] = {"word": hit["word"], "url": hit["url"], "revid": hit["revid"],
                           "example": example, "example_from": example_from}
        path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + newline, encoding="utf-8")
        print(f"{data['id']}: {example}", file=sys.stderr)
    if failed:
        print("no usable sentence for: " + " ".join(failed), file=sys.stderr)
    return 1 if failed else 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="cmd", required=True)
    f = sub.add_parser("fetch")
    f.add_argument("--wordlist", type=pathlib.Path, required=True)
    f.add_argument("--words", type=pathlib.Path, required=True)
    f.add_argument("--out", type=pathlib.Path, required=True)
    f.add_argument("--pages", type=pathlib.Path, help="Page cache: read when it exists, written after a fetch")
    d = sub.add_parser("draft")
    d.add_argument("--cache", type=pathlib.Path, required=True)
    d.add_argument("--words", type=pathlib.Path, required=True)
    d.add_argument("--endpoint", default="http://localhost:8336/v1")
    d.add_argument("--model", default=MODEL)
    d.add_argument("--force", action="store_true", help="Redraft examples that are already there")
    args = parser.parse_args(argv)
    return cmd_fetch(args) if args.cmd == "fetch" else cmd_draft(args)


if __name__ == "__main__":
    sys.exit(main())
