# App logo concepts (#334)

Three different directions for a new launcher icon. Pick one; applying it to the app is a separate step.
**The app's current launcher icon is unchanged.**

![board](board.png)

| # | Name | Idea | Palette |
|---|---|---|---|
| 1 | Talking Globe | A speech bubble that is also a globe: words spoken all around the world. A terracotta dot marks where today's word comes from. | primary green (Asia teal → `#005139`) |
| 2 | Orbit W | A bold hand-drawn W with today's word circling it like a moon: a new word every day. | secondary slate-indigo (Europe indigo → `#20285A`), tertiary-light moon |
| 3 | Word Stamp | A perforated stamp holding a quote mark: each day's word is a stamp for your passport (ties in with the quiz passport). | tertiary terracotta → Africa amber |

All colours come from `ui/theme/Theme.kt` and `ui/theme/ContinentPalette.kt`. Shapes are hand-written vector paths:
no fonts, no downloaded images, no AI-image services.

## Files per concept (`concept-N/`)
- `logo.svg`: SVG master (full 108 × 108 canvas, background + foreground).
- `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`: Android adaptive icon
  layers as vector drawables (108 dp canvas; foreground and monochrome inside the 66 dp safe zone). They compile with
  `aapt2`. To apply one, copy them into `app/src/main/res/drawable/` and add the monochrome layer to
  `mipmap-anydpi-v26/ic_launcher*.xml`.
- `layer_*.svg`: the same three layers as SVG.
- `mock.png`: the concept's column of the board at 2× (launcher masks, home screens, themed icon).

## Regenerating
Everything is generated from `tools/concepts.py` (shapes) by `tools/build.py`:

```bash
uv run --with playwright python docs/design/logo/tools/build.py
```

The build fails if any foreground or monochrome ink lands outside the 66 dp safe zone (it renders each layer and
measures the furthest pixel from the centre), or if any board text or box overflows. `tools/board.html` is the board
source, which you can open in a browser.

Mock notes: launcher masks show the central 72 dp viewport. Home screens are drawn at 1 dp = 1 px with generic
placeholder apps drawn for the mock (no real brands). Themed icons use a green-tinted Material You tonal pair, the way
Android 13+ tints the monochrome layer.
