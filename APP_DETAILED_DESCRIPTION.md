# KisanSwap14: Current App Description and Behavior

This file documents the app as it currently behaves in code.

## 1. App Overview

KisanSwap14 is a Compose-first Android app focused on farmer workflows for Karnataka.
The active user experience combines:

- login + language selection
- home dashboard with weather, mandi data, and AI tips
- prediction screen for disease/yield guidance
- scan screen for crop diagnosis and PDF report export
- profile management

Legacy feature screens for community and credit economy are still present in the codebase but are not in the active bottom navigation routes.

## 2. Current User Flow

### 2.1 Launch and Login

1. `MainActivity` applies locale from `SharedPreferences` (`settings.lang`).
2. `MainApp` starts with `LoginScreen` while `isLoggedIn` is false.
3. Login success moves user into the main shell.

### 2.2 Active Navigation

Bottom navigation currently includes:

- `home`
- `prediction`
- `scan`
- `profile`

Additional route:

- `calculator` (opened from app actions, not in bottom nav)

## 3. Screen Features

### 3.1 Login (`LoginScreen.kt`)

- mobile login and registration mode
- language switching and locale persistence
- profile seed values persisted to `user_profile`

### 3.2 Home (`HomeScreen.kt`)

- weather section (`fetchWeather`)
- mandi price section (`fetchMandiPrices`)
- AI daily suggestion (`fetchAiSuggestions`)
- quick action cards and transaction previews

Mandi fetch behavior in `HomeViewModel`:

1. Karnataka + district (uppercase)
2. Karnataka + district (original)
3. Karnataka state only
4. national latest records
5. local mock fallback if all above are empty or fail

### 3.3 Prediction (`PredictionScreen.kt`)

- displays current weather context
- triggers `fetchDiseasePrediction(location)`
- uses Gemini when key is valid
- falls back to season-based mock prediction text
- currently defaults to `Tumkur, Karnataka` in screen logic

### 3.4 Scan (`ScanScreen.kt` + `ScanViewModel.kt`)

- camera and gallery image intake
- PlantNet species identification
- Gemini disease/advice generation (with fallback)
- explicit health classification in result state:
  - `GOOD`
  - `MEDIUM`
  - `BAD`
- report download as PDF
- snackbar action to open saved PDF immediately
- text-to-speech output support

Current success state includes:

`cropName`, `healthStatus`, `diseaseName`, `scientificName`, `family`, `status`, `advice`

### 3.5 Profile (`ProfileScreen.kt`)

- view/edit profile details
- profile image handling
- logout action to return to login state

## 4. Data and Architecture

Architecture pattern:

`Compose UI -> ViewModel -> TransactionRepository -> Room/Retrofit/Supabase -> StateFlow -> UI`

Primary classes:

- `HomeViewModel`: home, prediction, mandi/weather, market/community state
- `ScanViewModel`: scan pipeline and result state
- `TransactionRepository`: data orchestration for local + remote calls

## 5. Integrations

### 5.1 Network APIs

- OpenWeather (`WeatherApiService`)
- PlantNet (`PlantNetApiService`)
- Data.gov.in Mandi API (`MandiApiService`, resource id `35985678-0d79-46b4-9ed6-6f13308a1d24`)

### 5.2 AI

- Gemini model: `gemini-1.5-flash`
- used in home AI tips, prediction reports, and scan diagnosis

### 5.3 Storage

- Room for local app data
- SharedPreferences for lightweight profile/settings persistence
- Supabase integration for Todo repository operations

## 6. Build and Config

From `app/build.gradle.kts`:

- `minSdk = 24`
- `targetSdk = 36`
- `compileSdk = 36`
- Java/Kotlin target `11`

Required local properties:

- `GEMINI_API_KEY`
- `OPENWEATHER_API_KEY`
- `MANDI_API_KEY`
- `PLANTNET_API_KEY`

## 7. Permissions and Device Features

Manifest permissions currently declared:

- `INTERNET`
- `CAMERA`
- `ACCESS_FINE_LOCATION`
- `ACCESS_COARSE_LOCATION`
- `RECORD_AUDIO`

Device features used:

- camera capture (scan and profile flows)
- file provider URI sharing for generated PDF and images
- text-to-speech in scan report

## 8. Current Constraints

1. Login is session-state based in Compose and not durable auth.
2. Some user flows still rely on seeded/mock content for robust demo behavior.
3. Prediction and weather defaults are currently Tumkur-centric unless changed in flow.
4. Legacy screens remain in project and ViewModel, but are not in active bottom navigation.

## 9. Quick Status Summary

The current app shell is stable around Home, Prediction, Scan, and Profile, with Scan now supporting health grading plus PDF generation and instant open action after download.
