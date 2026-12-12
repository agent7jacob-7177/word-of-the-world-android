# Data safety: Word of the World (`com.code7.wordoftheworld`)

Audit date: 2026-12-11, source at `origin/main` commit e008ba3. File references are `path:line` in the repository root.

## 1. Code audit

### Headline: nothing contradicts "no accounts, no analytics, no ads"

No sign-in, advertising or analytics/crash SDK was found. A few facts are easy to miss and are listed in the "Surprises" subsection.

### 1.1 Network hosts the app contacts

| Host | When | What is sent | What comes back | Reference |
|---|---|---|---|---|
| `agent7jacob-7177.github.io` (GitHub Pages) | Once per app process start, at most every 24 h (skipped if checked recently), in the background | An HTTPS GET for `/word-of-the-world-android/content/v1/pack.json`, with an `If-None-Match` header holding the ETag the server gave earlier. No query string, no body, no custom headers, no account or device identifier added by the app. As with any HTTP request, the server sees the device's IP address and the OkHttp default User-Agent. | `pack.json` (word content) or 304 | `shared/src/commonMain/kotlin/com/code7/wordoftheworld/data/update/PackUpdater.kt:62-63`, URL at `:107`, 24 h gate at `:90-98` and `:108`; called from `app/src/main/java/com/code7/wordoftheworld/WotwApp.kt:23`; client is plain `HttpClient(OkHttp)` with no interceptors or plugins: `shared/src/androidMain/kotlin/com/code7/wordoftheworld/AndroidAppContainer.kt:38` |

That is the only network code in the app: `PackUpdater` is the only user of the HTTP client (`grep` for `httpClient`, `HttpClient`, `HttpURLConnection`, `openConnection`, `WebView` over `app/` and `shared/src/{commonMain,androidMain}`). HTTPS is used; the manifest sets no `usesCleartextTraffic`.

Other hosts the user may reach by their own action, via the device browser (not an in-app WebView; no WebView exists in the code): the source links on a word page (Wiktionary, Wikipedia, Commons; `shared/src/commonMain/kotlin/com/code7/wordoftheworld/ui/detail/DetailScreen.kt:112,134`, `ui/today/TodayScreen.kt:123,131`, `ui/word/VoiceLabel.kt:59`), and in Settings: creativecommons.org (`ui/settings/SettingsScreen.kt:623`), the GitHub repository (`:630`) and its issue tracker (`:309-310`). The app sends nothing to these hosts itself; the browser does.

Not present: no search-term request to Wikipedia/Wikidata/Commons, no Hacker News/Algolia, no YouTube RSS. Search in Explore runs locally over the bundled pack. Audio is played from the APK (`shared/src/androidMain/kotlin/com/code7/wordoftheworld/speech/AssetClipPlayer.kt`), not streamed. The map is a bundled JSON (`shared/src/commonMain/composeResources/files/map/countries.json`), no tile server.

### 1.2 Permissions (merged release manifest)

Generated with `./gradlew :app:processReleaseManifest --offline`; result read from `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`. The app's own manifest is `app/src/main/AndroidManifest.xml`.

