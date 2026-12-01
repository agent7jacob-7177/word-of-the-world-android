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
| 6 | `tools/content/build_pack.py` | wordlist + approved words | `app/src/main/assets/content/pack.json` |

`content/wordlist.csv` has the candidate CSV columns plus a leading `day` column (1..365, the schedule order).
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
| `sources` | array ≥ 1 | `{ "title", "url", "license": "CC BY-SA 4.0", "revid": int }` |
| `review` | object | `status` enum draft, checked, approved; `drafted_by`, `checked_by`, `approved_by` (string or null); `flags` (array of string; fact-check findings, plus `etymology-order-verified`) |

No other fields (`additionalProperties: false` everywhere).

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

## Pack `app/src/main/assets/content/pack.json` (schema: `content/schema/pack.schema.json`)

```json
{ "pack_version": 1, "generated_at": "2026-12-01T00:00:00Z", "launch_date": "2027-01-01",
  "license": "CC BY-SA 4.0",
  "attribution": "Word content adapted from Wiktionary and Wikipedia contributors, CC BY-SA 4.0.",
  "schedule": ["komorebi-jpn", "..."], "words": [ { ...word... } ] }
```
`schedule` lists every word id exactly once, in day order. `words` contains only words with review.status `approved`.
The app picks today's word as `schedule[daysBetween(launch_date, today) mod schedule.size]` (negative days count from the end).
