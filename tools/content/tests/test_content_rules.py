"""Tests for the content rules (#150) and where each tool applies them. No network, no model."""
from __future__ import annotations

import copy
import csv
import json
import pathlib
import re
import subprocess
import sys
from unittest.mock import patch

import jsonschema
import pytest

ROOT = pathlib.Path(__file__).resolve().parents[3]
TOOLS = ROOT / "tools" / "content"
sys.path.insert(0, str(TOOLS))
import build_pack  # noqa: E402
import content_rules as rules  # noqa: E402
import draft  # noqa: E402
import factcheck  # noqa: E402

SCHEMA = json.loads((ROOT / "content/schema/word.schema.json").read_text(encoding="utf-8"))
EXAMPLE = json.loads((ROOT / "content/schema/examples/komorebi-jpn.json").read_text(encoding="utf-8"))

HYGGE_SOURCE = (
    "From Old Danish hyggiæ (“to think”), from Old Norse hyggja (“to think”), from Proto-Germanic *hugjaną "
    "(“to think, reconsider”).\nThe modern meaning has been taken over from Norwegian in the 19th century."
)


def stage(language: str, form: str, note: str = "", era: str = "unknown") -> dict:
    return {"form": form, "language": language, "era": era, "note": note}


def word(name: str, language: str, stages: list[dict], speakers: str = "about 5 million", flags=()) -> dict:
    """A schema-valid word with the given etymology."""
    w = copy.deepcopy(EXAMPLE)
    w.update(id="test-xxx", word=name, transliteration=name)
    w["language"].update(name=language, speakers_approx=speakers)
    w["etymology"] = [{"stage": n, **s} for n, s in enumerate(stages, 1)]
    w["review"].update(status="draft", flags=list(flags))
    return w


def raw(etymology: str = "") -> dict:
    return {"wiktionary": {"etymology": etymology}}


def hygge() -> dict:
    return word("hygge", "Danish", [
        stage("Old Danish", "hyggiæ"), stage("Old Norse", "hyggja"),
        stage("Proto-Germanic", "*hugjaną"), stage("Danish", "hygge", era="19th century"),
    ])


def languages(w: dict) -> list[str]:
    return [e["language"] for e in w["etymology"]]


def validate(tmp_path: pathlib.Path, w: dict) -> subprocess.CompletedProcess[str]:
    path = tmp_path / f"{w['id']}.json"
    path.write_text(json.dumps(w, ensure_ascii=False), encoding="utf-8")
    return subprocess.run([sys.executable, str(TOOLS / "validate.py"), str(path)], capture_output=True, text=True)


# ── 1. Order ────────────────────────────────────────────────────────────────

HYGGE_ORDER = ["Proto-Germanic", "Old Norse", "Old Danish", "Danish"]


@pytest.mark.parametrize("source", [HYGGE_SOURCE, ""], ids=["from the source chain", "from the languages alone"])
def test_hygge_is_oldest_first_and_verified(source):
    w = rules.normalize_word(hygge(), raw(source))
    assert languages(w) == HYGGE_ORDER
    assert [e["stage"] for e in w["etymology"]] == [1, 2, 3, 4]
    assert w["review"]["flags"] == [rules.ORDER_VERIFIED]


def test_normalizing_twice_changes_nothing():
    once = rules.normalize_word(hygge(), raw(HYGGE_SOURCE))
    assert rules.normalize_word(copy.deepcopy(once), raw(HYGGE_SOURCE)) == once


def test_chain_of_unrelated_languages_is_reversed_and_the_modern_word_added():
    w = word("wahala", "Nigerian Pidgin", [stage("Yoruba", "wàhálà"), stage("Arabic", "وَهْلَة (wahla)")])
    rules.normalize_word(w, raw("From Yoruba wàhálà, from Hausa wàhalā̀, from Arabic وَهْلَة (wahla, “fright, terror”)."))
    assert [(e["language"], e["form"]) for e in w["etymology"]] == [
        ("Arabic", "وَهْلَة (wahla)"), ("Yoruba", "wàhálà"), ("Nigerian Pidgin", "wahala"),
    ]
    assert rules.ORDER_VERIFIED in w["review"]["flags"]