| Permission | Declared by | Why |
|---|---|---|
| `INTERNET` | app (`AndroidManifest.xml:4`) | Content pack update check (section 1.1) |
| `POST_NOTIFICATIONS` | app (`AndroidManifest.xml:5`) | Opt-in daily word notification (`app/.../notify/DailyWordWorker.kt:76-82`) |
| `WAKE_LOCK` | androidx.work (WorkManager) | Lets the scheduled daily job run |
| `ACCESS_NETWORK_STATE` | androidx.work | WorkManager network constraints |
| `RECEIVE_BOOT_COMPLETED` | androidx.work | Re-schedules the daily job after reboot |
| `FOREGROUND_SERVICE` | androidx.work | Declared by WorkManager's `SystemForegroundService`; the app never calls `setForeground`/expedited work (grep over `app/src/main`, `shared/src/androidMain`) |
| `com.code7.wordoftheworld.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | androidx.core | Signature-level, app-internal; not a user-facing permission |

No location, contacts, camera, microphone, storage, phone or account permissions. `<queries>` (`AndroidManifest.xml:8-12`) only checks that the system text-to-speech settings screen exists. A `FileProvider` (`AndroidManifest.xml:34`, `app/src/main/res/xml/file_paths.xml`) shares generated image cards from the cache directory, `exported=false`.

Play Console implications: `FOREGROUND_SERVICE` may prompt for a foreground service declaration or a service type in newer Console flows; UNVERIFIED, check at upload and, if asked, say the permission comes from WorkManager and the app does not start foreground services. Consider removing it with `tools:node="remove"` in a separate code task (not done here, no app code touched).

### 1.3 Data stored on the device

| Store | Content | Reference |
|---|---|---|
| Room database `wotw.db` | `favorites` (word id, time added), `learned` (word id, time marked), `quiz_results` (word id, country code, date, mode, correct/total, XP, completed time) | `shared/src/commonMain/kotlin/com/code7/wordoftheworld/data/user/WotwDatabase.kt:14-24`, `Entities.kt`, `data/progress/QuizResultEntity.kt`; path from `shared/src/androidMain/.../data/user/DatabaseBuilder.android.kt:10` |
| DataStore preferences (`settings.preferences_pb`) | notifications on/off, notification time, theme mode, content-pack ETag, "welcome seen", "explore coach seen" | `shared/src/commonMain/kotlin/com/code7/wordoftheworld/data/settings/SettingsRepository.kt:26-31` |
| `files/pack-cache.json` | The latest downloaded or bundled word pack | `shared/src/commonMain/kotlin/com/code7/wordoftheworld/AppContainer.kt:53` |
| `cache/pack-last-check` | Timestamp of the last update check | `AppContainer.kt:69` |
| `cache/share/*.png` | Generated word image cards, created only when the user taps Share | `shared/src/androidMain/kotlin/com/code7/wordoftheworld/share/ShareCardSharer.kt:40-52` |
| WorkManager's own database | The daily job schedule | androidx.work |

None of the user-created data (favorites, learned, quiz results, settings) is sent anywhere by the app. There are no identifiers (no advertising ID, no install ID) in the code.

`android:allowBackup="true"` (`AndroidManifest.xml:16`) with no backup/extraction rules: Android's own Auto Backup may copy the database and DataStore to the user's Google account backup, and restore them on a new device. That is performed by the operating system under the user's device backup setting, not by the app or its developer, and the developer cannot read it. Google's Data safety guidance does not ask developers to declare OS-level backup; flagged here for completeness. If you want to opt out, set `allowBackup="false"` (separate task).

### 1.4 Accounts, analytics, ads, payments

- Accounts or login: none (no auth code, no sign-in strings).
- Analytics, crash reporting, attribution, ads: none. Dependencies are in `app/build.gradle.kts:106-162` and `gradle/libs.versions.toml`: Compose, Room, DataStore, WorkManager, Ktor/OkHttp, kotlinx libraries. No Firebase, Crashlytics, AdMob, Play Services or Facebook SDKs; `settings.gradle.kts:6` only lists Google's Maven repo for AndroidX. The release build does not log to a remote service (`shared/src/androidMain/.../platform/AppLog.android.kt` only calls `android.util.Log`).
- In-app purchases/subscriptions: none (no billing library).
- User-generated content or sharing between users: none. The Share action hands a generated PNG and a text line to the Android share sheet; the user chooses the receiving app.
- Text-to-speech: uses the device's own TTS engine (`speech/AndroidPronouncer.kt`). Some third-party TTS engines can use the network; that is the engine's behaviour and outside the app's control. UNVERIFIED which engine a given device uses.

### 1.5 Third-party content and licences

| Content | Source | Licence | Where credited in app/repo |
|---|---|---|---|
| Word data (meanings, etymology, facts, examples) | Wiktionary and Wikipedia contributors | CC BY-SA 4.0 | `pack.json` fields `license` and `attribution`; per-word `sources`; Settings > About licence row (`SettingsScreen.kt:618-624`); "Text available under CC BY-SA 4.0" string |
| Pronunciation clips (117 files) | Wikimedia Commons (incl. Lingua Libre) | Each clip CC0, CC BY or CC BY-SA, modified (normalised, trimmed, re-encoded) | Credit shown by Listen button (`ui/word/VoiceLabel.kt`); `docs/audio/NOTICE.md` |
| World map | Natural Earth 1:110m Admin 0 Countries | Public domain | `tools/map/README.md` |
| Code | This repository | MIT (`LICENSE`) | `README.md` |
| `content/` directory (`content/words/*.json`, 750 files, schema, wordlists) | Source of the pack | The README states "Word content: CC BY-SA 4.0 (derived from Wiktionary / Wikipedia)". The `content/` directory has no separate LICENSE file. UNVERIFIED: confirm intent for `content/candidates` and `wordlist.csv`; the repository `LICENSE` is MIT for code. |

Not used: Wikidata, HN Algolia, YouTube. Some word pages link to Wikipedia articles whose titles are about crimes or sensitive topics (e.g. a source title "Murder of Masego Kgomo" in `kgomo-sot`); this is source linking, see `content-rating.md`.

### 1.6 Surprises worth a look

1. The app downloads and replaces its word pack from GitHub Pages on its own, without user action. It sends no user data, but it is the only reason for `INTERNET`, and the host sees the user's IP address (see 2.2).
2. Four extra permissions come from WorkManager (`WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`), not from the app's own manifest.
3. On Android 13+ the Settings toggle never shows the notification permission prompt (`NotificationAccess.android.kt:17`); the permission must be granted outside the app. Behavioural bug, not a privacy issue.
4. `allowBackup="true"` (see 1.3).
5. `README.md` says the app is "fully offline" and refers to a 365-word pack; the code bundles a 730-word pack and does contact one server to update it. The listing says "works offline" and describes the update check accurately.

## 2. Google's definitions that decide the answers

Quoted from https://support.google.com/googleplay/android-developer/answer/10787469 (fetched 2026-12-11):

- "'Collect' means transmitting data from your app off a user's device." This includes data sent by libraries and SDKs.
- "'Sharing' refers to transferring user data collected from your app to a third party", including off-device server-to-server transfers and on-device transfers to another app. Transfers to service providers, for legal purposes, or based on a specific user-initiated action where the user reasonably expects it, need not be disclosed as sharing.
- "Processing data 'ephemerally' means accessing and using it while the data is only stored in memory and retained for no longer than necessary to service the specific request in real-time." Data processed only ephemerally is included in the form but not disclosed on the store listing.
- Data processed only on the device is not "collected", because nothing is transmitted off-device.

### 2.1 Does on-device processing count? No

Favorites, learned marks, quiz results, settings, the share card and the TTS text never leave the device through the app, so they are not "collected". The share card is passed to another app only when the user chooses a target in the Android share sheet; that is a user-initiated action, the content is a word card (not user data), and nothing about the user is included, so it is not "sharing" in Google's sense.

### 2.2 Does the pack-update request count? No, but this needs a human decision

The only transmitted data is an HTTP GET to a static file, with an ETag. The app does not transmit any user-provided data, search term, identifier, location or content. The one thing every network request reveals is the IP address and User-Agent to the receiving server.

Assessment: Google's form asks about "user data types" in the listed categories (location, personal info, files, app activity, device or other IDs and so on). The app adds no identifier or user data to the request. The IP address that the server inevitably receives is not data the app collects or stores; GitHub Pages is the host of a static file, and the developer has no server log access and no analytics on it (UNVERIFIED: GitHub Pages does not expose visitor logs to the site owner as far as known; confirm). The ETag is a content version tag chosen by the server, not a user identifier. Therefore the answer below is "No data collected".

Risk: a stricter reviewer could argue the IP address transmitted to a third-party host is "Device or other IDs" or "approximate location" collected. If you want to be maximally conservative, declare nothing but keep this reasoning on file; do not invent a data type the app does not handle. UNVERIFIED: Google has no per-field ruling on IP addresses in the page fetched; check the Console's data type help text when filling in the form.

Also: because the request carries no search terms or user content, there is no case here like "a search term sent to Wikipedia". If a future version adds online lookups (Wikipedia, Wikidata, Commons search), this section and the privacy policy must be redone.

## 3. Play Console Data safety form, question by question

### Data collection and security

| Question | Answer | Basis |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | 1.1, 1.3, 1.4, 2.1, 2.2 |
| Is all of the user data collected by your app encrypted in transit? | Not asked when the answer above is No. If shown: Yes (HTTPS only; `PackUpdater.DEFAULT_URL` is `https://`; no cleartext). | 1.1 |
| Do you provide a way for users to request that their data be deleted? | Not asked when nothing is collected. If shown: not applicable; no data is held by the developer. Users can delete all on-device data by clearing app storage or uninstalling. | 1.3 |
| Committed to the Play Families Policy? | Not applicable; the app is not designed for children (see `content-rating.md` and the privacy policy). Decide at the Target audience step; the content is suitable for general audiences, but nothing in the code targets children. | |
| Independent security review (optional) | No | |
| Account creation method (App access / data deletion URL) | The app has no accounts, so no account-deletion URL is needed. | 1.4 |

### Per data type (Console categories)

Because the first answer is No, the per-type sections are skipped. For the record, each category is "Not collected, not shared":

| Category | Types | Collected | Shared | Reason |
|---|---|---|---|---|
| Location | Approximate, precise | No | No | No location permission or API |
| Personal info | Name, email, user IDs, address, phone, race, political or religious beliefs, sexual orientation, other | No | No | No accounts or forms |
| Financial info | Payment info, purchase history, credit score, other | No | No | No billing |
| Health and fitness | Health, fitness | No | No | Not used |
| Messages | Emails, SMS/MMS, in-app messages | No | No | Not used |
| Photos and videos | Photos, videos | No | No | The share card is generated by the app, not read from the user's photos |
| Audio files | Voice or sound recordings, music, other audio | No | No | The app only plays bundled clips; no microphone |
| Files and docs | Files and docs | No | No | No file access permission |
| Calendar | Calendar events | No | No | Not used |
| Contacts | Contacts | No | No | Not used |
| App activity | App interactions, in-app search history, installed apps, other user-generated content, other actions | No | No | Favorites, learned, quiz results and Explore search stay on the device (1.3); search is local |
| Web browsing | Web browsing history | No | No | The app has no browser; links open in the device browser |
| App info and performance | Crash logs, diagnostics, other performance data | No | No | No crash or analytics SDK |
| Device or other IDs | Device or other IDs | No | No | No advertising ID or install ID is read; see 2.2 for the IP address caveat |

### Other Play Console declarations related to this audit

- Ads: **No, the app contains no ads.**
- Permissions declaration: none of the sensitive/restricted permission forms (SMS, call log, location, MANAGE_EXTERNAL_STORAGE and so on) apply. See 1.2 on `FOREGROUND_SERVICE`.
- Privacy policy URL: https://agent7jacob.com/privacy/wordoftheworld (`privacy-policy.md`).
- Government app: No. News app: No. Financial features: none. Health features: none.
