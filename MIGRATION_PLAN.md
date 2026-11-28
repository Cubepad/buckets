# Buckets — React Native → Native Android Migration Plan

Audit of `master @ 1a10880` (Expo SDK 57, RN 0.86.2, React Native Paper 5, Expo Router, AsyncStorage 2.2.0).
Status: **Step 1 (audit) only — no native code written yet.** Open questions are in §9 and must be answered before Step 2.

---

## 0. Key findings (read these first)

1. **There is no "player" entity and no "game format" logic.** Every game is exactly two sides called *Team A* / *Team B*,
   and the user can rename them. "1v1" exists only as a default **category** label (`1v1 Battles`). "Player names" in the README
   means the two team names. The Room schema below has **no players table**. See Q1.
2. **The real Play versionCode is not in the repo.** `eas.json` uses `appVersionSource: "remote"` and `autoIncrement: true`,
   so EAS stores the versionCode on its servers. The local prebuild shows `versionCode 1`, which is not reliable. To install
   as an update, the new APK also has to be **signed with the same key EAS (or Play App Signing) uses**. See Q2.
3. **AsyncStorage backend confirmed:** v2.2.0, `AsyncStorage_useNextStorage` is not set (so it defaults to `false`). That means the data is in
   SQLite database **`RKStorage`**, table **`catalystLocalStorage`** (`key TEXT PRIMARY KEY, value TEXT NOT NULL`).
4. **Only 3 storage keys exist**, and their shapes haven't changed since they were introduced (2026-08-14, commit `49b6e1f`).
   Before that date the app stored nothing, so the migration has no older formats to handle.
5. **Several existing bugs affect game rules or data.** One of them can lose data (§8, bug B3). I'm not changing any of them without your answer (Q3).
6. About 40% of `components/` and all of `constants/`/`hooks/` is unused Expo template code that only `+not-found` uses.

---

## 1. Screens / routes (`app/`)

Navigation: root `Stack` (headers hidden) → `(tabs)` group with **3 native bottom tabs**. The settings screens are stack routes
pushed **over** the tabs (no bottom bar). **No route uses params.** Screens share data only through AsyncStorage plus an
in-memory settings pub/sub (`subscribeAppSettings`).

