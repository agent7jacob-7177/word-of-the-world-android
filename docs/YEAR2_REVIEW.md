# Year 2 review (task 165, part 2)

Year 2 is days 366–730 of `content/wordlist.csv`, appended in the approved list's order. Pack `pack_version` 4:
730 scheduled ids, 730 approved words. Jacob approved the list ("proceed, no duplicates, mix them up well") and left the
content decisions to agent07. Claude Opus did the spot check. Per-item records are in the workspace
`~/.hermes/plans/wotw-content-y2/rev/<id>.json` (`opus_spot_check`, `approved`).

## Decisions taken

### Reserve swaps (the day position is kept)

| Day | Out | In | Why |
|---|---|---|---|
| 91 | khicadi-guj (Asia, food) | ikebana-jpn (Asia, craft) | khicadi's meaning and culture text failed the fact check |
| 164 | khamasin-arz (Africa, weather) | kahawa-swh (Africa, food) | Wiktionary gives only "khamaseen", the word spelled in English, so the entry has no usable meaning |
| 303 | som-tam-tha (Asia, food) | lokum-tur (Asia, food) | Its meaning text was not supported by the sources |
| 331 | agadir-shi (Africa, craft) | saltibarsciai-lit (Europe, food) | The headword means the city of Agadir, not the granary |

