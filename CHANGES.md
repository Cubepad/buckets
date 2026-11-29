# Changes from the React Native version

Buckets 2.0.0 is a native Kotlin / Jetpack Compose rewrite of the RN/Expo app (1.0.0). Features, screens, flows,
stored data and game rules are the same. This file lists everything that **behaves differently**, and why.
Every item was agreed in `MIGRATION_PLAN.md` §10.

## Bug fixes

| # | Before (RN) | Now | Why |
|---|---|---|---|
| B1 | The timer started on every score tap and when tapping a team name, even with "Auto-start timer on score input" off. | The switch is honoured. Opening the rename dialog never starts the timer. | The setting did nothing. |
| B2 | Changing *any* setting (even the theme) reset the live team names to the defaults, wiping in-game renames. A blank default name showed as an empty label. | A team follows a changed default only while it still shows the old default. In-game renames are kept. Blank names show as "Team A" / "Team B". | Renames were silently lost mid-game. |
| B3 | Renaming or deleting a category after saving new games could **delete those games** (the Categories tab wrote back a stale copy of the history). | All screens read the database live, and category edits update games in one transaction. | Data loss. |
| B4 | Category IDs were slugs of the name, so two categories called "League" had the same ID, and a name made only of emoji got an empty ID. | New IDs are made unique (`league-2`, `category`). Existing IDs are kept exactly as they were. | Games could end up attached to the wrong category. |
| B5 | Deleting one game from History never asked for confirmation. | It asks when "Confirm destructive actions" is on, like every other destructive action. | Consistency with the setting. |
| B8 | Settings-row taps buzzed even with Haptics off. With both toggles on, haptics and vibration fired together. | All feedback respects the Haptics and Vibration toggles. Haptics uses the system haptic patterns; Vibration keeps the RN 8/10/15/20 ms one-shots. | The toggles weren't fully honoured. |
| B9 | The "Game saved to history" snackbar was tied to a hidden `soundEnabled` setting. | The snackbar always shows (which is what users saw anyway). `soundEnabled` is migrated and stored but unused. The app never had sounds. | Dead setting. |
| B10 | Undo cleared "Last Scorer" to "No score yet". | Undo shows the previous scorer. | The summary was wrong after an undo. |
| B11 | The Appearance row said "Switch themes and customize team colors". | "Switch between system, light and dark themes". | Team colors never existed. |
| B12 | Hiding the History category chips while a filter was selected kept filtering, with no visible chip. | Hiding the chips (or deleting the selected category) resets the filter to All. | Games looked missing. |
| B13 | The timer was a JS interval that could drift or stall in the background. | The timer is computed from the wall clock, so it is accurate in the background and after a restart. | Accuracy. |

**Kept as-is (on purpose):** Save doesn't end or reset the game, so repeated saves create separate history entries (B6).
There is still no category picker on the scoreboard; games go to "Pickup Games", or the first category if that one is gone (B7).

## Behaviour changes requested for the rewrite

- **The live game is saved to disk.** Score, log, timer and team names survive rotation, process death and swiping the app away.
  The RN app lost the game in all three cases.
- **The screen stays on** while the scoreboard is visible and the timer is running.
- **Landscape and large screens.** The app is no longer portrait-locked. The scoreboard switches to a two-pane layout in landscape
  and on wide windows, the tabs become a navigation rail on large screens, and content is width-limited on tablets.
- **Font scaling.** Score digits shrink to fit instead of clipping (tested at 200%). Game controls that don't fit move into an overflow menu.
- **Accessibility.** Every score button says what it does ("Add 2 points to Riverside"). The score is announced when it changes. Touch targets are at least 48dp.
- **Dates on new games use the device locale** (the RN app always used US English, e.g. "Nov 27, 2026"). Migrated games keep their original label.
- **About** shows the real build version ("Version 2.0.0") instead of the hard-coded "1.0.0 (Alpha)".
- **Category editor:** Save is disabled while the name is blank (the RN dialog silently ignored the tap).
- **Deleting every category** brings the defaults back immediately. RN showed "No categories available." until the next launch, then restored them.
- **Minimum Android version is 12 (API 31)**, up from 7.0 (API 24).

## Removed

- The `myapp://` deep link and the "+not-found" screen (Expo template, never used).
- Permissions the RN/Expo runtime added but the app never used: `INTERNET`, `SYSTEM_ALERT_WINDOW`, `READ/WRITE_EXTERNAL_STORAGE`.
  The only permission left is `VIBRATE`. No permissions were added.
- Unused template assets and code (SpaceMono font, web favicon, iOS config, Themed*/Collapsible/ExternalLink components).
- The React Native source (`legacy-rn/`) and Expo/EAS configuration were removed from the repository once the native
  app was complete (approved). The EAS signing keystores were never in this repository.

## New features (after the rewrite)

- **Scoring style** (*Settings > Gameplay > Scoring*): *Regular* (+1 / +2 / +3, the default and the 1.x behaviour)
  or *Streetball* (1s & 2s: +1 / +2 only). It only changes which quick-score buttons are shown; scores, undo and
  history work the same.
- **Game stats** in each game's log: a score-flow chart (both teams' scores over the game clock, or by basket for
  old games without times) and each team's largest lead with the score and time it happened. Computed from the
  existing score log; nothing new is stored.
- **Share a result**: from a game's menu or log, or from the "Game saved" snackbar. Shares an image card (logo,
  scores, winner, score-flow chart, largest leads) plus a text version through Android's share sheet. No permission;
  the image lives in the app's private cache and is replaced on every share.
- **Quick team names**: the rename dialog shows recent team names from your saved games as one-tap chips (names
  already on the scoreboard and the default "Team A"/"Team B" are left out).

