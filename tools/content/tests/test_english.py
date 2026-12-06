"""Tests for the `english` block (tasks 552, 553): which words are used in English, the example rules, the schema
and the validators. No network, no model."""
from __future__ import annotations

import copy
import json
import pathlib
import sys
from unittest.mock import patch

import jsonschema
import pytest

ROOT = pathlib.Path(__file__).resolve().parents[3]
TOOLS = ROOT / "tools" / "content"
sys.path.insert(0, str(TOOLS))
import build_pack  # noqa: E402
import content_rules as rules  # noqa: E402
import english  # noqa: E402

SCHEMA = json.loads((ROOT / "content/schema/word.schema.json").read_text(encoding="utf-8"))
EXAMPLE = json.loads((ROOT / "content/schema/examples/komorebi-jpn.json").read_text(encoding="utf-8"))
CODES = {"ja": "Japanese", "pt": "Portuguese", "ga": "Irish", "sa": "Sanskrit", "la": "Latin", "ka": "Georgian",
         "no": "Norwegian", "enm": "Middle English", "nl": "Dutch", "fr": "French", "da": "Danish"}

JAPANESE = {"name": "Japanese", "iso639_3": "jpn", "family_path": ["Japonic"]}
PORTUGUESE = {"name": "Portuguese", "iso639_3": "por", "family_path": ["Indo-European", "Italic", "Romance"]}
GEORGIAN = {"name": "Georgian", "iso639_3": "kat", "family_path": ["Kartvelian"]}


def page(*sections: str) -> str:
    return "\n".join(sections)


ENGLISH_TSUNAMI = "==English==\n===Etymology===\n{{bor+|en|ja|津波|tr=tsunami}}.\n===Noun===\n# A tidal wave.\n"
JAPANESE_TSUNAMI = "==Japanese==\n===Noun===\n# tsunami\n"
SUPRA = (
    "==English==\n===Etymology 1===\n{{ety|en|:bor|la:suprā}}\n====Adverb====\n# Above.\n#: {{ux|en|See supra.}}\n"
    "===Etymology 2===\nFrom {{bor|en|ka|სუფრა}}.\n====Noun====\n# A traditional Georgian feast.\n"
)


def test_english_section_is_cut_at_the_next_language():
    section = english.english_section(page(ENGLISH_TSUNAMI, JAPANESE_TSUNAMI))
    assert "tidal wave" in section and "Japanese==" not in section
    assert english.english_section(JAPANESE_TSUNAMI) is None


@pytest.mark.parametrize(
    "section, language, forms",
    [
        ("{{bor+|en|ja|津波}}", JAPANESE, ()),
        ("{{ety|en|:bor|pt:saudade|text=+|tree=1}}", PORTUGUESE, ()),
        ("{{etymon|en|:bor|pt-BR:moqueca|tree=1}}", PORTUGUESE, ()),
        ("{{ety|en|:bor|pt:matatu<ref:{{R:OED Online|id=1}}>|tree=1}}", PORTUGUESE, ()),
        ("{{bor+|en|it,ca,pt,mt|festa}}", PORTUGUESE, ()),
        ("Variant of {{m|en|crack}}, respelled after {{m+|ga|craic}}.", {"name": "Irish", "iso639_3": "gle"}, ("craic",)),
        ("{{lbor|en|sa|नमस्ते}}", {"name": "Hindi", "iso639_3": "hin"}, ("नमस्ते", "namaste")),
        ("# [[pilaf]], in [[Uzbek]] [[cuisine]]", {"name": "Uzbek", "iso639_3": "uzb"}, ()),
        ("{{der|en|no|dugnad}}", {"name": "Norwegian Bokmål", "iso639_3": "nob"}, ()),
        ("{{unk|en}}", {"name": "English", "iso639_3": "eng"}, ()),
    ],
)
def test_related_english_sections(section, language, forms):
    assert english.related(section, language, CODES, forms)


@pytest.mark.parametrize(
    "section, language, forms",
    [
        # English "may", inherited from Middle English, is not Tigrinya ˈmay.
        ("From {{inh|en|enm|may}}.", {"name": "Tigrinya", "iso639_3": "tir"}, ("may",)),
        # A translation table entry with the same spelling in another language.
        ("{{t+|nl|kanji}}", {"name": "Tamil", "iso639_3": "tam"}, ("kanji",)),
        # The same Latin spelling borrowed from a different language.
        ("{{bor+|en|ms|padi}}", {"name": "Krio", "iso639_3": "kri"}, ("padi",)),
        ("{{cog|am|ክራር}}", {"name": "Amharic", "iso639_3": "amh"}, ("ክራር",)),
        # A word wrongly labelled English in its name, but not in its code.
        ("{{bor+|en|pt|inhame}}", {"name": "English", "iso639_3": "wol"}, ("yam",)),
    ],
)
def test_unrelated_english_sections(section, language, forms):
    assert not english.related(section, language, CODES, forms)


def test_related_part_keeps_only_the_related_etymology():
    part = english.related_part(english.english_section(SUPRA), GEORGIAN, CODES)
    assert "Georgian feast" in part and "Above." not in part
    assert english.related_part(english.english_section(SUPRA), JAPANESE, CODES) is None


def test_form_of_entries_are_judged_by_their_main_entry():
    pages = {
        "flâneur": {"revid": 1, "wikitext": "==English==\n===Noun===\n# {{alt form|en|flaneur}}.\n"},
        "flaneur": {"revid": 2, "wikitext": "==English==\n===Etymology===\nFrom {{uder|en|fr|flâneur}}.\n# An idler.\n"},
    }
    word = {"id": "flaneur-fra", "word": "flâneur", "transliteration": "flâneur",
            "language": {"name": "French", "iso639_3": "fra", "family_path": ["Romance"]}}
    found, rejected = english.find_english([word], pages, CODES)
    assert found["flaneur-fra"]["word"] == "flâneur"
    assert found["flaneur-fra"]["url"] == "https://en.wiktionary.org/wiki/fl%C3%A2neur#English"
    assert rejected == {}


