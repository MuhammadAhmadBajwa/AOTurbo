# Branching Strategy & GitHub Release Pipeline

This guide defines AOTurbo's Git branch model, GitHub repository protection settings, signing secrets setup, and automated APK/AAB release lifecycle.

---

## 1. Branching Model

```text
main         ●─────────────────────────────●─────────────────────●   (ONLY push/merge here publishes a GitHub Release)
              \                           /                     /
develop        ●────●────●────●────●─────●────●────●───────────●     (default active integration branch; CI only)
                     \        /                \  /
feature/*             ●──────●                  \/                   (short-lived work branches off develop)
fix/*                                           ●                    (bug fix branches off develop)
hotfix/*     (urgent production fixes branched off main, merged into BOTH main and develop)
```

### Branch Rules
| Branch | Base Branch | Merges Into | CI Behavior |
| :--- | :--- | :--- | :--- |
| `main` | — | — | **Runs `release.yml`: tests + lint + builds signed APK splits, universal APK, AAB, `SHA256SUMS.txt` & publishes GitHub Release** |
| `develop` | `main` | `main` (for releases) | Runs `ci.yml` only (privacy check, unit tests, lint, debug APK artifact — **never** creates a release) |
| `feature/<topic>` | `develop` | `develop` | Runs `ci.yml` on push & PR |
| `fix/<topic>` | `develop` | `develop` | Runs `ci.yml` on push & PR |
| `docs/<topic>` | `develop` | `develop` | Runs `ci.yml` on push & PR |
| `refactor/<topic>` | `develop` | `develop` | Runs `ci.yml` on push & PR |
| `chore/<topic>` | `develop` | `develop` | Runs `ci.yml` on push & PR |
| `release/vX.Y.Z` | `develop` | `main` & `develop` | Optional release stabilization branch (bumps `version.properties` & `CHANGELOG.md`) |
| `hotfix/<topic>` | `main` | `main` & `develop` | Urgent fix directly off `main` |

---

## 2. Recommended GitHub Branch Protection Settings

After pushing this repository to GitHub (`git push -u origin main develop`), configure branch protection rules under **Settings -> Branches**:

### Protect `main`
- Require a pull request before merging (at least 1 approval for multi-maintainer repos)
- Require status checks to pass before merging:
  - `Privacy & Commit Hygiene`
  - `Build, Lint & Unit Tests`
- Require branches to be up to date before merging
- Restrict who can push to `main` (maintainers only)
- Do **not** allow force pushes or deletions

### Protect `develop`
- Require a pull request before merging
- Require status checks to pass before merging:
  - `Privacy & Commit Hygiene`
  - `Build, Lint & Unit Tests`
- Do **not** allow force pushes or deletions
- Set `develop` as the **default branch** if you want contributor PRs to target `develop` automatically (optional; keep `main` if you want GitHub visitors to land on stable `main` first).

---

## 3. Release Signing Secrets Setup (One-Time Maintainer Step)

AOTurbo's `release.yml` builds **signed, installable APKs and AABs** when repository signing secrets are configured, and falls back gracefully to clearly labeled `-unsigned` artifacts if secrets have not been added yet.

### Step 1: Generate a Release Keystore Locally (Outside the Repo!)
```bash
keytool -genkeypair -v \
  -keystore aoturbo-release.jks \
  -keyalg RSA -keysize 4096 \
  -validity 10000 \
  -alias aoturbo
```
> **CRITICAL:** Store `aoturbo-release.jks` and its passwords in a secure password manager (e.g., Bitwarden/1Password). **NEVER** copy it into the Git repository.

### Step 2: Base64-Encode the Keystore
```bash
# macOS
base64 -i aoturbo-release.jks | pbcopy

# Linux
base64 -w 0 aoturbo-release.jks
```

### Step 3: Add GitHub Repository Secrets
Navigate to **GitHub Repository -> Settings -> Secrets and variables -> Actions -> New repository secret** and add:

| Secret Name | Description |
| :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded contents of `aoturbo-release.jks` |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias (e.g., `aoturbo`) |
| `RELEASE_KEY_PASSWORD` | Key password |

---

## 4. How Releases Work (`main`-Only Automation)

Every push or merged PR into `main` triggers `.github/workflows/release.yml`:

1. Runs `./scripts/privacy-check.sh --repo` to ensure zero leaked system/device info or secrets.
2. Runs `./gradlew testDebugUnitTest lintDebug --no-daemon` as a mandatory release gate.
3. Reads `VERSION_NAME` and `VERSION_CODE` from `version.properties`:
   - If tag `v<VERSION_NAME>` does **not** exist yet -> publishes stable GitHub Release `v<VERSION_NAME>`.
   - If tag `v<VERSION_NAME>` **already exists** -> publishes pre-release `v<VERSION_NAME>-build.<run_number>` so builds never fail on tag collision while reminding maintainers to bump `version.properties`.
4. Builds both distribution formats in separate Gradle invocations (required by AGP when ABI splits are enabled):
   - **Android App Bundle (`.aab`)**: `./gradlew bundleRelease`
   - **Release APKs (universal + per-ABI splits)**: `./gradlew assembleRelease -PsplitApks=true`
5. Computes `SHA256SUMS.txt` across all `.apk` and `.aab` artifacts.
6. Publishes the GitHub Release with auto-generated categorized release notes (`.github/release.yml`) and attaches:
   - `AOTurbo-<version>-arm64-v8a.apk`
   - `AOTurbo-<version>-armeabi-v7a.apk`
   - `AOTurbo-<version>-x86_64.apk`
   - `AOTurbo-<version>-universal.apk`
   - `AOTurbo-<version>.aab`
   - `SHA256SUMS.txt`

---

## 5. Standard Release Checklist

1. On `develop` (or `release/vX.Y.Z`), update `version.properties`:
   - Set `VERSION_NAME=X.Y.Z` (SemVer)
   - Increment `VERSION_CODE` by 1 (strictly monotonic integer required by Android & Google Play)
2. Move items from `[Unreleased]` to `[X.Y.Z] - YYYY-MM-DD` in `CHANGELOG.md`.
3. Commit with `chore(release): prepare vX.Y.Z`.
4. Open a Pull Request from `develop` (or `release/vX.Y.Z`) to `main` and verify all CI checks pass.
5. Merge the PR into `main` -> GitHub Actions automatically builds, verifies, and publishes the GitHub Release with APK + AAB + `SHA256SUMS.txt`.
6. If you used a `release/vX.Y.Z` or `hotfix/*` branch, merge `main` back into `develop` so version bumps and fixes stay synced.
