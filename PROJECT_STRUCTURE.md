i# KisanSwap14 Project Structure (Current)

This document is a technical map of the current codebase, aligned with the active app flow in `MainActivity.kt`.

## 1. High-level layout

```text
kisanswap14/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/kisanswap/kisanswap14/
│       │   ├── MainActivity.kt
│       │   ├── KisanSwapApp.kt
│       │   ├── data/
│       │   ├── di/
│       │   ├── ui/
│       │   └── utils/
│       └── res/
├── gradle/libs.versions.toml
├── README.md
├── APP_DETAILED_DESCRIPTION.md
└── PROJECT_STRUCTURE.md
```

## 2. Entry points and shell

### `MainActivity.kt`

- Android entry point.
- Applies persisted locale in `attachBaseContext`.
- Hosts `MainApp` composable.

### `MainApp`

- Controls login gate (`isLoggedIn`).
- Defines active bottom navigation routes:
  - `home`
  - `prediction`
  - `scan`
  - `profile`
- Defines non-tab route:
  - `calculator`

## 3. Package map

```text
app/src/main/java/com/kisanswap/kisanswap14/
├── data/
│   ├── local/
│   ├── model/
│   ├── remote/
│   └── repository/
├── di/
├── ui/
│   ├── components/
│   ├── screens/
│   ├── theme/
│   └── viewmodel/
└── utils/
```

## 4. `data/` layer

### `data/local/`

- `AppDatabase.kt`
- `TransactionDao.kt`

Room stores app entities for transactions, groups, requests, purchases, market records, weather cache, and related domain models.

### `data/model/`

Current model files include:

- `Transaction.kt`
- `WorkRequest.kt`
- `Purchase.kt`
- `MarketItem.kt`
- `HireRequest.kt`
- `Group.kt`
- `WeatherResponse.kt`
- `WeatherCache.kt`
- `MandiResponse.kt`
- `Todo.kt`

### `data/remote/`

- `WeatherApiService.kt`
- `PlantNetApiService.kt`
- `MandiApiService.kt`

`MandiApiService` uses Data.gov.in resource:
`35985678-0d79-46b4-9ed6-6f13308a1d24`

### `data/repository/`

- `TransactionRepository.kt`

Repository responsibilities:

- coordinate Room + Retrofit (+ Supabase todo endpoints)
- expose screen-facing data methods
- centralize transformation/fallback logic

## 5. `di/` layer

Current modules:

- `DatabaseModule.kt`
- `NetworkModule.kt`
- `SupabaseModule.kt`

These provide DB, DAO, API services, repository dependencies, and Supabase client bindings.

## 6. `ui/` layer

### `ui/screens/`

Current screen files:

- `LoginScreen.kt`
- `HomeScreen.kt`
- `PredictionScreen.kt`
- `ScanScreen.kt`
- `ProfileScreen.kt`
- `CalculatorScreen.kt`
- `GroupsScreen.kt` (legacy/extra)
- `EarnScreen.kt` (legacy/extra)
- `SpendScreen.kt` (legacy/extra)
- `WorkHistoryScreen.kt` (legacy/extra)

Active tabbed screens are Home, Prediction, Scan, and Profile.

### `ui/viewmodel/`

- `HomeViewModel.kt`
- `ScanViewModel.kt`

Key ownership:

- `HomeViewModel`: weather, mandi prices, AI suggestion, prediction output, and marketplace/community state.
- `ScanViewModel`: PlantNet/Gemini analysis pipeline and scan result states.

### `ui/components/`

- Shared visual components such as `KarnatakaMap` and common cards/utilities.

### `ui/theme/`

- Material3 theme setup and app-level styling tokens.

## 7. Navigation snapshot

```text
LoginScreen
  -> Main shell
       -> Home
       -> Prediction
       -> Scan
       -> Profile

Extra route: Calculator
```

Legacy routes are present as files but not currently wired to bottom navigation.

## 8. Data flow and feature flow

```text
Compose Screen
  -> ViewModel (StateFlow)
  -> TransactionRepository
  -> Room / Retrofit / Supabase
  -> ViewModel state update
  -> Compose recomposition
```

Notable implemented behavior:

- scan result contains explicit health classification (`GOOD` / `MEDIUM` / `BAD`)
- scan report PDF generation and post-save open action
- mandi retrieval with district/state/national fallback chain
- prediction fallback to seasonal mock content when AI is unavailable

## 9. Build and configuration files

- `app/build.gradle.kts`: Android config, dependencies, `BuildConfig` API key injection
- `gradle/libs.versions.toml`: dependency versions and plugins
- `app/src/main/AndroidManifest.xml`: permissions, `MainActivity`, and `FileProvider`

## 10. Current constraints

1. Login state is session-only in Compose state.
2. Some datasets are seeded/mock for robustness.
3. Tumkur is a default context in weather/prediction flows.
4. Legacy screens remain in project and may increase maintenance surface.

## 11. Suggested extension points

- Add new user-facing modules under `ui/screens/` + `ui/viewmodel/`.
- Add network services in `data/remote/` and wire through `NetworkModule`.
- Keep business logic in `TransactionRepository` for consistent data flow.
- Update `MainActivity` routes only after screen/state wiring is complete.

