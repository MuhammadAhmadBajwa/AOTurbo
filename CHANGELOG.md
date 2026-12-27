# Changelog

All notable changes to **AOTurbo** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.1.0] - 2026-12-27

### Added
- **Maintenance tab:** Live `/data` storage health and PSI I/O readout, safe temporary cache trimming (`pm trim-caches`), flash storage trim (`sm fstrim`), and batch **Put Unused Apps to Sleep** (`RARE` standby bucket) excluding pinned, protected, and AOTurbo packages.
- **Per-app Background Power & Sleep controls:** Reversible standby bucket selection, `appops` background execution restriction, `cmd netpolicy` background mobile data blocking (multi-user safe), and one-tap **Reset to Android default**.
- **Background-safe batch optimization:** `OptimizationForegroundService` (`specialUse`, `VISIBILITY_PRIVATE`) and `BatchOptimizationCoordinator` with integrated thermal guard.
- Threat model documentation ([THREAT-MODEL.md](THREAT-MODEL.md)).

### Security
- Encrypted the persistent RSA-2048 ADB private key at rest using Android Keystore AES-256-GCM with atomic `0600` temp-file writes, plaintext buffer zeroing in `finally`, key-rotation recovery, and legacy plaintext `.pk8` cleanup.
- Hardened `LocalNetworkGuard` to reject non-local hosts, `%` zone-ID suffixes, and IPv6 link-local addresses (`fe80::/10`), canonicalize `localhost` to `127.0.0.1`, and avoid fallback IPs on explicit host overrides.
- Hardened mDNS discovery with `adb-` service-name prefix filtering, bounded single-flight FIFO resolution, and multi-responder conflict detection.
- Hardened `PairingNotificationHelper` and `PairingReplyReceiver` with immutable session-bound endpoint state, session-generation checks, `VISIBILITY_SECRET` + `FLAG_LOCAL_ONLY`, mutable `PendingIntent` cancellation on stop/timeout, replay concurrency guard, and pairing-code redaction in UI and notifications.
- Enabled `FLAG_SECURE` during onboarding/pairing and cleared pairing codes immediately upon submit and connection.
- Hardened `DexOptOutputParser` against secondary-dex spoofing, invalid/duplicate package headers, and CRLF smuggling; made `DexOptRepository` fail closed on `PackageManager` errors and sanitize app labels (stripping control/BiDi chars, max 80 chars).
- Enforced multi-user application UID bounds and exact self-package matching (`com.aoturbo.app`, `com.aoturbo.app.debug`) across both UI and repository layers.
- Stripped merged legacy phone/storage permissions via `tools:node="remove"` and enabled R8 stripping of `android.util.Log.v/d/i` in release builds.
- Scoped `google()` and `jitpack.io` via `exclusiveContent` in `settings.gradle.kts`; hardened CI/release workflows (`persist-credentials: false`, SemVer validation, `env:` passing) and `scripts/privacy-check.sh` (symlink rejection, NUL-safe scanning, literal path reporting, raw commit-range checks, redacted output).

### Fixed
- Resolved upstream `libadb-android` `AdbStream` EOF deadlock via random per-command UUID sentinel framing and cancellation stream close; fixed consecutive-batch foreground service start race.
- Polished onboarding UX: auto-scroll to status/error banners, accurate `"Port or IP:Port"` label, single-Back bottom-sheet dismissal (removed nested `LazyColumn` inside scrollable sheet), `singleTop` launch mode on `MainActivity`, and expired mDNS pairing-service eviction via `onServiceLost`.

## [1.0.1] - 2026-12-20

### Added
- Minimal, calm Material 3 light & dark design system replacing generic boilerplate styling.
- Guided 3-step onboarding flow for non-technical users with expandable Developer Options & pairing help.
- Tappable **Offline & Private by Design** guarantee sheet explaining zero-server local execution, why Android lists the local network permission, and automatic banking/security shielding.
- Real Android launcher icons cached asynchronously on every app row, plus tappable **App Detail** bottom sheet.
- Dedicated **Optimized** filter pill and tappable optimization health summary shortcuts (`optimized`, `partial`, `needs boost`).
- Clean **Optimization Options** bottom sheet consolidating optimization strength, deep module optimization, banking shield, thermal status, and technical activity log.

### Changed
- First signed production release (`v1.0.1`) with signed per-ABI APKs, universal APK, Play Store AAB, and `SHA256SUMS.txt`.

## [1.0.0] - 2026-12-20

### Added
- Standalone Android 11+ ART compilation monitor and optimizer built with Kotlin and Jetpack Compose (MAD architecture).
- Direct local Wireless Debugging integration (TLSv1.3 + SPAKE2 pairing + mDNS auto-discovery + direct-reply notification pairing helper).
- Live `dumpsys package dexopt` parser across ABIs (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and `cmd package compile` runner (`speed` / `speed-profile` with optional `--secondary-dex`).
- Universal `ThermalMonitor` combining battery temperature and `PowerManager` thermal status.
- `ProtectedAppPolicy` evaluating both package name and display name to shield banking, wallet, authenticator, and security apps by default.
- Open-source governance, contributor guidelines, `AGENTS.md`, automated privacy & commit hooks, and GitHub Actions CI/CD release pipeline.
- JVM unit test suite for `DexOptOutputParser`, `PairingReplyReceiver` input parsing, and `ProtectedAppPolicy`.
