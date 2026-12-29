# AOTurbo Architecture & Local Project Structure

AOTurbo follows **Modern Android Development (MAD)** layered architecture with unidirectional data flow (UDF), immutable UI state, and lightweight manual dependency injection (`AppContainer`).

---

## Repository Directory Layout

```text
AOTurbo/
├── .github/
│   ├── ISSUE_TEMPLATE/             # Bug report & feature request forms
│   ├── workflows/
│   │   ├── ci.yml                  # PR & non-main CI (privacy, tests, lint, debug APK)
│   │   └── release.yml             # main-only release pipeline (APK + AAB + SHA256SUMS)
│   ├── PULL_REQUEST_TEMPLATE.md
│   ├── dependabot.yml              # Weekly dependency updates targeting develop
│   └── release.yml                 # Auto-generated GitHub Release note categories
├── .githooks/                      # Versioned local git hooks (pre-commit, commit-msg)
├── app/
│   ├── build.gradle.kts            # App module build, version.properties, optional signing
│   ├── proguard-rules.pro          # R8 keep rules for libadb, Conscrypt, BouncyCastle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/licenses/        # Licenses of what ships in the app
│       │   ├── java/com/aoturbo/app/
│       │   │   ├── AOTurboApp.kt
│       │   │   ├── core/
│       │   │   │   ├── adb/            # AdbClient, LocalAdbManager, pairing notification and its receiver
│       │   │   │   ├── device/         # SettingsLinks, DeviceReadinessMonitor, StorageReader, AppLauncher
│       │   │   │   ├── security/       # KeystoreVault, LocalNetworkGuard, PackageNameValidator,
│       │   │   │   │                   # ProtectedAppPolicy, SelfPackage
│       │   │   │   └── thermal/        # ThermalMonitor
│       │   │   ├── data/
│       │   │   │   ├── connection/     # DeviceConnection
│       │   │   │   ├── log/            # ActivityLog
│       │   │   │   ├── preferences/    # UserPreferencesStore
│       │   │   │   ├── repository/     # AppCatalog, DexOptRepository, MaintenanceRepository,
│       │   │   │   │                   # InstalledAppsRepository
│       │   │   │   └── service/        # BatchOptimizationCoordinator, SetupGuideCoordinator,
│       │   │   │                       # and a foreground service for each
│       │   │   ├── di/                 # AppContainer
│       │   │   ├── domain/
│       │   │   │   ├── model/          # AppDexInfo, AppStatus, AppSettings, OptimizationRun, ...
│       │   │   │   ├── parser/         # DexOptOutputParser, MaintenanceOutputParser, ShellRefusalParser
│       │   │   │   ├── rules/          # AppRules
│       │   │   │   └── setup/          # PhoneMaker, DeviceReadiness, GuideGoal
│       │   │   └── ui/
│       │   │       ├── MainActivity.kt      # Window, FLAG_SECURE, coming back from the settings
│       │   │       ├── AOTurboRoot.kt       # Joins view models, navigation and screens
│       │   │       ├── MainScaffold.kt      # Tabs, message bar, strip of a running batch
│       │   │       ├── MainViewModel.kt, MainUiState.kt
│       │   │       ├── Sheets.kt, UiMessages.kt, PhoneActions.kt
│       │   │       ├── home/           # HomeScreen, HomeHero, HomeCards, AppOrbit, OrbitLayout
│       │   │       ├── apps/           # AppsScreen, AppDetail, AppFilter, AppPowerViewModel
│       │   │       ├── cleanup/        # CleanUpScreen, SleepPickerScreen, CleanUpViewModel
│       │   │       ├── settings/       # SettingsScreen, InfoPages
│       │   │       ├── setup/          # SetupFlow, SetupViewModel, SetupScreens, PhoneGuide, ...
│       │   │       ├── navigation/     # NavState
│       │   │       ├── components/     # Shared stateless composables
│       │   │       └── theme/          # Color, Type, Dimens, Motion, WindowLayout, Theme
│       │   └── res/
│       ├── debug/java/com/aoturbo/app/ui/preview/  # Previews and made-up sample data
│       └── test/java/com/aoturbo/app/   # JVM unit tests, same packages as main
├── docs/                           # Architecture, design & brand, standards, branching & release guides
│   └── brand/                      # Logo files
├── gradle/
│   ├── libs.versions.toml          # Single source of dependency versions
│   └── wrapper/
├── scripts/
│   ├── build-font.sh               # Rebuilds the bundled font from the original
│   ├── privacy-check.sh            # Privacy, secret, and commit-message validator
│   └── setup-hooks.sh              # Installs versioned .githooks locally
├── version.properties              # Single source of truth for VERSION_NAME & VERSION_CODE
├── keystore.properties.example     # Template for local signed builds (real file gitignored)
├── AGENTS.md                       # AI agent engineering contract
├── CHANGELOG.md
├── CODE_OF_CONDUCT.md
├── CONTRIBUTING.md
├── LICENSE
├── README.md
└── SECURITY.md
```

---

## Layer Responsibilities & Dependency Direction

```text
ui/  --->  data/  --->  core/
  \          \
   \          +------>  domain/  (pure Kotlin, zero Android imports)
    +---------------->  domain/
```

