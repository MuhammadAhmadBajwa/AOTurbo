# Security Policy

## Supported Versions

Security fixes are provided for the latest release published on the `main` branch.

| Version | Supported |
| :--- | :--- |
| Latest `main` release | Yes |
| Older releases | No |

## Security & Privacy Model

AOTurbo is designed with strict local-only security boundaries:

- **100% On-Device Execution:** Connects exclusively to the local Android 11+ Wireless Debugging daemon (`127.0.0.1` / local Wi-Fi interface) using TLSv1.3 + SPAKE2 pairing. Makes zero external network requests and collects zero telemetry.
- **No Root Required:** Never requests root, unlocked bootloader, or Accessibility Services.
- **App-Private Credentials:** Generates its RSA-2048 ADB keypair and X.509 certificate locally inside app-private storage (`filesDir`) with `android:allowBackup="false"`.
- **Input Validation:** Package names are strictly validated before invoking `cmd package compile` or `dumpsys package dexopt`.
- **Sensitive App Shield:** Banking, payment, wallet, authenticator, password manager, and device-security apps are protected from batch compilation by default.
- **User Hygiene:** Always toggle **Wireless debugging** OFF in Android Developer Options after finishing optimization.

## Reporting a Vulnerability

**Please do NOT report security vulnerabilities in public GitHub Issues.**

Instead, report vulnerabilities privately using **GitHub Private Vulnerability Reporting** (`Security` tab -> `Advisories` -> `Report a vulnerability` in this repository).

Please include:
- A clear description of the vulnerability and potential impact
- Steps to reproduce (using sanitized/synthetic details — never attach real keys, serials, or personal device data)
- Affected AOTurbo version and Android API level
- Any suggested fix or mitigation (optional)

### What to Expect
- **Acknowledgement:** Within 72 hours
- **Assessment & Fix Timeline:** Confirmed issues are prioritized on a private `hotfix/*` branch and released via `main` with credit to the reporter (unless anonymity is requested).

## Verifying Official Releases

Every official GitHub Release includes a `SHA256SUMS.txt` manifest. Verify downloaded `.apk` and `.aab` files before installation:

```bash
sha256sum -c SHA256SUMS.txt
```
