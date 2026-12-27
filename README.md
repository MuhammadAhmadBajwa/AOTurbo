# AOTurbo

**AOTurbo** is an open-source, standalone, unrooted Android 11+ ART (Ahead-Of-Time) compilation monitor and optimizer built with Kotlin and Jetpack Compose.

It connects directly to Android's native **Wireless Debugging** daemon (TLSv1.3 + SPAKE2 pairing + mDNS discovery) with **zero root**, **zero external servers**, and **zero third-party privilege broker apps**.

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/Android-API%2030%2B%20(Android%2011%2B)-3DDC84.svg)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF.svg)](gradle/libs.versions.toml)

---

## Key Features

- **Direct Local Wireless Debugging:** Built-in RSA-2048 persistent keypair encrypted at rest with **Android Keystore AES-256-GCM**, Direct-Reply Notification Pairing Helper (`VISIBILITY_SECRET`, `FLAG_LOCAL_ONLY`, no Split-Screen required), and hardened mDNS auto-discovery with manual IP/port fallback.
- **Live ART Compilation Audit:** Parses `dumpsys package dexopt` across all ABIs (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and highlights newly updated apps that reverted to `verify`.
- **Background-Safe On-Device Compilation:** Runs `cmd package compile` (`speed` or `speed-profile`) with optional `--secondary-dex` support via a `specialUse` Foreground Service (`OptimizationForegroundService`).
- **Storage Maintenance:** Live `/data` storage health and PSI I/O readout, safe temporary cache trimming (`pm trim-caches`), flash storage trim (`sm fstrim`), and batch **Put Unused Apps to Sleep**.
- **Per-App Background Power Controls:** Reversible standby bucket selection, `appops` background execution limits, `cmd netpolicy` background mobile data blocking (multi-user safe), and one-tap reset to Android defaults.
- **Thermal Guard:** Combines battery temperature and Android `PowerManager` thermal status to automatically pause batch runs if the device gets warm.
- **Sensitive App Shield:** Automatically locks banking, wallet, authenticator, password manager, and device-security apps from batch compilation and power restrictions by default.

---

## Downloads & Releases

Official release artifacts are published automatically on **GitHub Releases** whenever changes are merged to `main`:

- **APK (Direct Sideload):** Per-ABI split APKs (`arm64-v8a`, `armeabi-v7a`, `x86_64`) + `universal` APK.
- **AAB (Google Play / Bundletool):** Release Android App Bundle (`.aab`).
- **Integrity Verification:** Every release includes `SHA256SUMS.txt` (`sha256sum -c SHA256SUMS.txt`).

---

## Architecture & Project Structure

AOTurbo follows **Modern Android Development (MAD)** layered architecture:

- `core/adb`: Wireless Debugging transport (`AdbClient`, `LocalAdbManager`, `PairingNotificationHelper`, `PairingReplyReceiver`)
- `core/thermal`: Universal device thermal monitor (`ThermalMonitor`)
- `core/security`: Keystore AES-256-GCM vault (`KeystoreVault`), local-only host guard (`LocalNetworkGuard`), allowlist validator (`PackageNameValidator`), and sensitive-app policy (`ProtectedAppPolicy`)
- `domain/`: Pure Kotlin models and unit-tested `DexOptOutputParser` / `MaintenanceOutputParser`
- `data/`: `DexOptRepository`, `MaintenanceRepository`, `UserPreferencesStore`, `BatchOptimizationCoordinator`, and `OptimizationForegroundService`
- `di/`: Manual dependency container (`AppContainer`)
- `ui/`: Jetpack Compose Material 3 UI, `MainViewModel`, `MainUiState`, and dynamic theme

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the complete directory layout and dependency rules.

---

## Quick Start (Local Development)

### Prerequisites
- JDK 17
- Android SDK (API 35)
- Git 2.30+

### Setup & Build Commands
```bash
# Install mandatory local privacy & commit-message Git hooks
./scripts/setup-hooks.sh

# Run repository privacy & hygiene audit
./scripts/privacy-check.sh --repo

# Run JVM unit tests & Android Lint
./gradlew testDebugUnitTest lintDebug --no-daemon

# Build debug APK
./gradlew assembleDebug --no-daemon

# Build Play Store Android App Bundle (per-ABI optimized automatically)
./gradlew bundleRelease --no-daemon

# Build per-ABI split + universal release APKs for direct distribution
./gradlew assembleRelease -PsplitApks=true --no-daemon
```

> **Note:** Android Gradle Plugin does not allow running `bundleRelease` and `-PsplitApks=true` in the same Gradle invocation; run them as separate commands as shown above.

---

## Contributing & Governance

Contributions are welcome! Please read our guidelines before opening a Pull Request:

- [Contributing Guide](CONTRIBUTING.md) — setup, branching (`develop` -> `main`), Conventional Commits, and PR rules
- [Branching & Release Guide](docs/BRANCHING_AND_RELEASE.md) — branch protection, signing secrets, and `main`-only release automation
- [Coding Standards](docs/CODING_STANDARDS.md) — Kotlin, Compose, Coroutines, testing, and security conventions
- [AI Agent Rules](AGENTS.md) — operating contract for AI coding agents working in this repository
- [Code of Conduct](CODE_OF_CONDUCT.md)
- [Security Policy](SECURITY.md)
- [Changelog](CHANGELOG.md)

---

## Privacy & Security

- 100% local on-device execution; `LocalNetworkGuard` strictly blocks non-local hosts, zone-ID suffixes, and link-local IPv6 addresses. Makes zero external network requests and collects zero telemetry.
- Persistent ADB private key encrypted at rest via Android Keystore AES-256-GCM; onboarding/pairing screens enforce `FLAG_SECURE`.
- Does not require root, unlocked bootloader, or Accessibility Services.
- See [THREAT-MODEL.md](THREAT-MODEL.md) and [SECURITY.md](SECURITY.md) for security invariants and vulnerability reporting.
- Always toggle **Wireless debugging** OFF in Developer Options when finished optimizing.

---

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