@pytest.mark.parametrize("source", [
    "Perhaps from Yoruba a, from Arabic b.",
    "From Yoruba a or from Arabic b.",
    "From Yoruba a. Alternatively, from Arabic b.",
    "From Yoruba a + Arabic b.",
    "Cognate with Yoruba a, from Arabic b.",
    "",
])
def test_a_source_that_is_not_one_plain_chain_verifies_nothing(source):
    w = word("x", "Hausa", [stage("Yoruba", "a"), stage("Arabic", "b")])
    rules.normalize_word(w, raw(source))
    assert languages(w) == ["Yoruba", "Arabic"]
    assert w["review"]["flags"] == []


def test_a_stage_missing_from_the_chain_verifies_nothing():
    w = word("x", "Hausa", [stage("Yoruba", "a"), stage("Kanuri", "c")])
    rules.normalize_word(w, raw("From Yoruba a, from Arabic b."))
    assert w["review"]["flags"] == []


def test_commas_and_from_inside_brackets_do_not_split_the_chain():
    assert rules.source_chain("From A x (“this, from that”), ultimately from B y. Compare C z, from D q.") == [
        "A x (“this, from that”)", "B y",
    ]


def test_compound_parts_are_not_a_history():
    w = word("dat nuoc", "Vietnamese", [stage("Vietnamese", "đất"), stage("Vietnamese", "nước")])
    rules.normalize_word(w, raw("From đất (“land”) +‎ nước (“water”)."))
    assert w["review"]["flags"] == []
    assert len(w["etymology"]) == 2


@pytest.mark.parametrize("older, younger", [
    ("Old Norse", "Danish"), ("Proto-Slavic", "Russian"), ("Old Javanese", "Javanese"), ("Middle Dutch", "Afrikaans"),
    ("Proto-Austronesian", "Hawaiian"), ("Classical Persian", "Persian"),
])
def test_earlier_stage_of_the_same_language_line(older, younger):
    assert rules.language_precedes(older, younger)
    assert not rules.language_precedes(younger, older)


@pytest.mark.parametrize("a, b", [
    ("Latin", "Proto-Germanic"), ("Old Norse", "Old Danish dialect"), ("Arabic", "Hausa"),
    ("Medieval Latin", "Latin"), ("Classical Mongolian", "Middle Mongolian"), ("Dutch", "Dutch"),
])
def test_other_pairs_prove_nothing(a, b):
    assert not rules.language_precedes(a, b)
    assert not rules.language_precedes(b, a)


def test_era_spans():
    assert rules.era_span("19th century") == (1801, 1900)
    assert rules.era_span("circa 2nd century BCE") == (-200, -101)
    assert rules.era_span("1960s") == (1960, 1969)
    assert rules.era_span("1637") == (1637, 1637)
    assert rules.era_span("Edo period") is None
    assert rules.era_span("unknown") is None


def test_validate_rejects_the_wrong_hygge_order(tmp_path):
    result = validate(tmp_path, hygge())
    assert result.returncode == 1
    assert "etymology order is wrong: Old Norse hyggja is older than Old Danish hyggiæ" in result.stdout


def test_validate_rejects_a_modern_word_that_is_not_last(tmp_path):
    w = word("flâner", "French", [stage("French", "flâner"), stage("Norman", "flanner")])
    result = validate(tmp_path, w)
    assert result.returncode == 1
    assert "is not the last stage" in result.stdout


def test_validate_rejects_eras_that_run_backwards(tmp_path):
    w = word("x", "Hausa", [stage("Yoruba", "a", era="19th century"), stage("Kanuri", "b", era="1637")])
    result = validate(tmp_path, w)
    assert result.returncode == 1
    assert "etymology order is wrong" in result.stdout


def test_a_verified_flag_does_not_hide_a_wrong_order(tmp_path):
    w = hygge()
    w["review"]["flags"] = [rules.ORDER_VERIFIED]
    assert validate(tmp_path, w).returncode == 1


def test_validate_warns_when_it_cannot_tell(tmp_path):
    w = word("x", "Hausa", [stage("Yoruba", "a"), stage("Arabic", "b")])
    result = validate(tmp_path, w)
    assert result.returncode == 0
    assert "WARN" in result.stdout and "order not verified" in result.stdout
    w["review"]["flags"] = [rules.ORDER_VERIFIED]
    assert "WARN" not in validate(tmp_path, w).stdout


def test_validate_accepts_the_right_hygge_order(tmp_path):
    result = validate(tmp_path, rules.normalize_word(hygge(), raw(HYGGE_SOURCE)))
    assert result.returncode == 0, result.stdout
    assert "WARN" not in result.stdout


