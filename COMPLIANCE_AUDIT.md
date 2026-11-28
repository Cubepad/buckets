# Buckets: Google Play privacy and policy compliance audit (Phase 1)

> **Status:** this is the Phase 1 snapshot, taken before any compliance changes. Phase 2 (done) removed `legacy-rn/`,
> turned off cloud backup, added export/import, Delete all data, a privacy policy, a licenses screen, a contact
> placeholder, the disclaimer and `LICENSE`. The current answers are in `PLAY_RELEASE_CHECKLIST.md`.

Audited: 2026-11-28, branch `native-rewrite` (native Kotlin/Compose app, `com.cubepad.buckets` 2.0.0, versionCode 2).
Scope: the Android app that ships (`:app` + `:game`). The old React Native code in `legacy-rn/` is **not built or
shipped**; it is covered separately where relevant.

Method: read the Gradle build files and version catalog; resolved the full `releaseRuntimeClasspath` (all transitive
dependencies); read the **merged release manifest** (`app/build/intermediates/merged_manifest/release/...`); searched
all app source for network APIs, URLs, intents, logging and storage; read `legacy-rn/package.json` and `app.json`.

> **Phase 1 itself made no compliance changes.** One unrelated change you asked for in the same message was made
> alongside it (the game clock now pauses when the app is closed); see the end of this report.

## Summary

| Area | Finding | Risk |
|---|---|---|
| Data leaving the device | **None.** The app has no `INTERNET` permission, so it cannot open a network connection, and no SDK that could. | Low |
| SDKs that collect data | **None.** No analytics, crash reporting, ads, attribution, remote config, push, Firebase or Play Services. | Low |
| Permissions | `VIBRATE` only (plus one AndroidX-generated, signature-level permission). No `AD_ID`. | Low |
| Personal data | No accounts. Free-text team names, category names and descriptions could contain real people's names; stored **only on the device**. | Low |
| Backups | Android Auto Backup / device transfer is **on** for the database and settings. | Needs decision |
| Privacy policy / licenses | No privacy policy, no in-app license notices, no `LICENSE` file. Fonts are OFL and need their license shipped. | **Must fix** before publishing |
| Branding | No league or team names or logos shown to users. Real NBA team names appear only in developer previews and tests. | Low |
| targetSdk | 37. Meets Play's current requirement. | OK |

## 1. Dependencies and SDKs

### Shipped Android app (release runtime classpath, including transitive dependencies)

| Library (group) | What it is | Collects or sends data? | Needed? |
|---|---|---|---|
| `androidx.activity`, `core`, `core-splashscreen`, `fragment`, `appcompat-resources`, `customview`, `viewpager`, `loader`, `vectordrawable`, `interpolator`, `autofill`, `versionedparcelable`, `annotation`, `collection`, `arch.core`, `concurrent-futures`, `tracing`, `window` | AndroidX platform support | No | Yes (framework) |
| `androidx.compose.*` (ui, foundation, animation, runtime, material3, material3-adaptive, material-icons-extended) | UI toolkit | No | Yes |
| `androidx.navigation:navigation-compose`, `androidx.navigationevent` | In-app navigation, predictive back | No | Yes |
| `androidx.lifecycle.*`, `androidx.savedstate.*` | ViewModels, lifecycle | No | Yes |
| `androidx.room` + `androidx.sqlite` | Local database (saved games, categories) | No (local file only) | Yes |
| `androidx.datastore` (+ `com.squareup.okio`) | Local settings and live-game storage; Okio is its file I/O library | No (local files only) | Yes |
| `androidx.graphics:graphics-shapes` | Expressive shapes | No | Yes |
| `androidx.emoji2` (via `EmojiCompatInitializer`) | Emoji rendering | No network itself. On devices with Google Play services it may ask the **system font provider** for an emoji font; the download, if any, is done by Play services, not the app, and sends no app data. | Not essential (see 2) |
| `androidx.profileinstaller` | Installs baseline profiles for faster startup | No (local; its receiver is protected by the `DUMP` permission, i.e. only adb/system) | Optional, harmless |
| `androidx.startup` | Runs the initializers above | No | Yes |
| `com.google.dagger:hilt-android`, `dagger`, `javax.inject`, `jakarta.inject` | Dependency injection | No | Yes |
| `androidx.hilt:hilt-lifecycle-viewmodel(-compose)` | Hilt + ViewModels | No | Yes |
| `org.jetbrains.kotlin:kotlin-stdlib`, `kotlinx-coroutines`, `kotlinx-serialization-json`, `atomicfu` | Kotlin runtime | No | Yes |
| `com.google.guava:listenablefuture`, `com.google.code.findbugs:jsr305`, `org.jetbrains:annotations`, `org.jspecify` | Annotation / tiny support artifacts | No | Transitive |

