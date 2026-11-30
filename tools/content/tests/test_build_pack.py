"""Tests for tools/content/build_pack.py.

Uses tmp_path copies of content/schema/examples/komorebi-jpn.json to cover:
- builds from a 2-word temp wordlist
- schedule order
- version bump
- draft word fails without --allow-missing
"""

import copy
import json
import pathlib
import sys
import tempfile

import pytest

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent.parent
EXAMPLES_DIR = ROOT / "content" / "schema" / "examples"
BUILD_PACK = ROOT / "tools" / "content" / "build_pack.py"


def _load_example(name: str) -> dict:
    """Load an example JSON file."""
    return json.loads((EXAMPLES_DIR / name).read_text(encoding="utf-8"))


def _write_json(tmp_dir: pathlib.Path, name: str, data: dict) -> pathlib.Path:
    """Write JSON data to a file in tmp_dir."""
    p = tmp_dir / name
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    return p


def _run_build_pack(
    tmp_dir: pathlib.Path,
    wordlist: list[tuple[str, int]],
    words: dict[str, dict],
    out_name: str = "pack.json",
    allow_missing: bool = False,
    launch_date: str = "2027-01-01",
) -> int:
    """Run build_pack.py with temp files and return exit code."""
    # Create temp wordlist CSV
    wordlist_path = tmp_dir / "wordlist.csv"
    with open(wordlist_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["id", "word", "wiktionary_title", "wiktionary_language", "transliteration", "language", "iso639_3", "country_iso2", "continent", "script", "category", "why_interesting", "day"])
        for word_id, day in wordlist:
            writer.writerow([word_id, "", "", "", "", "", "", "", "", "", "", "", day])

    # Create words dir with word files
    words_dir = tmp_dir / "words"
    words_dir.mkdir(exist_ok=True)
    for word_id, word_data in words.items():
        _write_json(words_dir, f"{word_id}.json", word_data)

    out_path = tmp_dir / out_name

    cmd = [
        sys.executable, str(BUILD_PACK),
        "--wordlist", str(wordlist_path),
        "--words", str(words_dir),
        "--out", str(out_path),
        "--launch-date", launch_date,
    ]
    if allow_missing:
        cmd.append("--allow-missing")

    import subprocess
    result = subprocess.run(cmd, capture_output=True, text=True, cwd=str(ROOT))
    if result.returncode != 0:
        print(f"STDOUT: {result.stdout}", file=sys.stderr)
        print(f"STDERR: {result.stderr}", file=sys.stderr)
    return result.returncode


import csv


def _load_pack(tmp_dir: pathlib.Path, name: str = "pack.json") -> dict:
    """Load the generated pack file."""
    return json.loads((tmp_dir / name).read_text(encoding="utf-8"))