| Route | File | Reached from | Purpose |
|---|---|---|---|
| (root) | `app/_layout.tsx` | – | Holds the splash until Space Grotesk fonts **and** settings load. Builds the Paper MD3 theme from `useMaterial3Theme({fallbackSourceColor:"#005FAF"})` (Material You on Android 12+, otherwise a palette generated from the seed). Applies `themeMode` (`Appearance.setColorScheme`). Sets status bar style. |
| `(tabs)` | `app/(tabs)/_layout.tsx` | – | `NativeTabs` with **Scoreboard** (icon `scoreboard`), **History** (`history`), **Categories** (`folder`). |
| `/` | `app/(tabs)/index.tsx` | Tab 1 | **Scoreboard.** App bar "Buckets Scoreboard" + overflow menu (**Settings** → `/settings`, **About** → `/settings/about`). Holds the whole live game state (§3.1). Renders `ScoreCard`, an optional "Game Log:" last-scorer card, and `GameControls`. |
| `/history` | `app/(tabs)/history.tsx` | Tab 2 | App bar "History". Optional "Filter categories" chip row (`All` + each category). **Clear All History** button (disabled when empty, confirm dialog if `confirmDestructiveActions`). List of `HistoryCard`; empty state "No games saved yet." Reloads on every focus. |
| `/categories` | `app/(tabs)/categories.tsx` | Tab 3 | App bar "Game Categories". **Add category** button → "New category" dialog (name ≤22 chars with counter, description). Each category card has **Rename** (an "Edit category" dialog) and **Delete** (a "Move saved games?" dialog with reassign target buttons). Empty state "No categories available." Loads **only once on mount** (see B3). |
| `/settings` | `app/settings.tsx` | Scoreboard overflow | Back button + "Settings". A segmented list (first/last items rounded 20, middle items 4) of 6 entries, each with a selection haptic: Team Names → `/settings/teams`, Vibration & Haptics → `/settings/sound`, Appearance → `/settings/appearance`, Gameplay → `/settings/game`, Data & Reset → `/settings/data`, About → `/settings/about`. |
| `/settings/teams` | `app/settings/teams.tsx` | Settings | "Team Names". Two outlined text fields (Team A, Team B, max 18), **saved on every keystroke**. "Reset names" button → `Team A`/`Team B`. |
| `/settings/sound` | `app/settings/sound.tsx` | Settings | "Vibration & Haptics". Switches: **Haptics** ("Button taps and selection feedback"), **Vibration** ("Enable vibration feedback"). No sound switch exists. |
| `/settings/appearance` | `app/settings/appearance.tsx` | Settings | "Appearance". "Theme" segmented buttons: System / Light / Dark. |
| `/settings/game` | `app/settings/game.tsx` | Settings | "Gameplay". 6 switches (title + helper text): Auto-start timer on score input · Show last scorer summary · Show team edit hints · Confirm destructive actions · Show score progress bar · Show history category filters. Turning a switch **on** fires a selection haptic. |
| `/settings/data` | `app/settings/data.tsx` | Settings | "Data & Reset". **Reset settings** (restores **all** `AppSettings` defaults, leaves categories alone) and **Clear history**. Each has a confirm dialog when `confirmDestructiveActions` is on. |
| `/settings/about` | `app/settings/about.tsx` | Settings, Scoreboard overflow | Logo (`Buckets_Logo_adaptive_splash.png`, 200dp), "Buckets", hard-coded "Version 1.0.0 (Alpha)". Rows: Developer, Website (`https://davidolaniyan.com/`), GitHub (`https://github.com/Cubepad/buckets`), Email (`mailto:` developer address). Footer "© {current year} David Olaniyan". |
| `+not-found` | `app/+not-found.tsx` | Unknown deep link only | Expo template. **Not ported** (no deep links in the native app). |

---

## 2. Components (`components/`)

| Component | Used by | Notes |
|---|---|---|
| `ScoreCard.tsx` | Scoreboard | Card (radius 20, min height 380) whose 2dp border flashes primary on every score change (300ms in, then 250ms out starting at 600ms). Top: two team names (22sp, tap opens rename dialog) with an "Edit" chip when `showEditHints`. Middle: `scoreA – scoreB` (85sp bold, primary), each digit slides in from ±30px over 500ms (exp ease-out), up for an increase and down for a decrease. Optional lead bar: `progress = |A−B|/(A+B)` (0 when both are 0), filled from the left when A leads and mirrored (fills from the right) when B leads. Bottom: two columns of tonal buttons **+1 Point / +2 Points / +3 Points**. Rename dialog: "Rename Team A", text field max 18 with counter, Cancel/Save. |
| `GameControls.tsx` | Scoreboard | Full-width filled **timer button** (play/pause icon, label `MM:SS`). Row: **Undo** (outlined, disabled when there is no history), **Save** (tonal), **New Game** (filled). New Game → "Confirm New Game" dialog ("Are you sure you want to start a new game? All current scores will be lost.", Cancel/Yes) if `confirmDestructiveActions`. Save → "Game saved to history" snackbar (1.8s, primary background). |
| `HistoryCard.tsx` | History | Date (12sp), two shield icons in 54dp circles (winner gets `primaryContainer`/`primary`, a tie highlights neither), team names, score `A — B` (28sp bold), "Duration: MM:SS" with timer icon, category text button (`tag-outline`) → dropdown to reassign the category, **Delete** (error color, **no confirm**). Tapping the card opens a **bottom sheet** (snap 70%/90%): "Game log", "A vs B", Close, two team headers, then entries **newest first** as rows: A-side `+N` chip (`primaryContainer`) · centre `MM:SS` elapsed · B-side `+N` chip (`secondaryContainer`). Empty: "No score events for this game." |
| `ThemedText.tsx`, `ThemedView.tsx` | `+not-found`, `Collapsible` | Template. Not ported. |
| `Collapsible.tsx`, `ExternalLink.tsx`, `HapticTab.tsx` | — (unused) | Template. Not ported. |
| `ui/IconSymbol(.ios).tsx`, `ui/TabBarBackground(.ios).tsx` | `Collapsible` / — | Template / iOS-only. Not ported. |
| `__tests__/ThemedText-test.tsx` | — | Template snapshot test. Not ported. |

