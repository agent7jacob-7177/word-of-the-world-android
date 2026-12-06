"""Content rules shared by draft.py (fixes), validate.py and build_pack.py (checks). No network, no model.

The rules are stated in docs/CONTENT_FORMAT.md ("Content rules"); keep both in step.
"""
from __future__ import annotations

import re
import unicodedata

# ── Speakers ────────────────────────────────────────────────────────────────

SPEAKERS_UNKNOWN = "unknown"
_NUM = r"\d{1,3}(?:,\d{3})+|\d+(?:\.\d+)?"
_UNIT = r"thousand|million|billion"
_QUALIFIERS = {
    "about": "about", "approximately": "about", "around": "about", "roughly": "about", "circa": "about", "~": "about",
    "over": "over", "more than": "over", "at least": "at least", "almost": "almost", "nearly": "almost",
    "up to": "up to", "as many as": "up to", "under": "under", "fewer than": "under", "less than": "under",
}
# The same pattern as language.speakers_approx in content/schema/word.schema.json.
SPEAKERS_PATTERN = re.compile(
    rf"^(?:{SPEAKERS_UNKNOWN}|(?:(?:about|over|at least|almost|up to|under) )?"
    rf"(?:{_NUM})(?:–(?:{_NUM}))?(?: (?:{_UNIT}))?)$"
)
_SPEAKERS_INPUT = re.compile(
    rf"^(?P<q>{'|'.join(sorted(map(re.escape, _QUALIFIERS), key=len, reverse=True))})?\s*"
    rf"(?P<a>{_NUM})(?:\s*(?:–|-|to)\s*~?(?P<b>{_NUM}))?\s*(?P<u>{_UNIT}|m|bn)?"
    r"(?:\s+(?:native|first[- ]language|total|people|speakers))*(?:\s+as (?:a|their) first language)?$",
    re.IGNORECASE,
)
_UNIT_LETTERS = {"m": "million", "bn": "billion"}
# The first clause holds the count; what follows is second-language counts, totals or years.
_CLAUSE_END = re.compile(r"\s*(?:;|\(|,\s|\band\b)")
MIN_SPEAKERS = 10


def normalize_speakers(value: object) -> str:
    """The speaker count in canonical form, or "unknown" when the text is not a plain count of all speakers."""
    if not isinstance(value, str):
        return SPEAKERS_UNKNOWN
    text = " ".join(value.split())
    m = _SPEAKERS_INPUT.match(_CLAUSE_END.split(text, maxsplit=1)[0].strip())
    if not m:
        return SPEAKERS_UNKNOWN
    unit = (m["u"] or "").lower()
    unit = _UNIT_LETTERS.get(unit, unit)

    def number(raw: str) -> str:
        return f"{int(raw):,}" if raw.isdigit() else raw

    # A bare one-digit count is a truncated value ("about 1" cut from "about 1.5 million").
    if not unit and float(m["a"].replace(",", "")) < MIN_SPEAKERS:
        return SPEAKERS_UNKNOWN
    span = number(m["a"]) + (f"–{number(m['b'])}" if m["b"] else "")
    qualifier = _QUALIFIERS.get((m["q"] or "").lower(), "")
    return " ".join(p for p in (qualifier, span, unit) if p)


def speakers_problems(word: dict) -> list[str]:
    value = word.get("language", {}).get("speakers_approx")
    if isinstance(value, str) and not SPEAKERS_PATTERN.match(value):
        return [f"speakers_approx is not a number or 'unknown': {value!r}"]
    return []


# ── Scripts ─────────────────────────────────────────────────────────────────