class TestBuildPackBasic:
    """Basic build and schedule order tests."""

    def test_build_two_words_schedule_order(self, tmp_path: pathlib.Path) -> None:
        """Build from a 2-word wordlist; schedule is in day order."""
        base = _load_example("komorebi-jpn.json")

        # Two words: day 1 (id=a-jpn), day 2 (id=b-jpn), both using same base data
        word_data = copy.deepcopy(base)
        word_data["id"] = "a-jpn"
        word_data["word"] = "alpha"
        word_data["transliteration"] = "alpha"

        word_data2 = copy.deepcopy(base)
        word_data2["id"] = "b-jpn"
        word_data2["word"] = "beta"
        word_data2["transliteration"] = "beta"

        wordlist = [("a-jpn", 1), ("b-jpn", 2)]
        words = {"a-jpn": word_data, "b-jpn": word_data2}

        rc = _run_build_pack(tmp_path, wordlist, words)
        assert rc == 0, "build should succeed"

        pack = _load_pack(tmp_path)
        assert pack["schedule"] == ["a-jpn", "b-jpn"]
        assert pack["words"][0]["id"] == "a-jpn"
        assert pack["words"][1]["id"] == "b-jpn"

    def test_build_reversed_day_order(self, tmp_path: pathlib.Path) -> None:
        """Wordlist has reversed days; schedule should still be ordered."""
        base = _load_example("komorebi-jpn.json")

        word_data = copy.deepcopy(base)
        word_data["id"] = "z-jpn"
        word_data["word"] = "zulu"
        word_data["transliteration"] = "zulu"

        word_data2 = copy.deepcopy(base)
        word_data2["id"] = "a-jpn"
        word_data2["word"] = "alpha"
        word_data2["transliteration"] = "alpha"

        # day 1 = z-jpn, day 2 = a-jpn (reversed)
        wordlist = [("z-jpn", 1), ("a-jpn", 2)]
        words = {"z-jpn": word_data, "a-jpn": word_data2}

        rc = _run_build_pack(tmp_path, wordlist, words)
        assert rc == 0

        pack = _load_pack(tmp_path)
        assert pack["schedule"] == ["z-jpn", "a-jpn"]

    def test_pack_version_initial(self, tmp_path: pathlib.Path) -> None:
        """First build has pack_version 1."""
        base = _load_example("komorebi-jpn.json")
        base["id"] = "test-jpn"
        base["word"] = "test"
        base["transliteration"] = "test"

        rc = _run_build_pack(tmp_path, [("test-jpn", 1)], {"test-jpn": base})
        assert rc == 0

        pack = _load_pack(tmp_path)
        assert pack["pack_version"] == 1

    def test_pack_version_bump(self, tmp_path: pathlib.Path) -> None:
        """Second build increments pack_version."""
        base = _load_example("komorebi-jpn.json")
        base["id"] = "test-jpn"
        base["word"] = "test"
        base["transliteration"] = "test"

        # First build
        rc1 = _run_build_pack(tmp_path, [("test-jpn", 1)], {"test-jpn": base})
        assert rc1 == 0

        # Second build (same word, new day)
        rc2 = _run_build_pack(tmp_path, [("test-jpn", 2)], {"test-jpn": base})
        assert rc2 == 0

        pack = _load_pack(tmp_path)
        assert pack["pack_version"] == 2


class TestBuildPackDraft:
    """Draft/non-approved word rejection tests."""

    def test_draft_word_fails_without_allow_missing(self, tmp_path: pathlib.Path) -> None:
        """A draft word should cause failure without --allow-missing."""
        base = _load_example("komorebi-jpn.json")
        base["id"] = "draft-jpn"
        base["word"] = "draft"
        base["transliteration"] = "draft"

        base["review"]["status"] = "draft"
        rc = _run_build_pack(
            tmp_path,
            [("draft-jpn", 1)],
            {"draft-jpn": base},
            allow_missing=False,
        )
        assert rc == 1

    def test_draft_word_skipped_with_allow_missing(self, tmp_path: pathlib.Path) -> None:
        """A draft word should be skipped with --allow-missing."""
        base = _load_example("komorebi-jpn.json")
        base["id"] = "approved-jpn"
        base["word"] = "approved"
        base["transliteration"] = "approved"

        draft = copy.deepcopy(base)
        draft["id"] = "draft-jpn"
        draft["word"] = "draft"
        draft["transliteration"] = "draft"
        draft["review"]["status"] = "draft"

        # Two words in list, one draft
        wordlist = [("approved-jpn", 1), ("draft-jpn", 2)]
        words = {"approved-jpn": base, "draft-jpn": draft}

        rc = _run_build_pack(
            tmp_path,
            wordlist,
            words,
            allow_missing=True,
        )
        assert rc == 0

        pack = _load_pack(tmp_path)
        assert pack["schedule"] == ["approved-jpn", "draft-jpn"]
        assert len(pack["words"]) == 1
        assert pack["words"][0]["id"] == "approved-jpn"
