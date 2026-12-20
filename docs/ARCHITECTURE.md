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
│       │   ├── java/com/aoturbo/app/
│       │   │   ├── AOTurboApp.kt
│       │   │   ├── core/
│       │   │   │   ├── adb/
│       │   │   │   │   ├── AdbClient.kt
│       │   │   │   │   ├── LocalAdbManager.kt
│       │   │   │   │   ├── PairingNotificationHelper.kt
│       │   │   │   │   └── PairingReplyReceiver.kt
│       │   │   │   ├── security/
│       │   │   │   │   └── ProtectedAppPolicy.kt
│       │   │   │   └── thermal/
│       │   │   │       └── ThermalMonitor.kt
│       │   │   ├── data/
│       │   │   │   ├── preferences/
│       │   │   │   │   └── UserPreferencesStore.kt
│       │   │   │   └── repository/
│       │   │   │       └── DexOptRepository.kt
│       │   │   ├── di/
│       │   │   │   └── AppContainer.kt
│       │   │   ├── domain/
│       │   │   │   ├── model/
│       │   │   │   │   ├── AppDexInfo.kt
│       │   │   │   │   ├── CompileMode.kt
│       │   │   │   │   ├── CompileOutcome.kt
│       │   │   │   │   └── CompileStatus.kt
│       │   │   │   └── parser/
│       │   │   │       └── DexOptOutputParser.kt
│       │   │   └── ui/
│       │   │       ├── components/
│       │   │       │   ├── AppDexRow.kt
│       │   │       │   ├── ConnectionCard.kt
│       │   │       │   └── SummaryAndControls.kt
│       │   │       ├── theme/
│       │   │       │   ├── Color.kt
│       │   │       │   ├── Theme.kt
│       │   │       │   └── Type.kt
│       │   │       ├── MainActivity.kt
│       │   │       ├── MainUiState.kt
│       │   │       └── MainViewModel.kt
│       │   └── res/
│       └── test/java/com/aoturbo/app/
│           ├── core/
│           │   ├── adb/PairingInputParserTest.kt
│           │   └── security/ProtectedAppPolicyTest.kt
│           └── domain/
│               └── parser/DexOptOutputParserTest.kt
├── docs/                           # Architecture, standards, branching & release guides
├── gradle/
│   ├── libs.versions.toml          # Single source of dependency versions
│   └── wrapper/
├── scripts/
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
- **Contents:** Immutable domain models (`AppDexInfo`, `CompileMode`, `CompileOutcome`, `CompileStatus`) and pure parsing logic (`DexOptOutputParser`).
- **Rule:** Must **never** import `android.*`, `data/`, `core/`, or `ui/`. All logic here must be fast, deterministic, and unit-tested on the JVM.

### 2. `core/` (Platform & Capability Modules)
- `core/adb/`: Wireless Debugging transport (`AdbClient` interface, `LocalAdbManager` using `libadb-android` + Conscrypt TLSv1.3 + BouncyCastle RSA-2048 X.509 cert, plus Direct-Reply notification pairing helpers).
- `core/security/`: `ProtectedAppPolicy` evaluating package names, display names, and user-defined custom protected sets.
- `core/thermal/`: `ThermalMonitor` combining battery temperature and `PowerManager.currentThermalStatus`.
- **Rule:** Self-contained modules; must not depend on `data/` or Compose/ViewModel code in `ui/` (sole narrow exception: `PairingNotificationHelper` references `MainActivity` for its notification tap launch `PendingIntent`).

### 3. `data/` (Repositories & Local Persistence)
- `data/repository/DexOptRepository.kt`: Runs `dumpsys package dexopt` and `cmd package compile` over `AdbClient`, enriches entries with `PackageManager` labels/timestamps, applies `ProtectedAppPolicy`, and validates package names before shell execution.
- `data/preferences/UserPreferencesStore.kt`: Stores favorites and custom protected packages locally.
- **Rule:** Exposes suspending `Result<T>` APIs; must not depend on `ui/`.

### 4. `di/` (Dependency Wiring)
- `AppContainer.kt`: Instantiated once in `AOTurboApp`, lazily constructs `adbClient`, `preferencesStore`, `thermalMonitor`, and `dexOptRepository`.

### 5. `ui/` (Jetpack Compose Material 3 + UDF)
- `MainViewModel.kt`: Owns mutable `MutableStateFlow<MainUiState>`, exposes read-only `StateFlow<MainUiState>`, coordinates scanning, thermal-guarded batch compilation, pairing, and logs.
- `MainUiState.kt`: Immutable snapshot with derived filter/counter properties.
- `ui/components/`: Stateless Compose UI building blocks receiving data and event lambdas.
- `ui/theme/`: Material 3 dynamic color (Android 12+) with fallback dark/light schemes.

---

## Where to Place New Code

| What you are adding | Where it belongs | Required Tests |
| :--- | :--- | :--- |
| New dexopt parser rule or domain model | `domain/parser/` or `domain/model/` | `app/src/test/.../domain/` |
| New ADB transport or pairing feature | `core/adb/` | `app/src/test/.../core/adb/` |
| New sensitive app protection heuristic | `core/security/` | `app/src/test/.../core/security/` |
| New thermal guard logic | `core/thermal/` | `app/src/test/.../core/thermal/` |
| New local preference or repository method | `data/preferences/` or `data/repository/` | `app/src/test/.../data/` |
| New UI widget or screen section | `ui/components/` + `MainUiState` | Preview + state logic tests |
| New dependency | `gradle/libs.versions.toml` + `app/build.gradle.kts` | Full `./gradlew testDebugUnitTest lintDebug` |