# Unicode blocks (Blocks.txt) of the "Recommended Scripts" in Unicode UAX #31, Table 5: the scripts in
# widespread everyday use, which is what Android devices can be relied on to have fonts for. Not taken from
# AOSP's fonts.xml: it lists Kaithi too, which issue #150 reports as empty boxes.
SAFE_BLOCKS: tuple[tuple[int, int], ...] = (
    (0x0000, 0x036F),  # Latin, IPA, modifier letters, combining marks
    (0x0370, 0x03FF), (0x1F00, 0x1FFF),  # Greek
    (0x0400, 0x052F), (0x1C80, 0x1C8F), (0x2DE0, 0x2DFF), (0xA640, 0xA69F),  # Cyrillic
    (0x0530, 0x058F),  # Armenian
    (0x0590, 0x05FF),  # Hebrew
    (0x0600, 0x06FF), (0x0750, 0x077F), (0x08A0, 0x08FF), (0xFB00, 0xFDFF), (0xFE70, 0xFEFF),  # Arabic
    (0x0780, 0x07BF),  # Thaana
    (0x0900, 0x097F), (0xA8E0, 0xA8FF),  # Devanagari
    (0x0980, 0x0DFF),  # Bengali, Gurmukhi, Gujarati, Oriya, Tamil, Telugu, Kannada, Malayalam, Sinhala
    (0x0E00, 0x0FFF),  # Thai, Lao, Tibetan
    (0x1000, 0x109F), (0xA9E0, 0xA9FF), (0xAA60, 0xAA7F),  # Myanmar
    (0x10A0, 0x10FF), (0x1C90, 0x1CBF), (0x2D00, 0x2D2F),  # Georgian
    (0x1100, 0x11FF), (0x3130, 0x318F), (0xA960, 0xA97F), (0xAC00, 0xD7FF),  # Hangul
    (0x1200, 0x139F), (0x2D80, 0x2DDF), (0xAB00, 0xAB2F),  # Ethiopic
    (0x1780, 0x17FF), (0x19E0, 0x19FF),  # Khmer
    (0x1D00, 0x1EFF), (0x2C60, 0x2C7F), (0xA720, 0xA7FF), (0xAB30, 0xAB6F),  # Latin and phonetic extensions
    (0x2000, 0x21FF),  # punctuation, super/subscripts, currency, letterlike, arrows
    (0x2200, 0x22FF), (0x25A0, 0x25FF),  # mathematical operators, geometric shapes (dotted circle)
    (0x2E80, 0x2FDF), (0x3000, 0x30FF), (0x31F0, 0x31FF),  # CJK, kana
    (0x3400, 0x4DBF), (0x4E00, 0x9FFF), (0xF900, 0xFAFF),  # Han
    (0xFE00, 0xFE4F), (0xFF00, 0xFFEF),  # variation selectors, half marks, CJK forms, full-width forms
)


def _script_word(char: str) -> str:
    return unicodedata.name(char, "?").split()[0]


def unsafe_chars(text: str, headword: str = "") -> list[str]:
    """Characters outside SAFE_BLOCKS. The headword's own script is allowed: the app shows it anyway."""
    own = {_script_word(c) for c in headword}
    return [
        c for c in text
        if not any(a <= ord(c) <= b for a, b in SAFE_BLOCKS) and _script_word(c) not in own
    ]


def transliterate_rare(text: str, headword: str, raw_text: str = "") -> str:
    """Replace tokens in an unsafe script with the transliteration Wiktionary gives after them, else drop them."""
    if not unsafe_chars(text, headword):
        return text
    out = re.sub(r"\S+(?:\s+\([^)]*\))?", lambda m: _safe_token(m[0], headword, raw_text), text)
    return " ".join(out.split()).strip(" +,;")


def _safe_token(chunk: str, headword: str, raw_text: str) -> str:
    m = re.match(r"(\S+)(?:\s+\(([^)]*)\))?$", chunk)
    token, gloss = m[1], m[2]
    if not unsafe_chars(token, headword):
        if gloss and unsafe_chars(gloss, headword):
            return f"{token} ({transliterate_rare(gloss, headword)})".replace(" ()", "")
        return chunk
    if gloss is None:
        found = re.search(re.escape(token) + r"\s*\(([^)]*)\)", raw_text)
        gloss = found[1] if found else ""
    gloss = re.split(r"[,;“\"]", gloss)[0].strip()
    return "" if unsafe_chars(gloss, headword) else gloss