def test_a_reviewers_flag_is_kept_only_for_the_order_they_saw():
    kept = word("x", "Hausa", [stage("Yoruba", "a"), stage("Arabic", "b")], flags=[rules.ORDER_VERIFIED])
    assert rules.normalize_word(kept, raw())["review"]["flags"] == [rules.ORDER_VERIFIED]
    moved = word("x", "Hausa", [stage("Hausa", "x"), stage("Yoruba", "a"), stage("Arabic", "b")],
                 flags=[rules.ORDER_VERIFIED])
    assert rules.normalize_word(moved, raw())["review"]["flags"] == []


# ── 2. Speakers ─────────────────────────────────────────────────────────────


@pytest.mark.parametrize("text, expected", [
    ("about 125 million", "about 125 million"),
    ("approximately 267 million native speakers", "about 267 million"),
    ("more than 41.7 million", "over 41.7 million"),
    ("as many as 380 million", "up to 380 million"),
    ("350,000–450,000", "350,000–450,000"),
    ("68 to 85 million", "68–85 million"),
    ("about 1,520 to ~2,100", "about 1,520–2,100"),
    ("about 10000", "about 10,000"),
    ("about 3.7million", "about 3.7 million"),
    ("100M", "100 million"),
    ("about 31 million native (40 million in total)", "about 31 million"),
    ("over 242 million native speakers and another 43 million as second language speakers", "over 242 million"),
    ("about 7,140, 4% of ethnic population", "about 7,140"),
    ("majority of the population in Finland", "unknown"),
    ("around 90% of the population in Norway", "unknown"),
    ("96 percent of Sierra Leone's population", "unknown"),
    ("about 4.1 million in South Africa", "unknown"),
    ("37,570 self-reported as mother tongue in Canada (2016 census)", "unknown"),
    ("critically endangered; by 2008, only two native speakers remained", "unknown"),
    ("about 1", "unknown"),
    ("extinct", "unknown"),
    ("", "unknown"),
    (None, "unknown"),
    (5, "unknown"),
])
def test_speakers_are_a_count_or_unknown(text, expected):
    result = rules.normalize_speakers(text)
    assert result == expected
    assert rules.SPEAKERS_PATTERN.match(result)
    assert rules.normalize_speakers(result) == result


def test_schema_and_rules_use_the_same_speakers_pattern():
    schema_pattern = SCHEMA["properties"]["language"]["properties"]["speakers_approx"]["pattern"]
    assert schema_pattern == rules.SPEAKERS_PATTERN.pattern


@pytest.mark.parametrize("bad", ["majority of the population in Finland", "", "about 300 million native"])
def test_validate_and_schema_reject_prose_speakers(tmp_path, bad):
    w = word("x", "Finnish", [stage("Finnish", "x")], speakers=bad)
    result = validate(tmp_path, w)
    assert result.returncode == 1
    assert "speakers_approx is not a number" in result.stdout
    assert list(jsonschema.Draft202012Validator(SCHEMA).iter_errors(w))


def test_unknown_speakers_is_valid_and_not_sent_to_the_fact_checker(tmp_path):
    w = word("x", "Finnish", [stage("Finnish", "x")], speakers="unknown")
    assert validate(tmp_path, w).returncode == 0
    assert "language.speakers_approx" not in [field for _, field, _ in factcheck._split_claims(w)]


# ── 3. Scripts ──────────────────────────────────────────────────────────────


@pytest.mark.parametrize("text, source, expected", [
    ("*𑀅𑀟𑁆𑀟𑁆- (*aḍḍ-)", "", "*aḍḍ-"),
    ("*𑀅𑀟𑁆𑀟𑁆-", "from Ashokan Prakrit *𑀅𑀟𑁆𑀟𑁆- (*aḍḍ-, “to obstruct, stop”)", "*aḍḍ-"),
    ("Sauraseni Prakrit 𑀫𑁂𑀮𑀕 (melaga)", "", "Sauraseni Prakrit melaga"),
    ("𑂍𑂱𑂞𑂰𑂥", "", ""),  # Kaithi without a transliteration
    ("मेलक (melaka)", "", "मेलक (melaka)"),
    ("木 + 漏れ + 日", "", "木 + 漏れ + 日"),
    ("*kʷʰə₁-", "", "*kʷʰə₁-"),
])
def test_rare_scripts_become_transliterations(text, source, expected):
    assert rules.transliterate_rare(text, "x", source) == expected


