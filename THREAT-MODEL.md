# Threat model: AOTurbo
<!-- threat-model-format: 1 -->

## System
AOTurbo is an open-source, 100% offline Android 11+ (minSdk 30, targetSdk 35) Kotlin/Jetpack Compose utility that connects locally to Android's built-in Wireless Debugging daemon (`adbd`) via `libadb-android` (TLSv1.3 + SPAKE2 pairing + mDNS) to run ART dexopt compilation, safe storage maintenance (`pm trim-caches`, `sm fstrim`), and reversible per-app background power controls (`am set-standby-bucket`, `appops`, `cmd netpolicy`). It requires no root and has no backend servers. Tests (`app/src/test/**`), docs (`docs/**`), and local git hooks (`.githooks/**`) do not ship in the APK/AAB.

## Principals
- P1 Wi-Fi LAN peer: Another device on the same Wi-Fi network. Controls: mDNS (`_adb-tls-pairing._tcp.`, `_adb-tls-connect._tcp.`) announcements and LAN traffic. Trusted for: nothing.
- P2 Co-installed Android app: Any unprivileged third-party app installed on the same device. Controls: Intents to exported components, package display names, notification/lock-screen observation if granted permission, and local network/IPC probes. Trusted for: nothing.
- P3 Lock-screen / physical bystander: Someone viewing the locked phone screen while pairing or optimizing. Controls: physical view of lock-screen notifications. Trusted for: nothing.
- P4 Untrusted PR contributor: External GitHub contributor opening pull requests against `develop` or `main`. Controls: PR code, commit messages, and workflow triggers on forks. Trusted for: nothing (cannot merge to `main` or access release signing secrets).
- P5 Device owner: The user operating the unlocked Android phone who manually enables Wireless Debugging, pairs AOTurbo, and taps optimization/maintenance actions. Controls: UI inputs (host/port, pairing code, app selection, power toggles). Trusted for: intentional local optimization actions on their own device (assumed).

## Assets
- A1 Local ADB shell authority (`uid 2000` / `shell`): Granted to AOTurbo's RSA-2048 keypair once paired; compromise lets an attacker execute arbitrary `adb shell` commands on the device while Wireless Debugging is enabled.
- A2 RSA-2048 ADB private key (`aoturbo_adb_private.pk8.enc`) and 6-digit SPAKE2 pairing code: Theft or leakage grants or hijacks local ADB access.
- A3 User banking, wallet, authenticator, password manager, and device-security apps: Must not be altered by batch compilation or background power restriction when shield protection is enabled.
- A4 Android system stability & AOTurbo self-availability: System UIDs (including multi-user/Work Profile system UIDs) and AOTurbo itself must not be network-blacklisted or background-restricted.
- A5 Release signing keystore and GitHub Release integrity: Compromise allows publishing trojanized APKs/AABs under the official signature.
- A6 Zero-internet / offline privacy guarantee: No user data, app inventory, or traffic may leave the device.

## Wanted
- W1 Arbitrary shell command injection or argument injection into `adbd` (`cmd package`, `am`, `appops`, `cmd netpolicy`, `pm`, `sm`) via malicious installed package names, app labels, or intents. Where: S1, S3. Why: Grants P2 arbitrary `uid 2000` shell execution.
- W2 Local-only boundary bypass (SSRF, rogue mDNS peer hijack, `/etc/hosts` redirection, or external network egress) allowing AOTurbo to pair with or connect to a remote/LAN host. Where: S1, S4. Why: Violates A6 and exposes A1/A2 to P1.
- W3 Theft, plaintext persistence, backup/transfer extraction, or log/notification leakage of the RSA-2048 ADB private key or 6-digit pairing code. Where: S1, S2. Why: Exposes A2 to P2 or P3.
- W4 Exported-component, mutable `PendingIntent`, or IPC hijack allowing P2 to trigger pairing, shell execution, or service actions without P5 consent. Where: S2, S4. Why: Allows unauthorized control of A1/A4.
- W5 Bypass of Banking/Security Shield, multi-user system UID protection, or self-restriction guard. Where: S3, S4. Why: Breaks A3 or A4 (assumed).
- W6 CI/CD secret exfiltration, untrusted PR code execution with release signing secrets, or unverified release artifact tampering. Where: S5. Why: Compromises A5 (assumed).

