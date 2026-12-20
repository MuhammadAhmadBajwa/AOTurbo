# Changelog

All notable changes to **AOTurbo** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Open-source governance and contributor documentation (`CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, `LICENSE`, `AGENTS.md`).
- Detailed project documentation (`docs/ARCHITECTURE.md`, `docs/BRANCHING_AND_RELEASE.md`, `docs/CODING_STANDARDS.md`).
- GitHub Issue Forms, Pull Request template, Dependabot configuration, and release notes categorization.
- Automated privacy, secret, and Conventional Commits guardrails (`scripts/privacy-check.sh`, `.githooks/`).
- GitHub Actions CI workflow (privacy check, commit validation, unit tests, Android Lint, debug APK).
- GitHub Actions `main`-only Release workflow publishing universal APK, per-ABI split APKs, Android App Bundle (AAB), and `SHA256SUMS.txt`.
- Centralized versioning (`version.properties`) and environment/local keystore release signing support.

## [1.0.0] - 2026-12-20

### Added
- Standalone Android 11+ ART compilation monitor and optimizer built with Kotlin and Jetpack Compose (MAD architecture).
- Direct local Wireless Debugging integration (TLSv1.3 + SPAKE2 pairing + mDNS auto-discovery + direct-reply notification pairing helper).
- Live `dumpsys package dexopt` parser across ABIs (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and `cmd package compile` runner (`speed` / `speed-profile` with optional `--secondary-dex`).
- Universal `ThermalMonitor` combining battery temperature and `PowerManager` thermal status.
- `ProtectedAppPolicy` evaluating both package name and display name to shield banking, wallet, authenticator, and security apps by default.
- JVM unit test suite for `DexOptOutputParser`, `PairingReplyReceiver` input parsing, and `ProtectedAppPolicy`.