def script_problems(word: dict) -> list[str]:
    problems = []
    for e in word.get("etymology", []):
        for field in ("form", "note"):
            bad = unsafe_chars(e.get(field, ""), word.get("word", ""))
            if bad:
                codes = ", ".join(f"U+{ord(c):04X}" for c in dict.fromkeys(bad))
                problems.append(f"etymology stage {e.get('stage')} {field} has a script Android may not render: {codes}")
    return problems


# ── Notes ───────────────────────────────────────────────────────────────────


def _note_key(note: str) -> str:
    return " ".join(re.sub(r"[^\w]+", " ", unicodedata.normalize("NFC", note)).casefold().split())


def dedupe_notes(stages: list[dict]) -> None:
    """Blank every note that repeats an earlier one (same letters, whatever the case or punctuation)."""
    seen: set[str] = set()
    for e in stages:
        key = _note_key(e["note"])
        if key and key in seen:
            e["note"] = ""
        seen.add(key)


def note_problems(word: dict) -> list[str]:
    seen: dict[str, object] = {}
    problems = []
    for e in word.get("etymology", []):
        key = _note_key(e.get("note", ""))
        if key and key in seen:
            problems.append(f"etymology stage {e.get('stage')} repeats the note of stage {seen[key]}")
        seen.setdefault(key, e.get("stage"))
    return problems


# ── Eras ────────────────────────────────────────────────────────────────────

ERA_UNKNOWN = "unknown"
_ERA_TEXT = r"(?:early |mid |late )?\d{1,2}(?:st|nd|rd|th)[ -]century(?: BCE| BC| CE| AD)?|\d{4}s?|\w+ dynasty"
_DATED = re.compile(
    rf"\b(?:attested|recorded|appeared|coined)\b[^.;]*?"
    rf"\b(?:in|from|during|since|to)\s+(?:the\s+)?(?P<era>{_ERA_TEXT})",
    re.IGNORECASE,
)


def fill_eras(stages: list[dict], raw_text: str) -> None:
    """Set an unknown era when the stage's own note dates the form and the source has the same date.

    Notes about a sense or meaning, or with several dates, date something other than the form.
    """
    for e in stages:
        if e["era"].strip().lower() != ERA_UNKNOWN or re.search(r"\b(?:sense|meaning)s?\b", e["note"], re.I):
            continue
        m = _DATED.search(e["note"])
        if m and len(re.findall(_ERA_TEXT, e["note"], re.I)) == 1 and m["era"].casefold() in raw_text.casefold():
            e["era"] = m["era"]


def era_span(era: str) -> tuple[int, int] | None:
    """First and last year of a dated era (a century, a decade or a year); None for named periods."""
    m = re.fullmatch(
        r"(?:circa |c\. )?(?:early |mid |late )?(\d{1,2})(?:st|nd|rd|th)[ -]century( BCE| BC| CE| AD)?", era.strip(), re.I
    )
    if m:
        n = int(m[1])
        return (-n * 100, -(n - 1) * 100 - 1) if (m[2] or "").strip().upper() in ("BCE", "BC") else (n * 100 - 99, n * 100)
    m = re.fullmatch(r"(?:circa |c\. )?(\d{4})(s?)(?: CE| AD)?", era.strip(), re.I)
    if m:
        return int(m[1]), int(m[1]) + (9 if m[2] else 0)
    return None


# ── Etymology order ─────────────────────────────────────────────────────────

# review.flags entry: the stages are known to be oldest first. The app needs it (or a known era on every
# stage) before it asks the player to put the history in order.
ORDER_VERIFIED = "etymology-order-verified"

