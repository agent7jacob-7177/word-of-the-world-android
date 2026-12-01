# Quiz & Passport architecture (contract for Phase 3b, #119)

Designs: `docs/design/quiz/quiz_designs.jpg` (all screens) and `quiz_flow.mp4` (animation timing); `quiz.html`
is the source and can be opened in a browser. Match the layout, colours (theme colour scheme, not hex) and motion.
Also read `docs/APP_ARCHITECTURE.md`.

## Product rules
- **Daily quiz** = today's word (`DailyWordSelector`). It unlocks on Today when the user scrolls to the Sources
  section **or** after 20 s on the screen. Finishing it **stamps** the word's first region country and counts the day
  towards the **streak**. A second daily attempt on the same day earns 0 XP.
- **Replay** = any past word, started from Detail ("Practice quiz"). XP only: **no stamp, no streak**.
- 4 rounds, always in this order: `Meaning`, `WhereInWorld`, `FactOrFiction`, then `BuildTheWord` (or
  `LanguageFamily` when the word has fewer than 2 etymology stages or its stage order is not trusted; see
  "Etymology order" in `docs/CONTENT_FORMAT.md`).
- XP: `XpRules` (10 per correct, +10 for a perfect quiz, a level every 100 XP).
- Streak = consecutive local days with a finished daily quiz, ending today or yesterday; computed from `LocalDate`s,
  never from timestamps (DST/timezone-safe).
- All content comes from the bundled, fact-checked pack. No network, no on-device model.
- Passport replaces the Favorites tab: bottom bar is **Today · Explore · Passport · Settings**. Favorites is a tab
  inside Passport.

## Shared code (owned by #120, do not change signatures)
| File | What |
|---|---|
| `domain/quiz/QuizModels.kt` | `QuizMode`, `QuizRound` (+ `Statement`, `CountryOption`, `WordPiece`), `Quiz`, `QuizOutcome`, `QuizGenerator`, `XpRules` |
| `domain/quiz/Progress.kt` | `Stamp`, `Progress`, `RecordResult`, `ProgressRepository`, `InMemoryProgressRepository` (fake for tests) |
| `ui/quiz/QuizMotion.kt` | `QuizMotion` tokens, `rememberReduceMotion()` |
| `ui/navigation/WotwNavHost.kt` | `PassportRoute`, `QuizRoute(wordId, mode)` already wired |
| `AppContainer.kt` | `quizGenerator` (placeholder `SeededQuizGenerator`), `progressRepository` (placeholder in-memory) |

## Task ownership (only touch your files; each feature has its own strings file and ViewModel factory)
| Issue | Owns | Notes |
|---|---|---|
| #121 generator | `domain/quiz/SeededQuizGenerator.kt` (replace body), `test/.../domain/quiz/SeededQuizGeneratorTest.kt` | see Generator rules |
| #122 progress | `data/progress/*` (new: `QuizResultEntity`, `ProgressDao`, `RoomProgressRepository`), `data/user/WotwDatabase.kt` (version 2 + `MIGRATION_1_2`), `AppContainer.kt` (swap `progressRepository` only), `app/schemas/**`, tests | Room table `quiz_results(id PK auto, word_id, country_iso2, date TEXT ISO, mode TEXT, correct INT, total INT, xp INT, completed_at INT)` |
| #123 quiz UI | `ui/quiz/**` except `QuizMotion.kt` and `results/`, `res/values/strings_quiz.xml`, tests | `QuizViewModel(word id, mode, packRepository, generator, progress, clock)`; own factory in `ui/quiz/QuizViewModelFactory.kt`; shows `QuizResultsScreen` after round 4 |
| #124 results | `ui/quiz/results/**` (incl. `QuizResultsState.kt`, keep its fields), `res/values/strings_results.xml`, tests | pure composable, state in, callbacks out |
| #125 passport | `ui/passport/**`, `res/values/strings_passport.xml`, tests | own VM + factory; reuses `FavoritesScreen`'s list for the Favorites tab |
| #126 entry points | `ui/today/QuizUnlockCard.kt`, `ui/today/TodayScreen.kt`, `ui/detail/DetailScreen.kt`, nav lambdas in `WotwNavHost.kt`, `res/values/strings_quiz_entry.xml` | |
| #127 tests | `app/src/test/**/screenshots/*`, `app/src/androidTest/**` | |

## Generator rules (#121)
- Deterministic: seed `Random` with `(word.id.hashCode() * 31 + date.toEpochDay()).toLong()`.
- `Meaning`: the word's meaning + 3 meanings of other words (prefer other continents, never the same text). Shuffle.
- `WhereInWorld`: `word.regions.first()` + 3 countries from other words' regions on **other continents**, distinct ISO.
- `FactOrFiction`: 50/50 by seed. True → a random `Statement.FromFact` (or `SpokenIn(word.language.name)` if no facts).
  False → `SpokenIn(other language)`, `BelongsToFamily(other family_path[0])` or `UsedIn(country of another continent)`,
  never accidentally true (check against the word's own data).
- `BuildTheWord`: etymology stages oldest first; `shuffled` must not be the identity. Fewer than 2 stages, or an order the pipeline
  has not verified while an era is unknown →
  `LanguageFamily` with the word's `familyPath[0]` + 3 other families.
- Small packs: fewer than 4 options is allowed (min 2); never crash, never duplicate options.

## Motion (all screens; respect `rememberReduceMotion()` → snap to end state)
- Entrance: items slide up `ENTER_OFFSET_DP` + fade, staggered by `STAGGER_MS`.
- Answer: correct option scales 1.04 → 1 with success colour + particle burst + floating "+10"; wrong option shakes.
- Feedback: bottom sheet slides up after `FEEDBACK_DELAY_MS`, with Continue.
- Where: pins drop with a bounce, map zooms to the answer, ripple ring on the right pin.
- Fact or fiction: card follows the drag, tilts, TRUE/FALSE stamp fades in; ✓ / ✕ buttons do the same (TalkBack).
- Build the word: tap or drag tiles into slots; tiles snap with a spring; the timeline line fills when complete.
- Progress bar grows with a spring between rounds; round transitions slide horizontally.
- Results: ring fills, "Perfect round!" pops, confetti (Canvas), stat chips stagger, flame pulses, stamp thumps in
  (scale 2.4 → 1, rotate) with a shockwave ring. Replay shows "Practice round" and no stamp.
- Passport: countries light up one by one, new stamp pops, level bar grows.

## Accessibility
Every option/tile/button has a content description; swipe and drag have button/tap alternatives; touch targets ≥ 48 dp;
results are announced (`liveRegion`).

## Gate
`./gradlew assembleDebug lintDebug ktlintCheck detekt testDebugUnitTest koverVerifyApp --no-daemon`, then
`verifyRoborazziDebug` (re-record goldens only if your task changes a recorded screen).
