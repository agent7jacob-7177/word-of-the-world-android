# App architecture (contract for Phase 2 tasks)

Package root: `com.code7.wordoftheworld` (source in `app/src/main/java/com/code7/wordoftheworld/`).
Every task owns the files listed in its issue. **Only the dependencies task edits `gradle/libs.versions.toml` and
`app/build.gradle.kts`.** If you need something else, finish as blocked and say what.

## Wiring
- `WotwApp : Application` creates one `AppContainer` (manual DI, no Hilt): `json`, `packRepository`, `userRepository`,
  `settingsRepository`, `pronouncer`, `notificationScheduler`. Activities/ViewModels get it via
  `(application as WotwApp).container`.
- ViewModels are created with `viewModel(factory = ...)` factories in `ui/AppViewModelFactory.kt`.
- Coroutines: repositories expose `Flow`/`StateFlow`; IO on `Dispatchers.IO` passed in as a constructor parameter
  (tests pass a `StandardTestDispatcher`).

## Data
| File | Type | Notes |
|---|---|---|
| `data/pack/PackModels.kt` | `@Serializable` data classes `Pack, Word, Language, Region, EtymologyStage, Fact, Source, Example, Review` | Mirror `docs/CONTENT_FORMAT.md` exactly; snake_case JSON via `@SerialName`; `Json { ignoreUnknownKeys = true }` |
| `data/pack/PackSource.kt` | `fun interface PackSource { suspend fun read(): String }`; `AssetPackSource(context, "content/pack.json")`; `FilePackSource(file)` | |
| `data/pack/PackRepository.kt` | `class PackRepository(bundled: PackSource, cacheFile: File, json: Json, io: CoroutineDispatcher)` | `val pack: StateFlow<Pack?>`; `suspend fun load()` (cache file if valid and newer than bundled, else bundled); `suspend fun install(rawJson: String): Boolean` (parse, require `pack_version` > current and non-empty schedule, write cache atomically, emit) |
| `domain/DailyWordSelector.kt` | `object DailyWordSelector` | `indexFor(launch: LocalDate, today: LocalDate, size: Int): Int` = `floorMod(daysBetween, size)`; `wordFor(pack, today): Word`; `pastWords(pack, today): List<Word>` = today's word back to day 1 (max `size`), newest first, the unlocked set of `calendar(pack, today)` (before launch the schedule wraps, so this is a preview; task 551) |
| `data/user/` | Room `WotwDatabase` (`favorites(word_id PK, added_at)`, `learned(word_id PK, learned_at)`), `UserDao`, `UserRepository` | `favorites: Flow<Set<String>>`, `learned: Flow<Set<String>>`, `toggleFavorite(id)`, `markLearned(id)`; schema exported to `app/schemas` |
| `data/settings/SettingsRepository.kt` | DataStore Preferences | `notificationsEnabled: Flow<Boolean>` (false), `notificationTime: Flow<LocalTime>` (08:00), `themeMode: Flow<ThemeMode>` (`SYSTEM, LIGHT, DARK`) + setters |
| `data/update/PackUpdater.kt` | Ktor (OkHttp engine) | GET `https://agent7jacob-7177.github.io/word-of-the-world-android/content/v1/pack.json` with `If-None-Match`; 200 → `packRepository.install`; stores ETag in DataStore; never throws to UI |

## UI
| File | What |
|---|---|
| `ui/navigation/WotwNavHost.kt` | Bottom bar: Today, Explore, Favorites, Settings; route `word/{id}` for detail. Type-safe routes (`@Serializable object Today` …, `data class WordRoute(val id: String)`) |
| `ui/word/WordContent.kt` | `@Composable fun WordContent(word: Word, isFavorite: Boolean, onToggleFavorite: () -> Unit, onPronounce: () -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier)` — LazyColumn: `HeroCard`, `OriginTimeline`, `WorldMapSection`, `LanguageSection`, `CultureSection`, `FactsSection`, `SourcesFooter` |
| `ui/word/HeroCard.kt` | word (large, native script), transliteration, IPA, part of speech, meaning, literal meaning, example; favourite / pronounce / share icon buttons (48dp targets, content descriptions) |
| `ui/origin/OriginTimeline.kt` | `@Composable fun OriginTimeline(stages: List<EtymologyStage>, modifier)` vertical timeline, oldest at top |
| `ui/word/Sections.kt` | `LanguageSection(language)`, `CultureSection(text)`, `FactsSection(facts, onOpenSource)`, `SourcesFooter(sources, onOpenSource)` |
| `ui/map/MapData.kt` + `ui/map/WorldMap.kt` | parse `assets/map/countries.json` once; `@Composable fun WorldMap(highlight: Set<String>, pins: List<Pair<Double, Double>> /* lat, lon */, modifier)` equirectangular Canvas, highlighted countries in primary colour, pins drawn on top; `WorldMapSection(regions)` wraps it with a caption |
| `ui/today/TodayScreen.kt` + `TodayViewModel.kt` | today's word via `DailyWordSelector`; loading/empty/error states |
| `ui/explore/ExploreScreen.kt` + `ExploreViewModel.kt` | `pastWords` list; continent filter chips; language-family chips (`family_path[0]`); search over word, transliteration, meaning, language name |
| `ui/detail/WordDetailScreen.kt` + VM | `WordContent` for any id |
| `ui/favorites/FavoritesScreen.kt` + VM | favourites list, empty state |
| `ui/settings/SettingsScreen.kt` + VM, `ui/settings/AboutScreen.kt` | notification toggle + time picker, theme mode, About: licences (CC BY-SA 4.0 content attribution, Natural Earth public domain), app version, "Report a problem" mailto |
| `speech/ClipPlayer.kt`, `domain/Pronunciation.kt` | `AssetClipPlayer` plays `assets/audio/<id>.ogg` (MediaPlayer; never downloads); `PronunciationChooser.choose(word, hasClip)` → `Voice.Recording(audio)` when the word's clip is bundled, else `Voice.English(english.word)` (English TTS, task 553) when the word is used in English, else null (button hidden). `DetailViewModel.voice` / `pronounce()` |
| `speech/Pronouncer.kt` | `interface Pronouncer { fun isAvailable(iso639_3: String): Boolean; fun speak(text: String, iso639_3: String) }`, Android `TextToSpeech` impl with an ISO 639-3 → BCP-47 map; button hidden when unavailable |
| `share/ShareCard.kt` | render a word card composable to a Bitmap, share PNG via `FileProvider` + `ACTION_SEND` |
| `notify/DailyWordWorker.kt`, `notify/NotificationScheduler.kt` | WorkManager: unique periodic work at the chosen time (initial delay to next occurrence); notification "Today's word: <word> (<language>)" opening Today; Android 13+ `POST_NOTIFICATIONS` request from Settings |

## Conventions
- Strings in `res/values/strings.xml`; no hard-coded UI text. Every icon button has a `contentDescription` and ≥ 48dp target.
- Test fixture pack: `app/src/test/resources/pack-fixture.json` (3 words). JVM tests in `app/src/test`; use Robolectric for Android APIs and Compose UI tests.
- Acceptance gate (same as CI): `./gradlew assembleDebug lintDebug ktlintCheck detekt testDebugUnitTest --no-daemon`.
