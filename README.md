# KisanSwap14

KisanSwap14 is a Kotlin Android app for Karnataka farmers, built with Jetpack Compose.
It combines practical farm workflows with AI-assisted crop analysis and local market context.

## Table of contents

- [Overview](#overview)
- [Current app flow](#current-app-flow)
- [Key features](#key-features)
- [Tech stack](#tech-stack)
- [Build configuration](#build-configuration)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Configuration and API keys](#configuration-and-api-keys)
- [Current notes and limitations](#current-notes-and-limitations)

## Overview

The app currently centers on four primary tabs after login:

- Home
- Prediction
- Scan
- Profile

Additional utility routes such as `Calculator` are still available from in-app actions.
Some legacy screens (`Groups`, `Earn`, `Spend`, `WorkHistory`) exist in the codebase and can be used for future expansion, but are not part of the active bottom navigation.

## Current app flow

1. `MainActivity` loads `MainApp` and applies persisted locale.
2. User enters via `LoginScreen` (session state is in-memory).
3. Bottom navigation uses these routes:
   - `home`
   - `prediction`
   - `scan`
   - `profile`
4. `calculator` is an extra route accessible from Home quick actions.

## Key features

### Home

- Weather fetch for district context.
- Mandi price fetch with multi-step fallback:
  - district in Karnataka
  - state-wide Karnataka data
  - national fallback
  - mock records if API returns empty or fails
- AI tip generation (Gemini with local fallback tips).
- Quick actions and recent activity from local data.

### Prediction

- Uses weather state and location context to generate disease/yield guidance.
- Supports Gemini output when key is available.
- Falls back to seasonal mock prediction when key/network is unavailable.
- Includes satellite-style visual card for location context.

### Scan

- Camera and gallery based crop scan.
- PlantNet + Gemini diagnosis pipeline.
- Health classification in result: `GOOD`, `MEDIUM`, `BAD`.
- Report output includes crop, health, disease, taxonomy, confidence, and advice.
- Download report as PDF.
- Immediate snackbar action to open generated PDF.
- Text-to-speech support for scan report output.

### Profile

- Local profile editing and persistence.
- Profile image selection.
- Logout back to login shell.

## Tech stack

- Language: Kotlin
- UI: Jetpack Compose + Material 3
- Architecture: MVVM + Repository
- DI: Hilt
- Local storage: Room
- Network: Retrofit
- AI: Google Generative AI SDK (Gemini)
- CV API: PlantNet
- External data: OpenWeather, Data.gov.in Mandi API
- Additional backend integration: Supabase (Todo repository flow)

## Build configuration

From `app/build.gradle.kts`:

- `minSdk = 24`
- `targetSdk = 36`
- `compileSdk = 36`
- `Java/Kotlin target = 11`
- Compose enabled (`buildFeatures.compose = true`)
- API keys injected through `BuildConfig` using `local.properties`

## Architecture

```text
Compose UI
  -> ViewModel
  -> Repository
  -> Room DAO + Retrofit services (+ Supabase where used)
  -> StateFlow back to UI
```

Primary classes:

- `HomeViewModel`: weather, mandi, AI tips, prediction, and marketplace/community state.
- `ScanViewModel`: image analysis pipeline and scan result state.
- `TransactionRepository`: orchestrates local persistence and remote APIs.

## Project structure

```text
app/src/main/java/com/kisanswap/kisanswap14/
├── MainActivity.kt
├── KisanSwapApp.kt
├── data/
│   ├── local/        # Room database + DAO
│   ├── model/        # Entities and API DTOs
│   ├── remote/       # Retrofit services (Weather, PlantNet, Mandi)
│   └── repository/   # TransactionRepository
├── di/               # Hilt modules
├── ui/
│   ├── components/
│   ├── screens/
│   ├── theme/
│   └── viewmodel/
└── utils/
```

## Configuration and API keys

Set these in `local.properties`:

- `GEMINI_API_KEY`
- `OPENWEATHER_API_KEY`
- `MANDI_API_KEY`
- `PLANTNET_API_KEY`

They are read at build time and exposed through `BuildConfig`.

## Current notes and limitations

1. Login state is session-based in Compose state (`isLoggedIn`), not durable auth.
2. Some experiences still rely on seeded/mock fallback for resilience.
3. Prediction and weather are currently centered on Tumkur defaults unless changed in code/flow.
4. Supabase is integrated at repository level (Todo operations), but not exposed as a dedicated top-level user flow.