---

## 3. App logic (`utils/`, `hooks/`, in-screen logic)

### 3.1 Live game (`app/(tabs)/index.tsx`) — goes into a pure-Kotlin `GameSession`
State: `teamAName, teamBName, teamAScore, teamBScore, scoreHistory[] (snapshots, starts with [{0,0}]), scoreLog[], lastScorer?, seconds, isTimerRunning, selectedCategoryId`.

- **Scoring:** `+1/+2/+3` for either team. No target score, periods, fouls, shot clock, max score, or negative points.
- **updateScore(team, pts):** start the timer if `autoStartTimerOnScore`; push a snapshot `{A,B}` after the change; append a log entry
  `{id: "<Date.now()>-<hex random>", team, points, timestamp: ISO-8601 UTC, elapsedSeconds: seconds}`; set `lastScorer = {team, points}`.
- **Undo:** only if `scoreHistory.length > 1`. Restores the previous snapshot, pops one snapshot and one log entry, and sets `lastScorer = null`.
  The timer is not touched. Undo has unlimited depth.
- **Last-scorer summary text:** "Last Scorer: Team {A|B} scored (+N)", or "No score yet". It always says **"Team A/B"**, not the custom name.
- **New Game:** scores → 0, history reset, log cleared, lastScorer null, timer reset (0, paused). **Team names are kept.**
- **Save:** builds a `SavedGame` (§3.3) from the current state and **prepends** it to history. It does **not** reset the game, so the same
  game can be saved repeatedly. Saving 0–0 is allowed.
- **Team rename (per game only):** `draft.trim() || "Team X"` → `getTeamDisplayName` (trim + cut to 18 chars, empty → `Team X`).
  Not persisted. The live names start from `settings.teamAName/teamBName` and are **reloaded from settings on any settings change** (B2).
- **Category for saved games:** `selectedCategoryId` starts as `"pickup"` and falls back to the first category if that ID no longer exists.
  **There is no UI to pick it** (B7). Games are reassigned later from History.

### 3.2 Timer
Counts up, `setInterval` 1s while running. `formatTime`: `MM:SS` with zero-padded minutes and **no hour roll-over** (`100:05`).
Toggle = play/pause. It auto-starts on score input (B1 explains why the setting is actually bypassed). New Game resets it. Undo does not affect it.

### 3.3 `utils/gameHistory.ts`
- Constants: `MAX_TEAM_NAME_LENGTH = 18`, `MAX_CATEGORY_NAME_LENGTH = 22`.
- `DEFAULT_CATEGORIES` (in this order): `pickup` "Pickup Games" / "Casual play sessions"; `tournament` "Tournaments" / "Competitive matchups";
  `duel` "1v1 Battles" / "Head-to-head challenge"; `league` "League" / "Season play".
- `getCategoryById(list, id)` → match, else `list[0]`, else default[0].
- `getTeamDisplayName(v, team)` → `v.trim().slice(0,18) || "Team " + team`.
- `createSavedGame`: `id = "<epochMs>-<hex>"`, `date = toLocaleDateString("en-US",{month:"short",day:"numeric",year:"numeric"})`
  (e.g. `Nov 27, 2026`, **stored as display text**), `duration || "00:00"`, names via `getTeamDisplayName`, category from args.
- Category add: `name.trim().slice(0,22)` (empty → no-op), `id = slug(name)` (lowercase, whitespace→`-`, strip `[^a-z0-9-]`),
  `description.trim() || "Custom category"`, **prepended**.