### 1. `domain/` (Pure Kotlin)
- **Models:** immutable, for example `AppDexInfo`, `AppStatus`, `AppSettings`, `OptimizationRun`.
- **Parsers:** turn the text that shell commands print into models.
- **Rules:** `AppRules` is the one place that decides what AOTurbo may do to an app: its status, whether it may be optimized, and whether it may be put to sleep. Screens ask it to know which buttons to show. View models ask it again right before a change.
- **Setup:** what a phone maker calls things, and when a setup step counts as done.
- **Rule:** no `android.*`, `data/` or `ui/`. From `core/` only the pure Kotlin checks `PackageNameValidator` and `isSelfPackage`.

### 2. `core/` (Platform & Capability Modules)
- `core/adb/`: Wireless Debugging transport (`AdbClient` interface, `LocalAdbManager` using `libadb-android` + Conscrypt TLSv1.3 + BouncyCastle RSA-2048 X.509 cert, plus the notification that takes the pairing code).
- `core/device/`: reads whether Wi-Fi, Developer options and Wireless debugging are on (`DeviceReadinessMonitor`), opens the right settings page (`SettingsLinks`), reads the free storage, and builds the intent that opens AOTurbo again (`AppLauncher`).
- `core/security/`: key vault, local-only host guard, package name validation, and `ProtectedAppPolicy`.
- `core/thermal/`: `ThermalMonitor` combining battery temperature and `PowerManager.currentThermalStatus`.
- **Rule:** self-contained. Must not import `data/` or `ui/`.

### 3. `data/` (State that outlives a screen)
- `DeviceConnection`: the one connection to this phone. Pairs, connects, and notices when Android ended it.
- `AppCatalog`: the apps and their state from the last check. Empty while there is no connection, so no screen can act on old data.
- `DexOptRepository`, `MaintenanceRepository`: run shell commands over `AdbClient`. They validate every package name and UID themselves, whatever the caller checked.
- `BatchOptimizationCoordinator` with `OptimizationForegroundService`: a run, its pauses for heat, and its notification.
- `SetupGuideCoordinator` with `SetupGuideService`: a visit to Android's settings during setup. It watches one switch, tells the activity to come back, and shows the next step. It changes nothing.
- `UserPreferencesStore`: settings, pinned and protected apps, and the counts of the last check.
- `ActivityLog`: what AOTurbo asked Android to do. In memory only, without addresses and codes.
- **Rule:** suspending `Result<T>` APIs and `StateFlow`s. Must not import `ui/`.

### 4. `di/` (Dependency Wiring)
- `AppContainer`: created once in `AOTurboApp`, builds everything above lazily.

### 5. `ui/` (Jetpack Compose + UDF)
- One view model per area: `MainViewModel` (Home, Apps, Settings), `SetupViewModel`, `AppPowerViewModel` (one open app), `CleanUpViewModel`. Each joins state from `data/` into one immutable state and passes actions on.
- `AOTurboRoot` is the only composable that knows them. It hands each screen a state and a class of callbacks.
- `NavState` holds the open tab, page and sheet as plain Kotlin and is saved across process death. There is no navigation library, because there are three tabs and a handful of pages.
- `SetupFlow` decides which setup step comes next, also as plain Kotlin.
- `theme/` and `components/` are the design system. See [DESIGN_GUIDELINES.md](DESIGN_GUIDELINES.md).

---

## How a change to an app happens

```text
button --> AOTurboRoot --> view model --> AppRules.may...()   may this happen now?
                                      --> repository          validates name and UID again
                                      --> AdbClient           runs the command on this phone
                                      --> AppCatalog          remembers the new state
                                      --> StateFlow --> every screen that shows it
```

## How a setup step comes back by itself

1. `SetupViewModel` starts a `SetupGuide` with a goal, and `SettingsLinks` opens the settings page on top of `MainActivity`, in the same task.
2. `SetupGuideCoordinator` waits until the switch has stayed on for a second. `SetupGuideService` shows the step as a notification meanwhile.
3. `MainActivity` hears `reached` and starts itself, which closes the settings page above it.
4. Some phones don't allow that. Then the notification says that the step is done, and its tap opens AOTurbo.
5. Either way `onResume` looks at the switch again and `SetupFlow` picks the next page. If AOTurbo's process ended meanwhile, the saved goal does the same.

---

## Where to Place New Code

| What you are adding | Where it belongs | Required Tests |
| :--- | :--- | :--- |
| New dexopt parser rule or domain model | `domain/parser/` or `domain/model/` | `app/src/test/.../domain/` |
| A new rule about what may happen to an app | `domain/rules/AppRules.kt` | `app/src/test/.../domain/rules/` |
| New ADB transport or pairing feature | `core/adb/` | `app/src/test/.../core/adb/` |
| New sensitive app protection heuristic | `core/security/` | `app/src/test/.../core/security/` |
| New thermal guard logic | `core/thermal/` | `app/src/test/.../core/thermal/` |
| New local preference or repository method | `data/preferences/` or `data/repository/` | `app/src/test/.../data/` |
| New screen | its own folder in `ui/`, connected in `AOTurboRoot` | Preview with `@ScreenPreviews` + tests of its decisions |
| New shared widget | `ui/components/` | Preview through a screen that uses it |
| New word, color or size | `strings.xml`, `ui/theme/` | `ThemeTest` for colors |
| New dependency | `gradle/libs.versions.toml` + `app/build.gradle.kts` | Full `./gradlew testDebugUnitTest lintDebug` |
