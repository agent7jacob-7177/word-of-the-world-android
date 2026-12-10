# Content format (contract)

Every content tool and the app follow this file. Change it first, then the code.

## Pipeline and files

| Step | Tool | Input | Output |
|---|---|---|---|
| 0 | `tools/content/check_wordlist.py` | `content/candidates/*.csv`, `content/wordlist.csv` | pass/fail report |
| 1 | `tools/content/fetch.py` | `content/wordlist.csv` | `content/raw/<id>.json` |
| 2 | `tools/content/draft.py` | `content/raw/<id>.json` | `content/words/<id>.json` (review.status = `draft`) |
| 3 | `tools/content/factcheck.py` | raw + words | `content/review/<id>.json`; sets review.status = `checked` or adds flags |
| 4 | human/Opus review | words + review | review.status = `approved` |
| 5 | `tools/content/validate.py` | `content/words/*.json` | exit 0/1 |
| 6 | `tools/content/build_pack.py` | wordlist + approved words | `shared/src/commonMain/composeResources/files/content/pack.json` |
| 7 | `tools/content/audio.py` | pack + Wikimedia Commons | `shared/src/commonMain/composeResources/files/audio/<id>.ogg`; `audio` in `content/words/<id>.json`, then step 6 again |
| 8 | `tools/content/english.py` | wordlist + words + en.wiktionary | `english` in `content/words/<id>.json` (see English usage), then step 6 again |

`content/wordlist.csv` has the candidate CSV columns plus a leading `day` column (the schedule order: 1..365 is year 1, 366..730 year 2, appended from
`content/candidates/year2.csv`). Reserves that were not used stay out of the word list and the pack.
All tools are Python 3.12 stdlib + `jsonschema` (+ `pytest` for tests). Network calls send
`User-Agent: WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-7177/word-of-the-world-android)`.

## Raw file `content/raw/<id>.json`

```json
{
  "id": "komorebi-jpn",
  "fetched_at": "2026-11-30T12:00:00Z",
  "wiktionary": {
    "title": "木漏れ日", "language": "Japanese",
    "url": "https://en.wiktionary.org/wiki/木漏れ日#Japanese", "revid": 123456,
    "etymology": "plain text of the Etymology section(s)",
    "pronunciation": "plain text of the Pronunciation section", "ipa": ["[ko̞mo̞ɾe̞bʲi]"],
    "definitions": ["sunlight filtering through the leaves of trees"],
    "usage_notes": "plain text or empty string"
  },
  "wikipedia_language": {"title": "Japanese language", "url": "https://en.wikipedia.org/wiki/Japanese_language", "revid": 1, "extract": "intro plain text"},
  "wikipedia_word": {"title": "Komorebi", "url": "...", "revid": 1, "extract": "intro plain text"}
}
```
`wikipedia_word` is `null` when Wikipedia has no article about the word or concept itself.
Text is plain (templates expanded, HTML stripped), each field at most 4000 characters.

## Word file `content/words/<id>.json` (schema: `content/schema/word.schema.json`)

| Field | Type | Rules |
|---|---|---|
| `id` | string | `^[a-z0-9]+(-[a-z0-9]+)*$`, equals file name |
| `word` | string | native script |
| `transliteration` | string | Latin letters |
| `ipa` | string or null | from raw only |
| `part_of_speech` | enum | noun, verb, adjective, adverb, interjection, phrase, other |
| `meaning` | string | 10–200 chars |
| `literal_meaning` | string or null | ≤ 120 chars |
| `example` | object or null | `{ "text": native, "translation": English }` |
| `language` | object | `name`, `native_name`, `iso639_3` (3 lowercase letters), `family_path` (array ≥ 1, broadest first), `script`, `speakers_approx` (a count such as "about 125 million", or `unknown`; see Speakers) |
| `regions` | array ≥ 1 | `{ "country_iso2": "JP", "name": "Japan", "lat": 36.2, "lon": 138.3 }`, lat −90..90, lon −180..180 |
| `continent` | enum | Africa, Europe, Asia, Oceania, North America, South America |
| `category` | enum | nature, food, emotion, social, philosophy, craft, weather, family, music, everyday, time, travel |
| `etymology` | array ≥ 1 | `{ "stage": 1, "form": "木 + 漏れ + 日", "language": "Japanese", "era": "Edo period", "note": "≤ 200 chars" }`, oldest first, the modern word last (see Etymology order) |
| `culture` | string | 200–900 chars |
| `facts` | array 2–4 | `{ "text": "≤ 280 chars", "source_url": "https://..." }`, every URL must be one of `sources[].url` |
| `related_english` | array of string | may be empty |
| `sources` | array ≥ 1 | `{ "title", "url", "license": "CC BY-SA 4.0", "revid": int ≥ 1 }` (a page that was really fetched; the fetcher returns no page for a missing title) |
| `review` | object | `status` enum draft, checked, approved; `drafted_by`, `checked_by`, `approved_by` (string or null); `flags` (array of string; fact-check findings, plus `etymology-order-verified`) |
| `audio` | object, optional | bundled pronunciation clip; omitted when the word has none. See Pronunciation audio |
| `english` | object, optional | the word is also used in English; omitted when it is not. See English usage |

