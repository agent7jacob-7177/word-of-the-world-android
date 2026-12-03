"""Tests for tools/content/audio.py: matching rules, licence order, credits. No network, no ffmpeg."""

import pathlib
import sys

import pytest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent.parent))
import audio  # noqa: E402
import content_rules  # noqa: E402

NNE = {"id": "nne-ibo", "word": "nne", "translit": "nne", "iso": "ibo", "lang": "Igbo",
       "wikt_title": "nne", "wikt_lang": "Igbo"}
FERNWEH = {"id": "fernweh-deu", "word": "Fernweh", "translit": "Fernweh", "iso": "deu", "lang": "German",
           "wikt_title": "Fernweh", "wikt_lang": "German"}


def test_word_entry_reads_wiktionary_title_and_section() -> None:
    word = {"id": "x-yor", "word": "ìbejì", "transliteration": "ibeji",
            "language": {"name": "Yoruba", "iso639_3": "yor"},
            "sources": [{"url": "https://en.wiktionary.org/wiki/ibeji#Yoruba"}]}
    e = audio.word_entry(word)
    assert (e["wikt_title"], e["wikt_lang"], e["iso"]) == ("ibeji", "Yoruba", "yor")


def test_file_lang() -> None:
    assert audio.file_lang("LL-Q188 (deu)-Djknusper-Wanderlust.wav") == ({"deu"}, "lingualibre")
    assert audio.file_lang("De-at-Fernweh.ogg") == ({"de", "at"}, "prefix")
    assert audio.file_lang("Alheri.ogg")[1] == "none"


def test_whole_word_only() -> None:
    assert audio.word_matches("De-at-Fernweh.ogg", FERNWEH)
    assert not audio.word_matches("Fr-parc de la Poudrerie.ogg",
                                  dict(FERNWEH, word="poudrerie", wikt_title="poudrerie", translit="poudrerie"))


def test_lingualibre_name_must_be_speaker_then_word() -> None:
    assert audio.lingualibre_matches("LL-Q33578 (ibo)-Igboanude-nne.wav", NNE, "Speaker: Igboanude\nRecorder: X")
    # The speaker is "Iwuala chisom": the recording is the phrase "Nna nna-nne", not the word.
    assert not audio.lingualibre_matches("LL-Q33578 (ibo)-Iwuala chisom-Nna nna-nne.wav", NNE,
                                         "Speaker: Iwuala chisom\nRecorder: Iwuala chisom")
    # A recorder in brackets after the speaker is allowed.
    assert audio.lingualibre_matches("LL-Q33578 (ibo)-Ada (LinguaLibreBooth)-nne.wav", NNE,
                                     "Speaker: Ada\nRecorder: LinguaLibreBooth")


def test_candidates_rank_licences_and_reject_wrong_language() -> None:
    info = {
        "De-Fernweh.ogg": {"licence": "CC BY-SA 4.0", "artist": "A"},
        "De-at-Fernweh.ogg": {"licence": "Public domain", "artist": "Priwo"},
        "Fr-Fernweh.ogg": {"licence": "CC0", "artist": "B"},
        "Fernweh nc.ogg": {"licence": "CC BY-NC-SA 3.0", "artist": "C"},
    }
    r = {"enwikt_files": [], "native_files": [], "probe": [],
         "commons_hits": ["De-Fernweh.ogg", "Fr-Fernweh.ogg", "De-at-Fernweh.ogg", "Fernweh nc.ogg"]}
    assert audio.candidates(FERNWEH, r, info) == ["De-at-Fernweh.ogg", "De-Fernweh.ogg"]


def test_wiktionary_section_link_counts_without_language_code() -> None:
    hau = {"id": "alheri-hau", "word": "alheri", "translit": "alheri", "iso": "hau", "lang": "Hausa",
           "wikt_title": "alheri", "wikt_lang": "Hausa"}
    info = {"Alheri.ogg": {"licence": "CC BY-SA 4.0", "artist": "K"}}
    linked = {"enwikt_files": ["Alheri.ogg"], "native_files": [], "probe": [], "commons_hits": []}
    searched = {"enwikt_files": [], "native_files": [], "probe": [], "commons_hits": ["Alheri.ogg"]}
    assert audio.candidates(hau, linked, info) == ["Alheri.ogg"]
    assert audio.candidates(hau, searched, info) == []


@pytest.mark.parametrize("artist,name,expected", [
    ("Speaker: MedK1\nRecorder: MedK1", "LL-Q5146 (por)-MedK1-saudade.wav", "MedK1"),
    ("user Equadus (inactive global account)", "Pl-żal.ogg", "Equadus"),
    ("http://navajowotd.com/about", "Nv-chidí.ogg", "navajowotd.com"),
    ("Nhaily Mustapha, Vion Nicolas", "Ar-سوق.ogg", "Nhaily Mustapha, Vion Nicolas"),
])
def test_clean_author(artist: str, name: str, expected: str) -> None:
    assert audio.clean_author(artist, name) == expected


def test_wiki_field_skips_blank_author_and_reads_source() -> None:
    text = ("{{Information\n |source = Audio sample provided by [[Commons:Shtooka|The Shtooka Project]].\n"
            " |author = \n |permission =\n}}")
    assert audio.wiki_field(text, "author") == ""
    assert audio.wiki_field(text, "source") == "The Shtooka Project"


@pytest.mark.parametrize("licence,expected", [
    ("CC0", "https://creativecommons.org/publicdomain/zero/1.0/"),
    ("CC BY-SA 4.0", "https://creativecommons.org/licenses/by-sa/4.0/"),
    ("CC BY 2.0 fr", "https://creativecommons.org/licenses/by/2.0/fr/"),
    ("Public domain", "https://commons.wikimedia.org/wiki/File:X.ogg"),
])
def test_licence_url(licence: str, expected: str) -> None:
    assert audio.licence_url(licence, None, "https://commons.wikimedia.org/wiki/File:X.ogg") == expected


def test_page_url_is_commons_file_page() -> None:
    assert audio.page_url("LL-Q188 (deu)-Djknusper-Wanderlust.wav") == (
        "https://commons.wikimedia.org/wiki/File:LL-Q188_(deu)-Djknusper-Wanderlust.wav")


def test_credit_passes_content_rules() -> None:
    meta = {"licence": "CC BY-SA 4.0", "artist": "Speaker: Jagwar\nRecorder: Jagwar"}
    a = audio.credit(None, "LL-Q7930 (mlg)-Jagwar-volana.wav", meta, "volana-mlg")  # type: ignore[arg-type]
    assert a["file"] == "audio/volana-mlg.ogg" and a["author"] == "Jagwar" and a["modified"] is True
    assert content_rules.audio_problems({"id": "volana-mlg", "audio": a}) == []


def test_audio_filter_normalises_and_trims_both_ends() -> None:
    f = audio.audio_filter(-7.0)
    assert f.startswith("volume=6.0dB,") and f.count("silenceremove") == 2 and "atrim" not in f
    assert audio.audio_filter(-1.0, (1.9, 3.4)).startswith("atrim=start=1.9:end=3.4,")