## Not wanted
- N1 Self-inflicted disruption by P5 intentionally disabling Banking Shield or manually entering their own device's valid loopback port on an unlocked phone. Reason: Trusted principal (P5) operating their own device. Source: SECURITY.md (assumed).
- N2 Rooted-device / physical bootloader-unlocked compromise where an attacker already holds root (`uid 0`) over the device OS. Reason: Outside Android app sandbox boundary. Source: SECURITY.md (assumed).

## Validation
- V1 Every finding must trace a concrete lower-trust principal (P1–P4) from an entry point to a sink with exact repository-relative file paths and line numbers, showing which existing control fails or is bypassed.
- V2 Unit-level security invariants are verified via `./gradlew testDebugUnitTest lintDebug` and merged release manifest inspection (`assembleRelease`). Do not execute target code during Unit Review.

## Surfaces
### S1 Local Wireless Debugging, mDNS Discovery & Keystore Credentials
- paths: `app/src/main/java/com/aoturbo/app/core/adb/**`, `app/src/main/java/com/aoturbo/app/core/security/**`
- reached by: P1, P2, P3, P5
- input: mDNS `_adb-tls-pairing._tcp.` and `_adb-tls-connect._tcp.` records (P1), manual host/port and 6-digit pairing code (P5), Direct-Reply RemoteInput text, encrypted private key file on disk.
- invariants:
  - I1 Only non-link-local local device interface IPs and numeric loopback (`127.0.0.1`, `::1`, `0:0:0:0:0:0:0:1`) are accepted for pairing, manual connect, and mDNS discovery; `"localhost"` is canonicalized to `127.0.0.1`, `%` zone-ID suffixes and IPv6 `fe80::/10` link-local addresses are rejected, explicit host overrides never fall back to secondary IPs, and mDNS discovery requires the `adb-` service-name prefix with bounded single-flight resolution and conflict rejection. Enforced: `app/src/main/java/com/aoturbo/app/core/security/LocalNetworkGuard.kt` `isLocalDeviceHost`, `normalizeHostLiteral`, `canonicalConnectHost`; `app/src/main/java/com/aoturbo/app/core/adb/LocalAdbManager.kt` `buildLocalOnlyHostCandidates`, `discoverLocalConnectEndpoint`, `autoConnectLocal`.
  - I2 RSA-2048 ADB private key is encrypted at rest with Android Keystore AES-256-GCM using atomic `0600` temp-file writes, any leftover legacy plaintext `.pk8` file is securely deleted on load as well as migration, and plaintext PKCS#8 byte arrays are zeroed in `finally`. Enforced: `app/src/main/java/com/aoturbo/app/core/security/KeystoreVault.kt` `encryptToFile`, `decryptFromFile`, `secureDelete`; `app/src/main/java/com/aoturbo/app/core/adb/LocalAdbManager.kt` `loadOrCreateCredentials`.
  - I3 Pairing helper notifications use `VISIBILITY_SECRET`, `setLocalOnly(true)`, explicit package-scoped non-exported `PairingReplyReceiver`, immutable session-bound `PairingEndpoint` state, session generation validation, mutable `PendingIntent` cancellation on stop/timeout, single-flight reply concurrency guard, redacted error notifications (also in UI pairing flow), and bounded `MulticastLock` lifetime. Enforced: `app/src/main/java/com/aoturbo/app/core/adb/PairingNotificationHelper.kt` `showInputNotification`, `startMdnsPairingDiscovery`, `stopPairingHelper`; `app/src/main/java/com/aoturbo/app/core/adb/PairingReplyReceiver.kt` `onReceive`; `app/src/main/java/com/aoturbo/app/ui/MainViewModel.kt` `pairDevice`.
  - I4 Shell streams enforce a `180s` command timeout, `16 MB` output ceiling, serialized `shellMutex`, and random per-command EOF sentinel framing. Enforced: `app/src/main/java/com/aoturbo/app/core/adb/LocalAdbManager.kt` `runShell`.
- sinks: TLS/SPAKE2 pairing socket (`pair`), ADB connect socket (`connect`), ADB shell stream (`openStream("shell:...")`), private key file I/O.

