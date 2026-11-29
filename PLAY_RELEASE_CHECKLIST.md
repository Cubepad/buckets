# Buckets 2.0.0: Google Play release checklist

Prepared 2026-11-28 after the privacy/compliance work (Phase 2). Everything under "Verified" was checked against the
code and the built release, not assumed. Phase 1 findings are in `COMPLIANCE_AUDIT.md`.

## 1. Before you upload: replace the placeholders

| Placeholder | Where | Replace with |
|---|---|---|
| `PRIVACY_CONTACT_EMAIL` | `app/src/main/res/values/strings.xml` (`about_email_value`), `docs/privacy-policy.md`, `README.md` | The support/privacy email you want public. Use the **same** address in the Play Console "Contact details". |
| Privacy policy URL | `strings.xml` → `privacy_policy_url` (currently `https://cubepad.github.io/buckets/privacy-policy/`) | Only change it if you host the policy somewhere else (see §5, step 1). |
| Effective date | `docs/privacy-policy.md` (28 November 2026) | The date you publish, if different. |

Check that nothing is left: search the repo for `PRIVACY_CONTACT_EMAIL`. There should be no results before you build
the release.

## 2. Data Safety form (final answers)

**Verified:** the release build has no `INTERNET` permission and no SDK that sends data (no analytics, crash
reporting, ads, Firebase or Google Play services). All game data is stored in the app's private storage. Cloud
backup is turned off. Export is a file the user saves where they choose, through the system file picker.

**Data collection and security**

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| (The rest of the section isn't shown when the answer is No) | |

Answer per category (if Play asks, or to double-check):

| Category | Collected | Shared | Purpose | Optional |
|---|---|---|---|---|
| Location | Not collected | Not shared | n/a | n/a |
| Personal info (name, email, IDs, address, phone, other) | Not collected | Not shared | n/a | n/a |
| Financial info | Not collected | Not shared | n/a | n/a |
| Health and fitness | Not collected | Not shared | n/a | n/a |
| Messages | Not collected | Not shared | n/a | n/a |
| Photos and videos | Not collected | Not shared | n/a | n/a |
| Audio files | Not collected | Not shared | n/a | n/a |
| Files and docs | Not collected | Not shared | n/a | n/a |
| Calendar | Not collected | Not shared | n/a | n/a |
| Contacts | Not collected | Not shared | n/a | n/a |
| App activity | Not collected | Not shared | n/a | n/a |
| Web browsing | Not collected | Not shared | n/a | n/a |
| App info and performance (crash logs, diagnostics) | Not collected | Not shared | n/a | n/a |
| Device or other IDs | Not collected | Not shared | n/a | n/a |

Why this is accurate: Play counts data as *collected* only when the app or its SDKs send it **off the device**.
Buckets can't: it has no internet permission. Team names, games and settings are processed only on the device.
The things that can move data are all started by the user and don't go to us:
- **Export:** the user picks the destination in the system file picker.
- **Share result:** the user picks the app in Android's share sheet; Buckets only hands over the image/text.
  User-initiated sharing to an app the user chooses doesn't need to be declared as sharing.
- **Android phone-to-phone transfer:** a device-to-device OS feature. Cloud backup is excluded in
  `res/xml/data_extraction_rules.xml`.

*Account deletion URL:* not required, because the app has no accounts.

## 3. Permissions in the final merged release manifest

**Verified** from `app/build/intermediates/merged_manifest/release/.../AndroidManifest.xml`:

| Permission | Added by | Why it's needed |
|---|---|---|
| `android.permission.VIBRATE` | App | Optional vibration feedback on the score buttons (Settings → Vibration). A normal permission: no runtime prompt and no Data Safety impact. |
| `com.cubepad.buckets.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declared + used, `signature` level) | AndroidX Core, automatically | Protects the app's own internal broadcast receivers. Only this app can hold it. Not user-visible. |

**Not present:** `INTERNET`, `ACCESS_NETWORK_STATE`, `AD_ID`, location, contacts, camera, microphone, storage/media,
phone state, notifications, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`.

**No runtime permission requests.** Nothing sensitive is used, so the app never shows a permission dialog. Export and
import use the system file picker, which needs no permission.

Other manifest facts:
- `<queries>` covers only `https` VIEW and `mailto` SENDTO, so About can open the browser and mail app.
- Backup: `allowBackup="true"` with `dataExtractionRules`. **Cloud backup: everything excluded. Device-to-device
  transfer: games and settings included**, the old RN database excluded.
- The EmojiCompat initializer is removed, so the app never asks Google Play services' font provider for a font.
- `androidx.core.content.FileProvider` (not exported, `grantUriPermissions`): gives the app chosen in the share
  sheet temporary read access to the one result image in `cache/shared/`. No permission involved.

## 4. Build

| | Status |
|---|---|
| `targetSdk` | **37**: meets Google Play's target API level requirement |
| `compileSdk` / `minSdk` | 37 (minor 1) / 31 (Android 12) |
| `versionCode` / `versionName` | 2 / 2.0.0 |
| `./gradlew :app:bundleRelease` | **Builds**: `app/build/outputs/bundle/release/app-release.aab` (6.5 MB, unsigned without `keystore.properties`) |
| `./gradlew :app:assembleRelease` | Builds (R8 minify + resource shrinking) |
| Lint (debug + release) | 0 issues |
| Unit tests (`:game:test :app:testDebugUnitTest`) | 70 tests, 0 failures |

The build prints "Configuration 'release…Classpath' was resolved during configuration time. This is a build
performance and scalability issue." That's a Gradle performance notice caused by the AboutLibraries plugin. It's
harmless.

### Signing (you)
1. Copy `keystore.properties.example` to `keystore.properties` and point it at your upload keystore. **Never commit
   either file.**
2. **If Buckets 1.x is already on Google Play:** you must sign with the same upload key (the EAS keystore,
   `eas credentials` → Android → download), or Play rejects the update.
   **If this is the first Play release:** enrol in Play App Signing, keep the upload key safe, and back it up.
3. Build with `./gradlew :app:bundleRelease`, then upload `app-release.aab`.

## 5. Play Console steps (manual)

1. **Host the privacy policy (GitHub Pages).**
   1. Merge `native-rewrite` into `main`. Pages serves from the default branch.
   2. In the GitHub repo, go to *Settings → Pages → Build and deployment*. Choose *Deploy from a branch*, then
      `main` / `/docs`.
   3. The policy will be at `https://cubepad.github.io/buckets/privacy-policy/`. The address depends on the repo owner
      name. Open it in a browser to check. If it differs, update `privacy_policy_url` in `strings.xml`.
   4. On a free GitHub plan the repository must be **public** for Pages. The `LICENSE` (PolyForm Noncommercial) still
      prohibits commercial use. If you want the code private, host `docs/privacy-policy.md` anywhere else that's
      public (for example your website) and update the URL.
   5. Paste the URL into *Play Console → Policy and programs → App content → Privacy policy* and into the store
      listing.
2. **Data safety:** enter the answers from §2.
3. **Content rating (IARC questionnaire):** category *Utility, productivity, communication or other* (or *Sports* if
   offered). Answer **No** to violence, sexual content, profanity, drugs, gambling and fear. Answer **No** to "users can
   interact or exchange content", "shares location" and "digital purchases". Expected rating: Everyone / PEGI 3.
4. **Target audience and content:** recommended **13 and over** (e.g. 13–15, 16–17, 18+). The app suits all ages and
   collects nothing, but selecting under-13 age groups puts it under Google's **Families policy** (Designed for
   Families requirements, teacher-approved review, stricter COPPA obligations). If you decide to target kids, tell
   me first; the app already has no ads or data collection, but the Play declarations and store listing need extra
   work. Answer "No" to "appeals to children" unless you choose to target them.
