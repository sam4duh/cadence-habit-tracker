<p align="center">
  <img src="docs/images/cadence_banner.jpg" alt="Cadence Habit Tracker Banner" width="100%" />
</p>

<p align="center">
  <img src="docs/images/cadence_icon.png" alt="Cadence App Icon" width="72" height="72" />
</p>

<h1 align="center">Cadence</h1>

<p align="center">
  <strong>A Simple, calm Android habit tracker with monthly &amp; yearly day-box grids, progress graphs, daily notes, optional Google backup, and portable JSON / SVG export.</strong>
</p>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" />
  <img alt="Min SDK 24" src="https://img.shields.io/badge/Min%20SDK-24-4D9E7A?style=flat-square&logo=android&logoColor=white" />
  <a href="https://github.com/sam4duh/cadence-habit-tracker/releases/latest">
    <img alt="Download APK" src="https://img.shields.io/github/v/release/sam4duh/cadence-habit-tracker?label=Download%20APK&style=flat-square&color=4D9E7A" />
  </a>
  <img alt="License: MIT" src="https://img.shields.io/badge/License-MIT-18191B?style=flat-square" />
</p>

---

## Overview

**Cadence** is built around a quiet, minimal monochrome interface that stays out of your way—letting each habit keep its own restrained accent color and crisp vector icon.

**Simple Mode is on by default**, keeping Today and Statistics focused on the essentials while a quick menu in the top bar lets you toggle extra stats, daily notes, the trend graph, or the year grid at any time. Use it **100% locally on your device** or connect a **Google account** for automatic daily cloud backups.

<p align="center">
  <img src="docs/images/cadence_showcase.jpg" alt="Cadence Habit Tracker UI Showcase" width="100%" />
</p>

---

## Features

- **Simple Mode by Default + Quick Menu Toggles**: Clean, distraction-free views out of the box, with instant top-bar & Settings switches for **Simple Mode**, **Daily Notes**, **Progress Graph**, and **Year Grid**.
- **Unlimited Habits & Custom Schedules**: Track any number of habits with daily targets (`1–99`), custom weekday schedules, archiving, and muted color accents.
- **216 Predefined Material Vector Icons**: Searchable, categorized icon catalog (Fitness, Wellness, Mind, Work, Nutrition, Home, Creative, Finance) — crisp vector icons, no emojis.
- **Fair Day-One Statistics & Progress Graph**:
  - Completion percentages and trend lines calculate from each habit's actual start date (starting today and checking off = **100%**).
  - Scheduled-day-aware **Current Streak** & **Longest Streak**
  - **Progress Line Chart** (`2W / 1M / 3M / 1Y` in detailed mode)
  - **Monthly Day-Box Grid** & **Yearly Overview Heatmap**
  - Optional **Detailed Mode** extras: 7D / 30D / 90D / 1Y rates, weekday bar chart, and per-habit breakdown
- **Daily Notes & Per-Habit Notes**: Jot down daily reflections and mood tags on any date, plus per-habit notes, searchable in the **Notes** tab.
- **Google Account Backup + No-Account Local Mode**:
  - **Continue with Google** (Jetpack Credential Manager) for Firestore sync and automatic daily cloud backups.
  - **Use without an account** for private on-device Room SQLite storage with local daily snapshots and optional one-tap merge if you connect Google later.
- **Portable Export & Import**:
  - **Backup File (`.json`)** export & file import (Storage Access Framework, zero broad storage permissions)
  - **Quick Transfer Code** (`CADENCE1:...`) for single-line copy-paste between devices
  - **Yearly Chart (`.svg`)** vector export of your year grid

---

## Tech Stack

- **UI**: Kotlin, Jetpack Compose, Material Design 3, Custom Canvas Charts & Heatmaps
- **Typography**: `Plus Jakarta Sans`, `Space Grotesk`, `JetBrains Mono` (bundled in `app/src/main/res/font/`)
- **Cloud Mode**: Firebase Authentication (Google Sign-In via Jetpack Credential Manager) & Cloud Firestore
- **Local Mode**: Room Persistence Library (KSP) & Jetpack DataStore Preferences
- **Architecture**: MVVM (`CadenceViewModel` + `StateFlow`) with a unified `HabitDataSource` abstraction (`FirestoreHabitDataSource` / `LocalHabitDataSource`)

---

## Project Structure

```text
├── app/src/main/
│   ├── java/com/example/
│   │   ├── auth/          # Jetpack Credential Manager Google Sign-In & sign-out helpers
│   │   ├── data/          # HabitDataSource, Firestore HabitRepository, 216-icon catalog, DataStore
│   │   ├── data/local/    # Room entities, DAO, database, and LocalHabitDataSource
│   │   ├── domain/        # HabitAnalytics statistical engine & ExportImportManager (JSON/SVG/Code)
│   │   ├── model/         # Habit, HabitEntry, DayNote, DailyBackup models
│   │   ├── ui/components/ # TrendLineChart, MonthlyBoxGrid, YearlyHeatmapGrid, IconPickerDialog
│   │   ├── ui/screens/    # AuthScreen, TodayScreen, AnalyticsScreen, JournalScreen, BackupExportScreen
│   │   ├── ui/theme/      # Minimal monochrome Theme, Color, and bundled Typography
│   │   ├── util/          # API-24+ DateKey calendar utility
│   │   └── viewmodel/     # CadenceViewModel with daily auto-backup & display toggles
│   └── res/               # Custom adaptive launcher icon, bundled TTF fonts, XML configs
├── .github/workflows/
│   └── release.yml        # Automated signed APK build & GitHub Release workflow
├── docs/images/           # README banner, app showcase, and icon assets
├── firebase-blueprint.json
├── firestore.rules
└── firestore.test.js      # @firebase/rules-unit-testing security rules test suite
```

---

## Download APK

Grab the latest installable Android `.apk` directly from the [GitHub Releases](https://github.com/sam4duh/cadence-habit-tracker/releases/latest) page.

### Creating a New Release (Automated)

The GitHub Actions workflow (`.github/workflows/release.yml`) automatically builds a signed APK and attaches `Cadence-<version>.apk` directly to GitHub Releases whenever you:

- Push a version tag (`git tag v1.0.0 && git push origin v1.0.0`), **or**
- Click **Actions → Build & Release APK → Run workflow** inside GitHub.

*(Optional: add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` in GitHub Repository Secrets to sign with your own upload key; otherwise CI generates a signing key automatically.)*

---

## Getting Started

1. **Clone the repository**
   ```bash
   git clone https://github.com/sam4duh/cadence-habit-tracker.git
   cd cadence-habit-tracker
   ```
2. **Open in Android Studio** (Compile SDK 36, Min SDK 24).
3. **Optional — Configure Firebase (for Google Cloud Sync)**:
   - Place your `google-services.json` in `app/` and set `firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml` (or update `HabitRepository` to match your database).
   - Deploy `firestore.rules` to your Firebase project.
   - Or launch the app directly and tap **Use without an account** for full local-only Room storage.
4. **Build & Test**
   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:testDebugUnitTest
   ```

---

## Security Rules Testing

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## License

Released under the [MIT License](LICENSE).
