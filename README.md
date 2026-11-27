# Buckets

A basketball scoreboard for Android: track scores live, keep the game clock, save finished games, and review them later.
Version 2.0 is a fully native rewrite (Kotlin + Jetpack Compose + Material 3 Expressive) of the original React Native app.
It installs as an update over 1.x, and existing saved games, categories and settings are migrated automatically.

![Buckets app screenshots](legacy-rn/assets/images/buckets-screenshots.png)

## Features

- **Live scoring:** large +1 / +2 / +3 buttons per team, unlimited undo, an animated score and a lead indicator.
- **Game clock:** auto-starts on the first basket (optional), stays accurate in the background, and keeps the screen awake while it's running.
- **The live game is never lost:** it survives rotation, process death and closing the app.
- **History:** saved games with the full score log, filtering by category, re-categorizing and deleting.
- **Categories:** Pickup Games, Tournaments, 1v1 Battles, League, plus your own.
- **Team names:** per-game renames and default names.
- **Settings:** theme (system / light / dark), haptics, vibration, gameplay toggles, and data reset.
- **Adaptive layouts:** bottom bar on phones; on tablets, foldables and in landscape, an expandable navigation rail and multi-column layouts.
- **Accessibility:** TalkBack labels on every control, a spoken score, 48dp+ touch targets, and font scaling up to 200%.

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
      legacy/            one-time import of the React Native AsyncStorage data
    di/                  Hilt modules
    ui/
      theme/             Expressive theme, colors, type, team palettes
      navigation/        type-safe routes, tabs
      scoreboard/ history/ categories/ settings/ about/   one package per screen
      components/        shared composables
      feedback/          haptics / vibration
  src/test/              unit, Robolectric, migration and Compose UI flow tests
game/                    pure-Kotlin game rules (scoring, undo, clock, categories) + tests
legacy-rn/               the previous React Native app, kept for reference
MIGRATION_PLAN.md        audit of the RN app and migration decisions
CHANGES.md               behaviour differences from the RN version
```

## Building

Requirements: Android Studio (latest stable) with Android SDK 37.1. The Gradle wrapper downloads everything else.

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :game:test :app:testDebugUnitTest   # all tests (no device needed)
./gradlew :app:lintDebug              # lint
./gradlew :app:assembleRelease        # release APK (R8-minified)
```

### Release signing

Release builds are signed only when a `keystore.properties` file exists in the project root.
Copy `keystore.properties.example` and fill it in. **Use the same keystore the 1.x builds were signed with**
(`eas credentials` → Android → download), otherwise the app can't install over the existing one.
`keystore.properties` and all `*.jks` files are git-ignored. Never commit them.

## Data migration from 1.x

On the first launch of 2.0, the app reads the React Native AsyncStorage database (`RKStorage`) and imports
`@buckets/history`, `@buckets/categories` and `@buckets/app-settings` into Room and DataStore. It runs once and
never crashes on missing or malformed data. The old database is left untouched. See `MIGRATION_PLAN.md` §4 and §7.

---
Copyright © 2026 David Olaniyan. All rights reserved.