- Category rename: updates name + description and **cascades `categoryName`** into every game with that ID. The ID stays the same.
- Category delete: games in it move to the chosen category (default: the first other one; if none, `pickup` defaults).
  If the list ends up empty, `loadCategories` returns the defaults on the next launch.
- History fallbacks used when rendering: `categoryName ?? "Pickup Games"`, `categoryId ?? "pickup"`, `scoreLog ?? []`, `duration` default `"40:00"`.

### 3.4 `utils/appSettings.ts`
- `AppSettings` + defaults (§4). Load = `{...DEFAULT, ...parsed}`. Defaults are written on first load. Each persist emits to listeners.
- `triggerFeedback(mode)`: returns early if haptics **and** vibration are both off. Otherwise **both** can fire:

  | mode | Haptics (expo-haptics) | Vibration (ms) | Used for |
  |---|---|---|---|
  | selection | selectionAsync | 8 | timer toggle, Save, opening rename, switches turned on, theme change, Reset names |
  | light | impact Light | 10 | Undo |
  | medium | impact Medium | 15 | +1, +2, New Game |
  | heavy | impact Heavy | 20 | +3 |
- `shouldUseSoundEffects()` → `soundEnabled`. Its only use is deciding whether the "Game saved" snackbar shows (B9). **The app has no sounds.**

### 3.5 `hooks/`, `scripts/`
- `useColorScheme(.web).ts`, `useThemeColor.ts`: system dark-mode hook plus template helpers → replaced by `isSystemInDarkTheme()` + `ThemeMode`.
- `scripts/reset-project.js`: Expo template script. Dropped.

---

## 4. AsyncStorage keys and JSON shapes (exact)

DB `RKStorage` → table `catalystLocalStorage(key TEXT PRIMARY KEY, value TEXT NOT NULL)`. The app only uses these 3 keys. Any other key is ignored.

### `@buckets/app-settings` — object (written with defaults on first launch)
```json
{"themeMode":"system","hapticsEnabled":true,"soundEnabled":true,"vibrationEnabled":true,
 "autoStartTimerOnScore":true,"showLastScorerSummary":true,"showEditHints":true,
 "confirmDestructiveActions":true,"showScoreProgress":true,"showHistoryCategoryFilters":true,
 "teamAName":"Team A","teamBName":"Team B"}
```
`themeMode` ∈ `system|light|dark`. `teamAName/teamBName` are raw text-field input: **may be `""` or have spaces around them**, max 18 chars.

### `@buckets/history` — array of `SavedGame`, **newest first** (array order = display order)
```json
[{"id":"1795795200000-a1b2c3d4e5f6a","date":"Nov 27, 2026","duration":"12:34",
  "teamAName":"Riverside","teamBName":"Team B","scoreA":21,"scoreB":18,
  "categoryId":"pickup","categoryName":"Pickup Games",
  "scoreLog":[{"id":"1795794500000-9f8e7d6c5b4a3","team":"A","points":2,
               "timestamp":"2026-11-27T15:48:20.000Z","elapsedSeconds":0}]}]
```
`scoreLog` is chronological (oldest first). `elapsedSeconds` is optional in the type. The `id` prefix is epoch ms, which gives the **only machine-sortable creation time**.
`categoryId` can point to a category that no longer exists (B3). `categoryName` is a denormalized copy and is what History shows.

### `@buckets/categories` — array of `GameCategory`, display order (written with defaults on first launch)
```json
[{"id":"pickup","name":"Pickup Games","description":"Casual play sessions"}, ...]
```
An empty array means "use the defaults". IDs **may be duplicated or `""`** (B4).

---

## 5. Theme, constants, settings

- **Color:** Material You dynamic color on Android 12+. Fallback palette = **M3 tonal-spot scheme from seed `#005FAF`** (same algorithm `@pchmn/expo-material3-theme`
  uses). I'll generate the static light/dark `ColorScheme`s with material-color-utilities from `legacy-rn/node_modules` so they match exactly. Native splash
  colors: background `#020625`, `colorPrimary #023c69` (expo-generated). `constants/Colors.ts` is unused template code.
