#!/usr/bin/env python3
"""Check candidate word-list CSVs against English Wiktionary.

For each row it confirms that the page `wiktionary_title` exists, has a level-2
heading for `wiktionary_language`, and has an Etymology section under that
heading. Rows that fail are printed with a reason. The exit status is 1 if any
row fails, the CSV is malformed, or there are duplicate ids or words.

Usage:  python3 tools/content/check_wordlist.py content/candidates/*.csv
        python3 tools/content/check_wordlist.py --offline FILE   (format/dup checks only)
"""
from __future__ import annotations

import csv
import json
import sys
import time
import urllib.parse
import urllib.request

COLUMNS = [
    "id", "word", "wiktionary_title", "wiktionary_language", "transliteration",
    "language", "iso639_3", "country_iso2", "continent", "script", "category",
    "why_interesting",
]
CONTINENTS = {"Africa", "Europe", "Asia", "Oceania", "North America", "South America"}
API = "https://en.wiktionary.org/w/api.php"
UA = "WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-7177/word-of-the-world-android)"


def sections(title: str) -> list[dict] | None:
    q = urllib.parse.urlencode({
        "action": "parse", "page": title, "prop": "sections",
        "format": "json", "redirects": "1",
    })
    req = urllib.request.Request(f"{API}?{q}", headers={"User-Agent": UA})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=20) as r:
                data = json.load(r)
            if "error" in data:
                return None
            return data["parse"]["sections"]
        except Exception:  # network blip: retry with backoff
            time.sleep(2 * (attempt + 1))
    raise RuntimeError(f"Wiktionary unreachable for {title!r}")


def has_etymology(secs: list[dict], language: str) -> bool:
    inside = False
    for s in secs:
        level, line = int(s["level"]), s["line"].strip()
        if level == 2:
            inside = line == language
        elif inside and line.startswith("Etymology"):
            return True
    return False


def row_errors(row: dict) -> list[str]:
    errs = [f"empty {c}" for c in COLUMNS if not (row.get(c) or "").strip()]
    if row.get("continent") and row["continent"] not in CONTINENTS:
        errs.append(f"continent must be one of {sorted(CONTINENTS)}")
    if row.get("country_iso2") and (len(row["country_iso2"]) != 2 or not row["country_iso2"].isupper()):
        errs.append("country_iso2 must be 2 upper-case letters")
    if row.get("iso639_3") and len(row["iso639_3"]) != 3:
        errs.append("iso639_3 must be 3 letters")
    if len((row.get("why_interesting") or "").split()) > 20:
        errs.append("why_interesting over 20 words")
    return errs


def main(argv: list[str]) -> int:
    offline = "--offline" in argv
    files = [a for a in argv if a != "--offline"]
    if not files:
        print(__doc__)
        return 2
    bad, total, ids, words = 0, 0, {}, {}
    for path in files:
        with open(path, newline="", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            if reader.fieldnames != COLUMNS:
                print(f"{path}: header must be exactly: {','.join(COLUMNS)}")
                return 1
            for n, row in enumerate(reader, start=2):
                total += 1
                where = f"{path}:{n} {row.get('id')}"
                errs = row_errors(row)
                key = (row["word"].casefold(), row["language"].casefold())
                if row["id"] in ids:
                    errs.append(f"duplicate id (also {ids[row['id']]})")
                if key in words:
                    errs.append(f"duplicate word+language (also {words[key]})")
                ids.setdefault(row["id"], where)
                words.setdefault(key, where)
                if not errs and not offline:
                    secs = sections(row["wiktionary_title"])
                    if secs is None:
                        errs.append("no Wiktionary page")
                    elif not has_etymology(secs, row["wiktionary_language"]):
                        errs.append(f"no Etymology under '{row['wiktionary_language']}'")
                    time.sleep(0.2)  # be polite to the API
                if errs:
                    bad += 1
                    print(f"FAIL {where}: {'; '.join(errs)}")
    print(f"checked {total} rows, {bad} failed")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