def test_the_words_own_script_is_allowed():
    assert rules.unsafe_chars("ⴰⵎⴰⵏ", "x")
    assert not rules.unsafe_chars("ⴰⵎⴰⵏ", "ⴰⵎⴰⵏ")


def test_a_stage_without_a_renderable_form_is_dropped_and_stages_renumbered():
    w = word("x", "Hindi", [stage("Old Awadhi", "𑂍𑂱"), stage("Hindi", "किताब", note="From 𑂍𑂱 (ki).")])
    rules.normalize_word(w, raw())
    assert [(e["stage"], e["form"], e["note"]) for e in w["etymology"]] == [(1, "किताब", "From ki.")]


@pytest.mark.parametrize("field", ["form", "note"])
def test_validate_flags_rare_scripts(tmp_path, field):
    s = stage("Old Awadhi", "ki")
    s[field] = "\U0001108D"
    result = validate(tmp_path, word("x", "Hindi", [s]))
    assert result.returncode == 1
    assert f"stage 1 {field} has a script Android may not render: U+1108D" in result.stdout


def test_safe_blocks_are_ordered_ranges_below_the_astral_planes():
    assert all(a <= b <= 0xFFFF for a, b in rules.SAFE_BLOCKS)


# ── 4. Notes ────────────────────────────────────────────────────────────────


def test_repeated_notes_are_blanked_after_the_first():
    w = word("x", "Dutch", [
        stage("Dutch", "uit", note="From uit (“out”) + waaien."), stage("Dutch", "waaien", note="from uit (out) + waaien"),
        stage("Dutch", "c", note="Other."), stage("Dutch", "d"),  stage("Dutch", "e"),
    ])
    rules.normalize_word(w, raw())
    assert [e["note"] for e in w["etymology"]] == ["From uit (“out”) + waaien.", "", "Other.", "", ""]


def test_validate_flags_repeated_notes_but_not_empty_ones(tmp_path):
    w = word("x", "Dutch", [stage("Dutch", "a", note="Same."), stage("Dutch", "b"), stage("Dutch", "c")])
    assert validate(tmp_path, w).returncode == 0
    w["etymology"][2]["note"] = "same"
    result = validate(tmp_path, w)
    assert result.returncode == 1
    assert "stage 3 repeats the note of stage 1" in result.stdout


# ── 5. Eras ─────────────────────────────────────────────────────────────────


@pytest.mark.parametrize("note, source, expected", [
    ("Attested in writing from 1527. From Old Swedish fikia.", "Attested in writing from 1527.", "1527"),
    ("First recorded in the 16th century.", "First recorded in the 16th century.", "16th century"),
    ("Attested in writing from 1527.", "No date here.", "unknown"),
    ("This sense is attested in writing from 1910.", "This sense is attested in writing from 1910.", "unknown"),
    ("The fare in the 1980s.", "The fare in the 1980s.", "unknown"),
    ("Borrowed from Dutch, the fare in the 1980s.", "the fare in the 1980s", "unknown"),
    ("Attested in 1527, and again in 1637.", "Attested in 1527, and again in 1637.", "unknown"),
])
def test_eras_come_only_from_a_dated_note_the_source_confirms(note, source, expected):
    w = word("x", "Swedish", [stage("Old Swedish", "fikia", note=note)])
    assert rules.normalize_word(w, raw(source))["etymology"][0]["era"] == expected


def test_a_known_era_is_never_replaced():
    w = word("x", "Swedish", [stage("Old Swedish", "f", note="Attested in 1527.", era="Vasa era")])
    assert rules.normalize_word(w, raw("Attested in 1527."))["etymology"][0]["era"] == "Vasa era"


# ── Where the tools apply the rules ─────────────────────────────────────────


def test_malformed_etymology_is_left_for_the_schema_check():
    for broken in (None, "text", [], [{"form": "x"}], ["x"]):
        w = word("x", "Danish", [])
        w["etymology"] = broken
        assert rules.normalize_word(w, raw())["etymology"] == broken
        assert rules.problems(w) == [] and rules.warnings(w) == []


ROW = {
    "id": "test-xxx", "word": "hygge", "transliteration": "hygge", "iso639_3": "dan", "country_iso2": "DK",
    "continent": "Europe", "category": "social", "language": "Danish",
}


