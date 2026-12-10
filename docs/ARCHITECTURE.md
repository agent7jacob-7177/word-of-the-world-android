# Architecture — Word of the World

| Item | Value |
|---|---|
| Package | `com.code7.wordoftheworld` |
| Min SDK | 26 |
| Target | 37 |
| Compose BOM | 2026.11 |

## Overview

A client-only Kotlin + Jetpack Compose app. Word content lives in a curated,
versioned JSON content pack: a seed copy is bundled in the APK (works fully
offline) and newer packs are fetched from GitHub Pages. No backend, no API
keys, no LLM calls from the phone.

## Modules (Android and iOS)

The app is Kotlin Multiplatform + Compose Multiplatform (ADR 0002 in tech-updates-android):

| Module | Holds |
|---|---|
| `:shared` `commonMain` | Data layer (Room KMP, DataStore, Ktor, pack loading), domain, the whole Compose UI, ViewModels, navigation; strings and the bundled pack, map and audio clips as Compose resources (`composeResources/`) |
| `:shared` `androidMain` | Android actuals: framework SQLite driver, TextToSpeech, MediaPlayer clips, share card (Canvas + share sheet), locale formatting |
| `:shared` `iosMain` | iOS actuals and `MainViewController()`: bundled SQLite driver, AVSpeechSynthesizer, AVAudioPlayer, local notifications, share card (Skia + UIActivityViewController) |
| `:app` | Thin Android shell: `WotwApp`, `MainActivity` (calls `App()`), WorkManager notification worker, launcher icon and manifest |

Platform-specific calls go through `expect`/`actual` (mostly in `platform/`); `commonMain` imports no
`java.*`/`android.*`. The UI uses `ui.res.stringResource`, which formats `%d` with the UI locale like
Android's resources do. UI tests and Roborazzi goldens stay in `:app` (`:shared` is a friend module of
its unit tests); data and domain tests live in `:shared` (`commonTest` runs on iOS too).

## Package layout

| Package | Purpose |
|---|---|
| `data/pack` | Asset loader, remote updater (ETag + version check), Room cache |
| `data/user` | Favorites, learned marks, settings via DataStore |
| `domain` | DailyWordSelector, shared models |
| `ui/today` | Today screen — word hero card, pronunciation, sections |
| `ui/origin` | Origin timeline — etymology stages with eras |
| `ui/map` | World map — Natural Earth shapes drawn with Compose Canvas |
| `ui/explore` | Archive of past words — filter by continent / language family, search |
| `ui/settings` | Settings — favorites management, notification opt-in |
| `notify` | Daily notification (WorkManager, Android 13+ permission prompt) |

## Content pack flow

1. **Bundled asset** — `shared/src/commonMain/composeResources/files/` contains the initial pack
   (`content/v1/words.json`) shipped with the APK.
2. **Remote fetch** — On launch the app checks for a newer pack on GitHub Pages
   using an ETag and `pack_version` field. If updated, it downloads and caches.
3. **Room cache** — The pack is persisted in Room so the Today screen and
   Explore work offline after the first fetch.

## Daily word rule

The pack carries an ordered schedule. Today's word is deterministic:
`schedule[daysSince(launchDate) % size]`. Everyone sees the same word on the
same day, and the rule works fully offline.

## Map

Country shapes come from Natural Earth (public domain), 110 m resolution,
simplified to a small bundled file. Drawn with Compose Canvas, highlighted by
ISO 3166-1 alpha-2 code. No Google Maps SDK, no API key required.

## Content licensing

Word content is derived from Wiktionary and Wikipedia under CC BY-SA 4.0.
The pack is published CC BY-SA with an attribution screen in the app and in
the store listing.

## Testing gate

CI runs `assembleDebug lintDebug ktlintCheck detekt testDebugUnitTest :shared:testAndroidHostTest
koverVerifyApp verifyRoborazziDebug` on every push. Unit tests target ≥70 % coverage on data/domain layers.
Roborazzi screenshot goldens cover RTL and non-Latin scripts.
