# Word of the World — Android App Plan

> **For Hermes:** Execute via `github-project-delivery` (phased GitHub Project, cost-tiered owners). Do NOT implement until Jacob approves this plan and answers the decisions in §8.

**Goal:** A native Android app that introduces one new word from a world language each day — its meaning, origin (etymology), where in the world it comes from, the language it belongs to, the culture around it, and interesting facts.

**Architecture:** Client-only Kotlin + Jetpack Compose app. Word content is a curated, versioned JSON content pack: a seed copy is bundled in the APK (works fully offline) and newer packs are fetched from GitHub Pages. No backend, no API keys, no LLM calls from the phone — so running cost is $0 and every fact can be reviewed before users see it.

**Tech Stack:** Same proven stack as `tech-updates-android` — AGP 9.5.x, Kotlin 2.4.x, Compose BOM 2026.11, Room, DataStore, Ktor + kotlinx-serialization, WorkManager, Coil; ktlint, detekt, Kover, Roborazzi; GitHub Actions CI. Content pipeline in Python (`tools/content/`).

---

## 1. Product scope (MVP)

**Today screen (the core)**
- Word hero card: word in native script + transliteration + IPA, part of speech, meaning, example sentence.
- 🔊 Pronunciation via Android TextToSpeech when the device has that language's voice; IPA always shown.
- Sections (scroll or tabs):
  1. **Origin** — etymology as a timeline (e.g. Proto-Indo-European → Sanskrit → Hindi → English loanword), with eras.
  2. **Where in the world** — offline world map highlighting the region(s)/countries where it's spoken, plus a pin.
  3. **Language** — name (native + English), family path (e.g. Austronesian → Malayo-Polynesian → Tagalog), script, approx. speakers.
  4. **Culture** — 1–2 short paragraphs on the custom/context behind the word.
  5. **Fun facts** — 2–4 bite-sized facts, each with a source link.

**Around it**
- **Explore**: archive of past words; filter by continent / language family; search.
- **Favorites** and "learned" marks (Room).
- **Share** a word as an image card.
- **Daily notification** (opt-in, user-chosen time, WorkManager, Android 13+ permission prompt).
- Material 3, light/dark/dynamic colour, app icon, attribution/about screen.

**Out of scope for v1 (YAGNI):** accounts, quizzes/streaks, audio recordings by native speakers, user submissions, ads, in-app LLM generation. Candidates for v1.1 once v1 ships.

**Daily word rule:** deterministic and offline — the pack carries an ordered schedule; today's word = schedule[daysSince(launchDate) mod size]. Everyone sees the same word on the same day.

## 2. Content — the real hard part

Accuracy matters more than code here: LLMs invent etymologies easily. So content is **grounded, cited and reviewed**, never generated on the phone.

**Schema (per word, `content/v1/words.json`)**
`id, word, native_script, transliteration, ipa, part_of_speech, meaning, example, language {name, native_name, iso639_3, family_path[], script, speakers_approx}, regions [{country_iso2, name, lat, lon}], etymology [{stage, form, language, era}], culture, facts [{text, source_url}], related_english[], sources[], reviewed_by, pack_version`

**Pipeline (`tools/content/`, all free)**
1. `fetch.py` — pull etymology/definition sections from **Wiktionary** and language facts from **Wikipedia** (public APIs, CC BY-SA 4.0) into `raw/<id>.json`.
2. `draft.py` — local Qwen (agent07, free) writes culture + facts **using only the fetched text**, each fact tagged with its source URL.
3. `validate.py` — JSON schema, required fields, every fact has a source, coordinates/ISO codes valid, no duplicate words, script renders (font coverage check).
4. **Review**: Agent7's Qwen does an independent fact-check pass against the raw sources; Opus spot-checks ~15% plus every item either model flagged; Jacob (optionally with Preeti/kids) reviews a sample for tone and cultural respect.
5. `build_pack.py` → versioned pack → bundled into `shared/src/commonMain/composeResources/files/` and published to gh-pages.

