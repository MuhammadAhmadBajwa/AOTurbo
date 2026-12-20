# Changelog

All notable changes to **AOTurbo** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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