### S2 Android Manifest, Component Exports, Notifications & Foreground Service
- paths: `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/**`, `app/src/main/java/com/aoturbo/app/data/service/**`
- reached by: P2, P3
- input: Android intents, backup/device-transfer framework, notification shade / lock screen, `BatchOptimizationCoordinator` service actions.
- invariants:
  - I5 Only `MainActivity` is exported; `PairingReplyReceiver` and `OptimizationForegroundService` declare `android:exported="false"`. Enforced: `app/src/main/AndroidManifest.xml`.
  - I6 Cloud backup and device-to-device transfer are disabled (`allowBackup="false"`, full exclusion in `data_extraction_rules.xml` and `backup_rules.xml`), cleartext traffic is blocked (`network_security_config.xml`), and transitive legacy phone/storage permissions are removed via `tools:node="remove"`. Enforced: `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/network_security_config.xml`.
  - I7 Foreground batch notifications use `VISIBILITY_PRIVATE` and immutable explicit `PendingIntent`s; thermal guard pauses batch execution at >= 41°C or severe thermal status. Enforced: `app/src/main/java/com/aoturbo/app/data/service/OptimizationForegroundService.kt` `buildNotification`; `app/src/main/java/com/aoturbo/app/data/service/BatchOptimizationCoordinator.kt` `startBatch`.
- sinks: Exported Android components, OS backup/transfer extraction, foreground service lifecycle, lock-screen notifications.

### S3 Local Shell Command Execution, Repositories & Output Parsers
- paths: `app/src/main/java/com/aoturbo/app/data/repository/**`, `app/src/main/java/com/aoturbo/app/domain/**`, `app/src/main/java/com/aoturbo/app/core/thermal/**`, `app/src/main/java/com/aoturbo/app/data/preferences/**`
- reached by: P2 (via installed package names, app labels, and `dumpsys` output), P5
- input: Installed package names and display labels from `PackageManager` and `dumpsys package dexopt`, `df -k /data`, `dumpsys diskstats`, `/proc/pressure/io`, `am get-standby-bucket`, `appops get`, `cmd netpolicy`.
- invariants:
  - I8 Every package name interpolated into a shell command (or accepted from `dumpsys package dexopt`) is validated against strict allowlist regex `^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$` (length 3..255, no leading hyphens or shell metacharacters). The dexopt parser ignores indented secondary-dex sections, duplicate headers, and CRLF smuggling, and `DexOptRepository` fails closed if `PackageManager.getInstalledPackages` throws and sanitizes display labels (stripping control/BiDi chars, max 80 chars). Enforced: `app/src/main/java/com/aoturbo/app/core/security/PackageNameValidator.kt` `isValid`; `app/src/main/java/com/aoturbo/app/domain/parser/DexOptOutputParser.kt`; `app/src/main/java/com/aoturbo/app/data/repository/DexOptRepository.kt` `scanApps`, `compileApp`, `sanitizeAppLabel`; `app/src/main/java/com/aoturbo/app/data/repository/MaintenanceRepository.kt` `readAppPowerInfo`, `setStandbyBucket`, `setBackgroundExecutionRestricted`, `resetAppPowerToDefault`.
  - I9 Per-app background power restriction, `cmd netpolicy` UID blacklisting, and user-app classification only permit installed non-system (`FLAG_SYSTEM == 0`) normal user application UIDs across all Android users/Work Profiles (`(uid % 100_000) in 10_000..19_999`). Enforced: `app/src/main/java/com/aoturbo/app/core/security/PackageNameValidator.kt` `isUserApplicationUid`; `app/src/main/java/com/aoturbo/app/data/repository/DexOptRepository.kt` `scanApps`; `app/src/main/java/com/aoturbo/app/data/repository/MaintenanceRepository.kt` `setStandbyBucket`, `setBackgroundExecutionRestricted`, `setBackgroundDataBlocked`, `resetAppPowerToDefault`; `app/src/main/java/com/aoturbo/app/ui/MainUiState.kt`; `app/src/main/java/com/aoturbo/app/ui/MainViewModel.kt`.
  - I10 Sensitive banking, wallet, authenticator, password manager, and security apps are detected by both package name and display label. Enforced: `app/src/main/java/com/aoturbo/app/core/security/ProtectedAppPolicy.kt` `isProtected`.
