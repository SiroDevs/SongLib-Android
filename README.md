# SongLib — Android

SongLib is an open-source church songbook app for Android. It gives congregations offline access to multiple songbooks, a full-screen verse presenter, personal drafts, song listings, search history, and user song editing with admin review.

> iOS version: [@SiroDaves/SongLib-iOS](https://github.com/SiroDaves/SongLib-iOS)

> Live api: [https://songlive.vercel.app/api/v2](https://songlive.vercel.app/api/v2)

This guide covers everything you need to get the Android app built and running.

---

## Features

- **20+ songbooks included** — choose from a wide selection of hymnals across multiple languages
- **10,000+ songs** — full lyrics, song numbers, and aliases all searchable
- **Real-time search** — search by title, number, or lyrics instantly
- **Verse presenter** — full-screen swipeable verse view with adjustable font size and a page-curl effect
- **Offline mode** — once synced, the app works entirely without internet access
- **Personal drafts** — write and present your own song drafts
- **Song listings** — create custom playlists / sets for a service
- **Search and view history** — jump back to recently viewed songs and past searches
- **Song editing** — logged-in users can submit corrections; admins review and approve them
- **Passwordless email sign-in** — use a one-time email code to sync drafts and edits across devices
- **Donation support** — PesaPal payment flow for supporting the project
- **Cloud-backed** — MongoDB database with a Node.js/TypeScript API on Vercel

---

## Screenshots

<table>
  <tr>
    <td><img src="screenshots/image1.jpg" width="200px" /></td>
    <td><img src="screenshots/image3.jpg" width="200px" /></td>
    <td><img src="screenshots/image4.jpg" width="200px" /></td>
    <td><img src="screenshots/image5.jpg" width="200px" /></td>
  </tr>
</table>

---

## Table of contents

- [Tech stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Project structure](#project-structure)
- [Architecture overview](#architecture-overview)
  - [Module graph](#module-graph)
  - [Core modules](#core-modules)
  - [Feature modules](#feature-modules)
  - [Navigation](#navigation)
  - [Sync and data flow](#sync-and-data-flow)
- [Getting started](#getting-started)
  - [1. Clone the repository](#1-clone-the-repository)
  - [2. Create local.properties](#2-create-localproperties)
  - [3. Configure API sign-in](#3-configure-api-sign-in)
  - [4. Run the app](#4-run-the-app)
  - [5. Release builds (optional)](#5-release-builds-optional)
  - [6. F-Droid releases](#6-f-droid-releases)
- [Contributing](#contributing)

---

## Tech stack

| Concern | Library / tool |
|---|---|
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM, multi-module Gradle |
| Dependency injection | Hilt |
| Local database | Room (schema version 4) |
| Networking | Retrofit 2 + OkHttp |
| Background sync | WorkManager |
| Authentication | Passwordless email codes via the SongLib API |
| Error monitoring | Sentry |
| Min SDK | 26 (Android 8.0) |
| Target / Compile SDK | 37 |

---

## Prerequisites

Before you start, make sure you have the following:

- **Android Studio** Hedgehog (2023.1.1) or newer
- **JDK 17** — required by the `build-logic` convention plugins
- **Android SDK** with API 26–37 installed (the SDK Manager inside Android Studio handles this)
- **A SongLib API deployment** configured to send sign-in emails. No identity provider or Android client secret is needed.

---

## Project structure

```
SongLib/
├── app/                        # Application shell — entry point, navigation, top-level DI
│   └── src/main/java/com/songlib/
│       ├── MainActivity.kt
│       ├── MainViewModel.kt
│       ├── SongLibApp.kt
│       └── app/navigation/AppNavHost.kt
│
├── build-logic/                # Shared Gradle convention plugins (Hilt, Compose, library)
│
├── core/
│   ├── common/                 # Routes, ApiConstants, SongUtils, UiState — no Android deps
│   ├── data/                   # Repositories, PreferencesRepo, SyncWorker, SyncScheduler
│   ├── database/               # Room database, all DAOs and entity models
│   ├── designsystem/           # Material 3 theme, colours, typography
│   ├── network/                # Retrofit services, DTOs, NetworkModule
│   └── ui/                     # Shared Compose components (SongItem, TopBar, shimmer ...)
│
└── feature/
    ├── selection/              # First-launch songbook selection
    ├── home/                   # Search, Likes, Listings tabs
    ├── song/                   # Song presenter + editor
    ├── drafts/                 # Drafts list, draft presenter, draft editor
    ├── history/                # Search and view history
    ├── listing/                # Listed songs screen
    ├── edits/                  # User edits + admin review screen
    ├── settings/               # Settings + user profile
    ├── donation/               # PesaPal donation WebView
    ├── help/                   # Help screen
    └── howitworks/             # How it works screen
```

---

## Architecture overview

### Module graph

Feature modules depend only on `core` modules and never on each other. All cross-feature navigation lives in `app`.

```
app
 ├── core:common
 ├── core:data       → core:database, core:network, core:common
 ├── core:designsystem
 ├── core:ui         → core:common, core:database, core:designsystem
 └── feature:*       → core:common, core:data, core:database, core:designsystem, core:ui
```

### Core modules

**`core:common`** — pure Kotlin. Holds `Routes` (all navigation route strings), `ApiConstants`, `PrefConstants`, `AppFonts`, `SongUtils` (in-memory search against title, alias, and content), `UiState` (sealed class: `Loading`, `Loaded`, `Filtered`, `Saving`, `Error`), and `NetworkUtils`.

**`core:data`** — all data-access logic sitting above the DB and network layers:

- `PreferencesRepo` — a strongly typed `SharedPreferences` wrapper covering the user session, theme, sync timestamps, demo mode, donation state, book selection, and `resetAppData()` for clearing all app state atomically.
- `SongBookRepo` — fetches books and songs from the remote API, persists them to Room, and handles paginated delta sync via the `?since=` query parameter so subsequent syncs only transfer new or updated songs.
- `TrackingRepo` — records song view history and search query history to Room.
- `EditorRepo` — manages user-submitted song edits locally and syncs them to the backend.
- `DraftRepo` — manages personal drafts locally and pushes them to the backend when a user is signed in.
- `ListingRepo` — manages song listing (playlist) creation and item membership.
- `UserRepo` — user creation, profile updates, and book-selection sync.
- `SyncWorker` — a Hilt-injected `CoroutineWorker` that runs the full sync pipeline on a background thread. Scheduled via `SyncScheduler` using WorkManager.

**`core:database`** — Room database (`AppDatabase`, version 4) with seven entities: `BookEntity`, `SongEntity`, `HistoryEntity`, `SearchEntity`, `DraftEntity`, `EditEntity`, `ListingEntity`, and their DAOs.

**`core:network`** — `NetworkModule` (Hilt) wires up two Retrofit instances: one for the SongLib API (with an `x-api-key` OkHttp interceptor that attaches the key to every request) and one for PesaPal. `SongLibService` is the Retrofit interface covering all v2 endpoints.

**`core:designsystem`** — Material 3 theme, colour palette, typography scale, and `ThemeSelectorDialog`.

**`core:ui`** — shared Compose components: `AppTopBar`, `SearchTopBar`, `SongItem`, `SongSkeletonItem`, `BookItem`, `ListingItem`, `DonationBanner`, `EmptyState`, `ErrorState`, `LoadingState`, `PageCurlEffect`, `CornerNavZone`, and auto-sizing text utilities.

### Feature modules

| Module | Screens | ViewModels |
|---|---|---|
| `feature:selection` | Songbook selection (step 1 and 2) | `SelectionViewModel` |
| `feature:home` | Home — Search / Likes / Listings tabs | `HomeViewModel` |
| `feature:song` | Song presenter, song editor | `PresenterViewModel`, `EditorViewModel` |
| `feature:drafts` | Drafts list, draft presenter, draft editor | `DraftsViewModel`, `DraftPresenterViewModel`, `EditorViewModel` |
| `feature:history` | Search history, view history | `HistoryViewModel` |
| `feature:listing` | Listed songs | `ListingViewModel` |
| `feature:edits` | My edits (user), pending edits review (admin) | `EditsViewModel`, `AdminEditsViewModel` |
| `feature:settings` | Settings, user profile | `SettingsViewModel`, `UserProfileViewModel` |
| `feature:donation` | PesaPal donation WebView | `DonationViewModel` |
| `feature:help` | Help | — |
| `feature:howitworks` | How it works | — |

All ViewModels are `@HiltViewModel`-annotated and follow the same pattern: `StateFlow` for all UI state (observed with `collectAsState()` in the composable), `SharedFlow` for fire-and-forget events like toasts, and `viewModelScope` with `Dispatchers.IO` for database and network work switching back to `Dispatchers.Main` for state emission.

### Navigation

Navigation is handled by a single `NavHostController` in `AppNavHost.kt` at the `app` level. Route strings are constants in `Routes` (`core:common`).

Arguments between screens are passed via `savedStateHandle` — the **caller** sets the value on `navController.currentBackStackEntry?.savedStateHandle` before calling `navigate()`, and the **destination** reads it from its own `currentBackStackEntry?.savedStateHandle`.

`MainViewModel` determines the start destination at launch by reading `PreferencesRepo`: if the user hasn't completed book selection it routes to `SELECTION`, otherwise to `HOME`.

```
SELECTION ──► HOME ──► PRESENT
                  ├──► DRAFT_PRESENT ──► DRAFT_EDITOR
                  ├──► LISTING
                  ├──► HISTORY
                  ├──► SETTINGS ──► USER_PROFILE
                  ├──► DONATION
                  ├──► DRAFTS
                  ├──► USER_EDITS
                  ├──► ADMIN_EDITS
                  ├──► EDITOR
                  ├──► HOW_IT_WORKS
                  └──► HELP
```

### Sync and data flow

On the very first launch (or after re-selecting books), `MainViewModel` calls `SyncScheduler.scheduleInstallSync()`, which enqueues a one-time `SyncWorker` via WorkManager. The worker:

1. Reads selected book IDs from `PreferencesRepo.selectedBooks`.
2. Fetches all books from `/api/v2/books` and saves them to Room.
3. Fetches songs page by page (`limit=500`) from `/api/v2/songs/books/{bookIds}`. On subsequent syncs the `?since=` parameter carries the ISO timestamp of the last successful run, so only new or updated songs are transferred — this is the delta sync mechanism.
4. Writes the new `since` timestamp back to `PreferencesRepo.lastSinceDateIso` and marks `isDataLoaded = true`.
5. If a user is signed in, pushes local drafts, edits, and book-selection data to the backend.

`HomeViewModel.fetchData()` is guarded by a `dataFetched` boolean so it only runs once per ViewModel lifetime. It reads from Room immediately to show cached data, while observing `WorkInfo` state via `getWorkInfosByTagFlow` — when the worker reports `SUCCEEDED` it calls `loadFromDb()` again to pick up the freshly synced songs.

Daily re-sync fires on subsequent opens when `PreferencesRepo.needsDailySync()` returns true (more than 24 hours since `lastSyncedAt`).

---

## Getting started

### 1. Clone the repository

```bash
git clone git@github.com:SiroDevs/SongLib.git
cd SongLib
```

### 2. Create `local.properties`

This file is gitignored. Create it at the project root and set the Android SDK path and app build settings:

```properties
sdk.dir=/Users/yourname/Library/Android/sdk
SONGLIB_API_KEY=api_key_matching_the_server_API_KEY
PAYSTACK_SECRET_KEY=
SENTRY_AUTH_TOKEN=
```

`SONGLIB_API_KEY` is needed for API write operations such as syncing drafts and edits. It must match the API server's `API_KEY`. Sign-in itself uses public auth endpoints and does not send this key.

### 3. Configure API sign-in

The API must have `AUTH_JWT_SECRET` set to a value of at least 32 characters, plus `GMAIL_USER` and `GMAIL_APP_PASSWORD` for sending one-time sign-in codes. The server also needs its MongoDB connection and `API_KEY` configured. The app calls `/api/v2/auth/request-code`, then `/api/v2/auth/verify-code`; codes expire after 10 minutes and can only be used once.

F-Droid builds use the same email sign-in and skip the Sentry Gradle plugin:

```bash
./gradlew -PfdroidBuild=true :app:assemblePlayRelease
```

### 4. Run the app

Open the project in Android Studio. Gradle sync will run automatically. Once it completes, select the `debug` build variant and run the `app` configuration on a device or emulator running API 26 or higher.

```bash
# Or from the command line:
./gradlew :app:installPlayDebug
```

The `playDebug` build variant uses the application ID `com.songlib.dev`, so it installs alongside the production Play Store build without conflict.

On first launch the app will go through the songbook selection flow, then trigger a background sync via WorkManager to fetch books and songs from the live API. You need a network connection for this initial sync — after that the app works fully offline.

### 5. Release builds (optional)

Release signing is configured in `app/build.gradle.kts` and reads from a `keystore/key.properties` file. This is only needed if you are cutting a release build — **not required for development or contributing**.

Create `keystore/key.properties` at the project root:

```properties
STORE_FILE=../keystore/release.jks
KEYSTORE_PASSWORD=your_store_password
KEY_ALIAS=your_key_alias
KEY_PASSWORD=your_key_password
```

Then build:

```bash
./gradlew :app:bundlePlayRelease     # AAB for Play Store
./gradlew :app:assemblePlayRelease   # APK for direct install
./gradlew :app:assembleHuaweiRelease # APK for Huawei AppGallery
./gradlew :app:assembleFdroidRelease # unsigned APK for F-Droid
```

Only the Huawei variant displays the first-launch privacy agreement and its Settings entry.

The GitHub Actions release pipeline builds on pushes to `stable` when the app version advances, then publishes the AAB to Google Play and the APK to GitHub Releases. It also supports manual runs from the Actions tab. Configure these repository secrets:

- `KEYCLOAK_ISSUER_URL` and `KEYCLOAK_ANDROID_CLIENT_ID` — repository variables used by the Android release build
- `ANDROID_KEYSTORE_BASE64` — the base64 encoded release keystore
- `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` — release signing credentials
- `PLAY_STORE_SERVICE_ACCOUNT_JSON` — Google Play publishing credentials
- `SONGLIB_API_KEY` — optional key retained for admin-only API operations
- `PAYSTACK_SECRET_KEY` and `SENTRY_AUTH_TOKEN` — optional payment and Sentry configuration

The release workflow also submits the Huawei APK to AppGallery Connect. Create a developer-level
Service Account with permission to manage the SongLib app, then configure these GitHub values:

- Secrets: `HUAWEI_APP_ID` and `HUAWEI_SERVICE_ACCOUNT_JSON` (the complete downloaded
  Service Account credential file).
- Variables: `HUAWEI_API_DOMAIN` and `HUAWEI_CHINESE_MAINLAND_FLAG` (`0` or `1`, matching
  the countries selected for the Huawei release). The service-account file does not contain the
  API domain. Select it from the project's default data processing location: China uses
  `connect-api.cloud.huawei.com`, Germany uses `connect-api-dre.cloud.huawei.com`, Singapore
  uses `connect-api-dra.cloud.huawei.com`, and Russia uses `connect-api-drru.cloud.huawei.com`.

Before publishing, increase both `versionName` and `versionCode` in `app/build.gradle.kts`.

### 6. F-Droid releases

F-Droid builds and signs its own APK from a public, tagged source release; it is
not another deployment target for the GitHub Actions release workflow. SongLib's
`fdroid` flavor disables Sentry and removes its telemetry configuration from the
APK. The repository also includes listing metadata under
`fastlane/metadata/android/en-US` and an F-Droid recipe at
`fdroid/metadata/com.songlib.yml`.

See [the F-Droid submission guide](docs/f-droid-submission.md) for the exact
tagging, local verification, and `fdroiddata` pull-request steps.

---

## Contributing

1. Fork the repository and create a feature branch off `develop`.
2. New screens belong in a `feature` module. If you are adding a genuinely new section of the app, create a new feature module following the same `build.gradle.kts` structure as the existing ones.
3. Shared UI components go in `core:ui`. Logic that multiple features need goes in a repository in `core:data`.
4. All ViewModels must be `@HiltViewModel`-annotated. All repositories must be `@Singleton`-scoped.
5. Open a pull request with a clear description and reference any related issue.

For questions, open a GitHub issue.

**API docs:** [songlive.vercel.app/api/v2/docs](https://songlive.vercel.app/api/v2/docs)

**License:** MIT — feel free to use, modify, and distribute.
