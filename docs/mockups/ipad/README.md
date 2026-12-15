# Word of the World iPad Redesign Options

This directory contains three architectural redesign options for Word of the World on iPad (Pro 13-inch, landscape 1366x1024 and portrait 1024x1366), utilizing real bundled content (`komorebi-jpn`, `abbiocco-ita`, `abolo-ewe`) and native app theme colours from `Theme.kt` and `ContinentPalette.kt`.

---

## Option A: Two Panes (Split View)
- **What it is:** A split-screen layout dividing the horizontal space between the Word of the Day hero card and etymology tiles on the left (45%), and an interactive world map showing origin pins and connection paths on the right (55%). In portrait mode, the word is on top and the map sits below at full width.
- **Why it suits iPad landscape:** Maximizes horizontal screen acreage, allowing simultaneous deep-dive reading into etymology/cultural notes and geographic context without needing to switch tabs or open overlay sheets.
- **Trade-offs:** Less room for secondary list views or dashboard widgets, focusing entirely on immersive singular word study.
- **App screens affected:** `ui/today/TodayScreen.kt`, `ui/map/WorldMap.kt`, `ui/navigation/WotwNavHost.kt`.

---

## Option B: Dashboard
- **What it is:** A comprehensive dashboard grid featuring a prominent hero word card (top-left, 2/3 width), the atlas map view (top-right, 1/3 width), and a bottom row housing the daily quiz card, passport stamps strip, and recent words. In portrait mode, it adapts into a vertical stack with a 2-column bottom grid.
- **Why it suits iPad landscape:** Transforms the landing experience into an engaging discovery hub where users can see their passport progress, jump straight into the daily quiz, and inspect map pins at a glance.
- **Trade-offs:** Information density is higher, which requires careful visual hierarchy to prevent cognitive clutter.
- **App screens affected:** `ui/today/TodayScreen.kt`, `ui/explore/ExploreScreen.kt`, `ui/quiz/QuizScreen.kt`, `ui/passport/PassportScreen.kt`.

---

## Option C: Sidebar + Side Panel
- **What it is:** A desktop-class layout featuring a permanent 260px navigation sidebar on the left (Today, Explore, Atlas, Passport, Quiz, Favorites), an Explore word list grouped by continent in the middle, and a 440px side panel on the right displaying the selected word's full detail and regional map. In portrait mode, the sidebar collapses to icon-only navigation and the side panel transforms into a 50% height bottom sheet.
- **Why it suits iPad landscape:** Mimics professional iPad productivity apps (such as Mail or Notes), enabling lightning-fast navigation across sections and persistent inspection of word details while browsing lists.
- **Trade-offs:** Reduces the horizontal width available for the central word list and map components.
- **App screens affected:** `ui/navigation/WotwNavHost.kt`, `ui/explore/ExploreScreen.kt`, `ui/detail/WordDetailScreen.kt`.
- **As built:** Jacob picked option C (note N208); it shipped in #203 and #205. Its check against these mockups, with screenshots from iPad, iPhone and Android: [OPTION_C_AS_BUILT.md](OPTION_C_AS_BUILT.md).
