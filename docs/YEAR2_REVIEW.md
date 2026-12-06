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

1. **The random sample is the main finding.** All 38 randomly chosen words needed fixes. So the 215 words that were not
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
7. **Year 1 has the same pin bug** (I did not fix it here):
   - pono-haw, pahoehoe-haw and umu-smo are pinned in Montana;
   - bula (Fiji) has longitude 163.9;
   - meur-ras (Cornwall) is at the UK centre.

   These are coordinate-only fixes for a later pack.
8. **No pronunciation audio for year 2:** `audio.py` was not run, so year-2 words use the device's text-to-speech.
9. **Rendering:** Manchu, Syriac, Ol Chiki, Meetei Mayek and Javanese have not been checked on an old phone (as noted
   in YEAR2_WORDLIST.md).
