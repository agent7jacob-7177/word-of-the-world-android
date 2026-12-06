#!/usr/bin/env python3
"""Check new candidate CSVs against the shipped word list.

A row fails if it repeats an id, or a word+language pair (also compared by
Wiktionary page+language), from content/wordlist.csv or from an earlier row.

Usage:  python3 tools/content/check_year_dups.py content/wordlist.csv NEW.csv...
"""
from __future__ import annotations

import csv
import sys
import unicodedata


def keys(row: dict) -> list[tuple]:
    def norm(s: str) -> str:
        return unicodedata.normalize("NFC", s).strip().casefold()

    return [
        ("id", row["id"]),
        ("word+language", norm(row["word"]), norm(row["language"])),
        ("page+language", norm(row["wiktionary_title"]), norm(row["wiktionary_language"])),
    ]


def duplicates(existing: list[dict], new: list[dict]) -> list[str]:
    seen = {k: row["id"] for row in existing for k in keys(row)}
    found = []
    for row in new:
        for k in keys(row):
            if k in seen:
                found.append(f"{row['id']}: duplicate {k[0]} (also {seen[k]})")
            seen.setdefault(k, row["id"])
    return found


def read(path: str) -> list[dict]:
    with open(path, newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def main(argv: list[str]) -> int:
    if len(argv) < 2:
        print(__doc__)
        return 2
    new = [row for path in argv[1:] for row in read(path)]
    found = duplicates(read(argv[0]), new)
    for line in found:
        print(f"FAIL {line}")
    print(f"checked {len(new)} rows, {len(found)} duplicates")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
