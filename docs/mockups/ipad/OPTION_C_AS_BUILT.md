# iPad option C as built, checked against the mockups (December 2026)

Task 1244 (Jacob's note N208 picked option C). Checked on main at 08deead, after the adaptive navigation shell
(#203, task 1242) and the Explore list with the word beside or below it (#205, task 1243). Mockups:
[C-landscape.png](C-landscape.png) and [C-portrait.png](C-portrait.png), described in [README.md](README.md). They are
layout sketches with placeholder text ("Explore Word Pack", "Word Detail", "TD/EX/AT/PS"), so the check compares
structure, not wording.

## How it was checked
- **iOS** (Xcode 27.3, iOS 27.3 simulators, on the AI Mac): iPad Pro 13-inch (M5) upright with
  `scripts/ios-screenshots.sh`; in landscape with Maestro 2.13 `setOrientation`; iPhone 18 Pro.
- **Android** (API 35 emulators): the tablet AVD set to the mockup's canvas (`wm size 2133x1600`, `wm density 250`
  = 1365 x 1024 dp), landscape and upright through Maestro, and a 1080 x 2400 phone. The selected word stayed
  selected when the tablet turned from landscape to upright.
- Dividers were measured on the pixels, not judged by eye.

## Result

| Mockup element | As built (iOS and Android) | Verdict |
|---|---|---|
| Landscape: permanent sidebar, about 260 px, with the app name | Sidebar 260 pt/dp with "Word of the World" | Same |
| Sidebar items | Today, Explore, Passport, Settings (the mockup lists Today, Explore, Atlas, Passport, Quiz, Favorites) | Different: decision 2 |
| Middle column: word list grouped by continent, one row per word with a country pill | Explore "List" mode: today's word card, then a grid of word cards under "UNLOCKED"; region filter chips instead of continent headers | Different: decision 3 |
| Right: word detail panel | 440 pt/dp panel with the full word page (hero, practice quiz, Origin/Map/Culture/Facts/Sources); the mockup's panel is about 380 px with hero and etymology | Same structure; richer content on purpose |
| Thin dividers between the columns | 1 pt/dp hairlines at x = 260 and at the panel edge (935 pt on iOS, 924 dp on Android) | Same |
| Panel before a word is chosen | "Pick a word to see it here" (opening a word marks it learned, so none is opened by itself); the mockup shows one already open | Different on purpose |
| Upright: narrow navigation rail | Rail with the four destinations | Same |
| Upright: list on top, word in a bottom sheet over the lower ~45%, rounded top corners, list still visible | Bottom panel over the lower half, rounded top corners, no scrim, list visible above | Same |
| Upright: drag handle on the sheet | None | Gap: fix 1 |
| Phones unchanged | Tapping a word opens the full-screen word page (no rail, no panel) | Same |

Looked at and fine: the last region chip is cut at the column edge because the chip row scrolls sideways; on
landscape Today the floating "Quiz unlocked" bar overlaps the last card at rest, but the page reserves the bar's height
at its end, so everything scrolls clear of it.

## Follow-ups
1. **Fix: drag handle on the upright bottom panel**, and dragging it down closes the panel like back does: task 1291.
2. **Decision for Jacob: navigation items.** The app has four destinations; Atlas opens from Explore, the quiz from
   Today and the word page. The mockup's sidebar lists six (adds Atlas, Quiz, Favorites; drops Settings).
3. **Decision for Jacob: Explore list on tablets.** Keep the card grid with region chips, or show rows under
   continent headers as in the mockup.

## Screenshots
iPad Pro 13-inch, landscape, word open; and before a word is chosen:

![iPad landscape, word open](as-built/ios-ipad13-landscape-word.png)
![iPad landscape, no word yet](as-built/ios-ipad13-landscape-no-word.png)

iPad Pro 13-inch upright, word open; iPhone 18 Pro after tapping a word:

![iPad upright, word open](as-built/ios-ipad13-portrait-word.png)
![iPhone word page](as-built/ios-iphone-word.png)

Android tablet at the same canvas, landscape and upright; Android phone:

![Android tablet landscape](as-built/android-tablet-landscape-word.png)
![Android tablet upright](as-built/android-tablet-portrait-word.png)
![Android phone word page](as-built/android-phone-word.png)