- **Typography:** Space Grotesk 400/500/600/700 (the TTFs are in `node_modules/@expo-google-fonts/space-grotesk`, OFL). Bundled in `res/font`, **no downloadable fonts**.
  Type scale from `_layout.tsx`: display 57/45/36, headline 32/28/24, title 22/16/14, label 14/12/11, body 16/14/12 (same as the M3 baseline sizes, with Space Grotesk;
  title M/S and labels at weight 500). App bar titles: 24sp, weight 600–700, letter-spacing −0.75 to −1. `SpaceMono-Regular.ttf` and the Manrope dependency are **unused**, so they won't be carried over.
- **User settings (all 12 keep the same keys, defaults, and meaning):** themeMode, hapticsEnabled, vibrationEnabled, soundEnabled (no UI), autoStartTimerOnScore,
  showLastScorerSummary, showEditHints, confirmDestructiveActions, showScoreProgress, showHistoryCategoryFilters, teamAName, teamBName.

---

## 6. `app.json` / build details to preserve

| Item | Value | Native plan |
|---|---|---|
| App name | `Buckets` | `app_name` |
| applicationId / namespace | `com.cubepad.buckets` | same |
| versionName | `1.0.0` | ask (Q2): `2.0.0`? |
| versionCode | EAS remote (unknown; local=1) | **needs the real value** (Q2) |
| minSdk / targetSdk (current) | 24 / 36 | minSdk 26 (Q6), target/compile = latest stable (template already uses 37) |
| Icon (legacy) | `Buckets_Logo_Icon.png` 1024² | legacy mipmaps |
| Adaptive icon | fg `Buckets_Logo_adaptive.png`, bg `#FFFFFF`, mono `Buckets_Logo_monochrome.png` | adaptive icon with `<monochrome>`. I can reuse the prebuild's already-cut `ic_launcher_foreground/monochrome.webp` mipmaps. |
| Splash | `Buckets_Logo_adaptive.png`, 300 wide, contain, bg `#020625` (light **and** dark) | `core-splashscreen` `Theme.SplashScreen`, icon = adaptive fg, bg `#020625` |
| Orientation | `portrait` (locked) | unlocked: adaptive layouts, with landscape on the scoreboard as requested |
| userInterfaceStyle | `automatic` | DayNight + in-app ThemeMode |
| Permissions (prebuild) | INTERNET, VIBRATE, SYSTEM_ALERT_WINDOW, READ/WRITE_EXTERNAL_STORAGE (≤32) | **VIBRATE only**. The others are RN/Expo dev defaults the app never uses. This *removes* permissions and adds none. |
| `<queries>` https VIEW | present | keep (opening links from About) + add `mailto` |
| Deep link scheme | `myapp` (template default, unused) | **drop** (Q9) |
| `allowBackup` | `true` | keep. Backup rules include Room + DataStore. A restored `RKStorage` gets migrated too. |
| Predictive back | `enableOnBackInvokedCallback="false"` | `true` |
| Release signing | prebuild signs release with **debug.keystore** | placeholder `signingConfigs.release` read from `keystore.properties` / env vars (gitignored) |

---

## 7. RN → Compose mapping

**Repo/project layout (proposed):** the native project goes in the **root of this repo**, on a branch `native-rewrite`, and the RN code moves with `git mv` into
`legacy-rn/` (history kept, nothing deleted). The RN `android/` prebuild is gitignored/generated, so it isn't kept apart from the icon webps I copy out.
Modules: `:app` (Android) + **`:game` (pure Kotlin/JVM module)** for rules, so the build itself guarantees "no Android dependencies".

