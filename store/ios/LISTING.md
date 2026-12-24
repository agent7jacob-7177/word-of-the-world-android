# App Store listing draft: Word of the World (iOS)

Status: **Approved by Jacob as drafted (task 1001, note N118, 2026-12-13). Entered in App Store Connect by agent07 on 2026-12-17 (task 751)** with build 1.0.0 (5) attached (`ios-release.yml` run 50052098996, main 9d13ec3). Submitting for review is Jacob's step (task 752). App Store version: **1.0.0** (first App Store version, Jacob 2026-12-13; was "1.0" in project.yml).
Task #751 (wotw phase "7 iOS App Store"). Bundle ID `com.code7.wordoftheworld`, app record "Word of the World" (SKU `wotw-ios`). Character counts computed with
Python `len()`; every text field below is ASCII, so Apple's counts match.
Source copy: `docs/play/listing.md` (Play listing), adapted for iOS (no Android-only features, "iPhone and iPad").
Shared iOS guide: agent-notes `02_Technical_Guides/iOS_Build_and_Release.md`.

## Version 1.1.0 (prepared 2026-12-23, task 2284, not submitted)
Created through the App Store Connect API: build 6 (main f14fcca), manual release, the app preview Jacob approved
(`wotw-app-preview-886x1920.mp4`, iPhone 6.3" set, poster frame at 5 s). Everything else is carried over from 1.0.0.
Submitting waits for Jacob's OK and his check of the vibration on a real iPhone.

### What's New (401/4000)
```
Word of the World now answers your touch with soft sounds and, on iPhone, very light vibrations: as you scroll a word, play the quiz, earn a stamp, and look around Explore and your Passport.

Prefer it quiet? Turn them off in Settings > Sound and touch.

Also in this version:
- Listening to a word no longer stops your music.
- In the true-or-false round, the TRUE stamp no longer flashes by mistake.
```

## Text fields

### Name (17/30)
```
Word of the World
```

### Subtitle (27/30)
```
A world language word a day
```

### Promotional text (152/170, can be changed without a new build)
```
One word from a world language each day: meaning, native-speaker audio, where it is spoken on a map, and the story of where it came from. Works offline.
```

### Keywords (94/100, comma-separated, no spaces after commas)
```
vocabulary,etymology,dictionary,linguistics,geography,quiz,learn,culture,pronunciation,foreign
```
Name and subtitle words (word, world, language, day) are indexed already and not repeated.

### Description (2408/4000)
```
Word of the World introduces one word from a world language each day. For every word you see the meaning, an example, where it is spoken on a map, and the story of where it came from.

WHAT YOU GET
- Today: the word in its native script, with transliteration, IPA pronunciation guide, part of speech, meaning and an example sentence where one is available.
- Listen: native-speaker recordings from Wikimedia Commons for some words. For the others, Listen uses your device's built-in voice for that language if it has one. IPA is always shown.
- Origin timeline: the stages a word passed through, from an ancestor language to the language it is spoken in today.
- World map: highlights where the word is spoken. The map is built into the app and works offline.
- Explore: browse words, filter by continent or language family, and search.
- Favorites and learned marks: save words and mark the ones you know, stored on your device.
- Quiz and passport: short quiz questions about a word, with your results kept in a passport on your device.
- Share: turn a word into an image card and send it with any app, or save it to Photos.
- Daily reminder: optional, off until you turn it on, at a time you choose.
- Light and dark themes, on iPhone and iPad.

WORKS OFFLINE
The words, pronunciation recordings and map are built into the app, so you can read, listen and quiz yourself without a connection. The app may check, at most once a day, for a newer word pack published on GitHub Pages and download it. The request carries no account or personal information beyond what any web request carries, such as your IP address.

NO ACCOUNT, NO ADS, NO ANALYTICS
There is no sign-in, no advertising and no analytics or crash-reporting library. Your favorites, learned marks, quiz results and settings stay on your device.

SOURCES AND LICENCES
Word content is adapted from Wiktionary and Wikipedia contributors and is available under CC BY-SA 4.0; each word page links to its sources. Pronunciation recordings come from Wikimedia Commons, each under its own licence (CC0, CC BY or CC BY-SA), credited next to the Listen button. The world map uses Natural Earth data (public domain). Wikipedia, Wiktionary and Wikimedia Commons are projects of the Wikimedia Foundation; this app is not affiliated with or endorsed by it.

The app's code is open source under the MIT licence.

Questions or problems: support@agent7jacob.com
```

## URLs

| Field | Value | Checked 2026-12-12 |
|---|---|---|
| Support URL (required) | https://github.com/agent7jacob-7177/word-of-the-world-android/issues | Public issue tracker (also linked from the app's Settings); works today |
| Marketing URL (optional) | https://github.com/agent7jacob-7177/word-of-the-world-android | |
| Privacy Policy URL (required) | https://agent7jacob.com/privacy/wordoftheworld | HTTP 200 |

Notes:
- `https://agent7jacob.com/support` is the "coming soon" placeholder, so the issue tracker is used instead.
- Done (task 1004): Settings > About has a "Privacy policy" row (shared code, so Android and iOS) that opens `https://agent7jacob.com/privacy/wordoftheworld` (`SettingsLinks.PRIVACY_POLICY`; `SettingsLinksTest` and `SettingsPrivacyLinkTest` pin it).
- Done (task 1004): the published policy has an "iPhone and iPad" section (iCloud/device backup, notification permission, saving share cards to Photos, privacy manifest with no tracking).

## Availability (entered 2026-12-17)
- Price: Free. Available in 174 of 175 regions: **China mainland left out**, because App Store Connect now asks new apps
  for an AIGC services declaration and a Security Assessment there (App Compliance page). Add it back only with those filed.
- The account's EU Digital Services Act status is already set (non-trader), so the EU storefronts are included.

## Category
- Primary: **Education**. Secondary: **Reference**.
- As in the Play listing: vocabulary, etymology and geography with a quiz.

## Copyright and contact
- Copyright: `2026 Jacob Benny John`
- App Review contact: Jacob (name, phone, email entered by him in App Store Connect; not stored here).
- Sign-in required for review: **No** (no accounts).

## Age rating questionnaire (App Store Connect, 2025 questionnaire)
Question wording UNVERIFIED against the live form. Basis: `docs/play/content-rating.md`.

| Section / item | Answer | Why |
|---|---|---|
| In-app controls: parental controls / age assurance | No / No | None |
| Capabilities: unrestricted web access | **No** | No in-app browser or web view: source links (Wiktionary, Wikipedia, Commons) open in Safari outside the app. If Apple counts links that leave the app, the answer becomes Yes; check the help text in the form |
| Capabilities: user-generated content | No | All content is the developer's reviewed word pack |
| Capabilities: messaging and chat | No | |
| Capabilities: advertising | No | |
| Profanity or crude humour | None | Word selection is reviewed; "Vulgar Latin" appears only as a linguistic term |
| Alcohol, tobacco or drug use or references | Infrequent/mild references | Educational mentions only (e.g. kava glossed as an alcoholic beverage); answer None if the form asks only about depiction or promotion |
| Horror/fear, mature or suggestive themes, medical or wellness | None | |
| Sexual content or nudity | None | |
| Violence | None | Only incidental words like "violent windstorm" |
| Gambling, simulated gambling, contests, loot boxes | None | The quiz awards XP and stamps, no stakes or purchases |

Result (computed by the form on 2026-12-17): **13+** (12+ in Brazil and Vietnam), not the 4+ expected earlier. The
2025 form defines the alcohol item as "references to or depictions of", so it was answered **Infrequent**: about 15 of the
730 words mention alcohol, tobacco or drugs (e.g. utepils, tagg, sakau, yaqona, terroir, sobremesa). Its new item "Guns or
other weapons" (also "references to") was answered Infrequent (maodun's spear-and-shield story, duodji's knives). The other
new items (social media, shared location, dating and relationships, health or wellness topics) are No/None. Google Play's
IARC certificate for the same app is Everyone / PEGI 3 / 3+.

## App Privacy ("nutrition label")
Derived from `docs/play/data-safety.md` (section 3: "No" to collection) and `iosApp/iosApp/PrivacyInfo.xcprivacy`
(no tracking, no collected data types).

| Question | Answer |
|---|---|
| Do you or your third-party partners collect data from this app? | **No, data not collected** |
| Tracking | No |

Why: favorites, learned marks, quiz results and settings never leave the device. The only network request is a
daily, anonymous GET of the word pack from GitHub Pages (no identifier, no user data). Reminders are local
notifications scheduled on the device. Saving a share card to Photos uses add-only access
(`NSPhotoLibraryAddUsageDescription`); the app never reads the photo library. Pronunciation uses bundled clips or
the system voice (`AVSpeechSynthesizer`), on device. The manifest's required-reason APIs: UserDefaults `CA92.1`,
file timestamps `C617.1`, system boot time `35F9.1`.

## Screenshot plan
Screens the CI job captures (`scripts/ios-screenshots.sh`, the runner's reused simulator, launch argument `-wotwScreen`):
`ios-welcome.png`, `ios-today.png`, `ios-explore.png`, `ios-atlas.png`, `ios-passport.png`, `ios-settings.png`,
`ios-word.png` (word `komorebi-jpn`), `ios-quiz.png`.

Uploaded 2026-12-17 from `ios.yml` run 49940588592 (main 9d13ec3, after the iPad option-C layout):
- **iPhone with Dynamic Island (medium display)**, 1206 x 2622, 7 shots: today, word, atlas, quiz, passport, explore,
  welcome. App Store Connect uses this set for every iPhone size, so the 6.9" set was not uploaded.
- **iPad 13"**, 2064 x 2752, 8 shots: the same order plus explore-word (list with the word panel) after explore.
- Known blemish: the explore shot shows the pre-launch note "Preview until launch" and a dated "Unlocks tomorrow" card;
  retake it after 2027-01-01 for the next version.

Order for the listing:
1. `today`: the daily word with script, IPA and meaning. Caption idea: "One word from the world, every day".
2. `word`: origin timeline and map. "Where it comes from, where it is spoken".
3. `atlas`: the world map. "Explore the map, offline".
4. `quiz`: "Quiz yourself".
5. `passport`: "Collect stamps in your passport".
6. `explore`: "Browse by continent and language family".
7. `welcome` (optional).

Some committed iPhone shots in `docs/screenshots/ios/` are half size (603 x 1311: atlas, explore, passport, quiz,
settings) and cannot be uploaded; use the CI artifact or a fresh `mac-build` run instead.

### Required sizes (App Store Connect screenshot specifications, fetched 2026-12-12)
| Set | Simulator | Pixels | Status |
|---|---|---|---|
| iPhone with Dynamic Island, medium (listed as the required iPhone size) | iPhone 18 Pro (what `ios.yml` uses) | 1206 x 2622 | CI artifact `ios-screenshots` on every iOS run |
| iPhone 6.9" (Dynamic Island, large; the brief's "6.9 inch required") | iPhone 18 Pro Max | 1320 x 2868 | **Not produced yet**: one manual run with `SIMULATOR: iPhone 18 Pro Max` (workflow_dispatch on a branch, or `mac-build`) |
| iPad 13" (required: the app is universal, `TARGETED_DEVICE_FAMILY "1,2"`) | iPad Pro 13-inch (M5) | 2064 x 2752 | `docs/screenshots/ipad/ipad-13.png` (one screen, task 846); take the listing screens with the same simulator |

Upload both iPhone sets so the listing is complete under either reading of Apple's rules.

**Alpha channel:** every PNG from `xcrun simctl io screenshot` in `docs/screenshots/` is RGBA, and App Store
Connect refuses screenshots with an alpha channel. Flatten before upload, e.g. on a Mac:
`for f in *.png; do sips -s format jpeg -s formatOptions 95 "$f" --out "${f%.png}.jpg"; done`
(or Python Pillow `Image.open(f).convert("RGB").save(...)`).
Status bar is already 9:41 / full battery (the script overrides it).

## App Review notes (draft for the submission row #752)
```
Word of the World shows one word from a world language each day with its meaning, native-speaker audio or the
system voice, an origin timeline and a world map. All words, recordings and the map are built into the app and work
offline; a small word-pack update is fetched from GitHub Pages at most once a day. Favorites, quiz results and the
passport are stored on the device. No account, ads, purchases or analytics. Daily reminders are optional local
notifications. Word content is adapted from Wiktionary/Wikipedia (CC BY-SA 4.0) with sources linked on each word.
```
Guidelines to watch: 4.2 (native features: offline pack, audio, quiz, map), 5.2 (licensed content and attribution).
Note from the Play listing: the pack's `launch_date` is 2027-01-01 (`content/pack.json`); check what "today" shows
before the review build.

## Open items before entering this in App Store Connect
1. ~~Jacob approves or edits the text above.~~ Approved as drafted (N118).
2. ~~Add a privacy-policy row in Settings, and the iOS paragraph to the published policy.~~ Done in task 1004.
3. ~~Re-take the half-size iPhone shots; produce the 6.9" iPhone and iPad 13" sets; flatten to RGB.~~ Done in tasks 1005/1089:
   `ios.yml` artifacts `appstore-iphone-6.3in-1206x2622`, `appstore-iphone-6.9in-1320x2868`, `appstore-ipad-13in-2064x2752`
   (newest: run 49306022377).
4. ~~Check the pack's launch date against what the review build shows as "today".~~ Checked (task 751): before the
   launch date (2027-01-01) `DailyWordSelector.indexFor` wraps the schedule with `floorMod`, so Today always shows a word and
   Explore shows the countdown with a preview note. Nothing is empty during review.
5. ~~Upload build 1.0.0 with `ios-release.yml` (`-f version=1.0.0`).~~ Done 2026-12-17 on Jacob's go: build 1.0.0 (5),
   run 50052098996.
6. ~~Enter the listing in App Store Connect.~~ Done by agent07 on 2026-12-17 (task 751): App Information, age rating, price and
   availability, App Privacy (published), version page, screenshots, review notes (the answers below without the
   recording paragraph), manual release. Left for Jacob (task 752): optionally record the screen on his iPhone from
   TestFlight build 5 and attach it (then add the recording paragraph to Notes), then Add for Review > Submit.

## Answers for App Review (guideline 2.1 "Information Needed", asked of Fan Deck on 2026-12-14)
Apple's first reply to Fan Deck asked for a screen recording on a physical device plus purpose, setup, services, regions
and content rights. Pasting these answers into App Review Information > Notes (and attaching the recording) should spare
Word of the World that round trip. Fill in [MODEL], [VERSION] and the build number first. Keep the text under 4,000 characters.
```
1. SCREEN RECORDING
Attached: recorded on an iPhone [MODEL] running iOS [VERSION], build 1.0.0 ([BUILD]) from TestFlight. It starts at app launch and shows Today's word with Listen, the origin timeline and the map, Explore with its filters and search, a quiz question and the passport, saving a favorite, making a share card, and turning on the daily reminder (iOS asks for notification permission). There is no account registration, login, user-generated content or paid content, so there are no such flows to show.

2. PURPOSE AND AUDIENCE
Word of the World is a free, educational app for curious readers of any age. It introduces one word from a world language each day, with its meaning, an example, a pronunciation guide and recording, where it is spoken on a map, and the story of where it came from. No ads, purchases or analytics.

3. SETUP AND MAIN FEATURES
No login, setup or sample data is needed. Everything works offline.
- Today: the day's word in its native script with transliteration, IPA, meaning and an example; Listen plays a native-speaker recording or the device's built-in voice.
- Origin timeline and world map (built into the app).
- Explore: browse, filter by continent or language family, and search. The word pack starts on 2027-01-01; before that date the app previews the schedule, so every screen has content during review.
- Quiz and passport: short questions about a word, results kept on the device.
- Favorites and learned marks, stored on the device.
- Share: a word as an image card, sent with any app or saved to Photos (add-only permission).
- Settings: optional daily reminder (a local notification), theme, privacy policy and credits.

4. EXTERNAL SERVICES
GitHub Pages: at most once a day the app checks for a newer word pack and downloads it (an anonymous GET, no identifier). No other network service; recordings, map and words are bundled. The developer receives no user data.

5. REGIONS
The app works the same in every country or region; nothing is region-specific.

6. CONTENT AND RIGHTS
Word content is adapted from Wiktionary and Wikipedia (CC BY-SA 4.0) with sources linked on each word. Recordings come from Wikimedia Commons under their own licences (CC0, CC BY or CC BY-SA), credited next to Listen. The map uses Natural Earth data (public domain). Not affiliated with the Wikimedia Foundation.

7. ACCOUNTS, PURCHASES, USER CONTENT
None: no sign-in, no in-app purchases or subscriptions, and no user-generated content.
```
