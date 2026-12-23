# Touch feedback: subtle sound and vibration

Approved by Jacob on 2026-12-23. Demo: `docs/design/touch-feedback/demo.html`. The sounds in
`shared/src/commonMain/composeResources/files/sounds/` are rendered from it by `render_sounds.py`; use no others and
change neither pitch nor level (they are quiet on purpose). Android and iOS, code in `shared/`.

Screens call `LocalTouchFeedback.current.play(FeedbackEvent.X)` (`ui/feedback/`). ViewModels never do. The default does
nothing, so previews and existing tests stay silent. Screen tests provide `RecordingTouchFeedback` (app/src/test).

## Events

| Where | Moment | Event |
|---|---|---|
| Tab bar, rail, sidebar | the user picks another tab | `SELECT` |
| Word page (Today, Detail, Explore's pane) | the user's scroll or fling changes the section in view | `TICK` |
| | a section tab is tapped (its own scroll is then silent) | `SELECT` |
| Today | the user's scroll brings Sources on screen and that slides in the quiz banner; Sources then has no `TICK` | `QUIZ_READY` |
| Quiz | an answer is graded: option, swipe, true/false button, word order | `RIGHT` / `WRONG` |
| Build the word | a drag starts, or a tap sends a placed tile back | `TILE_PICKED` |
| | a tile gets a slot, by tap or drop | `TILE_PLACED` |
| Results | while the ring fills: one per correct answer, 320 ms apart, all before the headline | `TICK` |
| | the headline pops: all correct / otherwise | `PERFECT` / `SCORE_SHOWN` |
| | a new stamp hits the page (`SHOCK_START_MS`) | `STAMP` |
| Explore | a continent chip, or clearing the country filter | `SELECT` |
| | an unlocked word, or a country with one, is opened from card, pin or sheet | `WORD_OPENED` |
| | a locked word or a country with only locked words is tapped | `WORD_LOCKED` |
| | a row of the word list passes while the finger drags it (silent during a fling) | `TICK` |
| Passport | Stamps / Favorites is chosen by tap or swipe | `SELECT` |
| | a stamp is tapped; a favourite is opened: `WORD_OPENED` | `STAMP` |
| | the newest stamp pops in and `SettingsRepository.stampFelt` is another word (then store it) | `STAMP` |

## Rules
- One event per action. Only what the user does makes feedback: silent are scrolling by the app, the quiz unlocking after
  20 s, opening a screen (except the new stamp), Back, closing a sheet, Continue, panning or zooming a map.
- Nothing repeats after rotation, process restore, coming back to a screen or recomposition: a graded round, a results
  page and a stamp are answered once.
- Reduced motion: the results play only the headline's event, once.
- Limits: sound: `TICK` at most every 60 ms, any other event once per 40 ms. Vibration: `TICK` at most every 120 ms
  (scrolling never buzzes), any other event once per 40 ms. A late or missing sound is dropped, never queued.
- No sound while the phone is on silent or vibrate, and none while a word is being pronounced (the vibration stays).
  Other audio is never stopped or lowered. Android: `SoundPool`, `USAGE_ASSISTANCE_SONIFICATION`, no audio focus.
  iOS: ambient session.
- Vibration uses the system's effects (`performHapticFeedback`, `UIImpactFeedbackGenerator`), follows the system's touch
  feedback setting and needs no permission. iPads have none (Settings hides the "Vibration" switch there).
- **Vibration is very subtle: when in doubt, weaker** (Jacob, 2026-12-23, after the approval; this overrides the
  first values). The values live in one place per platform, for tuning on the device:

  | Kind | Android (`AndroidHaptics`) | iOS (`IosHaptics`, `impactOccurredWithIntensity`) |
  |---|---|---|
  | `LIGHT` | `SEGMENT_FREQUENT_TICK` (API 34+), else `TEXT_HANDLE_MOVE` (API 27+), else `CLOCK_TICK` | Light style, 0.4 |
  | `SOFT` | `CLOCK_TICK` | Soft style, 0.5 |
  | `FIRM` | `VIRTUAL_KEY` | Soft style, 0.8 |

  Never `LONG_PRESS`, `CONFIRM` or `REJECT`. iOS calls `prepare()` on the generators.
- Pronunciation: `Pronouncer.speaking` and `ClipPlayer.speaking` tell the player a word is being spoken (TextToSpeech
  or the current clip, also while it prepares); the sound is then dropped and not counted against the limits.
- iOS sets the ambient audio category when the player starts. Clips and speech already followed the silent switch
  (the default category does too); what changes is that they now mix with other audio instead of interrupting it.
- Settings, section "Sound and touch", has two switches, "Sounds" ("Soft sounds as you scroll, play and collect") and
  "Vibration" ("Light taps with each step"), both on at first (`soundsOn`, `vibrationOn`). Switching one ON plays
  `SELECT` (with the new value already applied); switching OFF plays nothing. Until the stored values are read,
  nothing plays.
- A screen reader moving its focus makes no feedback.

## Who changes what
| Task | Files |
|---|---|
| Player and Settings | `ui/feedback/` (all source sets), `speech/`, `ui/settings/`, `App.kt`, `strings_settings*.xml` |
| Word page and tabs | `ui/word/`, `ui/today/`, `ui/navigation/` |
| Quiz and results | `ui/quiz/` |
| Explore and Passport | `ui/explore/`, `ui/passport/`, `ui/favorites/` |

No new dependencies. Goldens change only for Settings.
