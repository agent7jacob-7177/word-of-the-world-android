# Privacy policy: Word of the World

Effective date: 2026-12-12

This policy covers the Android app "Word of the World" (package `com.code7.wordoftheworld`).

## Who we are

The app is published by Jacob Benny John, trading as agent7jacob ("we", "us").
Contact: support@agent7jacob.com. Website: https://agent7jacob.com

## The short version

We do not collect personal data. The app has no accounts, no ads, and no analytics or crash-reporting tools. Your favorites, learned words, quiz results and settings stay on your device.

## What the app stores on your device

- Words you mark as favorites or learned, and the time you did so.
- Your quiz results (word, country, date, score and points).
- Your settings: whether the daily reminder is on and at what time, your theme choice, and whether you have seen the welcome and tips screens.
- The latest word pack, and the time and version tag of the last update check.
- An image, if you tap Share, created from the word card so another app can receive it. It is kept in the app's temporary cache.

None of this is sent to us or to anyone else by the app. You can delete it by clearing the app's storage in Android settings or by uninstalling the app.

## What leaves your device

Only one thing: a check for a newer word pack. When the app starts, and at most once a day, it requests a file from GitHub Pages (`agent7jacob-7177.github.io`) over HTTPS. The request contains no account, no search terms and no information we add about you. Like any web request, it reveals your device's IP address and the app's network library name to the server that hosts the file. We do not run any server for the app and receive no logs from these requests. UNVERIFIED: confirm in GitHub's documentation that Pages site owners do not receive visitor logs.

If you are offline, the check fails quietly and the app uses the words it already has.

Searching words in the app happens on your device and sends nothing.

## Third parties

- GitHub Pages hosts the word pack file. GitHub privacy statement: https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement
- Links on word pages go to Wiktionary, Wikipedia and Wikimedia Commons, and links in Settings go to creativecommons.org and GitHub. They open in your device's browser only when you tap them, and then the privacy policy of that site applies. Wikimedia Foundation privacy policy: https://foundation.wikimedia.org/wiki/Policy:Privacy_policy
- Text-to-speech: the Listen button may use your device's text-to-speech engine for some words. That engine is part of your device or an app you installed, and its own policy applies.
- Google Play: if you installed the app from Google Play, Google's privacy policy applies to the install: https://policies.google.com/privacy
- Android backup: the app allows Android's built-in backup. If you have device backup turned on, Android may copy the app's stored data (see above) to your Google account backup and restore it on a new device. That is done by Android under your settings, and we cannot see it.

## Permissions

- Internet: to check for a newer word pack.
- Notifications: for the optional daily word reminder, which is off unless you turn it on.
- A few more permissions (keeping the device awake briefly, seeing network state, restarting after reboot, foreground service) are added by the Android WorkManager library to run the daily reminder reliably. The app does not use them to collect data.

## Content and licences

Word content is adapted from Wiktionary and Wikipedia contributors under CC BY-SA 4.0. Pronunciation recordings come from Wikimedia Commons under their own licences, with credits in the app and at https://github.com/agent7jacob-7177/word-of-the-world-android/blob/main/docs/audio/NOTICE.md. The map uses Natural Earth data (public domain).

## Children

The app is a general-audience vocabulary app and is not directed to children. It collects no personal data from anyone, including children.

## Changes

If the app's data handling changes (for example, if it starts contacting other servers), we will update this policy and its effective date before releasing that version.

## Contact

Questions or requests: support@agent7jacob.com