# Language -> its direct ancestor, for languages named in our etymologies. Latin and Sanskrit are left out as
# ancestors on purpose: both lived on as learned languages and borrowed from their own descendants.
_PARENT = {
    "danish": "old danish", "old danish": "old norse", "swedish": "old swedish", "old swedish": "old norse",
    "icelandic": "old norse", "faroese": "old norse", "old norse": "proto-germanic",
    "english": "middle english", "middle english": "old english", "old english": "proto-germanic",
    "afrikaans": "dutch", "dutch": "middle dutch", "middle dutch": "old dutch", "old dutch": "proto-germanic",
    "german": "middle high german", "middle high german": "old high german", "old high german": "proto-germanic",
    "old frisian": "proto-germanic", "proto-germanic": "proto-indo-european",
    "russian": "proto-slavic", "ukrainian": "proto-slavic", "polish": "proto-slavic", "czech": "proto-slavic",
    "slovak": "proto-slavic", "slovene": "proto-slavic", "serbo-croatian": "proto-slavic",
    "bulgarian": "proto-slavic", "proto-slavic": "proto-balto-slavic", "proto-balto-slavic": "proto-indo-european",
    "old irish": "proto-celtic", "welsh": "proto-brythonic", "breton": "proto-brythonic",
    "cornish": "proto-brythonic", "proto-brythonic": "proto-celtic", "proto-celtic": "proto-indo-european",
    "sanskrit": "proto-indo-aryan", "proto-indo-aryan": "proto-indo-iranian",
    "proto-indo-iranian": "proto-indo-european",
    "turkish": "ottoman turkish", "ottoman turkish": "proto-turkic", "kazakh": "proto-turkic",
    "kyrgyz": "proto-turkic", "uyghur": "proto-turkic", "tatar": "proto-turkic", "turkmen": "proto-turkic",
    "finnish": "proto-finnic", "estonian": "proto-finnic",
    "inuktitut": "proto-inuit", "greenlandic": "proto-inuit", "proto-inuit": "proto-eskimo",
    "proto-malayo-polynesian": "proto-austronesian",
    "proto-central-eastern malayo-polynesian": "proto-malayo-polynesian",
    "proto-eastern malayo-polynesian": "proto-central-eastern malayo-polynesian",
    "proto-oceanic": "proto-eastern malayo-polynesian", "proto-central pacific": "proto-oceanic",
    "fijian": "proto-central pacific", "proto-polynesian": "proto-central pacific", "tongan": "proto-polynesian",
    "proto-nuclear polynesian": "proto-polynesian", "samoan": "proto-nuclear polynesian",
    "proto-eastern polynesian": "proto-nuclear polynesian", "hawaiian": "proto-eastern polynesian",
    "māori": "proto-eastern polynesian",
}
_PERIODS = {"proto-": 0, "old ": 1, "ancient ": 1, "classical ": 1, "middle ": 2, "medieval ": 2, "early modern ": 3}
_BARE = 4


def _lang(language: str) -> str:
    return " ".join(unicodedata.normalize("NFC", language).casefold().split())


def _period(language: str) -> tuple[str, int, str]:
    for prefix, rank in _PERIODS.items():
        if language.startswith(prefix):
            return language[len(prefix):], rank, prefix
    return language, _BARE, ""


def language_precedes(a: str, b: str) -> bool:
    """True when language [a] is provably an earlier stage of language [b]."""
    a, b = _lang(a), _lang(b)
    ancestor = _PARENT.get(b)
    while ancestor:
        if ancestor == a:
            return True
        ancestor = _PARENT.get(ancestor)
    base_a, rank_a, prefix_a = _period(a)
    base_b, rank_b, prefix_b = _period(b)
    if base_a != base_b or base_a == "latin":
        return False
    # "Classical X" overlaps "Old X" and "Middle X", so it is only placed between "Proto-X" and "X".
    if prefix_a == "classical " and rank_b != _BARE or prefix_b == "classical " and rank_a != 0:
        return False
    return rank_a < rank_b


def _strip_language(stage: dict) -> str:
    form, language = stage["form"].strip(), stage["language"].strip()
    return form[len(language):].strip() if form.casefold().startswith(language.casefold() + " ") else form