| RN | Compose / Kotlin equivalent |
|---|---|
| `app/_layout.tsx` | `MainActivity` (single activity, `enableEdgeToEdge`, `installSplashScreen` held until settings + migration are ready) → `BucketsApp()` with `BucketsTheme` (MaterialExpressiveTheme + dynamic/fallback scheme + Space Grotesk typography) and `NavHost` |
| `(tabs)/_layout.tsx` NativeTabs | `NavigationSuiteScaffold` (bottom bar on phones, nav rail on wide windows), 3 top-level destinations |
| `(tabs)/index.tsx` | `ScoreboardRoute` → `ScoreboardScreen` + `ScoreboardViewModel` (wraps `:game` `GameSession` + `GameClock`). Portrait: same vertical layout. Landscape/wide: score on the left, buttons and controls on the right. |
| `ScoreCard.tsx` | `ScoreCard` = `TeamNameHeader` (+ `AssistChip` "Edit") + `AnimatedScore` (`AnimatedContent` slide up/down, spring) + `LeadProgressBar` + `ScoreButtonGrid` (large expressive buttons with shape-morph on press, ≥72dp tall, haptics) + `RenameTeamDialog`; border flash via `animateColorAsState` |
| `GameControls.tsx` | `GameControls` = `TimerButton` + expressive `ButtonGroup` (Undo / Save / New Game) + `ConfirmDialog`; snackbar through the screen's `SnackbarHostState` |
| Last-scorer card | `LastScorerCard` |
| `(tabs)/history.tsx` | `HistoryRoute` → `HistoryScreen` + `HistoryViewModel` (Room `Flow`): `FilterChip` row, Clear-all button + `ConfirmDialog`, `LazyColumn` |
| `HistoryCard.tsx` | `HistoryCard` + `CategoryMenu` (`DropdownMenu`) + `GameLogSheet` (`ModalBottomSheet`) |
| `(tabs)/categories.tsx` | `CategoriesRoute` → `CategoriesScreen` + `CategoriesViewModel`; `CategoryEditorDialog` (add/edit), `DeleteCategoryDialog` (reassign chips) |
| `settings.tsx` | `SettingsRoute` → `SettingsScreen` (segmented-shape `ListItem` group) |
| `settings/teams.tsx` | `TeamNamesSettingsScreen` |
| `settings/sound.tsx` | `HapticsSettingsScreen` |
| `settings/appearance.tsx` | `AppearanceSettingsScreen` (connected single-choice button group) |
| `settings/game.tsx` | `GameplaySettingsScreen` (`SettingSwitchRow` ×6) |
| `settings/data.tsx` | `DataSettingsScreen` |
| `settings/about.tsx` | `AboutScreen` (version from `BuildConfig.VERSION_NAME`, `Intent.ACTION_VIEW` / `ACTION_SENDTO`) |
| `+not-found.tsx`, Themed*, Collapsible, ExternalLink, HapticTab, IconSymbol, TabBarBackground, Colors.ts, useThemeColor | not ported |
| `utils/gameHistory.ts` (pure parts) | `:game` — `GameCategory`, `SavedGame`, `ScoreEvent`, `TeamNames.display()`, `CategoryRules` (slug, add/rename/delete-reassign), `SavedGameFactory`, `DurationFormat` |
| `utils/gameHistory.ts` (storage) | `GameRepository`, `CategoryRepository` → Room DAOs |
| `utils/appSettings.ts` | `SettingsRepository` (Preferences DataStore) + `FeedbackManager` (`View.performHapticFeedback` for "haptics", `Vibrator` one-shots of 8/10/15/20ms for "vibration") |
| AsyncStorage data | `LegacyAsyncStorageMigrator` (Step 4) |

**Room schema (v1):**
- `categories(id TEXT PK, name, description, position INT)`
- `games(id TEXT PK [legacy id kept], createdAtEpochMs INT, dateLabel TEXT, duration TEXT, teamAName, teamBName, scoreA INT, scoreB INT, categoryId TEXT, categoryName TEXT)`.
  The denormalized `categoryName` and the lack of an FK on category are deliberate, so history shows exactly what the RN app showed even for orphaned IDs.
  The list is ordered by `createdAtEpochMs DESC`.
