# Word of the World

A native Android app that introduces one new word from a world language each day — its meaning, origin, where it comes from, and interesting facts.

## Features

- **Today screen** — word in native script, transliteration, IPA, part of speech, meaning, example sentence
- **Pronunciation** — native-speaker recordings from Wikimedia Commons for about a third of the words, otherwise Text-to-Speech when the device has the language's voice; IPA always shown
- **Origin timeline** — etymology stages with eras (e.g. Proto-Indo-European → Sanskrit → Hindi → English)
- **World map** — offline map highlighting where the word is spoken
- **Explore** — archive of past words, filter by continent or language family, search
- **Favorites & learned marks** — saved locally via Room
- **Share** — export a word as an image card
- **Daily notification** — opt-in, user-chosen time
- **Material 3** — light, dark, and dynamic colour theming
- **Fully offline** — seed content bundled in the APK; no backend required

## Build

```bash
./gradlew assembleDebug
```

### iOS (on a Mac with Xcode and XcodeGen)

```bash
cd iosApp && xcodegen && open iosApp.xcodeproj   # the project is generated, not committed
scripts/ios-screenshots.sh                         # simulator build + screenshots of every main screen
```

The app is the shared Compose Multiplatform UI (`:shared`, `MainViewController()`) in a small UIKit shell (`iosApp/`, scene delegate).
Launch argument `-wotwScreen today|explore|atlas|passport|settings|word:<id>|quiz:<id>:<MODE>` opens a
screen directly. Screenshots: [docs/screenshots/ios](docs/screenshots/ios).

## Acceptance gate

```bash
./gradlew assembleDebug lintDebug ktlintCheck detekt testDebugUnitTest
```

All checks must pass before merging.

## Documentation

- [Plan](docs/PLAN.md) — full product and technical plan
- [Architecture](docs/ARCHITECTURE.md) — package layout and content flow

## License

- Code: MIT
- Word content: CC BY-SA 4.0 (derived from Wiktionary / Wikipedia)
- Pronunciation clips (`shared/src/commonMain/composeResources/files/audio/`): from Wikimedia Commons, each under its own licence (CC0, CC BY or CC BY-SA), trimmed and re-encoded; credits, licences and the changes made are in [docs/audio/NOTICE.md](docs/audio/NOTICE.md)
