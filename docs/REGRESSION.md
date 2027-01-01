# Regression suite: critical user journeys

Twelve journeys to check before a release. The five marked **SMOKE** run on every build.

This document says what to check. "Covered" below means an existing test exercises part of the journey, not all of it.
All twelve journeys and the tablet layout have [Maestro flows](#running-the-regression-flows), which go as far as a tap
test can. Each journey lists what is left to a manual step. CI does not run the flows.

## How to run

| | |
|---|---|
| Android phone | API 35 emulator or device. CI's `instrumented` workflow also runs API 26 and 30 |
| Android tablet | e.g. 1280×800 dp, both orientations |
| iPhone | current simulator or device (CI uses iPhone 18 Pro) |
| iPad | 11" portrait and 13" landscape |

- **Smoke:** R1, R2, R4, R6, R7 on one Android phone and one iPhone, in that order, from a fresh install. Run them in
  airplane mode: the whole smoke set must work offline.
- **Full (release):** R1–R12 on all four device classes.
- **A crash, ANR or blank screen fails the journey**, whatever the listed steps say.
- **Dates:** words depend on the device date. The pack launches on 2027-01-01 with 730 scheduled days. Do not hard-code
  today's word in a check. Before launch the schedule wraps, and every word up to today's position is an unlocked preview.
- **Fixed words:** `komorebi-jpn` (day 1, no recording) and `saudade-por` (day 2, has a recording and an English use).

## Running the regression flows

The journeys are automated as [Maestro](https://maestro.mobile.dev) 2.13 flows in `.maestro/`, one set of YAML for
Android and iOS, plus `tablet-orientation.yaml` for the layout in portrait and landscape. They find elements by visible
text or by test id (`Modifier.testTag`, which is the resource id on Android and the accessibility identifier on iOS).
Every flow starts from cleared app data, so **they erase the app's progress on the device**. `maestro test .maestro/`
runs everything; add `--include-tags=smoke` for the five smoke journeys.

Android (one phone emulator or device; the flows switch airplane mode on and off themselves):

```sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
maestro test .maestro/
```

iOS (a booted iPhone simulator, on a Mac with Xcode and XcodeGen):

```sh
cd iosApp && xcodegen generate
xcodebuild -project iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' -derivedDataPath build/DerivedData CODE_SIGNING_ALLOWED=NO build
xcrun simctl install booted build/DerivedData/Build/Products/Debug-iphonesimulator/*.app
cd .. && maestro test .maestro/
```

With more than one device attached, name it: `maestro --device <id> test .maestro/`. A single journey:
`maestro test .maestro/r4-quiz-to-stamp.yaml`.

What a tap test cannot prove is listed as **Manual** under each journey. The iOS simulator has no airplane mode, so
there the flows do not prove offline behaviour.

So far run: R1, R2, R4, R6 and R7 on an Android phone and tablet, an iPhone and an iPad (2026-12-23); R3, R5, R8–R12 and
the tablet layout flow twice each on an API 35 phone emulator and a 1280×800 dp API 35 tablet emulator (2026-12-27 and
28). Of those eight, on iOS 27.3 simulators (iPhone 18 Pro and iPad Pro 11-inch, 2026-12-28 and 29; builds noted below):

| Flow | iPhone | iPad |
|---|---|---|
| R3 | passed twice | passed twice (about 16 min a run) |
| R5 | passed twice (about 17 min a run, before launch) | passed twice (12–13 min a run, 2027-01-01, with the #229 fix) |
| R8 | passed twice (31–32 min a run) | passed twice (26 min a run) |
| R9 | passed twice | passed twice |
| R10 | passed twice | passed twice |
| R11 | passed twice | passed twice |
| R12 | passed twice | passed twice |
| Tablet layout | passed twice (36 min a run) | passed twice (30–32 min a run) |

The runs were very slow (single steps took up to 90 s), mostly with both simulators running at once.
The R5 and iPad tablet passes come from a later run the same day with one simulator at a time; R5 and iPad runs stayed slow.
A last iPhone-only run that evening added the second R3 pass and the iPhone tablet-layout pass. The tablet flow first
failed there on a 90 s scroll timeout in landscape, so its scroll timeouts are now 240 s. Its second run, one R8 run and
one R11 run never started: the Maestro iOS driver was not ready within 180 s. Still open on iPhone: a second pass of the
tablet layout and R11, and two passes of R8.

An iPad-only run late on 2026-12-28 used a build of `cec0fc6`, which includes #226. The other iOS passes above are from
the build of `6eebd00`. R3 first failed there: in portrait the word page is a short pane, its section tabs are below the
fold, and `common/word-back.yaml` swiped from them. It now swipes only when they are visible, and R3 then passed twice.
The R8 pass used the helper as it was before that change. R3, R4, R6, R7, R8 and the tablet layout flow use the helper;
of these, only R3 on the iPad and R8 on the iPhone (below) were run again after the change. None was run on Android. One R3, one R8, one R11 and one R5
run never started (driver not ready within 180 s, four in a row); after a fresh boot of the simulator R3 ran and passed.
At the end of that run the iPad still lacked a second pass of R8 and of R11, and both R5 passes; all came later (below).

An iPhone-only run on 2026-12-29, one simulator at a time after a fresh boot, used the `cec0fc6` build and the current
helpers: R8 passed twice and R11 passed once more (27 min). Still open on iPhone: a second pass of the tablet layout flow.
It was started too late to finish within the run and was stopped after about two minutes, so that start is not a result.

A later iPad-only run on 2026-12-29 (same `cec0fc6` build, fresh boot) passed R8 (26 min, current helpers) and R11
(24 min), so both now have two iPad passes. R5 ran once and failed after 22 min, scrolling for `explore-locked-0` under
the Europe filter; steps 1–3 and the switch to the filtered list passed, and steps 4–6 did not. This is the date, not the
app: before launch every word up to today's is unlocked, so on 2026-12-29 the only locked words were one South American
and one North American. The second R5 pass was not run. The same applies to iPhone and Android: the unchanged flow
cannot pass from 2026-12-29 to 2026-12-31 (on the 31st nothing is locked at all). Run it on iPad twice from 2027-01-01.

A last iPhone-only run on 2026-12-29 (same `cec0fc6` build, fresh boot, one simulator) passed the tablet layout flow with
the current helpers (36 min). That is its second iPhone pass, so all eight flows now have two passes on iPhone.

An iPad-only run on 2027-01-01 (same `cec0fc6` build, fresh boot, app reinstalled before each pass) ran R5 twice. Both
runs failed at `Asia · \d+ unlocked` in step 5 (after 11 and 12 min); steps 1–4, including the locked teaser under
Europe, passed, and step 6 did not run. **This is an app fault.** With 1 of 730 unlocked, choose Europe in the list (no
unlocked word yet), then Map, List and Asia: the list opens at "ASIA · 254 LOCKED", with the unlocked section and its
word above the top. The likely cause, from reading `ui/explore/ExploreScreen.kt` and not yet tested: the grid keeps its
first visible item by key, and the `locked` heading has the same key under every filter, so the unlocked section is
inserted above it. The flow is unchanged. The code is shared, so iPhone and Android are likely affected too; neither was
run after launch.

A last iPad-only run on 2027-01-01 used a new build of this branch with `main` merged in, which includes the fix for that
fault (#229), after a fresh boot with the app reinstalled before each pass. R5 passed twice (12 and 13 min), with the
check unchanged. All eight flows in the table now have two passes on iPad. R5 was not run again on iPhone or Android after
the fix.

### What runs automatically today

| Check | Where | When |
|---|---|---|
| JVM unit, Compose UI and Roborazzi golden tests | `ci.yml` | every PR and push to `main` |
| Android emulator smoke (`app/src/androidTest/…/SmokeTest.kt`), API 26/30/35 | `instrumented.yml` | every PR and push to `main` |
| Shared tests, iOS simulator build, launch screenshot of each main screen (`scripts/ios-screenshots.sh`) | `ios.yml` | PRs and pushes that touch the paths it lists |

Gaps that apply to every journey: CI runs no tap-driven UI test (the `.maestro/` flows are run by hand, on Android and
iOS; the iOS screenshots only prove that screens launch), it runs **no iPad or Android tablet emulator**, and the tablet
goldens are Robolectric renders on the JVM.

### Test paths

Short names below are relative to these roots:

- `app:` = `app/src/test/java/com/code7/wordoftheworld/`
- `shared:` = `shared/src/androidHostTest/kotlin/com/code7/wordoftheworld/`
- `common:` = `shared/src/commonTest/kotlin/com/code7/wordoftheworld/`
- `golden:` = `app/src/test/screenshots/` (PNG names)
- `smoke:` = a method in `SmokeTest.kt`

## Journeys

| id | Journey | Smoke | Network |
|---|---|---|---|
| R1 | First launch and welcome | yes | offline |
| R2 | Read today's word | yes | offline (source links online) |
| R3 | Hear the word | | offline |
| R4 | Daily quiz to passport stamp | yes | offline |
| R5 | Explore map, locked words, atlas | | offline |
| R6 | Explore list, search, filter, open a word | yes | offline |
| R7 | Favorites and learned marks persist | yes | offline |
| R8 | Share a word or stamp | | offline to create; the target app may need network |
| R9 | Daily notification | | offline |
| R10 | Settings: theme, about, links | | offline (links online) |
| R11 | Content update and app upgrade | | online, then offline |
| R12 | Day rollover and launch day | | offline |

### R1. First launch and welcome — SMOKE

**Data:** clean install; offline.

1. Install, turn on airplane mode, launch.
2. Wait for the welcome animation, then tap the start button.
3. Visit all four tabs.
4. Force-quit and relaunch.

**Expected:** the welcome shows once. Start opens Today with a word. Today, Explore, Passport and Settings all open.
The relaunch goes straight to Today.

- **Android / iOS:** same shared UI. On iOS, check the native launch screen hands over without a flash and the status bar
  icons are readable. A `-wotwScreen` launch argument skips the welcome, so do not use it for this journey.
- **Phone / tablet / iPad:** on tablets the content is centred; nothing is clipped in either orientation.
- **Covered:** `app:ui/intro/WelcomeScreenTest.kt`, `common:ui/intro/IntroOrbitTest.kt`,
  `shared:data/settings/SettingsRepositoryTest.kt`, `app:ui/navigation/WotwNavHostTest.kt`; `golden: welcome_phone,
  welcome_dark, tablet_welcome_*`; `smoke: bottomBarShowsAllTabs` (taps past the welcome); `.maestro/r1-first-launch.yaml`.
- **Manual:** the iOS launch-screen handover, status-bar readability, and tablet centring and clipping, all by eye.

### R2. Read today's word — SMOKE

**Data:** bundled pack; offline. Source links need network.

1. Open Today.
2. Check the date, word, transliteration, IPA, meaning and example.
3. Scroll to the end. Use the section tabs to jump between sections.
4. Check the origin timeline, map, language, culture, facts and sources.
5. Online only: open one source link and come back.

**Expected:** every section the word has is filled and readable, the map highlights the word's country, native scripts
render without missing-glyph boxes, and the link opens in the browser. Coming back keeps the app usable.

- **Android / iOS:** fonts are the system's, so check a non-Latin word and a right-to-left word on both.
- **Phone / tablet / iPad:** the page is capped at 640 dp and centred on wide screens.
- **Covered:** `app:ui/today/TodayScreenTest.kt`, `TodayViewModelTest.kt`, `app:ui/word/WordPageTest.kt`,
  `SectionsTest.kt`, `app:ui/origin/OriginTimelineTest.kt`, `app:ui/map/WorldMapTest.kt`,
  `common:ui/word/BidiIsolationTest.kt`; `golden: today_phone, today_dark, today_map, today_facts*, today_tablet,
  tablet_today_*, word_*`; `smoke: todayShowsWordWithFavouriteButton`; `.maestro/r2-read-today.yaml`.
- **Manual:** opening a source link in the browser (online); missing-glyph boxes, right-to-left layout and 640 dp
  centring, by eye.

### R3. Hear the word

**Data:** recordings are bundled (117 words); offline. The synthetic voice needs an English voice on the device.

1. Open a word with a recording (`saudade-por`) and tap **Say it**.
2. Open a word used in English but with no recording and tap **Say it**.
3. Open a word with neither.
4. On the recorded word, online: open the recording's credit link.

**Expected:** (1) the recording plays, labelled as a native speaker recording with its credit. (2) the device voice says
the English form, labelled as a synthetic English pronunciation. (3) no button. The sound wave animates while playing.

- **Android:** with no TTS engine or English voice, the app must not crash.
- **iOS:** repeat with the ring/silent switch on silent and record what happens; the code sets no audio session
  category. Test on a real device, not only the simulator.
- **Phone / tablet / iPad:** same.
- **Covered:** `shared:speech/AssetClipPlayerTest.kt`, `shared:domain/PronunciationChooserTest.kt`,
  `app:ui/word/ListenTest.kt`, `VoiceLabelTest.kt`, `app:speech/LanguageTagsTest.kt`;
  `golden: hero_recording_*, word_phone_recording_*, hero_english_voice_small_large_font`; `.maestro/r3-hear-word.yaml`
  (button and labels for the three kinds of word).
- **Not covered:** audible output, and the iOS clip player and pronouncer.
- **Manual:** **sound** (no tap test can hear it) and the sound wave, the credit link (online), a device with no English
  voice, and the iOS ring/silent switch on a real device.

### R4. Daily quiz to passport stamp — SMOKE

**Data:** bundled pack, local database; offline. Needs today's quiz not yet played.

1. On Today, scroll to Sources (or wait with the word on screen) until **Quiz unlocked** appears.
2. Tap **Play** and answer all four rounds (taps are enough; also try swipe on fact or fiction and drag on the tiles).
3. On the results, tap **See passport**.
4. Return to Today.
5. Force-quit, relaunch, open Passport.
6. Open the stamp, then play the practice quiz on that word page.

**Expected:** each answer gives right/wrong feedback. Results show score, XP and the new stamp. Passport shows the stamp,
its country on the map and a 1-day streak. Today says the quiz is done. All of it survives the relaunch. The practice
quiz adds XP but no stamp and no streak. Closing a quiz part-way records nothing.

- **Android:** system back during a quiz leaves it.
- **iOS:** there is no system back button; the quiz close button must always be reachable.
- **Phone / tablet / iPad:** quiz content is capped and centred; drag targets work in both orientations; the passport
  header shrinks on landscape phones.
- **Covered:** `app:ui/quiz/QuizScreenTest.kt`, `QuizViewModelTest.kt`, `app:ui/quiz/results/QuizResultsScreenTest.kt`,
  `app:ui/passport/PassportScreenTest.kt`, `PassportViewModelTest.kt`, `app:ui/today/TodayQuizTest.kt`,
  `shared:data/progress/RoomProgressRepositoryTest.kt`, `common:domain/quiz/SeededQuizGeneratorTest.kt`;
  `golden: quiz_*, results_*, passport_*, today_quiz_done, tablet_quiz_*, tablet_results_*, tablet_passport_*`;
  `smoke: dailyQuizEarnsAStampInThePassport`; `.maestro/r4-quiz-to-stamp.yaml`.
- **Manual:** swipe on fact or fiction, drag on the tiles, closing a quiz part-way, and tablet centring by eye.

### R5. Explore map, locked words and atlas

**Data:** bundled pack and map; offline.

1. Open Explore (first time shows a one-off coach mark; dismiss it).
2. Drag and pinch the map.
3. Tap a country pin, then an unlocked word, then **Open word**. Go back.
4. Tap a locked (hollow) pin or locked row.
5. In a country with several words, use **See all**.
6. Tap the progress line to open the atlas, then go back.

**Expected:** unlocked and locked counts add up to the total. A locked teaser shows country, continent and unlock date
and **never** the word, language or meaning. The dismissed coach mark does not return. Back from the atlas keeps the
search and continent filter.

- **Android:** system back closes an open sheet before leaving the screen.
- **iOS:** sheets close with their own button or a tap outside. Check pinch on a real device.
- **Phone / tablet / iPad:** on wide screens the whole world fits the map card; content is capped at 840 dp.
- **Covered:** `app:ui/explore/ExploreMapTest.kt`, `ExploreMapGeometryTest.kt`, `ExploreSheetsTest.kt`,
  `ExploreCoachMarkTest.kt`, `AtlasScreenTest.kt`, `app:ui/navigation/AtlasNavigationTest.kt`;
  `golden: explore_map*, explore_peek, explore_locked_teaser, explore_country_dark, explore_first_day, atlas*,
  tablet_explore_map_*, tablet_atlas_*`;
  `.maestro/r5-explore-map.yaml` (coach mark, drag, atlas, locked teaser, continent filter kept).
- **Manual:** pinch (multi-touch), tapping a country pin (pins are drawn on the canvas, with no test id), **See all**,
  system back on a sheet, and the 840 dp cap by eye.

### R6. Explore list, search, filter, open a word — SMOKE

**Data:** bundled pack; offline.

1. Open Explore and switch to **List**.
2. Search for part of an unlocked word's meaning.
3. Clear the search, select a continent chip, then tap it again.
4. Open a word from the list, check the origin section, go back.

**Expected:** search finds unlocked words only (word, transliteration, meaning, language) and says so. The continent
filter narrows both sections, with locked cards greyed. Back returns to the list with its state, and the opened word
shows a **learned** badge.

- **Android / iOS:** the keyboard must not hide the results; on iOS use the word page's back arrow.
- **Phone / tablet / iPad:** rotate with the search filled in; text, filter and mode stay. Check 320 dp width at 2× font.
- **Covered:** `app:ui/explore/ExploreListTest.kt` (includes state restoration), `ExploreScreenTest.kt`,
  `ExploreViewModelTest.kt`, `app:ui/detail/DetailScreenTest.kt`; `golden: explore_list*, explore_search,
  explore_filter_dark, explore_small_large_font, tablet_explore_list_*, tablet_word_*`;
  `smoke: exploreSearchAndDetailShowsOrigin`; `.maestro/r6-explore-list.yaml`, and rotation in
  `.maestro/tablet-orientation.yaml`.
- **Manual:** 320 dp width at 2× font, and the keyboard covering results, by eye.

### R7. Favorites and learned marks persist — SMOKE

**Data:** local database; offline.

1. Tap the heart on Today.
2. Open Passport → **Favorites**; the word is listed.
3. Open another word from Explore and favourite it.
4. Force-quit and relaunch; check Favorites again.
5. Remove one from the list and one from its word page.

**Expected:** hearts and the list always agree. Favorites and learned badges survive the restart. Removing both shows the
empty state.

- **Android / iOS:** same behaviour; each uses its own database file location, so check the restart on both.
- **Phone / tablet / iPad:** same; the list is capped and centred.
- **Covered:** `app:ui/favorites/FavoritesViewModelTest.kt`, `shared:data/user/UserRepositoryTest.kt`,
  `WotwDatabaseMigrationTest.kt`; `golden: passport_favorites*`; `smoke: toggleFavoriteAndCheckFavoritesList`;
  `.maestro/r7-favorites.yaml` (includes the restart).
- **Manual:** tablet centring, by eye.

### R8. Share a word or stamp

**Data:** offline for the image; sending may need network.

1. Tap share on Today, then on a word page.
2. Finish a quiz and share the stamp from the results.
3. Send to an app that shows the image (or save it). Repeat with a long word and a right-to-left word.
4. Cancel the share sheet.

**Expected:** an image card with the word, meaning, language, country and sources note, plus text. Nothing is cut off.
Cancelling returns to the same screen.

- **Android:** system chooser with an image preview.
- **iOS:** activity sheet. **Save Image** must work (photo-library permission prompt). The Android and iOS cards are
  rendered by different code, so inspect both.
- **iPad:** the sheet is a popover anchored mid-screen; it must not crash in either orientation.
- **Covered:** `app:share/ShareCardRendererTest.kt`, `ShareCardSharerTest.kt` (Android only);
  `.maestro/r8-share.yaml` (the share sheet opens and closes from Today, a word page and the results).
- **Not covered:** the iOS renderer and sheet.
- **Manual:** the image card by eye (long and right-to-left words), sending or saving it, and the iPad popover.

### R9. Daily notification

**Data:** offline. Needs notification permission.

1. Clean install. Settings → turn **Daily notification** on.
2. Accept the permission prompt.
3. Set the time a few minutes ahead and save. Leave the app.
4. Wait, then tap the notification.
5. Turn the switch off and set another near time.

**Expected:** the system asks for permission, the switch turns on, one notification arrives with that day's word,
tapping it opens the app, and nothing arrives once off. The time survives a restart.

- **Android 13+:** the prompt shows the first time the switch is turned on (`NotificationAccess.android.kt`). After a
  denial the switch stays off; once Android no longer shows the prompt, the switch opens the system settings instead.
  WorkManager may deliver late. Tapping opens Today.
- **Android 8–12:** no prompt.
- **iOS:** prompt on first enable. The next 30 days are booked in advance, and the banner also shows with the app open.
  Tapping opens the app but is not routed to Today. Denying leaves the switch off.
- **Time picker:** save with the **Done** inside the picker body. The dialog's other **Done** closes without saving.
- **Phone / tablet / iPad:** same.
- **Covered:** `app:notify/DailyWordWorkerTest.kt`, `NotificationSchedulerTest.kt`, `InitialDelayTest.kt`,
  `NotificationSyncTest.kt`, `app:ui/settings/SettingsViewModelTest.kt`;
  `.maestro/r9-daily-notification.yaml` (accepts the Android prompt; switch on and off, time saved over a restart).
- **Not covered:** denying the prompt, the tap, all of iOS.
- **Manual:** the iOS prompt, denying it on either platform, delivery at the set time (needs a real wait), tapping the
  notification, and that nothing arrives once off.

### R10. Settings: theme, about, links

**Data:** offline; the links need network.

1. Pick Light, Dark, then System, and change the system appearance while on System.
2. Relaunch.
3. Check the explorer card (level, stamps, streak) against Passport.
4. Open the content licence, code licence, privacy policy and **Report a problem**.

**Expected:** the theme applies at once, including system bars, and persists. The numbers match Passport. The version is
shown and the links open in the browser.

- **Android:** dynamic colour follows the wallpaper on Android 12+.
- **iOS:** no dynamic colour; check status bar icons when the app theme differs from the system's.
- **Phone / tablet / iPad:** content capped at 640 dp.
- **Covered:** `app:ui/settings/SettingsViewModelTest.kt`, `common:data/settings/ThemeModeTest.kt`,
  `app:ui/navigation/SmallScreenLayoutTest.kt`; `golden: settings_phone, tablet_settings_*`, and the `*_dark` goldens;
  `smoke: settingsShowsAboutAndLicences`; `.maestro/r10-settings.yaml`.
- **Manual:** whether each theme applies and persists (the flow saves a screenshot), the OS appearance on System, the
  links, dynamic colour, iOS status bar icons.

### R11. Content update and app upgrade

**Data:** online for the update, then offline. Needs the previous release installed.

1. On the previous release, favourite a word, finish a quiz and set a theme.
2. Upgrade in place (do not uninstall) and launch offline.
3. Go online and relaunch. The pack check runs at launch, at most once every 24 hours.
4. Go offline and relaunch.

**Expected:** favorites, stamps, XP and settings survive. An offline or failed check is silent. A newer published pack is
used and still used offline; an older or broken one is ignored.

- **Android:** `adb install -r`. The update URL is fixed, so testing a new pack for real means publishing one; otherwise
  rely on the unit tests.
- **iOS:** upgrade through TestFlight. Background refresh also fetches packs, at a time iOS chooses.
- **Phone / tablet / iPad:** same.
- **Covered:** `shared:data/update/PackUpdaterTest.kt`, `shared:data/pack/PackRepositoryTest.kt`,
  `PackModelsTest.kt`, `shared:data/user/WotwDatabaseMigrationTest.kt`;
  `.maestro/r11-content-update.yaml` (favorite, stamp and streak survive offline and online relaunches).
- **Not covered:** an in-place upgrade of a built app.
- **Manual:** the **store or in-place upgrade** (`adb install -r` over the previous release, or TestFlight), that the
  theme survived, and picking up a newly published pack.

### R12. Day rollover and launch day

**Data:** offline. Change the device date (a throwaway device or emulator).

1. Set the date to 2026-12-31, launch, note Today and Explore.
2. Force-quit, set 2027-01-01, relaunch.
3. Repeat for 2027-01-02, then 2028-01-01.
4. Play the quiz on two consecutive days, then skip a day.

**Expected:** 2027-01-01 shows `komorebi-jpn` with one word unlocked; 2027-01-02 shows `saudade-por` with two. Day 366
shows the first year-2 word with year 1 still unlocked. The streak reads 2 after consecutive days and 0 after a gap.

- Relaunch after changing the date: this journey does not promise a refresh while the app stays open.
- **Android / iOS / tablet / iPad:** same rules; one phone per platform is enough.
- **Covered:** `common:domain/DailyWordSelectorTest.kt`, `shared:domain/DateParityTest.kt`,
  `app:ui/YearTwoTransitionTest.kt`, `shared:data/progress/RoomProgressRepositoryTest.kt`;
  `.maestro/r12-day-rollover.yaml` (same date only: the word page and unlocked count hold over a relaunch).
- **Manual:** the whole journey above. The flow cannot make a **real day change**, so set the device date by hand.
