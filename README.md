# AOTurbo

**AOTurbo** is a standalone, unrooted Android 11+ ART (Ahead-Of-Time) compilation monitor and optimizer built with Kotlin and Jetpack Compose.

It connects directly to Android's native **Wireless Debugging** daemon (TLSv1.3 + SPAKE2 pairing + mDNS discovery) with **zero root** and **zero third-party privilege broker apps**.

## Key Features
- **Direct Local Wireless Debugging:** Built-in RSA-2048 persistent keypair + X.509 certificate, Direct-Reply Notification Pairing Helper (no Split-Screen needed), and mDNS auto-discovery with manual IP/port fallback.
- **Live ART Compilation Audit:** Parses `dumpsys package dexopt` across all ABIs (`arm64-v8a`, `armeabi-v7a`, `x86_64`) and highlights newly updated apps that reverted to `verify`.
- **On-Device Compilation:** Runs `cmd package compile` (`speed` or `speed-profile`) with optional `--secondary-dex` support.
- **Thermal Guard:** Combines battery temperature and Android `PowerManager` thermal status to automatically pause batch runs if the device gets warm.
- **Sensitive App Shield:** Automatically locks banking, wallet, authenticator, and security packages from batch operations by default.

## Architecture
Follows standard Modern Android Development (MAD) layered architecture:
- `core/adb`: Wireless Debugging transport (`AdbClient`, `LocalAdbManager`, `PairingNotificationHelper`, `PairingReplyReceiver`)
- `core/thermal`: Universal device thermal monitor (`ThermalMonitor`)
- `core/security`: Generic sensitive-app protection policy (`ProtectedAppPolicy`)
- `domain/`: Pure Kotlin models and unit-tested `DexOptOutputParser`
- `data/`: `DexOptRepository` and `UserPreferencesStore`
- `di/`: Manual dependency container (`AppContainer`)
- `ui/`: Jetpack Compose Material 3 UI, `MainViewModel`, and dynamic theme

## Build Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build Play Store Android App Bundle (per-ABI optimized automatically)
./gradlew bundleRelease

# Build per-ABI split release APKs for direct distribution
./gradlew assembleRelease -PsplitApks=true
```

## Privacy & Security
- 100% local on-device execution; makes zero external network requests.
- Does not require root, unlocked bootloader, or Accessibility Services.
- Always toggle **Wireless debugging** OFF in Developer Options when finished optimizing.