def test_find_english_prefers_the_word_then_its_transliteration_and_reports_rejects():
    pages = {"tsunami": {"revid": 7, "wikitext": page(ENGLISH_TSUNAMI, JAPANESE_TSUNAMI)},
             "mo": {"revid": 8, "wikitext": "==English==\n===Etymology===\nFrom {{inh|en|enm|mo}}.\n# More.\n"}}
    tsunami = {"id": "tsunami-jpn", "word": "津波", "transliteration": "tsunami", "language": JAPANESE}
    mo = {"id": "mo-mya", "word": "မိုး", "transliteration": "mo",
          "language": {"name": "Burmese", "iso639_3": "mya", "family_path": ["Sino-Tibetan"]}}
    found, rejected = english.find_english([tsunami, mo], pages, CODES)
    assert found["tsunami-jpn"]["word"] == "tsunami" and found["tsunami-jpn"]["revid"] == 7
    assert "mo-mya" not in found and rejected == {"mo-mya": ["mo"]}


def test_candidate_titles_skip_non_latin_scripts():
    assert english.candidate_titles({"word": "木漏れ日", "transliteration": "Komorebi"}) == ["Komorebi", "komorebi"]
    assert english.candidate_titles({"word": "saudade", "transliteration": "saudade"}) == ["saudade"]


def test_usage_example_only_from_a_one_sense_entry():
    one = "===Noun===\n# A fermented tea.\n#: {{ux|en|We drank '''lahpet''' after lunch}}\n#* {{quote-book|en|passage=x}}\n"
    assert english.usage_example(one, "lahpet") == "We drank lahpet after lunch."
    two = "# Music.\n# Stuff.\n#: {{ux|en|What is all this '''jazz''' lying around?}}\n"
    assert english.usage_example(two, "jazz") is None
    # Book quotations are never copied.
    assert english.usage_example("# A tea.\n#* {{quote-book|en|passage=The '''lahpet''' was good.}}\n", "lahpet") is None


@pytest.mark.parametrize(
    "sentence, problem",
    [
        ("We sat in the warm hygge of the kitchen.", None),
        ("Two tsunamis reached the bay that week.", None),
        ("The sushi was good.", "does not use"),
        ("Why go?Sommer.", "more than one sentence"),
        ("we sat in the hygge", "not one sentence"),
        ("See [[hygge]] for more.", "markup"),
        ("A hygge evening. " * 12, "longer than"),
        ("The rehygge was odd.", "does not use"),
    ],
)
def test_sentence_problems(sentence, problem):
    found = rules.sentence_problems(sentence.strip(), "hygge" if "tsunami" not in sentence else "tsunami")
    if problem is None:
        assert found == []
    else:
        assert any(problem in p for p in found), found


def english_word(**block) -> dict:
    w = copy.deepcopy(EXAMPLE)
    w["english"] = {"word": "komorebi", "url": "https://en.wiktionary.org/wiki/komorebi#English", "revid": 1,
                    "example": "We ate lunch on a bench in the komorebi.", "example_from": "written", **block}
    return w


def test_schema_accepts_the_block_and_its_absence():
    jsonschema.validate(english_word(), SCHEMA)
    jsonschema.validate(copy.deepcopy(EXAMPLE), SCHEMA)
    with pytest.raises(jsonschema.ValidationError):
        jsonschema.validate(english_word(example_from="model"), SCHEMA)
    with pytest.raises(jsonschema.ValidationError):
        jsonschema.validate(english_word(url="https://en.wikipedia.org/wiki/Komorebi"), SCHEMA)
    w = english_word()
    del w["english"]["revid"]
    with pytest.raises(jsonschema.ValidationError):
        jsonschema.validate(w, SCHEMA)


def test_validators_fail_an_example_without_the_word():
    assert rules.problems(english_word()) == []
    bad = english_word(example="We ate lunch on a bench in the shade.")
    assert any("does not use 'komorebi'" in p for p in rules.problems(bad))
    assert any("does not use 'komorebi'" in p for p in build_pack.validate_word(bad, require_approved=True))


def test_draft_writes_the_block_and_removes_it_when_the_word_has_no_english(tmp_path):
    words = tmp_path / "words"
    words.mkdir()
    w = copy.deepcopy(EXAMPLE)
    (words / "komorebi-jpn.json").write_text(json.dumps(w), encoding="utf-8")
    stale = english_word()
    stale["id"] = "other-xxx"
    (words / "other-xxx.json").write_text(json.dumps(stale), encoding="utf-8")
    cache = tmp_path / "cache.json"
    cache.write_text(json.dumps({"komorebi-jpn": {"word": "komorebi", "revid": 5, "section": "# Sunlight.\n",
                                                  "url": "https://en.wiktionary.org/wiki/komorebi#English"}}))
    with patch.object(english, "draft_sentence", return_value="Komorebi danced across the picnic blanket."):
        assert english.main(["draft", "--cache", str(cache), "--words", str(words)]) == 0
    written = json.loads((words / "komorebi-jpn.json").read_text(encoding="utf-8"))
    assert written["english"] == {"word": "komorebi", "url": "https://en.wiktionary.org/wiki/komorebi#English",
                                  "revid": 5, "example": "Komorebi danced across the picnic blanket.",
                                  "example_from": f"draft:{english.MODEL}"}
    assert "english" not in json.loads((words / "other-xxx.json").read_text(encoding="utf-8"))
    jsonschema.validate(written, SCHEMA)
