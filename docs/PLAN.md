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
5. `build_pack.py` → versioned pack → bundled into `app/src/main/assets/` and published to gh-pages.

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
