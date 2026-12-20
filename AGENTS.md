# AGENTS.md — AOTurbo Engineering & Contribution Contract

This file defines mandatory operating rules for AI coding agents and automated contributors working in the **AOTurbo** repository (`com.aoturbo.app`).

---

## 1. Non-Negotiable Privacy & Security Rules

AOTurbo is a public open-source project. **Never leak personal, workstation, or mobile device data anywhere** — not in source code, tests, docs, comments, PR descriptions, or commit messages.

1. **Zero Personal / System Data:** Never commit absolute local filesystem paths, OS usernames, hostnames, emails, or environment dumps.
2. **Zero Personal Device Data:** Never commit real device serial numbers, IMEIs, MAC addresses, real LAN IPs, model numbers from a developer's phone, `adb` device IDs, raw `dumpsys` outputs, or personal installed-app lists.
3. **Zero Secrets or Signing Material:** Never commit `.jks`, `.keystore`, `keystore.properties`, `local.properties`, `.pem`, `.pk8`, `.der`, `adbkey`, API tokens, or passwords.
4. **Synthetic Test Fixtures Only:** Always use neutral synthetic fixtures (`com.example.*`, `com.acme.*`, synthetic RFC 1918/5737 addresses) in unit tests.
5. **100% Local On-Device Execution:** AOTurbo must never make external network calls, add telemetry/analytics SDKs, or exfiltrate device/package lists.
6. **Shell Command Safety:** Any package name or parameter passed to `adbClient.runShell(...)` must be strictly validated against a safe allowlist regex (`PACKAGE_NAME_REGEX`) before execution. Never concatenate unsanitized user input into shell commands.
7. **Always Run Privacy Check Before Committing:**
   ```bash
   ./scripts/privacy-check.sh --repo
   ./scripts/privacy-check.sh --staged
   ```

---

## 2. Project Structure & Architecture Boundaries

AOTurbo follows **Modern Android Development (MAD)** layered architecture with manual dependency injection (`AppContainer`). See `docs/ARCHITECTURE.md` for full details.

```text
AOTurbo/
├── .github/
│   ├── ISSUE_TEMPLATE/         # Bug report & feature request forms
│   ├── workflows/
│   │   ├── ci.yml              # PR & non-main branch CI (hygiene, tests, lint, debug APK)
│   │   └── release.yml         # MAIN-ONLY release pipeline (APK splits + universal + AAB + SHA256SUMS)
│   ├── PULL_REQUEST_TEMPLATE.md
│   ├── dependabot.yml
│   └── release.yml
├── .githooks/                  # Versioned pre-commit & commit-msg hooks
├── app/
│   ├── build.gradle.kts        # Reads version.properties & optional env/keystore release signing
│   ├── proguard-rules.pro      # R8 keep rules for libadb, conscrypt, bouncycastle
│   └── src/
│       ├── main/java/com/aoturbo/app/
│       │   ├── core/
│       │   │   ├── adb/        # Wireless Debugging client, mDNS, direct-reply pairing
│       │   │   ├── security/   # ProtectedAppPolicy (sensitive app heuristics)
│       │   │   └── thermal/    # ThermalMonitor (battery temp + PowerManager thermal status)
│       │   ├── data/
│       │   │   ├── preferences/# UserPreferencesStore
│       │   │   └── repository/ # DexOptRepository (scans & compiles via AdbClient)
│       │   ├── di/             # AppContainer (manual DI root)
│       │   ├── domain/
│       │   │   ├── model/      # Pure Kotlin immutable models (AppDexInfo, CompileStatus, etc.)
│       │   │   └── parser/     # Pure Kotlin DexOptOutputParser
│       │   ├── ui/
│       │   │   ├── components/ # Stateless Jetpack Compose components
│       │   │   ├── theme/      # Material 3 dynamic theme, colors, typography
│       │   │   ├── MainActivity.kt
│       │   │   ├── MainUiState.kt
│       │   │   └── MainViewModel.kt
│       │   └── AOTurboApp.kt
│       └── test/java/com/aoturbo/app/  # JVM unit tests mirroring main packages
├── docs/                       # Architecture, coding standards, branching & release docs
├── gradle/libs.versions.toml   # Gradle Version Catalog (single source of dependency versions)
├── scripts/                    # Privacy checker & local hook installer
├── version.properties          # Single source of truth for VERSION_NAME and VERSION_CODE
├── AGENTS.md                   # This file
├── CONTRIBUTING.md
└── README.md
```

