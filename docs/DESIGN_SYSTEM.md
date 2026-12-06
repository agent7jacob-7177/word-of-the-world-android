# Design system (redesign of the main pages, #130)

Designs: `docs/design/main/main_designs.jpg` (all screens), `main_flow.mp4` (motion), `main.html` (source: open it in a
browser; each screen's CSS keyframes give exact timings). Quiz/passport designs are in `docs/design/quiz/`.
Match layout, hierarchy and motion; use theme colours (`MaterialTheme.colorScheme`) and the components below,
never new hex colours in screens.

## Shared building blocks (owned by #130; do not change signatures)
| File | Use it for |
|---|---|
| `ui/theme/ContinentPalette.kt` | `ContinentPalette.of(word.continent)` → `ContinentColors(start, end)`, `.brush`, `.accent`. Every word hero/card is coloured by its continent. |
| `ui/components/GradientHero.kt` | `GradientHero(colors) { … }` rounded gradient surface with drifting light blobs. White text on top. |
| `ui/components/SectionCard.kt` | `SectionCard(title, icon) { … }` surface card with icon tile + uppercase heading (semantics heading). |
| `ui/components/StaggeredEntrance.kt` | `Modifier.staggeredEntrance(index)` slide-up + fade, staggered; instant when animations are off. |
| `ui/components/CountryFlag.kt` | `flagEmoji("JP")` → 🇯🇵 for kicker lines and cards. |
| `ui/quiz/QuizMotion.kt` | `QuizMotion` tokens, `rememberReduceMotion()` — every animation must respect it. |

## Screens
- **Today** (#126):
  - Header row: the date on the left (no word counter: one word per day, task 550), 🔥 streak and ⚡ XP pills on the right (from `ProgressRepository`).
  - `GradientHero` with these parts:
    - kicker "🇯🇵 Japanese · noun";
    - the native word at 54sp black, letters revealed one by one;
    - romanisation and IPA;
    - meaning at 18sp semibold;
    - italic "literally …";
    - action row: a "Say it" pill with an animated sound wave while speaking (shown only when the word has a bundled clip or is used in English, task 553), plus heart (beats once when favourited) and share. Under the pill, `VoiceLabel` names the voice: "Native speaker recording" with "Recorded by <author> · <licence>" (opens the Commons file page), or "English pronunciation · synthetic voice".
  - Sticky section tabs (Origin · Map · Culture · Facts · Sources) that scroll the list to each section and highlight the visible one.
  - Origin: etymology forms as tinted tiles that pop in, joined with "+", over the existing timeline.
  - Map card: the map pans to the country, with a pulsing pin and stat tiles (speakers, family, scripts).
  - Culture: a quote with a tertiary left bar.
  - Use in a sentence (task 552): for words used in English only, a card under Culture with one English sentence, the English headword in bold; a sentence from Wiktionary carries a "Example from Wiktionary, CC BY-SA 4.0" link.
  - Facts: a horizontal pager of gradient "Did you know?" cards with a source chip, plus page dots.
  - Sources: rows with an open-link icon.
  - Quiz unlock banner: shine sweep, "Play →".
- **Word page** (#126): the same content with a full-bleed continent hero, back / heart / share buttons and stat chips. It has a "Practice quiz" card (replay). Shared-element transition from the Explore card (`Modifier.sharedBounds` with key `"word-${id}"`).
- **Explore** (#131):
  - "Explore" title with the subtitle "N words from M countries" and a pill search field.
  - Continent chips with colour dots.
  - Dark world map (`WorldMap` on the inverse surface) with one dot per word in its continent accent, popping in.
  - Two-column staggered grid of continent-gradient cards (word, language, short meaning, flag, "✓ learned" badge); tap opens the word page.
- **Settings** (#132):
  - Explorer profile card (gradient, level, stamps, streak, animated level bar).
  - Reminder toggle with a live preview of the notification (today's word) sliding in when enabled.
  - Theme as three swatch tiles.
  - About & licences row.
- **Welcome** (#133): shown once, on first launch only (a settings flag). Spinning globe (map drawn twice side by side and scrolled horizontally inside a circle) with words orbiting on a dashed ring, the title letters rise, the tagline fades in, and a "Start exploring" button.

## Rules
- Text in per-feature `strings_<feature>.xml`; content descriptions on all icon buttons; 48dp targets.
- Dark theme must look right: gradients stay, surfaces use `colorScheme.surface`.
- No new dependencies. Compose animation APIs only (`animate*AsState`, `Animatable`, `AnimatedContent`,
  `rememberInfiniteTransition`, `SharedTransitionLayout`).
