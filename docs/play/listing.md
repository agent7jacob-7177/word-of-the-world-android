# Google Play listing: Word of the World

Package `com.code7.wordoftheworld`, task 910. Character counts were computed with Python (`len()` on the exact text below).

## App name (17/30)

```
Word of the World
```

Derived from `app/src/main/res/values/strings.xml:4` (`app_name`) and the README title; the same string is the launcher label (`app/src/main/AndroidManifest.xml:18`).

## Short description (73/80)

```
One new word from a world language each day, with its meaning and origin.
```

## Full description (2776/4000)

```
Word of the World introduces one word from a world language each day. For every word you see the meaning, an example, where it is spoken on a map, and the story of where it came from.

What you get

- Today: the word in its native script, with transliteration, IPA pronunciation guide, part of speech, meaning and example sentence where one is available.
- Listen: native-speaker recordings from Wikimedia Commons for some words. For the others, the Listen button uses your device's text-to-speech voice if it has one for that language. IPA is always shown.
- Origin timeline: the stages a word passed through, for example from an ancient ancestor language to the language it is spoken in today.
- World map: a map that highlights where the word is spoken. The map is bundled with the app and works offline.
- Explore: browse words, filter by continent or language family, and search.
- Favorites and learned marks: save words and mark the ones you know. These are stored on your device.
- Quiz and passport: short quiz questions about a word, with your results kept in a passport on your device.
- Share: turn a word into an image card and send it with any app you choose.
- Daily reminder: optional, off by default (an opt-in setting) and sent at a time you choose. Android may require you to allow notifications for the app in system settings.
- Light, dark and dynamic colour themes.

Works offline

The words, pronunciation recordings and map are bundled in the app, so you can read, listen and quiz yourself without a connection. When you open the app it may check, at most once a day, for a newer word pack published on GitHub Pages and download it if there is one. The request contains no account or personal information beyond what any web request carries, such as your IP address. If you are offline, the check simply fails and the app carries on with the words it has.

No account, no ads, no analytics

There is no sign-in, no advertising and no analytics or crash-reporting library in the app. Your favorites, learned marks, quiz results and settings stay on your device.

Sources and licences

Word content is adapted from Wiktionary and Wikipedia contributors and is available under CC BY-SA 4.0. Each word page links to its sources. Pronunciation recordings come from Wikimedia Commons, each under its own licence (CC0, CC BY or CC BY-SA), with the credit shown next to the Listen button. The world map uses Natural Earth data, which is in the public domain. Wikipedia, Wiktionary and Wikimedia Commons are projects of the Wikimedia Foundation; this app is not affiliated with or endorsed by it.

The app's code is open source under the MIT licence: https://github.com/agent7jacob-7177/word-of-the-world-android

Questions or problems: support@agent7jacob.com
```

Notes for the reviewer (not for the store):

- "Recordings for some words": `shared/src/commonMain/composeResources/files/audio/` holds 117 clips for a 730-word pack, so the README's "about a third" is out of date; the listing makes no numeric claim. UNVERIFIED: re-check before release if you want to quote a number.
- Daily reminder wording is deliberately cautious. The Android `request()` in `shared/src/androidMain/kotlin/com/code7/wordoftheworld/notify/NotificationAccess.android.kt:17` only re-checks the grant and never shows the Android 13+ runtime prompt, so on Android 13+ the Settings toggle does nothing until the user allows notifications in system settings. UNVERIFIED on a device; check before claiming "turn it on in Settings". This looks like an app bug worth a separate task.
- "Quiz and passport": based on `domain/quiz/*`, `ui/quiz/*`, `ui/passport/*`; UNVERIFIED on a device that the passport is reachable from the release build's navigation.
- The pack's `launch_date` is 2027-01-01 (`pack.json`); check that the store listing date and the in-app "today" behaviour agree before publishing.

## Category

**Education** (application type: App).

Why: the app teaches vocabulary, etymology and geography of languages and has a quiz. Alternative if Education feels wrong: **Books & Reference**, because it behaves like a word-of-the-day dictionary reference. Pick one; the Console takes a single category.

## Tags (suggestion)

Select from the Console's fixed tag list where available; closest matches to look for: Education, Language learning, Dictionary / Reference, Trivia / Quiz. UNVERIFIED: tag names change in the Console, confirm which are offered.

## Contact details

- Email: support@agent7jacob.com
- Website: https://agent7jacob.com
- Privacy policy URL: https://agent7jacob.com/privacy/wordoftheworld (text in `privacy-policy.md`, which must be published at that URL before submission; UNVERIFIED that the page is live)

## Graphic assets

- `icon-512.png`: 512x512 RGBA, from the adaptive launcher icon layers.
- `feature-graphic.png`: 1024x500 RGB.
- Screenshots: produced separately (docs/play/screenshots/, other task).