No other fields (`additionalProperties: false` everywhere).

### Pronunciation audio (`audio`)

```json
"audio": {
  "file": "audio/saudade-por.ogg",
  "source_url": "https://commons.wikimedia.org/wiki/File:LL-Q5146_(por)-MedK1-saudade.wav",
  "author": "MedK1",
  "licence": "CC0",
  "licence_url": "https://creativecommons.org/publicdomain/zero/1.0/",
  "modified": true
}
```

| Field | Rules |
|---|---|
| `file` | `audio/<id>.ogg`, relative to `shared/src/commonMain/composeResources/files/`; Ogg Opus, mono, 32 kbps |
| `source_url` | the Wikimedia Commons file page, `https://commons.wikimedia.org/wiki/File:…` |
| `author` | the creator to credit (for Lingua Libre files the speaker), not the uploader; not blank |
| `licence` | `CC0`, `Public domain`, `CC BY x.y` or `CC BY-SA x.y` (optionally with a port, e.g. `CC BY 2.0 fr`); nothing else ships |
| `licence_url` | https link to the licence deed (for `Public domain`, the Commons file page, which states why) |
| `modified` | `true` when the clip was changed from the Commons file (normalised, trimmed, re-encoded) |

All six fields are required once `audio` is present: a clip without credit data FAILs `validate.py` and
`build_pack.py`. For the bundled pack (`assets/content/pack.json`) `validate.py` also FAILs a word whose clip file
is missing or empty and WARNs on clips no word uses.

`tools/content/audio.py` chooses the file: its name must state the word's language (Lingua Libre `LL-Q… (xxx)-`
or a prefix such as `De-`), or Wiktionary must link it from the word's own language section; the name must be the
word itself, not a phrase containing it; licences rank CC0/public domain, then CC BY, then CC BY-SA, Lingua Libre
first on ties. It peak-normalises to −1 dBFS, trims leading and trailing silence below −45 dB, and encodes Ogg Opus
32 kbps mono 48 kHz. `docs/audio/NOTICE.md` lists every clip with its credit and the change made; the CC BY-SA clips
are offered under the same licence. The app plays the clip when the word has one and the file is in the APK,
otherwise, for a word with an `english` block, the English TTS voice saying `english.word` (labelled "English
pronunciation · synthetic voice"); otherwise it has no Listen button (task 553). It never downloads audio or voices.

### English usage (`english`)

```json
"english": {
  "word": "hygge",
  "url": "https://en.wiktionary.org/wiki/hygge#English",
  "revid": 94558524,
  "example": "We lit candles and wrapped ourselves in blankets, enjoying the hygge of a quiet evening.",
  "example_from": "draft:qwen3.6-35b-a3b"
}
```

| Field | Rules |
|---|---|
| `word` | the English headword as en.wiktionary spells it (the word itself or its transliteration, Latin letters); the app's Listen button speaks this with the English voice |
| `url` | that headword's en.wiktionary page, `#English` |
| `revid` | the page revision that was checked |
| `example` | one natural English sentence that uses `word` (plural or possessive endings allowed), 10–160 characters, capital first, end punctuation, no markup. It makes no factual claim |
| `example_from` | `wiktionary` when it is the entry's own usage example (Wiktionary text, CC BY-SA 4.0, credited through `url`); `written` when a person wrote it; `draft:<model>` when a model drafted it and a reviewer kept it |

A word has the block only when en.wiktionary has an `==English==` section **about this word**: its etymology names
the word's language as a source (`{{bor|en|ja|…}}`, `{{ety|en|:bor|pt:saudade}}`, regional codes such as `pt-BR`
count as their base), or quotes the word's own native-script form (`{{lbor|en|sa|नमस्ते}}`) or its form in its own
language (`{{m+|ga|craic}}`), or names the language in plain text ("in Uzbek cuisine"); the word's language is English;
or the section only says "alternative form of" a headword whose English section passes. When a headword has several
etymologies, only the related one is used. A same-spelled English word from elsewhere (English "may" for Tigrinya
ˈmay) does not count, nor does a translation table entry. `english.py fetch` checks this with 50 pages per request,
one request a second.

