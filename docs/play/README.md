# Play listing pack: Word of the World (task 910)

Package `com.code7.wordoftheworld`. User-facing app name: **Word of the World** (17 characters), from `app/src/main/res/values/strings.xml` (`app_name`) and the README title.

| File | What it is |
|---|---|
| `listing.md` | Store text: name, short and full description (with character counts), category, tags, contact details |
| `data-safety.md` | Code audit (hosts, permissions, storage, third parties, licences) and the Data safety form answered question by question |
| `content-rating.md` | IARC questionnaire answers with reasons and the expected rating |
| `privacy-policy.md` | Privacy policy text to publish at https://agent7jacob.com/privacy/wordoftheworld; matches `data-safety.md` |
| `feature-graphic.png` | 1024x500 RGB feature graphic |
| `feature-graphic.html` | Source the PNG is rendered from (headless Chromium) |
| `icon-512.png` | 512x512 RGBA store icon rendered full bleed from the adaptive launcher icon layers (`app/src/main/res/drawable/ic_launcher_{background,foreground}.xml`) |

Screenshots: produced separately (docs/play/screenshots/, other task)

## Regenerating the images

```bash
chrome --headless --no-sandbox --hide-scrollbars --screenshot=out.png --window-size=1024,500 \
  --default-background-color=FFFFFFFF file://$PWD/feature-graphic.html
```

The icon is the vector layers converted to SVG (gradient `#B4532F` to `#C98A1E`, stamp foreground rotated -8 degrees), screenshotted at 512x512 with a transparent default background. The feature graphic uses the Roboto/Noto Sans stack; Roboto was not installed on the build machine, so Noto Sans was used.

## Open items before submission

See the `UNVERIFIED` markers in each file. Main ones: publish the privacy policy at the URL, decide the IP-address question in `data-safety.md` 2.2, check the Android 13+ notification prompt behaviour, check the `FOREGROUND_SERVICE` declaration prompt.