**Not present anywhere in the release build:** Firebase (Analytics, Crashlytics, Remote Config, Messaging), Google
Play services (`com.google.android.gms`), Sentry, Bugsnag, AppsFlyer, Adjust, any ads SDK, OkHttp/Retrofit/Ktor,
Coil/Glide, WebView usage, or anything reading the advertising ID.

Debug/test-only libraries (`ui-tooling`, `ui-test-manifest`, JUnit, Truth, Turbine, Robolectric, Hilt testing) are
not in the release build.

### `legacy-rn/` (old React Native app; not built, not shipped)

`package.json` includes Expo 57, `expo-web-browser`, `expo-linking`, `react-native-webview`,
`@react-native-async-storage/async-storage`, `@pchmn/expo-material3-theme` and others; `app.json` contains an EAS
project ID. None of it is compiled into the native app. **Risk only if you ever publish the RN build again.** The
RN/Expo build did add `INTERNET`, `SYSTEM_ALERT_WINDOW` and storage permissions (see `CHANGES.md`), which the native
app dropped. Removing `legacy-rn/` is already pending your approval (Step 8).

## 2. Network activity

- **No network code.** No HTTP client, socket, `URL`/`HttpURLConnection`, WebView or remote image loading in the
  app source. Without the `INTERNET` permission, Android blocks sockets for this app anyway.
- **Outbound links (handled by other apps, not network requests by Buckets).** The About screen opens:
  - `https://davidolaniyan.com/` (Website) in the user's browser
  - `https://github.com/Cubepad/buckets` (GitHub) in the user's browser
  - `mailto:davideniola108@gmail.com` (Email) in the user's mail app

  Nothing is attached or sent. The browser or mail app is a separate app with its own privacy policy.
- **Emoji font (system).** `EmojiCompat` may ask the system font provider (Google Play services) for an updated
  emoji font. This is a request to another on-device app; Buckets sends no user data. If you want zero ambiguity, it
  can be disabled in Phase 2 by removing the `EmojiCompatInitializer` from the manifest (emoji would use the
  device's built-in font).
- **Logging.** `Log.w/e/i` calls log only error messages and migration counts, locally (logcat). They don't include
  user content, and logcat isn't sent anywhere by the app.

## 3. Permissions (final merged release manifest)

| Permission | Source | Needed? |
|---|---|---|
| `android.permission.VIBRATE` | App | **Yes**: optional vibration feedback on score buttons (Settings → Vibration). Normal permission, no prompt, no Data Safety impact. |
| `com.cubepad.buckets.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declared + used, `protectionLevel=signature`) | Added automatically by AndroidX Core for internal broadcast receivers | Harmless; only this app can hold it. Not user-visible. |

**Not present:** `INTERNET`, `ACCESS_NETWORK_STATE`, location, contacts, camera, microphone, storage/media
(`READ_MEDIA_*`, `READ/WRITE_EXTERNAL_STORAGE`), phone state, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`,
`POST_NOTIFICATIONS`, `com.google.android.gms.permission.AD_ID`.

Other manifest entries:
- `<queries>` for `https` VIEW and `mailto` SENDTO intents: lets the About links find a browser and mail app. Narrow
  and allowed; this is **not** `QUERY_ALL_PACKAGES`.
- Components: `MainActivity` (exported launcher, required), `androidx.startup.InitializationProvider` (not
  exported), `androidx.room.MultiInstanceInvalidationService` (not exported), `ProfileInstallReceiver` (exported but
  protected by `android.permission.DUMP`, system/adb only).

## 4. Data storage (all on the device)

| Data | Where | Notes |
|---|---|---|
| Saved games: team names, scores, date label, duration, category, score log (team, points, time) | Room database (`databases/`) | Free text typed by the user |
| Categories: name, description, order | Room database | Free text |
| Settings: theme, colour theme, haptics/vibration/sound flags, display toggles, default team names | Preferences DataStore (`files/datastore/`) | Default team names are free text |
| Live game in progress (scores, log, clock, names) + clock heartbeat timestamp | Preferences DataStore | Survives app restarts |
| **Legacy RN data** (`RKStorage` SQLite DB from the old app) | `databases/RKStorage` | Read once and migrated; **never deleted afterwards**, so old copies of history/settings stay on devices upgrading from 1.0.0 |

- **No SharedPreferences, no files in shared storage, no cache of user content, no clipboard use.**
- **Backups are ON.** `android:allowBackup="true"` with `data_extraction_rules.xml` (Android 12+) and
  `backup_rules.xml` (older) including the whole `database` domain and `files/datastore/` for **both cloud backup and
  device-to-device transfer**. On devices where the user has Google backup enabled, Android copies this data to the
  user's Google account (end-to-end encrypted when the device has a screen lock). The developer cannot access it.
  This is the only way app data can leave the device, and it's done by Android under the user's control.
- **No sync** of any kind.

## 5. Accounts and personal information

- No login, accounts, profiles, contact access, photos or location.
- **Free-text fields:** team names (live game and defaults), category names and descriptions. A user *could* type
  real people's names (e.g. players). This data stays on the device (and in the user's own Android backup).
  Because the developer never receives it, it isn't "collected" in the Google Play / PIPEDA / GDPR sense, but the
  privacy policy should say plainly that anything typed is stored only on the device.