Usage examples are taken only from the English section's own `{{ux|en|…}}` lines, and only when the entry has one sense
(so the example can't be about another sense). Book, journal and newspaper quotations are never copied: they are the
quoted authors' text, not Wiktionary's CC BY-SA text. Otherwise `english.py draft` asks the local model for one plain
sentence in the word's sense; a reviewer reads every one and rewrites what is wrong.

The app shows "Use in a sentence" and the Listen button only for words with the block (or, for Listen, a bundled
clip). Apps older than pack 5 ignore the field (`ignoreUnknownKeys`). `validate.py` and `build_pack.py` FAIL an
example that breaks the rules above.

## Content rules

Code: `tools/content/content_rules.py`. `draft.py` applies them to every draft; `validate.py` and `build_pack.py`
reject (FAIL) or report (WARN) what breaks them. `draft.py --renormalize` applies them to existing word files without
a model call; a word it changes goes back to review.status `draft`.

### Etymology order
Stages run oldest first; the modern word (the word itself in its own language) is last. No dates are guessed:
1. **Source chain.** If the first sentence of the Wiktionary etymology is one plain chain "from A, from B, from C" (no
   hedge, alternative, compound or cognate in it) and every stage matches a step of its own by language and form,
   the stages take the reverse of the chain, and the modern word is added when it is missing.
2. **Proof.** Otherwise stages move only where one is provably older: an ancestor in the language table
   (Proto-Germanic → Old Norse → Old Danish → Danish), an earlier period of the same language (Proto-X → Old X →
   Middle X → X), or a dated era that ends before the other begins. Latin and Sanskrit count as nobody's ancestor,
   because both kept borrowing from their descendants.
3. **Modern word last.**

`validate.py` FAILs a word when a rule 2 or rule 3 proof contradicts its order, and WARNs when a word with 2+ stages
has an order nobody verified.

**Trust signal.** `review.flags` contains `etymology-order-verified` when rule 1 gave the order or rule 2 proves every
neighbouring pair. A reviewer may add it by hand after checking the order; remove it when editing stages. The app
asks "put the history in order" (`BuildTheWord`) only for words with 2+ stages that have this flag, or whose stages
all have a known era (not blank, not `unknown`). Other words get `LanguageFamily`.

### Speakers
`[about|over|at least|almost|up to|under] N[–N] [thousand|million|billion]`, e.g. "about 5.5 million",
"350,000–450,000". Anything else is `unknown`: percentages, shares, counts for one country, and bare counts under 10
(truncated values). When a source adds totals or second-language counts, the first count is kept. The app shows no
speakers chip or tile for `unknown`.

### Scripts
Etymology forms and notes may use the Unicode blocks of the "Recommended Scripts" in Unicode UAX #31, Table 5 (scripts
in widespread everyday use), listed as `SAFE_BLOCKS`, plus the script of the word itself. AOSP's `fonts.xml` is not
the source: it lists Kaithi, which issue #150 reports as empty boxes. Other scripts become the transliteration given in
brackets after the form, in the draft or in Wiktionary; without one the form is dropped, and a stage left without a
form is removed. `validate.py` FAILs on any that remain.

### Notes
No two stages of a word have the same note (ignoring case and punctuation). The first is kept, repeats become "".

### Eras
`unknown` unless a source names a period. An unknown era is filled only when the stage's own note dates the form
("attested in writing from 1527") with a single date that is also in the raw etymology; notes about a sense do not count.

## Pack `shared/src/commonMain/composeResources/files/content/pack.json` (schema: `content/schema/pack.schema.json`)

```json
{ "pack_version": 1, "generated_at": "2026-12-01T00:00:00Z", "launch_date": "2027-01-01",
  "license": "CC BY-SA 4.0",
  "attribution": "Word content adapted from Wiktionary and Wikipedia contributors, CC BY-SA 4.0.",
  "schedule": ["komorebi-jpn", "..."], "words": [ { ...word... } ] }
```
`schedule` lists every word id exactly once, in day order. `words` contains only words with review.status `approved`.
The app picks today's word as `schedule[daysBetween(launch_date, today) mod schedule.size]` (negative days count from the end).