- `score_events(id TEXT PK, gameId TEXT FK→games ON DELETE CASCADE, seq INT, team TEXT 'A'|'B', points INT, timestamp TEXT, elapsedSeconds INT NULL)`
- **Active game** (survives rotation and process death): serialized `GameSession` snapshot saved to DataStore after every change.

**DI:** recommend **Hilt** (KSP). The app is small (3 repos, ~11 screens), but Hilt's `@TestInstallIn` makes the required Compose flow test against an in-memory Room DB
easy, and `hiltViewModel()` works directly with Navigation Compose. If the current Hilt release turns out to be incompatible with AGP 9.x, I'll switch to a ~40-line manual `AppContainer` and let you know.

**Keep-awake:** the RN app doesn't do this. Proposal: keep the screen on **while the scoreboard is visible and the timer is running**.

**Migration algorithm (Step 4):** on first launch, if DataStore `legacyMigrationDone` is false: open `getDatabasePath("RKStorage")` if it exists
(**read-write**, so any pending WAL is applied) → `SELECT key,value … WHERE key IN (3 keys)` → lenient kotlinx.serialization (unknown keys ignored, missing fields
get the RN fallbacks from §3.3) → each game parsed separately, so one bad record doesn't drop the rest → `createdAt` from the ID prefix, falling back to parsing `date`, then the first
log timestamp, then the array position → a single Room transaction + DataStore settings write → mark done. Every failure is caught and logged, and the migration
is still marked done so it never crash-loops. The old DB is **left in place** (read-only use) and not deleted. Tests use the JSON fixtures from §4 plus malformed and partial variants.

---

## 8. Existing bugs/oddities found (decisions needed — see Q3)

