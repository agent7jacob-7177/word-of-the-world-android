"""Tests for tools/content/validate.py.

Uses tmp_path copies of content/schema/examples/komorebi-jpn.json to cover:
- valid file passes
- each custom check fails with a clear reason
- directory input
- pack input
"""

import copy
import json
import pathlib
import subprocess
import sys

import pytest

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent.parent
EXAMPLES_DIR = ROOT / "content" / "schema" / "examples"
VALIDATE = ROOT / "tools" / "content" / "validate.py"


def _load_example(name: str) -> dict:
    return json.loads((EXAMPLES_DIR / name).read_text(encoding="utf-8"))


def _run_validate(paths: list[str], require_approved: bool = False) -> subprocess.CompletedProcess[str]:
    cmd = [sys.executable, str(VALIDATE)]
    if require_approved:
        cmd.append("--require-approved")
    cmd.extend(paths)
    return subprocess.run(cmd, capture_output=True, text=True, cwd=str(ROOT))


def _write_json(tmp_path: pathlib.Path, name: str, data: dict) -> str:
    p = tmp_path / name
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    return str(p)


def _assert_stdout_contains(result: subprocess.CompletedProcess[str], substring: str) -> None:
    """Helper to assert a substring appears in stdout."""
    assert substring in result.stdout, f"Expected '{substring}' in stdout:\n{result.stdout}"


# ── Positive: valid file passes ──────────────────────────────────────

def test_valid_word_passes(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path])
    assert result.returncode == 0, result.stderr


def test_valid_pack_passes(tmp_path: pathlib.Path) -> None:
    data = _load_example("pack.json")
    path = _write_json(tmp_path, "pack.json", data)
    result = _run_validate([path])
    assert result.returncode == 0, result.stdout


# ── Negative: filename mismatch ──────────────────────────────────────