- There is **no players feature** (dropped in the native rewrite as agreed).
- The **developer's personal email** (`davideniola108@gmail.com`) and name are shown on the About screen and in the
  README. That's your choice to publish, not user data; you planned to replace it with `PRIVACY_CONTACT_EMAIL`.

## 6. Build configuration

| | Value |
|---|---|
| `compileSdk` | 37 (minor API level 1) |
| `targetSdk` | 37: meets Google Play's target API requirement for new apps and updates |
| `minSdk` | 31 (Android 12) |
| `versionCode` / `versionName` | 2 / 2.0.0 |
| Release build | R8 minify + resource shrinking on; signing from untracked `keystore.properties` (none committed) |
| AAB | Not yet built (`bundleRelease`); `assembleRelease` passes |

## 7. Branding risks

- **App UI and resources:** no NBA, WNBA, NCAA or FIBA names, logos or marks. Default team names are "Team A" /
  "Team B"; default categories are "Pickup Games", "Tournaments", "1v1 Battles", "League" (generic).
- **Colours:** the theme comes from the Buckets logo (blues and navy). It doesn't mimic any league or team identity.
- **Logo:** an original stylised basketball (from the RN project). **UNCERTAIN:** I can't verify its origin; confirm
  you created it or have rights to it.
- **Real team names in code:** "Lakers", "Celtics" and "Golden State Warriors" appear only in Compose `@Preview`
  functions (never shown in the app; previews aren't called and R8 strips them), unit-test fixtures, and
  `CHANGES.md` / `MIGRATION_PLAN.md` examples. Not a store-listing or in-app risk, but Phase 2 will swap them for
  generic names to be safe.
- **App name "Buckets":** a common basketball slang word. **UNCERTAIN:** there may be other apps or trademarks
  using the name; a quick Play Store / trademark search before publishing is recommended (not a privacy issue).

## 8. Open-source licenses

- **No in-app licenses screen.**
- **No `LICENSE` file** in the repo. The README says "Copyright © 2026 David Olaniyan. All rights reserved."
- **Third-party licenses you must honour:**
  - Apache 2.0: AndroidX, Jetpack Compose, Material icons, Dagger/Hilt, Kotlin, kotlinx, Okio, Guava
    listenablefuture, JSpecify, JetBrains annotations. These require reproducing the license and notices; a licenses
    screen covers this.
  - **SIL Open Font License 1.1:** Space Grotesk and DM Sans (bundled in `res/font`). The OFL requires the
    copyright notice and license to accompany the font. **Currently missing.**
  - jsr305 (BSD-style). **UNCERTAIN** on the exact variant; the licenses tool will report it.

## 9. Other policy notes

- **Families / children:** nothing in the app is aimed at children and nothing is collected, so COPPA exposure is
  minimal. Choosing a 13+ target audience in Play Console avoids the stricter Families policy.
- **Deleting data:** today a user can clear history (Settings → Data, or History → Clear all), reset settings,
  delete categories, start a new game, or uninstall. There's **no single "Delete all data"**, and none of these
  remove the legacy `RKStorage` database or the in-progress game.
- **Phase 2 list in your message looks cut off:** item 3 starts with Local-only storage, and the text before it ends
  with "...`com.google.android.gms.permission.AD_ID` permission." Items 1 and 2 are missing. Presumably they're
  "remove analytics/ads/crash-reporting SDKs" and "remove unneeded permissions, including AD_ID"; both are **already
  satisfied** (see 1 and 3). Please confirm.

## Data Safety form draft (based on the code as it is now)

Google Play's definition: data is **collected** if it's transmitted off the device by the app or its SDKs, and
**shared** if it goes to a third party. Data processed only on the device doesn't need to be declared.

**Does your app collect or share any of the required user data types?** **No.**

| Category | Collected | Shared | Purpose | Optional |
|---|---|---|---|---|
| Location (approximate, precise) | Not collected | Not shared | n/a | n/a |
| Personal info (name, email, user IDs, address, phone, race/ethnicity, political/religious beliefs, sexual orientation, other) | Not collected | Not shared | n/a. Team/category names typed by the user stay on the device. | n/a |
| Financial info | Not collected | Not shared | n/a | n/a |
| Health and fitness | Not collected | Not shared | n/a | n/a |
| Messages | Not collected | Not shared | n/a | n/a |
| Photos and videos | Not collected | Not shared | n/a | n/a |
| Audio files | Not collected | Not shared | n/a | n/a |
| Files and docs | Not collected | Not shared | n/a | n/a |
| Calendar | Not collected | Not shared | n/a | n/a |
| Contacts | Not collected | Not shared | n/a | n/a |
| App activity (interactions, search history, installed apps, other UGC, other actions) | Not collected | Not shared | n/a. Game history stays on the device. | n/a |
| Web browsing | Not collected | Not shared | n/a | n/a |
| App info and performance (crash logs, diagnostics, other) | Not collected | Not shared | n/a. No crash reporting SDK. | n/a |
| Device or other IDs | Not collected | Not shared | n/a. No AD_ID, no Android ID use. | n/a |

Security section (only shown if something is collected): not applicable. "Is data encrypted in transit?" doesn't
apply because nothing is transmitted. "Can users request deletion?" doesn't apply because nothing is collected;
the in-app "Delete all data" (Phase 2) and uninstalling remove all local data.

**UNCERTAIN: Android Auto Backup.** With backups on, Android (not the app) can copy the game database and settings
to the user's own Google account. My understanding is that Play doesn't treat the OS backup service as the
developer collecting data, but I can't confirm Google's current wording from the code alone. To remove the
question entirely, Phase 2 can exclude data from cloud backup (keeping device-to-device transfer, or not). That's
your decision; see the Phase 2 options below.

## Decisions needed before Phase 2

1. **Phase 2 items 1 and 2** (your message was cut off). Confirm what they are; I believe they're already met.
2. **Backups.** Pick one:
   - **(a) Recommended:** turn off cloud backup but keep device-to-device transfer (moving to a new phone keeps
     games; nothing goes to Google Drive). Cleanest privacy story.
   - (b) Turn off backup completely (`allowBackup=false`): data never leaves the device; switching phones loses
     history.
   - (c) Keep it as is and describe Google backup in the privacy policy.
3. **Licenses screen library:** AboutLibraries (works without Play services; I'd also add the two OFL font notices)
   or Google's `oss-licenses-plugin` (adds a `play-services-oss-licenses` dependency). **AboutLibraries recommended**
   to keep zero Google Play services dependencies.
4. **Privacy policy URL:** where will it be hosted (e.g. `https://cubepad.github.io/buckets/privacy-policy`)? I'll use
   a placeholder `PRIVACY_POLICY_URL` until you say.
5. **Repo license:** which license for the code (MIT, Apache-2.0, GPL-3.0, or proprietary "All rights reserved")?
6. **About screen email:** replace the personal Gmail with `PRIVACY_CONTACT_EMAIL` everywhere (About + README)?
7. **EmojiCompat:** leave it, or remove the initializer so the app never asks Play services for a font?
8. **Delete all data:** should it also reset the live game in progress and remove the legacy `RKStorage` database?
   (I recommend yes to both, so "all" really means all.)
9. **Removing `legacy-rn/`** (still pending from Step 8): it isn't shipped, but if the repo is public it contains an
   EAS project ID and old config.

## Change made alongside this audit (requested separately)

**Game clock pauses when the app is closed.** Previously a running clock kept counting from the device clock even
while the app wasn't running. Now:
- While the clock runs and the app process is alive (foreground or background), the app records a "still running"
  timestamp every 3 seconds (`ActiveGameRepository.markAlive`).
- On the next launch, if the saved game's clock was running, it's paused at that last timestamp
  (`GameClock.pausedAfterAppClosed`), so at most about 3 seconds of closed time can be counted. With no timestamp
  (first launch after this update) it pauses at the current time.
- Putting the app in the background without closing it still keeps the clock running, as before.
- Unit tests were added in `GameClockTest`; all tests pass. This stores one extra timestamp on the device, with no
  privacy impact.