### Strict Dependency Rules
- `domain/` MUST remain **pure Kotlin** (no `android.*` imports, no `ui/` or `data/` imports) so it stays fast and trivially unit-testable on the JVM.
- `core/` contains self-contained platform capabilities (`adb`, `thermal`, `security`) and MUST NOT import `data/` or Compose/ViewModel code from `ui/` (only `PairingNotificationHelper` references `MainActivity` to build a notification tap launch `PendingIntent`).
- `data/` coordinates `core/` and `domain/`, exposing `Result<T>` APIs; MUST NOT import `ui/`.
- `ui/` observes immutable `StateFlow<MainUiState>` from `MainViewModel` and delegates all side effects through `MainViewModel`. Composables in `ui/components/` must stay stateless (state hoisting).
- All dependency versions MUST live in `gradle/libs.versions.toml` (never hardcode versions in `app/build.gradle.kts`).

---

## 3. Branching, Commits & Release Rules

- **`main`** is production-only. **Every push/merge to `main` automatically publishes a GitHub Release** containing signed (when configured) universal + per-ABI APKs, AAB, and `SHA256SUMS.txt`.
- **Never commit experimental or work-in-progress changes directly to `main`.**
- **`develop`** is the default integration branch. Create short-lived branches from `develop`:
  - `feature/<short-topic>`
  - `fix/<short-topic>`
  - `docs/<short-topic>`
  - `refactor/<short-topic>`
  - `chore/<short-topic>`
  - `hotfix/<short-topic>` (urgent fixes branched off `main`, merged to both `main` and `develop`)
- **Commit Messages (enforced by `.githooks/commit-msg` and CI):**
  - Must follow **Conventional Commits**: `<type>(<optional-scope>): <imperative summary>`
  - Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`
  - Keep subject <= 100 characters, clear, and free of any system/device/personal details.
- **Version Bumping:** Before merging a release into `main`, update `version.properties` (`VERSION_NAME` and monotonic `VERSION_CODE`) and `CHANGELOG.md`.

---

## 4. Required Verification Before Completing Any Task

Agents MUST run real verification commands and report exact results — never claim verification without running it:

```bash
# 1. Privacy & secret hygiene audit
./scripts/privacy-check.sh --repo

# 2. JVM unit tests
./gradlew testDebugUnitTest --no-daemon

# 3. Android Lint
./gradlew lintDebug --no-daemon

# 4. Debug build verification
./gradlew assembleDebug --no-daemon
```

When modifying release build scripts, ProGuard/R8 rules, or signing logic, ALSO verify both release outputs separately (note: AGP does not allow `bundleRelease` and `-PsplitApks=true` in the same Gradle invocation):

```bash
./gradlew bundleRelease --no-daemon
./gradlew assembleRelease -PsplitApks=true --no-daemon
```

---

## 5. Coding & Testing Expectations

- Follow `docs/CODING_STANDARDS.md` and `.editorconfig`.
- Every parser, security policy, thermal rule, or input validator change MUST include JVM unit tests under `app/src/test/java/com/aoturbo/app/` covering both happy paths and edge/error cases.
- Never weaken, skip, or delete existing tests to make a change pass.
- Never bypass Git hooks (`--no-verify`) to work around privacy or commit-message failures.
- Keep diffs tightly scoped to the requested task; avoid unrelated refactors.
