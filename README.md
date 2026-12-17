# Buckets

A basketball scoreboard for your Android phone or tablet.

![Three phones showing Buckets: a live game on the scoreboard in landscape, with the game history and a game's score chart behind it](docs/images/buckets-hero.png)

Keep score as you play, run the game clock, then save the game and look back at how it went. Everything stays on your device, with no account to create.

## What you can do

**Keep score**

- **Tap to score.** Each team has its own +1, +2 and +3 buttons, and you can undo as far back as you need.
- **Play by your rules.** Switch to Streetball scoring to count in 1s and 2s.
- **Run the clock.** It can start by itself on the first basket, and the screen stays on while it's running.
- **Name your teams.** Type a name or pick one you've used recently.
- **Pick up where you left off.** Your game is still there if you close the app, with the clock paused.

**Look back**

- **History** keeps your saved games, grouped by day.
- **Game log** shows every basket, a chart of how the score moved and each team's largest lead.
- **Share a result** as a picture with the final score and the chart.
- **Categories** sort your games into Pickup Games, Tournaments, 1v1 Battles, League or your own.

**Make it yours**

- Choose light or dark, or follow your phone's setting.
- Use the Buckets blues, or colours from your wallpaper.
- Turn it sideways or use a tablet, and the layout changes to fit.
- Buckets also works with TalkBack and larger text sizes.

## Your data

- **Your games stay on your device.** Buckets has no account, ads or analytics, and it doesn't have permission to use the internet. See the [privacy policy](docs/privacy-policy.md).
- **You can keep your own copy.** Export your games to a file in Settings, and import them again later or on another phone.
- **You can delete everything** in one step, also in Settings.

## Installing

Buckets needs Android 12 or later. There's no ready-made download yet, so for now you [build it from the source code](#building).

If you already have version 1, version 2 is a full rewrite that brings your saved games, categories and settings across.

## Tech stack

| | |
|---|---|
| Language | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3 1.5 (Expressive), Material You dynamic color |
| Navigation | Navigation Compose 2.10 (type-safe routes, predictive back) |
| Architecture | MVVM: Compose UI → ViewModel (`StateFlow`) → Repository → Room / DataStore |
| Game rules | Pure Kotlin `:game` module (no Android dependencies) |
| Storage | Room (history, categories), Preferences DataStore (settings, live game) |
| DI | Hilt |
| Async | Kotlin coroutines and Flow |
| Tests | JUnit, Truth, Robolectric, Compose UI test |
| Build | Gradle Kotlin DSL, version catalog, AGP 9.5, minSdk 31, target/compileSdk 37 |

## Project structure

```
app/                     Android app
  src/main/java/com/cubepad/buckets/
    core/                time source, date formatting
    data/
      db/                Room database, entities, DAO
      game/              GameRepository, CategoryRepository, ActiveGameRepository
      settings/          AppSettings + SettingsRepository (DataStore)
      backup/            export / import of games to a user-chosen file
      legacy/            one-time import of the React Native AsyncStorage data
      DataEraser.kt      Settings > Delete all data
    di/                  Hilt modules
    ui/
      theme/             Expressive theme, colors, type, team palettes
      navigation/        type-safe routes, tabs
      scoreboard/ history/ categories/ settings/ about/   one package per screen
      components/        shared composables
      feedback/          haptics / vibration
  src/test/              unit, Robolectric, migration and Compose UI flow tests
game/                    pure-Kotlin game rules (scoring, undo, clock, categories) + tests
docs/                    GitHub Pages site: privacy policy, and the picture in this README
MIGRATION_PLAN.md        audit of the RN app and migration decisions (the RN code itself was removed)
CHANGES.md               behaviour differences from the RN version
COMPLIANCE_AUDIT.md      Google Play privacy / policy audit
PLAY_RELEASE_CHECKLIST.md  Data Safety answers, permissions and Play Console steps
```

## Building

Requirements: Android Studio (latest stable) with Android SDK 37.1. The Gradle wrapper downloads everything else.

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :game:test :app:testDebugUnitTest   # all tests (no device needed)
./gradlew :app:lintDebug              # lint
./gradlew :app:assembleRelease        # release APK (R8-minified)
./gradlew :app:bundleRelease          # release App Bundle (AAB) for Google Play
```

### Release signing

Release builds are signed only when a `keystore.properties` file exists in the project root.
Copy `keystore.properties.example` and fill it in. **Use the same keystore the 1.x builds were signed with**
(`eas credentials` → Android → download), otherwise the app can't install over the existing one.
`keystore.properties` and all `*.jks` files are git-ignored. Never commit them.

## Data migration from 1.x

On the first launch of 2.0, the app reads the React Native AsyncStorage database (`RKStorage`) and imports
`@buckets/history`, `@buckets/categories` and `@buckets/app-settings` into Room and DataStore. It runs once and
never crashes on missing or malformed data. The old database is left in place until the user chooses
*Delete all data*, and it is never transferred to a new phone. See `MIGRATION_PLAN.md` §4 and §7.

## License

The source code is licensed under the [PolyForm Noncommercial License 1.0.0](LICENSE): you may use, copy and
modify it for non-commercial purposes only. Commercial use needs written permission. The Buckets name and logo
are not licensed. Bundled fonts (Space Grotesk, DM Sans) are under the SIL Open Font License 1.1, and the libraries
under their own licenses (listed in the app under *About > Open-source licenses*).

Questions? [Open an issue](https://github.com/Cubepad/buckets/issues).

Buckets is an independent app, not affiliated with or endorsed by any professional league or team.

---
Copyright © 2026 David Olaniyan.