For day 331, the neighbours are day 330 (Oceania, nature) and day 332 (South America, social). Only five reserves fit
both: qymyz, utu, uaigneas, šaltibarščiai and likkle. utu is the only African one, but it is Swahili, which already
appears on day 328. šaltibarščiai brings in a language with no other year-2 word (Lithuanian), and its entry is well
sourced. As a result, Africa has 64 words and Europe 61 (the list's targets were 65 and 60).
`check_year_dups.py` reports 0 duplicates against year 1 and within year 2. `content/candidates/year2.csv` now holds the
final picks, and the used reserves have been taken out of `year2-reserves.csv`. The four replaced word files stay in
`content/words/` as drafts and are not in the pack. The 16 unused reserves also stay out of the pack.

### Flags on country or family metadata

| Word | Outcome |
|---|---|
| nagge-ful | **Changed:** Mali → Cameroon. The Fula article names Cameroon (also Guinea, Nigeria, Sudan and Senegambia, with Cameroon and Niger in the infobox) and never names Mali. No other word in either year is from Cameroon. |
| okapi-mxh | **Changed.** The first fetch used "Mbuba language", a page that does not exist, so the language article in the raw data was empty. I fetched "Mvuba language" (revid 1207058513), which gives Mvuba as **Central Sudanic (Nilo-Saharan)**, not Niger-Congo, with about 6,000 speakers. Wiktionary also says "Borrowed from Mvuba okapi". I updated the name, family path, speaker count, source and the culture's first sentence, and saved the refetched article in the raw file. |
| soroche-spa | **Accepted** (Bolivia). The sources give no country for the altitude-sickness sense; Chile and Peru are named only for the galena sense. |
| nandu-spa | **Accepted** (Uruguay). The sources say only "South American" (the word comes from Paraguayan Guarani). |
| hayl-arb | **Accepted** (Saudi Arabia). The sources speak of the "Arab custom" and the Arab world, and name no single country. |

The reason for each one is recorded in `review.checked_by` and in the review record.

## Spot check

**150 of the 365 words were checked.** Some words were picked for more than one reason:

| Reason picked | Words |
|---|---|
| Culture text never mentioned the word | 76 |
| Trimmed (unsupported claims removed by script) | 18 |
| Sacred or sensitive (YEAR2_WORDLIST.md) | 18 |
| Near-self-referential meaning | 8 |
| Metadata flag | 5 |
| Reserve swapped in | 4 |
| Random 15% of the other 253 words (seed 165) | 38 |

Results: 145 words went to five parallel Opus reviewers. Each word got a full check against its raw sources. **All 145
were changed:** for 104 the edits were enough, and the other 41 were also flagged for a human (see below). The 5
metadata items are covered above. No word passed untouched.

Typical changes:
- Removed claims the sources don't support, such as "roasting chestnuts", "a term of endearment", or "reflects the
  social importance of community".
- Removed filler phrases.
- Cut meanings that listed several senses down to one sense.
- Rewrote culture paragraphs that were only about the language so that they are about the word.
- Replaced general facts about the language with facts about the word where the sources had any.
- Removed unsupported `related_english` entries.

Follow-up fixes:
- **Etymology stages (17 words):** cha, mamak, moni, hammam, duppy, vesnianka, sodina, barkada, gada, vya, heʻe
  nalu, wai, choykhona, inat, naʻauao, kente and nongkrong. The stages chained alternative theories, treated a cognate
  as an ancestor, had a form the sources don't give, or lacked the modern word. The fixes keep one honest stage with
  the alternatives in the note. `etymology-order-verified` was removed where a word's stages changed (wai, kente).
- **Unrelated Wikipedia sources removed (11 words):**

  | Word | The Wikipedia article was about |
  |---|---|
  | johar | a racehorse |
  | bunna | a Japanese era |
  | kangen | a Japanese era (a fact about it is also gone) |
  | japa | mantra repetition |
  | moni | a Nuristani god |
  | leil | a legendary British king |
  | osh | the city |
  | bun | the bread roll |
  | sayang | an Indonesian subdistrict |
  | kahawa | a Nairobi settlement (it had been put into the culture text and a fact) |
  | kaskazi | an ancient ethnic group (also in culture and a fact) |

  Also: hiapo's culture text and facts were drawn from an article about a dolphin; willka's culture paragraph was a
  biography of Pablo Zárate Willka.
- **Map pins (20 words):**
  - The Hawaiian words, talofa (American Samoa) and gunalchéesh (Southeast Alaska) were placed at the mainland US
    centre, in Montana.
  - The Scottish and Welsh words, and vraic (Guernsey), were placed at the UK centre, in England.
  - The Fiji words were at longitude 163.9, near Vanuatu. The map averages Fiji across the 180° line.
    `tools/content/draft.py` now has a fix for Fiji, with a test.
- **Tone:** duppy no longer mentions the London slang sense "to kill". mamak's sense "a Tamil Muslim" stays as a
  neutral mention only.
- **Speaker counts:** kangen and gotong royong showed Indonesia's population (290 million); they now give 80 million
  first-language speakers. yaqona and nan now use the ranges from their sources, and powwow is now `unknown` (the
  source gives 5 native speakers plus learners).
- delbar is now a noun, not an adjective.

`validate.py` reports 0 failed on all 750 word files and on the pack. Its warnings (etymology order not verified) are
expected for words whose stage order nobody has verified.

`review.approved_by` says what each word got:
- "Jacob (year 2 word list); spot-checked by Claude Opus (task 165)": 150 words
- "… targeted fixes by Claude Opus, not fully spot-checked": 17 words
- "… fact-checked by Qwen, not spot-checked": 198 words

(Task 547 replaced the last two: those 215 words now say "Jacob (year 2 word list); Opus pass by Claude Opus (task 547)".
See "Opus pass over the other 215 words" below.)

## The app

The app already uses `schedule[days mod size]` everywhere, along with `calendar`, `pastWords`, the atlas, passport,
quiz and notifications. No app logic needed to change:
- Day 366 (1 Jan 2028) shows the first year-2 word (чойхона) instead of returning to day 1.
- Every year-1 word stays unlocked.
- The atlas reaches "complete" on day 730.

New test: `YearTwoTransitionTest` runs on the real bundled pack with fixed clocks. It covers:
- day 365 → 366 and the return to day 1 on day 731;
- year 1 staying unlocked;
- `pastWords`;
- Today's word number;
- Explore counts, the next unlock and the next milestone.

Tests that had 365 written in them now use 730. The goldens for screens that show counts or pins were recorded again.

**Visible change for year-1 users:** from this pack on, Explore says "42 of 730 unlocked". The map shows the year-2
pins as locked (hollow), and the coach mark says "one of the 730 words". This follows PLAN.md decision 5 (words added
by a pack update become locked pins). If Jacob would rather count each year on its own ("42 of 365"), that is a
separate UI change.

## Items Jacob may want to look at

1. **Done in task 547 (see below).** **The random sample is the main finding.** All 38 randomly chosen words needed fixes. So the 215 words that were not
   spot-checked (17 of them got only the targeted fixes above) very likely contain the same kind of problem: unsupported side claims, filler, and culture text about
   the language rather than the word. Most of these are minor, but some are real errors, such as a country's
   population given as the number of speakers. My recommendation: before 1 Jan 2028, run an Opus pass over those 215 the
   same way (about 7–8 reviewer batches) and ship it as `pack_version` 5. Year-2 words are not shown before day 366.
2. **Headwords taken from English Wiktionary entries** (known from the list): gnu (the Khoekhoe word is ǃnu:), kente
   (Akan kɛntɛn), powwow (Massachusett pauwau), ugali, djembe, okapi and others. The app shows the English spelling
   under the source language.
3. **besa-sqi** is an inflected form (the definite form of besë). The famous "pledge of honour" sense is not in the
   sources, so the entry is thin. Consider swapping it for a reserve.
4. **Plain meanings because the source is thin:**
   - nongkrong (Wiktionary only points to menongkrong)
   - bergwind (Wiktionary: "A bergwind.")
   - lavani, malamu, tagg, saman, smirr
   - bejalai (the sources support only "to walk", but its category is travel)
5. **thipi-lkt speakers:** the infobox says about 10,000, the article text about 2,000. I kept the infobox figure.
6. **Pins at a country's centre:** the US-mainland words (Navajo, Choctaw, Lakota, Ojibwe and others) are still pinned
   at the centre of the US, in Montana.
7. **Fixed in task 547.** **Year 1 has the same pin bug** (I did not fix it here):
   - pono-haw, pahoehoe-haw and umu-smo are pinned in Montana;
   - bula (Fiji) has longitude 163.9;
   - meur-ras (Cornwall) is at the UK centre.

   These are coordinate-only fixes for a later pack.
8. **No pronunciation audio for year 2:** `audio.py` was not run, so year-2 words use the device's text-to-speech.
9. **Rendering:** Manchu, Syriac, Ol Chiki, Meetei Mayek and Javanese have not been checked on an old phone (as noted
   in YEAR2_WORDLIST.md).

## Opus pass over the other 215 words (task 547, `pack_version` 6)

The 215 year-2 words that only Qwen had checked (198 Qwen-only, plus 17 with targeted fixes) were reviewed the same
way as the task 165 spot check. Every claim was checked against the raw sources in the workspace
(`~/.hermes/plans/wotw-content-y2/raw/`, including the language infobox wikitext in `infobox/`). Eight parallel Claude
Opus reviewers took about 27 words each and worked from one brief (`t547/BRIEF.md` in the workspace). The brief
covered one sense per meaning, culture that opens with the word, facts stated by the page they cite, the Speakers
rule, the etymology order rules, pins, unrelated Wikipedia articles, and the `english` example. I did yam-wol myself.
Per-word records are in `rev/<id>.json` under `opus_pass` (`result`, `changes`, `removed_claims`, `concern`), and
later fixes are under `t547_consistency` and `t547_verify`.

**Result: all 215 words were changed; none passed untouched.** 163 are `changed` and 52 are `concern` (changed, but a
human may want to look; listed below). Fields that differ from pack 5 across the 215:

| Field | Words |
|---|---|
| culture | 215 |
| facts | 213 |
| related_english (mostly words the sources don't give) | 187 |
| meaning (mostly several senses cut to the one the list picked) | 174 |
| etymology stages (forms or languages changed) | 136 |
| etymology notes or eras only | 65 |
| language.speakers_approx | 72 |
| language.family_path (steps not in the infobox, or out of order) | 72 |
| `etymology-order-verified` added or removed | 55 |
| language.native_name (now from the infobox) | 32 |
| literal_meaning | 25 |
| regions | 22 |
| `english` example rewritten (`example_from` → `written`) | 11 |
| part_of_speech | 7 |
| language.name | 3 |
| ipa | 3 |

`review.approved_by` for these 215 is now "Jacob (year 2 word list); Opus pass by Claude Opus (task 547)".

### What was wrong (the same kinds of problem as the spot check)

- **Compound parts chained as etymology stages.** More than 50 words split a compound into stages as if one part came
  from the other (Stamm → Tisch, 花 → 見, jól → bók → flóð), usually without the modern word. Each is now one
  "A + B" stage followed by the modern word. Cognates or "related" words shown as ancestors (vraic, banjar, dùthchas,
  maneaba, shamisen's sanshin), alternative theories chained (chifa, duduk, xara, aşıq), invented forms (anse, a
  Proto-Batak ulos, three mianzi stages, "Classical Persian" given as a form in ajrak) and eras such as "modern" or
  "dated" that no source names were also removed.
- **Speaker counts.**
  - L1+L2 totals: Spanish 640M, Russian 210M, French 310M, Vietnamese 97M, Bengali 285M, Italian 85M, Dutch 30M,
    Czech 12M, Burmese 42.9M.
  - Indonesia's population (290M) given as the number of Indonesian speakers.
  - One-country counts: Afrikaans 6.3M, Sindhi.
  - "Can speak" counts: Scots 1.5M, Irish 1.87M, Welsh, Scottish Gaelic 130k.
  - Whole-group counts: Hmong 4.5M for White Hmong.
- **Culture text about the language, or filler** ("reflects…", "highlights…", "deeply rooted…"). In a few words
  (jai yen, pololo) the whole paragraph was unsupported, and some side claims came from the model's own knowledge:
  moqueca's "clay prevents heartburn" was a restaurant owner's quote stated as fact, and becak's Chinese traders
  are not in the sources.
- **The list's angle written in as fact** when the sources don't give it, for example the proverb on a kanga, the
  flower behind the ear (tiare), seny vs rauxa, the "sacred" Feierabend, and kumis at yhyakh. These were removed and
  the entries kept neutral.
- **Unrelated Wikipedia articles** (and the text drawn from them): willka (a biography), turangawaewae (one marae and
  royal residence), hiapo (a dolphin) and osh (the city).
- **Errors in the language data:**
  - yam-wol and cooee-xdk were labelled "English", and pecan-mia was labelled "Miami (Illinois)".
  - djembe-mnk was labelled Guinea-Bissau with Guinea's code; the sources name Senegal, Guinea-Bissau and the
    Gambia, so `content/wordlist.csv` still says GN for it.

### Consistency fixes across year 2 (including the 150 spot-checked words)

- **One first-language figure per language** (43 files, many of them spot-checked words). The reviewers chose
  figures independently, so I set one per language from the infobox or article:

  | Language | Figure | Source |
  |---|---|---|
  | Spanish | over 520 million | "more than 520 million native speakers" |
  | Afrikaans | about 7.2 million | |
  | Arabic | about 411 million | infobox, native speakers of all varieties; the 380 million in the text includes non-native speakers |
  | Bengali | over 242 million | |
  | Czech | about 9.8 million | |
  | Fijian | 350,000–450,000 | |
  | Galician | about 1.56 million | L1; the 2.4 million is "some competence" |
  | Iban | about 2.45 million | |
  | Indonesian | about 80 million | |
  | Italian | about 64 million | |
  | Malay | about 80 million | "first language by about 80 million" |
  | Māori | about 50,000 | the infobox's first figure, "well or very well"; 186,000 is "some knowledge" |
  | Ojibwe | about 50,000 | |
  | Turkish | about 85 million | |
  | Scots, Scottish Gaelic, Welsh | `unknown` | the sources give only counts of people in one country who can speak it |

  Statements in culture text and facts that quote a different figure with its own label ("around 90 million
  speakers", "more than 640 million speakers total") were left as they are, because they are sourced.
- **Pins:**
  - The Malaysia pin the drafts used (3.7, 109.7) is in the South China Sea. Iban words (bejalai, ruai) now sit
    in Sarawak (2.5, 113.0). mamak and rojak, and year-1 lepak, use the peninsula point year 1 already uses
    (4.2, 101.97).
  - wau moved to Kelantan.
  - The France pin 42.5, −2.9 is in Spain. flaneur moved to Paris, rauxa moved to Roussillon (plus an Alghero
    pin in Italy), guinguette moved to central France, and year-1 fest-noz moved to Brittany (48.2, −2.9).
  - Reviewers moved pins to the region the sources name for banjar (Bali), ulos (Lake Toba), avakaya (Andhra
    Pradesh), yollotl (Valley of Mexico), nuraghe (Sardinia), etxe (French Basque Country), kookaburra and bilby
    (New South Wales), toboggan (Nova Scotia) and chuño (Peru instead of Spain and Mexico).
- **Three new Wikipedia word articles**, fetched with the pipeline fetcher (`fetch.fetch_wikipedia_word`, paced 2 s
  apart). Each was saved into the word's raw file (`wikipedia_word`, with `wikipedia_word_refetched`):
  - mugam-aze: Mugham, revid 1376244896. The entry's only meaning had been "mugham".
  - lavani-mar: Lavani, revid 1383170725. This was a task 165 "thin source" concern.
  - meltemi-ell: Etesian, revid 1378184207.

  I also tried Loi Krathong, Hlonipha, Bayanihan, Dugnad, Hakawati and Mianzi. The fetcher's title rules (the
  word capitalised, "(philosophy)", "(concept)") don't reach those pages, so they still need a fetch by exact title.
- **An independent check** by another Opus reviewer, given only the brief and the sources, re-checked a random 30 of
  the 215 (seed 547). 26 were right. One had a real error: fado's meaning stated the Wikipedia "in popular belief"
  description as fact, and it is now hedged. Three had wording problems: a dropped "traditionally" in warung, an
  unsupported link in jólabókaflóð, and an unsourced romanisation in misti. All four are fixed.

### Year-1 fixes in the same pack

- **Map pins (YEAR2_REVIEW item 7):**
  - pono and pāhoehoe: Montana → Hawaiʻi (20.7, −156.3).
  - umu's American Samoa pin: Montana → −14.271, −170.7.
  - bula: longitude 163.9 → Fiji (−18.1, 178.0).
  - meur ras: UK centre → Cornwall (50.4, −4.9).
  - Also lepak and fest-noz (see above).
- **Sources pointing to Wikipedia pages that don't exist (23 year-1 words).** jeong, kaamos, ruska, coyotl, bazar,
  utepils, meur ras and 16 others listed a source such as "Jeong (philosophy)" with revid 0. `fetch.py`
  treated the API's `"missing": ""` as "page exists", because an empty string is falsy in Python. No text or fact
  was taken from them, since their extracts were empty, but the app credited a dead link. They are removed, and three
  related changes stop this happening again:
  - `fetch.py` now checks for the `missing` key (new test `test_wikipedia_word_null_when_api_marks_page_missing`).
  - `word.schema.json` requires `sources[].revid ≥ 1`.
  - CONTENT_FORMAT.md says so.
- `fetch.py`'s User-Agent now names the real account `agent7jacob-7177`, like the other tools and CONTENT_FORMAT.md.

### Pack 6

730 scheduled ids, 730 approved words, schedule unchanged from pack 5. 275 words differ from pack 5:

- the 215;
- 31 spot-checked year-2 words with the speaker or pin fixes, and the Lavani rewrite;
- 29 year-1 words with pins and dead sources.

`validate.py` reports 0 failed on all 750 word files and on the pack. pytest (with `shapely`, as CI installs it)
passes 239 tests.

### Items Jacob may want to look at (task 547)

1. **Headwords that are English Wiktionary entries** (20 in the 215): yam, cooee, pecan, mokoro, balafon, kora,
   djembe, bayou, billabong, kookaburra, quokka, bilby, gumbo, lagniappe, muskeg, toboggan, vuvuzela, kwela, marimba
   and injera. Each entry now says that the word is the English form and gives the source-language form where the
   sources have one (kɔ́ra, madimba, bayuk, gombo, maskēk…). The cleaner fix is to use the native form, or to swap in a
   reserve. **yam-wol** is the weakest: the Wolof word is ñàmbi "cassava", Wiktionary only says "likely", and the
   list's reason ("a word for eating") describes nyam, not yam.
2. **List angles the sources don't support** (the entries are now neutral, so they may read flatter than the list
   promised): ajrak, aşıq, avakaya, botho, dustsceawung, etxe, Feierabend, fogolâr, garoa, godhuli, guinguette,
   hakawati, isibongo, kanga, karai, kaskazi, kayal, kocsi ("gave the world coach"), kosam, mai sung, once
   (Chile), pardis ("relative of paradise"), pololo (Chile), rauxa, stoep, tiare and yhyakh.
3. **Thin sources where a Wikipedia article would help:** Loi Krathong, Hlonipha, Bayanihan, Dugnad, Hakawati, Face
   (social concept) for mianzi, Tapa cloth for hiapo, Talka, Turangawaewae and Posidelki. These need a fetch by exact
   title (see above).
4. **Speaker figures that a human may prefer otherwise:**
   - tachles: 20 million, from an infobox figure with "citation needed"; the article says over 9 million.
   - bilby: the infobox says 1,065 and the article 105.
   - kookaburra: 1,479 (census), not labelled L1.
   - muskeg: Cree 86,475 is all speakers.
   - talofa: 510,000 may include L2.
   - paj ntaub: White Hmong is now `unknown`.
   - Galician: 1.56 million counts Galicia only.
5. **Pins still at a country centre:** the US-mainland words (still the open item 6), Australia (quokka, billabong),
   India (kayal), Italy (fogolâr), Spain (lareira) and the Norway point 69.2, 15.5 (north of the Arctic Circle) that
   all Norwegian and Sámi words share.
6. **Year 1 was not reviewed.** Year 1 still has its own speaker figures, for example Spanish "about 636 million",
   Russian "over 210 million" and French "about 310 million", which year 2 now corrects to first-language counts. So
   the same language can show a different number in each year.
