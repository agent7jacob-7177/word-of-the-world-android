# Content rating (IARC questionnaire): Word of the World

Answers are based on what the code and bundled content actually do (audit in `data-safety.md`). Console wording changes over time; match each answer to the closest current question. UNVERIFIED: the exact question text in the current IARC form.

**Category:** Reference, News, or Educational (the Console category for apps whose purpose is learning or information). Not a game, social, or entertainment app.

| Topic | Answer | Reason |
|---|---|---|
| Violence (cartoon, fantasy, realistic, graphic) | No | The bundled word pack (730 entries) is definitions, etymology, culture notes and facts. A scan found only incidental mentions (e.g. "violent windstorm" for a typhoon word, "nonviolence" in the ahimsa entry); no depictions or images of violence. |
| Blood or gore | No | No imagery of that kind; the app's visuals are text, a map, a stamp-style icon and generated word cards. |
| Sexuality or nudity | No | No sexual content or nudity; scan hits were only words like "unisex" and "same sex" in cultural notes. |
| Profanity or crude humour | No | No profane words are featured; "Vulgar Latin" appears as a linguistic term. Word selection is reviewed per `content/` (`review` field in each word); UNVERIFIED: no full manual read of all 730 entries was done, so spot-check before submitting. |
| Controlled substances (drugs, alcohol, tobacco) | No (no depiction or promotion) | Educational mentions only, e.g. a kava word is glossed as an "alcoholic beverage" and the "terroir" entry lists tobacco and cannabis among crops. If the questionnaire asks about references, not just depiction, answer "infrequent/mild references" and expect no change in rating. |
| Gambling (real or simulated) | No | No betting, casino or loot mechanics. The quiz awards XP and stamps but has no stake or purchase. |
| User interaction: users can interact or exchange content | No | No accounts, chat, comments or user-generated content. |
| Shares user-provided personal information with third parties | No | Nothing is transmitted off the device (see `data-safety.md` 2.1, 2.2). |
| Shares the user's location with other users | No | No location permission or API. |
| Digital purchases (in-app purchases, subscriptions) | No | No billing library or purchase UI. |
| Unrestricted internet access / web browsing | No | There is no in-app browser or WebView. Word pages and Settings contain links (Wiktionary, Wikipedia, Wikimedia Commons, creativecommons.org, GitHub) that open in the device's browser via `LocalUriHandler.openUri`. The app itself only fetches one JSON file from its own GitHub Pages site. If the reviewer treats "links to the open web" as web access, the answer becomes Yes and the rating may rise; the data-safety and privacy answers do not change. |
| Third-party content the app displays | Yes, but static and bundled | Text adapted from Wiktionary/Wikipedia under CC BY-SA 4.0, bundled in the APK and refreshed from the developer's own static pack (reviewed before publishing: `.github/workflows/pages.yml` runs `validate.py --require-approved`). The linked Wikipedia source pages are third-party and can include topics such as crime (one source title is "Murder of Masego Kgomo"); they open outside the app. |
| Ads | No | See `data-safety.md` 1.4. |
| Appeals to children (marketing) | Not targeted | General audience; not designed for children (no Families Policy claim). |

## Expected rating

- IARC / ESRB: **Everyone**
- PEGI: **3**
- USK: **0**
- ClassInd: **Livre (L)**
- Australia (ACB) and other IARC members: **General / lowest tier**

These are expectations from the answers above, not a result; the Console computes the real certificate. If the "unrestricted web access" question is answered Yes, expect Everyone 10+ or PEGI 3 with an interactive-element note at worst. UNVERIFIED until the form is submitted.