def _form_keys(stage: dict) -> list[str]:
    """The written form and its transliteration, in the order "form (transliteration)" gives them."""
    form = unicodedata.normalize("NFC", _strip_language(stage))
    parts = [re.sub(r"\([^)]*\)", "", form).strip(), *re.findall(r"\(([^)]*)\)", form)]
    return [p.strip() for p in parts if p.strip()]


def is_modern(stage: dict, word: str, transliteration: str, language: str) -> bool:
    """True when the stage is the word itself in its own language."""
    if _lang(stage["language"]) != _lang(language):
        return False
    names = {unicodedata.normalize("NFC", n).casefold() for n in (word, transliteration) if n}
    return _form_keys(stage)[:1] != [] and _form_keys(stage)[0].casefold() in names


def _precedes(a: dict, b: dict) -> bool:
    if language_precedes(a["language"], b["language"]):
        return True
    span_a, span_b = era_span(a["era"]), era_span(b["era"])
    return bool(span_a and span_b and span_a[1] < span_b[0])


def order_status(word: dict) -> tuple[str, str]:
    """("wrong" | "proven" | "unknown", reason) for the stage order of a word."""
    stages = word.get("etymology", [])
    if len(stages) < 2:
        return "unknown", "fewer than two stages"
    modern = [
        is_modern(e, word.get("word", ""), word.get("transliteration", ""), word.get("language", {}).get("name", ""))
        for e in stages
    ]
    if any(modern) and not modern[-1]:
        return "wrong", f"the modern word ({stages[modern.index(True)]['form']}) is not the last stage"
    for i, a in enumerate(stages):
        for b in stages[i + 1:]:
            if _precedes(b, a):
                return "wrong", f"{b['language']} {b['form']} is older than {a['language']} {a['form']} but listed after it"
    last = len(stages) - 1
    for i in range(last):
        if not (_precedes(stages[i], stages[i + 1]) or (i + 1 == last and modern[last] and not modern[i])):
            return "unknown", f"cannot tell which of stages {i + 1} and {i + 2} is older"
    return "proven", ""


_CHAIN_START = re.compile(r"(?:(?:inherited|borrowed|learned borrowing|borrowing|derived)\s+)?from\s+", re.IGNORECASE)
_CHAIN_STEP = re.compile(
    r",\s+(?:(?:itself|ultimately|in turn|inherited|borrowed|derived|a borrowing)\s+)*from\s+(?:the\s+)?", re.IGNORECASE
)
# Anything that makes the sentence more than one plain line of descent.
_NOT_A_CHAIN = re.compile(
    r"\b(?:perhaps|possibly|probably|maybe|likely|apparently|presumably|uncertain|unknown|disputed|either|or|and|"
    r"alternatively|via|through|compare|cognate|influenced|akin|related)\b|[+?/]",
    re.IGNORECASE,
)


def _mask(text: str) -> str:
    """Blank out brackets and quotes, keeping length, so their commas and full stops do not count."""
    return re.sub(r"\([^()]*\)|“[^”]*”|‘[^’]*’", lambda m: "_" * len(m[0]), text)


def source_chain(raw_text: str) -> list[str]:
    """The steps of a plain "from A, from B, from C" first sentence, newest first; [] when it is not one."""
    text = unicodedata.normalize("NFC", raw_text).strip()
    masked = _mask(text)
    end = re.search(r"\.(?:\s|$)|\n", masked)
    stop = end.start() if end else len(text)
    start = _CHAIN_START.match(masked)
    if not start or _NOT_A_CHAIN.search(masked[:stop]):
        return []
    steps, pos = [], start.end()
    for m in _CHAIN_STEP.finditer(masked, pos, stop):
        steps.append(text[pos:m.start()])
        pos = m.end()
    return [*steps, text[pos:stop]]


