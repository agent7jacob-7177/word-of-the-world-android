import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from check_year_dups import duplicates  # noqa: E402


def row(id, word, language, title=None):
    return {"id": id, "word": word, "language": language,
            "wiktionary_title": title or word, "wiktionary_language": language}


OLD = [row("dor-ron", "dor", "Romanian")]


def test_new_words_pass():
    assert duplicates(OLD, [row("dor-bre", "dor", "Breton")]) == []


def test_repeats_of_old_id_word_and_page_fail():
    found = duplicates(OLD, [row("dor-ron", "Dor", "Romanian")])
    assert len(found) == 3


def test_repeat_within_new_rows_fails():
    new = [row("a-x", "a", "X"), row("b-x", "b", "X", title="a")]
    assert duplicates([], new) == ["b-x: duplicate page+language (also a-x)"]
