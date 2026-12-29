# Contributing to AOTurbo

Thank you for your interest in contributing to **AOTurbo**! This document outlines the rules, project workflow, privacy requirements, and quality standards every contributor must follow.

---

## Table of Contents

1. [Code of Conduct](#code-of-conduct)
2. [Privacy & Security Rules (Mandatory)](#privacy--security-rules-mandatory)
3. [Local Development Setup](#local-development-setup)
4. [Branching Workflow](#branching-workflow)
5. [Commit Message Convention](#commit-message-convention)
6. [Coding & Architecture Standards](#coding--architecture-standards)
7. [Design & Words](#design--words)
8. [Testing & Verification](#testing--verification)
9. [Pull Request Process](#pull-request-process)
10. [Releases](#releases)

---

## Code of Conduct

All contributors and maintainers agree to abide by our [Code of Conduct](CODE_OF_CONDUCT.md).

---

## Privacy & Security Rules (Mandatory)

AOTurbo interacts with Android's local Wireless Debugging daemon. Protecting user and contributor privacy is our top priority:

- **Never commit personal, workstation, or device info:** No absolute home paths, usernames, device serials, IMEIs, real LAN IPs, raw `dumpsys` outputs, or personal app lists in code, tests, docs, issues, or commit messages.
- **Never commit secrets or signing keys:** `.jks`, `.keystore`, `keystore.properties`, `local.properties`, `.pem`, `.pk8`, `.der`, `adbkey`, and `.env` files are strictly forbidden.
- **Protect your Git author email (recommended):** Consider using your GitHub noreply email locally before pushing:
  ```bash
  git config user.email "<id>+<username>@users.noreply.github.com"
  ```
- **Zero external network calls:** AOTurbo must remain 100% local on-device with zero telemetry, analytics, or remote servers.
- **Enable local Git hooks:** Run `./scripts/setup-hooks.sh` right after cloning so privacy and commit-format checks run automatically on every commit.

---

## Local Development Setup

### Prerequisites
- **JDK 17** (Temurin / OpenJDK or Android Studio bundled JBR)
- **Android SDK** with API 35 (`compileSdk = 35`, `minSdk = 30`)
- **Git 2.30+**

### First-Time Setup
```bash
# 1. Clone the repository
git clone https://github.com/<owner>/AOTurbo.git
cd AOTurbo

# 2. Switch to develop for active work
git checkout develop

# 3. Install versioned privacy & commit-message Git hooks (required)
./scripts/setup-hooks.sh

# 4. Run baseline tests and privacy check
./scripts/privacy-check.sh --repo
./gradlew testDebugUnitTest lintDebug --no-daemon
```

---

## Branching Workflow

We follow a clean two-branch model (detailed in [docs/BRANCHING_AND_RELEASE.md](docs/BRANCHING_AND_RELEASE.md)):

| Branch | Purpose | Accepts Direct Commits? | Triggers GitHub Release? |
| :--- | :--- | :--- | :--- |
| `main` | Stable production releases | No (PR from `develop` / `release/*` / `hotfix/*` only) | **Yes (APK + AAB + SHA256SUMS)** |
| `develop` | Integration branch for upcoming release | No (PR from topic branches only) | No (CI checks only) |
| `feature/*` | New features & enhancements | Yes (your working branch) | No |
| `fix/*` | Bug fixes | Yes (your working branch) | No |
| `docs/*` | Documentation updates | Yes (your working branch) | No |
| `refactor/*` | Internal refactors without behavior changes | Yes (your working branch) | No |
| `chore/*` | Tooling, CI, dependency updates | Yes (your working branch) | No |
| `hotfix/*` | Urgent production fixes off `main` | Yes (merged into `main` and `develop`) | No (until merged to `main`) |

**Always branch off `develop`** for normal contributions and open your Pull Request targeting `develop`.

---

## Commit Message Convention

We enforce **Conventional Commits** via `.githooks/commit-msg` and CI:

```text
<type>(<optional-scope>): <short imperative description>
```

### Allowed Types
- `feat`: New user-facing capability
- `fix`: Bug fix
- `docs`: Documentation only
- `style`: Formatting/whitespace only (no logic changes)
- `refactor`: Code restructuring without behavior change
- `perf`: Performance optimization
- `test`: Adding or updating tests
- `build`: Gradle, dependencies, or packaging changes
- `ci`: GitHub Actions or automation workflows
- `chore`: Maintenance tasks (hooks, repo config)
- `revert`: Reverting a previous commit

### Examples
- `feat(adb): support IPv6 loopback fallback during manual connect`
- `fix(parser): handle empty dexopt status lines gracefully`
- `docs(architecture): document thermal guard thresholds`
- `test(security): add edge cases for multi-word banking app labels`

### Commit Discipline
- Commit frequently at meaningful milestones with focused, atomic diffs.
- Keep subject lines under 100 characters.
- Never mention personal device models, serials, local paths, or private LAN IPs in commit messages.

---

## Coding & Architecture Standards

Please read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/CODING_STANDARDS.md](docs/CODING_STANDARDS.md) before making code changes. Key principles:

- Follow official Kotlin code style (`kotlin.code.style=official`) and `.editorconfig`.
- Respect MAD layer boundaries (`core/`, `domain/`, `data/`, `di/`, `ui/`).
- Keep `domain/` pure Kotlin with zero Android framework dependencies.
- Keep Jetpack Compose components stateless and hoist state to the view model of their area.
- Ask `AppRules` before anything changes an app. Never decide it in a screen.
- Declare all dependency versions in `gradle/libs.versions.toml`.
- Keep every text a person reads in `app/src/main/res/values/strings.xml`.

---

## Design & Words

[docs/DESIGN_GUIDELINES.md](docs/DESIGN_GUIDELINES.md) explains the colors, type, components, status words and the logo, and has a step by step guide for adding a screen. You don't need to be a designer: use the shared components, keep one main button on a screen, and look at your change in the previews (`@ScreenPreviews`).

Good first contributions:

- **The names in your phone's settings.** Setup shows a path for each phone maker (`ui/setup/PhoneGuide.kt`). If yours says something else, tell us the maker and the Android version, or fix it.
- **A translation.** All words are in one file. Copy it to `values-<language>/strings.xml` and keep the placeholders.
- **A screen that breaks** with large text, on a small phone, or right to left.

Screenshots in issues and pull requests must not show your own app list. Use the previews, which have made-up apps.

---

## Testing & Verification

Before opening a Pull Request, run all checks locally:

```bash
./scripts/privacy-check.sh --repo
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon
```

New business logic, parsers, security heuristics, and input validators must include JVM unit tests in `app/src/test/java/com/aoturbo/app/`.

---

## Pull Request Process

1. Rebase or merge the latest `develop` into your branch.
2. Ensure all CI checks (`Privacy & Commit Hygiene`, `Build, Lint & Unit Tests`) pass.
3. Fill out every section of `.github/PULL_REQUEST_TEMPLATE.md`, including the Privacy & Security Checklist.
4. Keep PRs focused on a single concern so reviews are fast and thorough.
5. Address review feedback with clean commits; maintainers squash or merge once approved.

---

## Releases

GitHub Releases (universal APK, per-ABI split APKs, Play Store AAB, and `SHA256SUMS.txt`) are built and published **exclusively when changes are merged/pushed to `main`**. See [docs/BRANCHING_AND_RELEASE.md](docs/BRANCHING_AND_RELEASE.md) for the release checklist and signing secret configuration.