**Launch set (decided): 365 words** (a full year), produced in 4 batches of ~90 so the pipeline is proven on batch 1 before scaling. Balanced across all inhabited continents and ~80+ languages, including non-Latin scripts (Devanagari, Arabic, CJK, Cyrillic, Ge'ez, Hangul, Thai…) and RTL. More are added later via pack updates, with no app release needed.

**Licensing:** Wiktionary/Wikipedia text is CC BY-SA → the pack is published CC BY-SA with attribution shown in-app and in the listing. No Etymonline or other copyrighted sources.

## 3. Technical design

- **Modules/packages** (single `app` module, package-by-feature): `data/pack` (asset loader, remote updater with ETag + version check, Room cache), `data/user` (favorites, learned, settings via DataStore), `domain` (DailyWordSelector, models), `ui/today`, `ui/origin`, `ui/map`, `ui/explore`, `ui/settings`, `notify`.
- **Map:** Natural Earth (public domain) 110m country shapes simplified to a small bundled file, drawn with Compose Canvas; highlight by ISO code. No Google Maps SDK, no key.
- **Fonts:** rely on system Noto; `validate.py` flags glyphs not covered on API 26 so we can bundle a subset font only if needed.
- **Min SDK 26, target latest (37)**, R8 on for release, cold-launch crash gate before any APK goes out.

## 4. Who does what (cost tiers, local first)

- **Opus (me):** architecture, task breakdown, reviews, content spot-check, release decisions — kept small.
- **agent07 local Qwen worker (free):** repo skeleton from the tech-updates template, schema + validator, content drafting, docs, store text later.
- **Agent7 (219, free, has KVM):** independent content fact-check, emulator tests, screenshots, a11y checks, test-writing.
- **Claude Code — Sonnet (your Pro plan, low use):** the trickier features only — pack updater, map rendering, share card, notifications.
- **GitHub Actions (free, public repo):** CI gate, emulator matrix API 26/30/35, release bundle.
- **You:** decisions, Play Console items, content sample review, testers.

## 5. Phases (check-in with you at the end of each)

**Phase 0 — Setup**
- Repo + GitHub Project board, labels, milestones, epics (Opus).
- Skeleton copied from `tech-updates-android` build conventions; CI `build` job with gate `assembleDebug lintDebug ktlintCheck detekt testDebugUnitTest`; branch protection (Qwen worker + Opus).

**Phase 1 — Content pipeline + first 90 words**
- Schema + `validate.py` with tests (Qwen worker).
- `fetch.py` Wiktionary/Wikipedia fetcher (Qwen worker; Sonnet if it stalls).
- Word list of 365 (Opus proposes, you approve) → batch 1 (~90): draft (Qwen) → fact-check (Agent7) → spot-check (Opus) → your sample review → tune prompts → batches 2–4 run in the background while Phase 2 is built (app ships only when all 365 pass review).
- Natural Earth map asset prep (Qwen worker).

**Phase 2 — Core app**
- Data layer: pack loader, Room cache, DailyWordSelector (TDD) (Qwen worker).
- Today screen + Origin timeline + Language/Culture/Facts sections (Sonnet).
- World map component (Sonnet).
- Explore/search/filters, favorites (Qwen worker).
- Remote pack updater (Sonnet); TTS pronunciation; share card; daily notification (Sonnet).
- Theme, icon, about/attribution screen (Qwen worker).

**Phase 3 — Testing & polish**
- Unit tests ≥70% on data/domain (Kover); Roborazzi screenshot goldens incl. RTL + non-Latin scripts.
- Emulator tests on Agent7 + CI matrix; accessibility checks; TalkBack labels; cold-launch gate.
- Debug APK for you to try (sent here when you ask).

**Phase 4 — Play Store**
- Release signing (upload key in GitHub Secrets), AAB build in CI.
- Listing text, screenshots, privacy policy on gh-pages (app collects no personal data), Data safety, content rating.
- Internal → closed test (12 testers × 14 days if personal account) → production.

## 6. Admin activities (need you)
1. **Google Play developer account** — reusing the Tech Updates account (no new fee). If it's a personal account created after Nov 2023, the 12-tester/14-day closed test applies per app.
2. **Closed-test testers** — 12 Gmail addresses for 14 consecutive days (personal accounts). Family/friends count.
3. **Upload key backup** — I generate it; you keep an offline backup of keystore + passwords (never via chat).
4. **Content review** — ~20 min per batch (4 batches) reviewing a sample for tone and cultural respect; plus approving the 365-word list.
5. **Contact email** for the store listing.

## 7. Cost
- Running cost: **$0** (no backend, free public data, free CI on a public repo).
- One-time: none (existing Play account).
- Claude Pro: Sonnet only for ~5 feature tasks; usage reported per phase.

## 8. Decisions (answered 2026-11-29)
1. Repo: `agent7jacob-7177/word-of-the-world-android`, public.
2. Package: `com.code7.wordoftheworld` (permanent).
3. Store name: "Word of the World" (availability to be checked).
4. Content: curated, grounded, cited, reviewed pack.
5. Launch size: 365 words.
6. Play account: reuse the Tech Updates developer account.

## 9. Risks
- **Wrong etymologies / facts** → grounded drafting, mandatory citations, two-model check + human sample review.
- **Cultural insensitivity or stereotypes** → review guidelines in the drafting prompt, your sample review, easy "report an issue" link (mailto) in-app.
- **Rare script rendering on old devices** → validator font check, screenshot tests on API 26.
- **CC BY-SA obligations** → attribution screen, pack license file.
- **Play "minimal functionality"/"repetitive content"** → native features (map, archive, notifications, share) give it substance.
- **Pro quota** → Sonnet only where local agents struggle.

Documentation: build guide + content pipeline guide in `agent-notes/02_Technical_Guides/`.

## 10. Explore rethink: a map of all 365 words (#337, design only, awaiting Jacob's approval)

Designs: `docs/design/explore/board.jpg` (9 screens), `flow.mp4` (motion), `main.html` (source; `main.html?only=N` shows one
screen, and each screen's CSS keyframes give the timings). The demo date is Thu 11 Feb 2027 = day 42 of the pack. All copy,
countries and dates come from `assets/content/pack.json` and the map is `assets/map/countries.json`, projected like
`Equirectangular.project(…, DisplayLatitudes)`. Nothing has been built yet.

**Why:** Explore lists `DailyWordSelector.pastWords` only, so on day 1 it shows one card and one pin (golden
`explore_phone.png`), which is the same as Today. Other weaknesses in the current screen: the map card is 120dp tall, and the
`MapPin` overlay boxes are never offset, so they all stack at the card's top-left. Unselected continent chips hide their
colour dot, and nothing gives you a reason to come back.

### How each of Jacob's points is met
| Jacob's point (2026-12-02) | Design |
|---|---|
| A world map of all 365 words | Screen 1. A large dark map card (330dp) drawn at 2.5× the card width, with pan and pinch. It opens centred on today's pin. There is one pin per country (103 countries, and India alone has 30 words), and a `5/30` badge appears on countries with 8 or more words. |
| Unlocked vs locked look | Unlocked: a filled pin in the continent accent with a white ring; today's pin also pulses and carries a "Today" tag. Locked: a hollow ring. A legend shows "42 unlocked ○ 323 locked". |
| Past and today's words open as now | Screen 2. Tapping a pin opens a peek card (continent gradient, kicker, word, meaning). "Open word →" runs the existing `wordSharedBounds` transition to the unchanged Word page. |
| Locked pin: teaser with country and continent, word hidden, "unlocks in N days" | Screen 3. The sheet shows the flag, the country, a continent dot, shimmering placeholder bars (always 3, so they don't give away the word's length) and a countdown ring with "Unlocks in 12 days · Tue 23 Feb". It also says "The word, its language and meaning stay hidden until that day." |
| List view toggle with locked cards | Screen 5. A Map / List segmented toggle. The list shows Unlocked (newest first, today as a wide card), then Locked (soonest first). Locked cards are grey with a dashed outline and show the flag, country, continent and a "Tomorrow" / "in N days" pill. |
| Search and filters over unlocked words, and say which | Screen 6. **Text search covers unlocked words only.** Locked words are left out and not counted, and the placeholder reads "Search 42 unlocked words". Screen 9: **the continent filter keeps locked cards (greyed)**, because the continent is already public on the teaser. |
| Progress / collection hook | The "42 of 365 unlocked · 32 countries" line and bar sit under the title. Tapping it opens **Your atlas** (screen 7): a ring, "32 of 103 countries", per-continent bars (Asia 16/145 … South America 2/20), "Coming this week" (flags only) and the next milestone ("50 words on Fri 19 Feb"). An "Unlocks tomorrow · 🇰🇭 Cambodia · Asia" row sits under the map. |
| Empty-ish first-day state | Screen 8 (Fri 1 Jan 2027). Only 木漏れ日 (Japan) is lit and the other 364 pins are hollow. A one-time coach mark sits under the pin: "Every pin is one of the 365 words. One unlocks each day." Tomorrow's teaser shows Portugal · Europe. |
| Country with many words | Screen 4 (dark). Tapping India opens a sheet: "5 of 30 unlocked", unlocked cards first, then locked teasers, and "See all 30". |
| Light and dark | Screens 4 and 9 are dark. The map stays on a dark card in both themes (as #149 does), and every colour is a `Theme.kt` role or a `ContinentPalette` stop. |

New compared with today's app: locked words, per-country clusters, pan/zoom, the peek/teaser/country sheets, the Map/List toggle, the Atlas screen, the coach mark and the next-unlock row. Unchanged: the Word page, the shared-bounds transition, the search fields (word, transliteration, meaning, language), continent chips, the "✓ learned" badge and the Passport stamps.

### Open decisions (my recommendation first)
1. **What a pin tap does.** I recommend a peek card, then "Open word" (as designed). The alternative is opening the Word page directly. Pins are close together on a pannable map, and the peek card makes a mis-tap cheap.
2. **Teaser fields.** I recommend country, continent and unlock date only. The language would give the word away for most countries; the category is a possible extra hint.
3. **Search vs locked words.** I recommend excluding locked words *and* not counting them, because a count like "2 locked matches for *rain*" leaks the meanings. The continent filter keeps locked cards greyed.
4. **List order.** I recommend unlocked newest first, then locked soonest first. The alternative is one calendar-ordered list.
5. **After the last scheduled day** (the schedule wraps): everything stays unlocked and the atlas shows "N of N · complete", with no re-locking. Words added later by a pack update become locked pins by their schedule position. Year 2 (task 165) is such an update: the pack schedules 730 words, so day 366 (1 Jan 2028) shows the first year-2 word, the year-1 words stay unlocked, and "complete" moves to day 730. During year 1 the progress line therefore reads "N of 730".
6. **Before launch** (now until 1 Jan 2027): Explore uses the same rule as Today. Task 551 changed it: every word from day 1 up to and including today's word (`schedule[daysSince(launch) mod size]`, so before launch the schedule wraps and today's word sits near the end) is unlocked as a preview, with a note that the calendar starts again from day 1 on launch day. Unlocking depends only on the pack's launch date and the calendar date; there is no install or first-run date.
7. **Map fit.** I recommend 2.5× width with pan and pinch. Fitting the whole world in the card (332×133dp) makes 103 pins untappable.
8. **What progress counts.** Explore counts *unlocked* (calendar). Passport keeps *stamped* (quiz). Learned marks keep their badge. I recommend not merging these.
9. **Where the atlas lives.** I recommend a screen pushed from the progress line. The alternative is a third tab inside Passport.
10. **Map/List choice.** I recommend remembering it for the session only (`rememberSaveable`) rather than a new setting.

### Build tasks (one PR each; gate: `./gradlew assembleDebug lintDebug ktlintCheck detekt testDebugUnitTest verifyRoborazziDebug`)
| # | Task | Files | Size | Done when |
|---|---|---|---|---|
| E1 | Calendar model: `DailyWordSelector.calendar(pack, today): List<ScheduledWord(word, dayIndex, unlockDate, unlocked)>`, with `pastWords` kept for Today | `domain/DailyWordSelector.kt`, `DailyWordSelectorTest.kt` | S | Tests cover day 1, day 42, pre-launch, day ≥ 365 (all unlocked) and pack updates |
| E2 | `ExploreUiState`: unlocked/locked lists, country clusters (`iso`, lat/lon of the first word, unlocked/total), per-continent progress, next unlock. Text search filters unlocked words only, and the continent filter applies to both | `ui/explore/ExploreViewModel.kt`, `ExploreViewModelTest.kt` | M | VM tests for the search exclusion, filter, clusters and counts |
| E3 | Map mode: `ExploreMap` (canvas pins drawn with the same projection as `WorldMap`, today pulse and tag, count badges, pan and pinch via `transformable`, opens centred on today, tap hit-testing within 24dp). Delete the stacked `MapPin` boxes | `ui/explore/ExploreMap.kt`, `ui/map/WorldMap.kt` (expose projection/pan), `strings_explore.xml` | L | Goldens `explore_map` (light/dark) and `explore_first_day`; each cluster is a TalkBack node ("India, 5 of 30 unlocked"); reduce motion respected |
| E4 | Sheets: unlocked peek → `onOpen(id)`, locked teaser with countdown ring, country sheet | `ui/explore/ExploreSheets.kt` | M | Goldens `explore_peek`, `explore_locked_teaser`, `explore_country_dark`; the teaser never renders word, language or meaning (test) |
| E5 | List mode: Map/List toggle, sections, `LockedWordCard` | `ui/explore/ExploreScreen.kt`, `ui/explore/LockedWordCard.kt` | M | Goldens `explore_list` and `explore_list_dark`; the toggle state survives rotation |
| E6 | Search and filter copy: "Search N unlocked words", the result line, the locked note, chip counts and the dot visible when unselected | `ExploreScreen.kt`, `strings_explore.xml` | S | Goldens `explore_search` and `explore_filter_dark` |
| E7 | Progress line + Atlas screen (ring, continent bars, coming this week, milestone) | `ui/explore/AtlasScreen.kt`, `ui/navigation/*`, `strings_explore.xml` | M | Goldens `atlas` (light/dark); navigating back returns to Explore with its state kept |
| E8 | First-day coach mark (`exploreCoachSeen` in `SettingsRepository`) + "Unlocks tomorrow" row | `SettingsRepository.kt`, `ExploreScreen.kt` | S | The mark shows once, and "Got it" persists it (test) |