def test_draft_applies_the_rules_to_model_output():
    w = hygge()
    w["language"]["speakers_approx"] = "majority of the population in Denmark"
    w = draft.force_fields(w, raw(HYGGE_SOURCE), ROW)
    assert languages(w) == HYGGE_ORDER
    assert w["language"]["speakers_approx"] == "unknown"
    assert w["review"]["flags"] == [rules.ORDER_VERIFIED]


def test_draft_reports_rule_breaches_to_the_retry():
    assert any("etymology order is wrong" in e for e in draft.validate_word(hygge(), SCHEMA))


def test_prompt_asks_for_oldest_first_and_numeric_speakers():
    assert "oldest stage first" in draft.SYSTEM_PROMPT
    assert "speakers_approx: a number" in draft.SYSTEM_PROMPT


def test_renormalize_fixes_existing_words_without_a_model(tmp_path):
    for folder in ("raw", "out"):
        (tmp_path / folder).mkdir()
    old = hygge()
    old["review"]["status"] = "approved"
    out = tmp_path / "out" / "test-xxx.json"
    out.write_text(json.dumps(old), encoding="utf-8")
    (tmp_path / "raw" / "test-xxx.json").write_text(json.dumps(raw(HYGGE_SOURCE)), encoding="utf-8")
    wordlist = tmp_path / "wordlist.csv"
    with open(wordlist, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=list(ROW))
        writer.writeheader()
        writer.writerow(ROW)
        writer.writerow({**ROW, "id": "not-drafted"})
    args = ["--wordlist", str(wordlist), "--raw", str(tmp_path / "raw"), "--out", str(tmp_path / "out"), "--renormalize"]
    with patch.object(draft, "post_json", side_effect=AssertionError("no model calls")):
        assert draft.main(args) == 0
        fixed = json.loads(out.read_text(encoding="utf-8"))
        assert languages(fixed) == HYGGE_ORDER
        assert fixed["review"]["status"] == "draft"
        fixed["review"]["status"] = "approved"
        out.write_text(json.dumps(fixed), encoding="utf-8")
        assert draft.main(args) == 0
    assert json.loads(out.read_text(encoding="utf-8"))["review"]["status"] == "approved"


@pytest.mark.parametrize("verdict, status", [("supported", "checked"), ("unsupported", "draft")])
def test_factcheck_keeps_the_order_flag(tmp_path, verdict, status):
    w = rules.normalize_word(hygge(), raw(HYGGE_SOURCE))
    path = tmp_path / "test-xxx.json"
    path.write_text(json.dumps(w), encoding="utf-8")
    raw_dir = tmp_path / "raw"
    raw_dir.mkdir()
    (raw_dir / "test-xxx.json").write_text(json.dumps(raw(HYGGE_SOURCE)), encoding="utf-8")
    result = {"claims": [{"n": 1, "verdict": verdict, "evidence": ""}]}
    with patch.object(factcheck, "_send_check", return_value=result):
        factcheck._process_word(path, raw_dir, tmp_path / "review", "unused", "m")
    review = json.loads(path.read_text(encoding="utf-8"))["review"]
    assert review["status"] == status
    assert review["flags"][0] == rules.ORDER_VERIFIED
    assert len(review["flags"]) == (1 if verdict == "supported" else 2)


def test_build_pack_refuses_a_wrong_order():
    assert any("etymology order is wrong" in f for f in build_pack.validate_word(hygge(), require_approved=False))


def test_validate_checks_the_words_inside_a_pack(tmp_path):
    pack = json.loads((ROOT / "content/schema/examples/pack.json").read_text(encoding="utf-8"))
    pack["schedule"], pack["words"] = ["test-xxx"], [hygge()]
    path = tmp_path / "pack.json"
    path.write_text(json.dumps(pack), encoding="utf-8")
    result = subprocess.run([sys.executable, str(TOOLS / "validate.py"), str(path)], capture_output=True, text=True)
    assert result.returncode == 1
    assert "word 'test-xxx': etymology order is wrong" in result.stdout


def test_docs_name_the_flag_and_the_empty_value():
    text = (ROOT / "docs/CONTENT_FORMAT.md").read_text(encoding="utf-8")
    assert rules.ORDER_VERIFIED in text
    assert re.search(r"speakers_approx.*`unknown`", text)