| # | What happens today | Impact |
|---|---|---|
| B1 | `ScoreCard` calls `onGameActivity()` (= start timer) on **every score tap and on tapping a team name to rename**, so the **"Auto-start timer on score input" switch does nothing**. | game rule |
| B2 | **Any** settings change (including theme) reloads the live team names from settings, which wipes in-game renames. Team Names saves per keystroke, so the live names change while you type. An empty default name shows as **blank** on the scoreboard but is saved as "Team A". | UX |
| B3 | The Categories tab loads history **once**. Save games, then rename/delete a category, and it writes back the stale list, **deleting the games saved in between**. | **data loss** |
| B4 | Category IDs are slugs of the name, so "League" twice gives duplicate IDs, and "🏀" gives `""`. | data integrity |
| B5 | Deleting a single history game has **no confirm**, even with "Confirm destructive actions" on. | UX |
| B6 | Save doesn't end or reset the game, so repeated taps create duplicate games (0–0 allowed). | behaviour |
| B7 | There's no way to choose a category before saving. Every game goes to `pickup` (or the first category). | behaviour |
| B8 | Settings-list taps fire haptics even when Haptics is off. With both toggles on, haptic + vibration fire together (double buzz). | UX |
| B9 | The "Game saved" snackbar only shows if `soundEnabled`, which has no UI (so it's always shown). | dead setting |
| B10 | Undo clears "Last Scorer" to "No score yet" instead of showing the previous scorer. | UX |
| B11 | Settings subtitle "Switch themes and customize team colors": team colors don't exist. | copy |
| B12 | Hiding the history filter chips while a filter is selected keeps filtering, with no visible chip. | UX |
| B13 | The timer is a JS interval, so it may drift or stall while the app is backgrounded. | behaviour |

---

## 9. Open questions (answer before Step 2)

1. **Players/formats:** confirm there's no player or format feature to port. "1v1" = category, "player names" = the 2 team names. (So no `players` table.)
2. **versionCode + signing:** the current Play/EAS versionCode (`eas build:version:get -p android`)? Is the app on Play, and do you have the
   upload keystore (`eas credentials` can download it)? Without the same key it **cannot** install over the existing app. versionName → `2.0.0`?
3. **Bugs B1–B13** — my recommendation: **fix** B2, B3, B4 (unique-ify slugs and keep legacy IDs as they are), B8, B11, B12, B13 (wall-clock timer that survives
   backgrounding). **Ask you individually / keep as-is:** B1 (honour the switch? that changes when the timer starts), B5, B6, B7, B9 (keep the snackbar always
   on), B10. Reply "recommendations OK" or give a per-item answer.
4. **In-progress game persistence:** the RN app loses the live game on process death *and* when swiped away. I'll persist it to disk, so it survives both.
   OK, or should swiping the app away still start a fresh game?
5. **Date label:** keep the hard-coded US format "Nov 27, 2026", or use the device locale for new games?
6. **minSdk 26** drops Android 7.0/7.1 users (the current app supports 24). OK? (I'd go with 26.)
7. **Project location:** build in this repo's root on branch `native-rewrite` with `legacy-rn/` (recommended), or use the empty
   `C:\Users\david\AndroidStudioProjects\Buckets` template (`com.example.buckets`)? If the repo root: please open it in Android Studio so the IDE tools see it.
8. **About screen:** show "Version {versionName}" from the build (drop "(Alpha)"), or keep the exact text?
9. **Dropped items OK?** `myapp://` deep link, `+not-found`, INTERNET/storage/overlay permissions, unused SpaceMono font, web favicon, iOS config.

---

## 10. Decisions (answered 2026-11-27)

| Topic | Decision |
|---|---|
| Players / formats | No players table. "1v1" stays a category; "player names" = the 2 team names. |
| minSdk | **31 (Android 12)**, so Material You dynamic color is always available. The brand fallback scheme is still used for previews/tests. |
| Version | Current versionCode = 1, so the new one is **versionCode 2**, **versionName 2.0.0**. Release signing reads placeholders from a gitignored `keystore.properties`. |
| Live game persistence | Persisted to disk: survives rotation, process death **and** swiping the app away. |
| Date label | New games use the **device locale** medium date format. Legacy labels are kept exactly as stored. |
| Project location | Repo root, branch `native-rewrite`. RN code moved to `legacy-rn/` with `git mv`. |
| About version | `Version {versionName}` from the build. |
| Dropped | `myapp://` deep link, `+not-found`, INTERNET/storage/overlay permissions, SpaceMono, favicon, iOS config, template components. |
| B1 | **Fix:** the timer auto-starts on score input only when the switch is on. Opening the rename dialog no longer starts it. |
| B2 | **Fix:** live team names start from the defaults when a new game starts / on first launch. Changing settings no longer overwrites in-game renames. Blank defaults display as "Team A/B". |
| B3 | **Fix:** every screen reads Room via Flow, so stale overwrites are impossible. |
| B4 | **Fix:** new category IDs are made unique (`league-2`, `category` for an empty slug). Legacy IDs are kept as-is. |
| B5 | **Fix:** deleting a single game asks for confirmation when "Confirm destructive actions" is on. |
| B6 | **Keep:** Save doesn't reset the game (existing flow; repeated saves are the user's choice). |
| B7 | **Keep:** no category picker on the scoreboard (would be a new feature). Games go to `pickup`, or the first category if that's gone. Reassign from History as before. |
| B8 | **Fix:** all feedback goes through `FeedbackManager` and respects the toggles. Haptics = system haptic constants, Vibration = one-shot 8/10/15/20 ms. |
| B9 | **Fix:** the "Game saved to history" snackbar always shows. `soundEnabled` is kept in storage only (no UI, no behaviour). |
| B10 | **Fix:** Undo shows the previous scorer from the log (or "No score yet"). |
| B11 | **Fix:** subtitle → "Switch between system, light and dark themes". |
| B12 | **Fix:** hiding the filter chips resets the filter to All. |
| B13 | **Fix:** the timer is computed from a wall clock, so it keeps counting while backgrounded and is restored after process death. |
| Keep-awake | Screen stays on while the Scoreboard is visible and the timer is running. |