def _chain_positions(stages: list[dict], raw_text: str) -> list[int] | None:
    """Each stage's step in the source chain; None unless every stage has a step of its own."""
    chain = source_chain(raw_text)
    positions = []
    for stage in stages:
        language = _lang(stage["language"])
        hits = [
            i for i, step in enumerate(chain)
            if step.casefold().startswith(language + " ") and any(k in step[len(language):] for k in _form_keys(stage))
        ]
        if len(hits) != 1 or hits[0] in positions:
            return None
        positions.append(hits[0])
    return positions


def _sorted_by_proof(stages: list[dict]) -> list[dict]:
    """Stable order in which a provably older stage never follows a younger one."""
    left, out = list(stages), []
    while left:
        ready = next((s for s in left if not any(_precedes(o, s) for o in left if o is not s)), left[0])
        out.append(ready)
        left = [s for s in left if s is not ready]
    return out


def order_etymology(word: dict, raw_text: str) -> bool:
    """Put word["etymology"] oldest first, modern word last. True when that order is known to be right.

    1. If every stage is a step of Wiktionary's plain "from A, from B" chain, reverse the chain.
    2. Otherwise move only what is provable: earlier stages of the same language line, dated eras.
    3. The modern word goes last, and is added when the chain of rule 1 does not include it.
    """
    language = word.get("language", {}).get("name", "")
    stages = word["etymology"]
    modern = [s for s in stages if is_modern(s, word["word"], word["transliteration"], language)]
    older = [s for s in stages if s not in modern]
    positions = _chain_positions(older, raw_text) if older and len(modern) <= 1 else None
    if positions is not None:
        by_source = [s for _, s in sorted(zip(positions, older), key=lambda p: -p[0])]
        last = modern or [{"form": word["word"], "language": language, "era": ERA_UNKNOWN, "note": ""}]
        word["etymology"] = by_source + last
        if language and order_status(word)[0] != "wrong":
            return True
    word["etymology"] = _sorted_by_proof(older) + modern
    return order_status(word)[0] == "proven"


# ── Whole word ──────────────────────────────────────────────────────────────


def _well_formed(stages: object) -> bool:
    return isinstance(stages, list) and bool(stages) and all(
        isinstance(e, dict) and all(isinstance(e.get(k), str) for k in ("form", "language", "era", "note"))
        for e in stages
    )


def normalize_word(word: dict, raw: dict) -> dict:
    """Apply every rule to a drafted word. Malformed parts are left for the schema check to report."""
    language = word.get("language")
    if isinstance(language, dict):
        language["speakers_approx"] = normalize_speakers(language.get("speakers_approx"))
    if not _well_formed(word.get("etymology")):
        return word
    raw_text = (raw.get("wiktionary") or {}).get("etymology") or ""
    stages = word["etymology"]
    if all(isinstance(e.get("stage"), int) for e in stages):
        stages.sort(key=lambda e: e["stage"])
    fill_eras(stages, raw_text)
    before = list(stages)
    confirmed = ORDER_VERIFIED in word["review"].get("flags", [])
    verified = order_etymology(word, raw_text)
    # A reviewer may have set the flag by hand; it holds as long as the order is the one they saw.
    verified |= confirmed and word["etymology"] == before and order_status(word)[0] != "wrong"
    for e in word["etymology"]:
        e["form"] = transliterate_rare(e["form"], word["word"], raw_text)
        e["note"] = transliterate_rare(e["note"], word["word"], raw_text)
    # A form that had no transliteration is gone: the stage has nothing to show.
    kept = [e for e in word["etymology"] if any(c.isalnum() for c in e["form"])]
    word["etymology"] = kept
    dedupe_notes(kept)
    for n, e in enumerate(kept, 1):
        e["stage"] = n
    flags = [f for f in word["review"].get("flags", []) if f != ORDER_VERIFIED]
    word["review"]["flags"] = flags + [ORDER_VERIFIED] if verified and len(kept) > 1 else flags
    return word


# ── Audio ───────────────────────────────────────────────────────────────────