- sinks: `adbClient.runShell(...)` invocations (`cmd package compile`, `pm trim-caches`, `sm fstrim`, `am set-standby-bucket`, `appops set`, `cmd netpolicy`).

### S4 User Interface, Activity Entry & State Management
- paths: `app/src/main/java/com/aoturbo/app/ui/**`, `app/src/main/java/com/aoturbo/app/AOTurboApp.kt`, `app/src/main/java/com/aoturbo/app/di/**`
- reached by: P2 (external launch intents to `MainActivity`), P5
- input: Launch `Intent`s, user text inputs (host/port, pairing code, search query), UI button/toggle actions.
- invariants:
  - I11 `MainActivity` ignores arbitrary intent extras/actions, never forwards untrusted intents, sets `FLAG_SECURE` while onboarding/pairing is visible, and clears pairing codes after submit and upon connection. Enforced: `app/src/main/java/com/aoturbo/app/ui/MainActivity.kt`.
  - I12 AOTurbo's own exact package variants (`com.aoturbo.app`, `com.aoturbo.app.debug`) are excluded from batch sleep and per-app background power restriction across both UI and repository layers; shielded apps are blocked from compilation and power modification while `protectSensitiveApps` is enabled, and stale app/power state is cleared on disconnect or reconnect failure. Enforced: `app/src/main/java/com/aoturbo/app/ui/MainUiState.kt` `isSelfPackage`, `awakeSleepCandidates`; `app/src/main/java/com/aoturbo/app/ui/MainViewModel.kt` `canModifyAppPower`, `setAppStandbyBucket`, `setAppBackgroundRestricted`, `setAppBackgroundDataBlocked`, `resetAppPower`, `compileSingle`, `disconnect`; `app/src/main/java/com/aoturbo/app/data/repository/MaintenanceRepository.kt`.
- sinks: ViewModel state transitions, ADB connection/pairing triggers, settings navigation.

### S5 Build Configuration, GitHub Actions CI/CD & Privacy Hygiene Scripts
- paths: `.github/workflows/**`, `scripts/**`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `gradle/**`
- reached by: P4
- input: Pull requests, commit messages, `version.properties`, GitHub Actions secrets (`RELEASE_*` on `main` only).
- invariants:
  - I13 `release.yml` triggers strictly on `push` to `main` (never `pull_request` / `pull_request_target`), checks out with `persist-credentials: false`, validates `VERSION_NAME` against strict SemVer before passing versions via `env:`, decodes the release keystore into `RUNNER_TEMP` with `chmod 600`, deletes it in `if: always()`, and generates `SHA256SUMS.txt`. Enforced: `.github/workflows/release.yml`.
  - I14 `ci.yml` uses least-privilege `contents: read` with `persist-credentials: false`, `settings.gradle.kts` scopes `google()` and `jitpack.io` via `exclusiveContent`, and `./scripts/privacy-check.sh` rejects symlinks, scans NUL-containing files, preserves `#`-prefixed lines in commit objects, prints forbidden paths literally, and redacts matched secret lines. Enforced: `.github/workflows/ci.yml`, `settings.gradle.kts`, `scripts/privacy-check.sh`.
  - I15 Release builds enable R8 minification/shrinking and strip `android.util.Log.v/d/i`. Enforced: `app/build.gradle.kts`, `app/proguard-rules.pro`.
- sinks: GitHub Actions shell steps, Gradle signing configuration, GitHub Release publishing.

## Global invariants
- G1 Zero external network communication: AOTurbo never connects to any non-local host or cloud endpoint. Enforced: `app/src/main/java/com/aoturbo/app/core/security/LocalNetworkGuard.kt` `isLocalDeviceHost`; `app/src/main/res/xml/network_security_config.xml`.
- G2 Zero unvalidated shell interpolation: All dynamic identifiers passed to `runShell` are validated via allowlist (`PackageNameValidator`) or enum/integer bounds before invocation. Enforced: `app/src/main/java/com/aoturbo/app/core/security/PackageNameValidator.kt`.