## Privacy and Google Play compliance (see COMPLIANCE_AUDIT.md and PLAY_RELEASE_CHECKLIST.md)

- **Nothing leaves the device.** No `INTERNET` permission, no analytics, ads, crash reporting or Google Play services.
- **No cloud backup.** Android cloud backup is turned off for all app data. Phone-to-phone transfer (cable or direct)
  still moves games and settings to a new phone; the old RN database (`RKStorage`) is not transferred.
- **Export / import games (new).** *Settings > Data & reset* can save all games and categories to a JSON file the user
  picks (system file picker, no storage permission) and import such a file later. Import adds games that aren't already
  in history and validates the file.
- **Delete all data (new).** One action, always confirmed, that erases saved games, categories, settings, the game in
  progress and the leftover RN database, then compacts the database file.
- **About:** privacy policy link, open-source licenses screen (AboutLibraries plus the two fonts' OFL texts), contact
  email (placeholder `PRIVACY_CONTACT_EMAIL`, replacing the personal address), and a "not affiliated with any league"
  disclaimer.
- **EmojiCompat** is no longer initialised, so the app never asks Google Play services' font provider for a font.
- **Game clock pauses when the app is closed** (its process ends). Previously it kept counting from the device clock.
  Backgrounding the app still keeps it running.
- Real NBA team names used in developer previews and tests were replaced with invented ones.
- The repository is licensed under the PolyForm Noncommercial License 1.0.0 (`LICENSE`).

## Redesign (Material 3 Expressive)

The UI was redesigned to follow Material 3 Expressive consistently. Features and flows are the same as the RN app.

- **Colour theme (new setting):** the default *Buckets* scheme is generated only from the logo's colours: its bright blue
  (#2F6BF5) is the primary, and its navy (#0E10A0) is the tertiary (RN used a muted seed, #005FAF). There is no colour that
  isn't in the logo. Surfaces aren't grey: dark mode is a deep navy (#080B26 and lighter navy containers, like the
  logo's dark segments), light mode has blue-tinted surfaces and deep navy text.
  *Wallpaper* switches to Material You dynamic colours. Stored as `useDynamicColor`, default off.
- **Light / dark:** the in-app choice is also applied with the platform per-app night mode, so the window, splash, dialogs
  and keyboard always match the app theme. The activity handles `uiMode` changes itself, so switching (in the app or in
  system settings) cross-fades the colours instead of restarting the screen.
- **Type:** two typefaces. Space Grotesk (the RN brand font) for display, headline and large/medium titles (scores,
  the clock, screen and card titles); DM Sans (OFL, bundled, no download) for small titles, body text and labels
  (descriptions, buttons, chips, captions). Real weight hierarchy; emphasized roles are one step heavier.
- **Team colors:** Team A always uses the primary (logo blue) family and Team B the tertiary (logo navy) family, on the scoreboard, lead bar, history results and game log.
- **Scoreboard:** each team is a colored panel with its name, an animated score and its own shape-morphing +1/+2/+3 buttons
  (RN: one card with a shared score row and two button columns). The game clock is its own card with a large play/pause toggle,
  and Undo / Save / New Game are an expressive button group. The lead bar is a wavy indicator with a caption (e.g. Riverside leads by 3).
  Settings moved from the overflow menu to an app bar icon; About stays in the overflow menu.
  In landscape and on tablets the scoreboard is three columns: Team A | clock and controls | Team B.
- **Navigation:** expressive short navigation bar on phones. From 600dp a modal wide navigation rail (expands as an overlay); from
  840dp an inline wide navigation rail that expands to show labels (expanded by default from 1200dp, choice remembered). The rail stays
  visible on Settings and About. Switching tabs (including Back from History/Categories to Scoreboard) uses a
  fade-through. Settings and About open with shared-axis motion. Back from them, by button or gesture, follows the
  Android predictive back "full screen surfaces" pattern: the page scales to 90% and fades out by 35% of the gesture,
  then the previous screen fades in from 110%; cancelling the gesture restores the page.
- **Phone scoreboard fits on one screen:** the team panels take exactly the space left by the clock card, so nothing scrolls on
  typical phones (it still scrolls on very small screens or large font sizes).
- **History:** collapsing app bar with a game count. Clear All History moved from a full-width button to an app bar action.
  Games are grouped under date headers as connected cards. Each card has one score line per team (team colour marker, winner
  emphasised with a trophy), the duration and the category. Move to category and Delete live in an overflow menu. Cards
  animate in as they appear.
- **Categories:** an adaptive grid of cards. Each card has an expressive shape badge with the category's initial, the name,
  the description and how many saved games it holds (new, read-only count). Rename and delete are in an overflow menu. Add
  category is an extended FAB that shrinks while scrolling.
- **Settings** (RN: a list of six sub-pages). On phones it is one page of sections (Appearance, Teams, Gameplay, Vibration &
  haptics, Data & reset, About) made of grouped cards with plain icons, inline controls and check-mark switches. On tablets it
  is list-detail: a sidebar of sections, with the selected section (including the full About page) beside it.
  Same settings and behaviour as before, plus the colour theme.
- **About:** the logo on its own over a soft glow in the theme colour (it springs and spins in), the app name, tagline and
  version, then a developer card with a monogram and three link tiles (Website, GitHub, Email); side by side on wide screens.
- **Motion:** scores bump and a small "+N" pill pops up beside the team name when points are added; lists and grids stagger in; cards and buttons
  squish slightly when pressed; theme changes cross-fade.
- **History on wide screens:** list-detail; a selected game's log opens in a side pane instead of a bottom sheet.
- **Everywhere:** tooltips on icon buttons, icons on confirmation dialogs, and expressive empty states and loading indicators.