5. **Ads:** "**No**, my app does not contain ads".
6. **App access:** "**All functionality is available without special access**" (no login).
7. **Other declarations:** Government app No; Financial features None; Health app No; News app No; COVID-19 No; Data
   deletion: not applicable (no accounts). Advertising ID: "**No**, my app doesn't use the advertising ID".
8. **Store listing:** don't use NBA/WNBA/NCAA/FIBA names, team names, logos or jerseys in screenshots, the
   description or the feature graphic. Use the in-app defaults (Team A / Team B) or invented names. Use the same
   contact email as in the app.
9. **Testing requirement (new personal developer accounts created after 13 Nov 2023):** run a **closed test with at
   least 12 testers who stay opted in for 14 days in a row** before you can apply for production access. Recruit
   about 20 to allow for dropouts. Testers need to install from the Play testing link and keep the app installed.
   Organisation accounts don't have this requirement.
10. **Production release:** after the closed test, apply for production access (Google asks a few questions about the
    test), then roll out.

## 6. Still needs your decision or check

| Item | Status |
|---|---|
| Contact email | **You:** replace `PRIVACY_CONTACT_EMAIL` (§1). |
| Privacy policy hosting | **You:** enable GitHub Pages (needs a public repo on a free plan) or host it elsewhere and update the URL (§5.1). |
| Was 1.x published on Google Play? | **UNCERTAIN.** It decides which signing key to use (§4). |
| Logo ownership | **UNCERTAIN.** Confirm you created the basketball logo or own the rights to it. |
| App name "Buckets" | **UNCERTAIN.** Do a quick Play Store / trademark search for conflicts before launch. |
| Target audience | Recommended 13+ (§5.4). Your choice. |
| Legal review | This checklist covers Google Play's requirements and the privacy baselines you asked for (PIPEDA, GDPR, COPPA). It isn't legal advice; consider having the privacy policy read by a lawyer if you want certainty. |