AUDIO_DIR = "audio"
# Licences a bundled clip may carry; the credit fields must be filled for every one of them.
AUDIO_LICENCES = re.compile(r"^(?:CC0|Public domain|CC BY(?:-SA)? \d\.\d(?: [a-z]{2})?)$")
AUDIO_CREDIT_FIELDS = ("file", "source_url", "author", "licence", "licence_url")


def audio_file_for(word_id: str) -> str:
    """Path of a word's clip, relative to the app's assets directory."""
    return f"{AUDIO_DIR}/{word_id}.ogg"


def audio_problems(word: dict) -> list[str]:
    """A clip without full credit data, or with a licence the app cannot ship, makes the word invalid."""
    audio = word.get("audio")
    if audio is None:
        return []
    if not isinstance(audio, dict):
        return ["audio: not an object"]
    out = [f"audio: clip has no {k}" for k in AUDIO_CREDIT_FIELDS if not str(audio.get(k) or "").strip()]
    if audio.get("file") and audio["file"] != audio_file_for(str(word.get("id"))):
        out.append(f"audio.file is {audio['file']!r}, expected {audio_file_for(str(word.get('id')))!r}")
    if audio.get("licence") and not AUDIO_LICENCES.match(audio["licence"]):
        out.append(f"audio.licence not allowed: {audio['licence']!r}")
    if not isinstance(audio.get("modified"), bool):
        out.append("audio: clip has no modified flag")
    return out


ENGLISH_EXAMPLE_MAX = 160
_WORD_CHARS = r"[\w'’-]"


def uses_word(sentence: str, word: str) -> bool:
    """[sentence] uses [word] as a word (plural/possessive endings allowed), ignoring case."""
    pattern = rf"(?<!{_WORD_CHARS}){re.escape(word)}(?:s|es|'s|’s)?(?!{_WORD_CHARS})"
    return re.search(pattern, sentence, re.I) is not None


def sentence_problems(sentence: str, word: str) -> list[str]:
    """Why [sentence] can't be the `english.example` for [word]; empty when it can."""
    out = []
    if not uses_word(sentence, word):
        out.append(f"english.example does not use '{word}'")
    if len(sentence) > ENGLISH_EXAMPLE_MAX:
        out.append(f"english.example longer than {ENGLISH_EXAMPLE_MAX} characters")
    if not re.match(r"^[\"“A-Z0-9]", sentence) or not re.search(r"[.!?][\"”]?$", sentence):
        out.append("english.example is not one sentence (capital first, end punctuation)")
    if re.search(r"[.!?]\s*[A-Z]", sentence.rstrip(".!?\"”")):
        out.append("english.example has more than one sentence")
    if re.search(r"https?://|\[\[|\{\{|''", sentence):
        out.append("english.example contains markup or a link")
    return out


def english_problems(word: dict) -> list[str]:
    """The optional `english` block: the example uses the English headword; the link is that headword's page."""
    english = word.get("english")
    if not isinstance(english, dict) or not isinstance(english.get("word"), str):
        return []
    out = sentence_problems(str(english.get("example", "")), english["word"])
    url = str(english.get("url", ""))
    if not url.startswith("https://en.wiktionary.org/wiki/") or not url.endswith("#English"):
        out.append("english.url is not an en.wiktionary page's #English section")
    return out


def problems(word: dict) -> list[str]:
    """Rule breaches that make a word invalid. Expects the fields the schema requires; skips broken ones."""
    out = speakers_problems(word) + audio_problems(word) + english_problems(word)
    if _well_formed(word.get("etymology")):
        status, reason = order_status(word)
        if status == "wrong":
            out.append(f"etymology order is wrong: {reason}")
        out += script_problems(word) + note_problems(word)
    return out


def warnings(word: dict) -> list[str]:
    if not _well_formed(word.get("etymology")) or ORDER_VERIFIED in word.get("review", {}).get("flags", []):
        return []
    status, reason = order_status(word)
    if status == "unknown" and len(word["etymology"]) > 1:
        return [f"etymology order not verified: {reason}"]
    return []