def test_filename_mismatch(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    path = _write_json(tmp_path, "wrong-name.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "filename mismatch")


# ── Negative: facts source_url not in sources ────────────────────────

def test_fact_url_not_in_sources(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    data["facts"][0]["source_url"] = "https://unknown.example.com/fact"
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "source_url not in sources")


# ── Negative: region country_iso2 not uppercase ──────────────────────

def test_region_iso_not_uppercase(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    data["regions"][0]["country_iso2"] = "jp"
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "not uppercase")


# ── Negative: etymology stage not starting at 1 ──────────────────────

def test_etymology_stage_not_starting_at_1(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    data["etymology"][0]["stage"] = 2
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "does not start at 1")


# ── Negative: etymology stages not strictly ascending ────────────────

def test_etymology_not_strictly_ascending(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    data["etymology"].append({
        "stage": 1,
        "form": "test",
        "language": "test",
        "era": "test",
        "note": "test"
    })
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "not strictly ascending")


# ── Negative: duplicate id across files ──────────────────────────────

def test_duplicate_id(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    path1 = _write_json(tmp_path, "komorebi-jpn.json", data)
    path2 = _write_json(tmp_path, "other-jpn.json", data)
    result = _run_validate([path1, path2])
    assert result.returncode == 1
    _assert_stdout_contains(result, "duplicate id")


# ── Negative: --require-approved with non-approved status ────────────

def test_require_approved_fails(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    data["review"]["status"] = "draft"
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path], require_approved=True)
    assert result.returncode == 1
    _assert_stdout_contains(result, "review.status")


# ── Negative: --require-approved passes for approved ─────────────────

def test_require_approved_passes_approved(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    path = _write_json(tmp_path, "komorebi-jpn.json", data)
    result = _run_validate([path], require_approved=True)
    assert result.returncode == 0, result.stderr


# ── Negative: pack schedule mismatch ─────────────────────────────────

def test_pack_schedule_missing_word(tmp_path: pathlib.Path) -> None:
    data = _load_example("pack.json")
    data["schedule"].append("nonexistent-jpn")
    path = _write_json(tmp_path, "pack.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "has no matching word")


def test_pack_word_not_in_schedule(tmp_path: pathlib.Path) -> None:
    data = _load_example("pack.json")
    # Remove "komorebi-jpn" from schedule but keep it in words
    data["schedule"] = []
    path = _write_json(tmp_path, "pack.json", data)
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "not in schedule")


# ── Directory input ──────────────────────────────────────────────────

def test_directory_input_passes(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    subdir = tmp_path / "words"
    subdir.mkdir()
    path = _write_json(subdir, "komorebi-jpn.json", data)
    result = _run_validate([str(tmp_path)])
    assert result.returncode == 0, result.stderr


def test_directory_input_fails(tmp_path: pathlib.Path) -> None:
    data = _load_example("komorebi-jpn.json")
    data["review"]["status"] = "draft"
    subdir = tmp_path / "words"
    subdir.mkdir()
    _write_json(subdir, "komorebi-jpn.json", data)
    result = _run_validate([str(tmp_path)], require_approved=True)
    assert result.returncode == 1
    _assert_stdout_contains(result, "review.status")


# ── Pack --require-approved ──────────────────────────────────────────

def test_pack_require_approved_fails(tmp_path: pathlib.Path) -> None:
    data = _load_example("pack.json")
    data["words"][0]["review"]["status"] = "draft"
    path = _write_json(tmp_path, "pack.json", data)
    result = _run_validate([path], require_approved=True)
    assert result.returncode == 1
    _assert_stdout_contains(result, "review.status")


# ── Audio clips (optional `audio` field) ──────────────────────────────

AUDIO = {
    "file": "audio/komorebi-jpn.ogg",
    "source_url": "https://commons.wikimedia.org/wiki/File:Ja-komorebi.ogg",
    "author": "Example Speaker",
    "licence": "CC BY-SA 4.0",
    "licence_url": "https://creativecommons.org/licenses/by-sa/4.0/",
    "modified": True,
}


def _pack_with_audio(audio: dict) -> dict:
    data = _load_example("pack.json")
    data["words"][0]["audio"] = audio
    return data


def test_pack_with_credited_clip_passes(tmp_path: pathlib.Path) -> None:
    path = _write_json(tmp_path, "pack.json", _pack_with_audio(dict(AUDIO)))
    result = _run_validate([path])
    assert result.returncode == 0, result.stdout


@pytest.mark.parametrize("field", ["author", "licence", "source_url", "licence_url"])
def test_pack_clip_without_credit_fails(tmp_path: pathlib.Path, field: str) -> None:
    missing = {k: v for k, v in AUDIO.items() if k != field}
    path = _write_json(tmp_path, "pack.json", _pack_with_audio(missing))
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, f"audio: clip has no {field}")


def test_pack_clip_with_blank_author_fails(tmp_path: pathlib.Path) -> None:
    path = _write_json(tmp_path, "pack.json", _pack_with_audio(dict(AUDIO, author="  ")))
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "audio: clip has no author")


def test_clip_with_non_free_licence_fails(tmp_path: pathlib.Path) -> None:
    path = _write_json(tmp_path, "pack.json", _pack_with_audio(dict(AUDIO, licence="CC BY-NC-SA 3.0")))
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "audio.licence not allowed")


def test_clip_file_must_match_word_id(tmp_path: pathlib.Path) -> None:
    path = _write_json(tmp_path, "pack.json", _pack_with_audio(dict(AUDIO, file="audio/other-jpn.ogg")))
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "audio.file is 'audio/other-jpn.ogg'")


def test_bundled_pack_clip_must_exist(tmp_path: pathlib.Path) -> None:
    content = tmp_path / "assets" / "content"
    content.mkdir(parents=True)
    path = _write_json(content, "pack.json", _pack_with_audio(dict(AUDIO)))
    result = _run_validate([path])
    assert result.returncode == 1
    _assert_stdout_contains(result, "audio file missing or empty")

    (tmp_path / "assets" / "audio").mkdir()
    (tmp_path / "assets" / "audio" / "komorebi-jpn.ogg").write_bytes(b"OggS")
    (tmp_path / "assets" / "audio" / "unused-xxx.ogg").write_bytes(b"OggS")
    result = _run_validate([path])
    assert result.returncode == 0, result.stdout
    _assert_stdout_contains(result, "audio file not used by any word: audio/unused-xxx.ogg")
