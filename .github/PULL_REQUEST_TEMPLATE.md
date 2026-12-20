## Summary

<!-- Describe what this PR changes and why. Link any related issues (e.g., Closes #123). -->

## Type of Change

- [ ] `feat`: New feature
- [ ] `fix`: Bug fix
- [ ] `refactor`: Internal refactor (no user-facing behavior change)
- [ ] `perf`: Performance improvement
- [ ] `docs`: Documentation only
- [ ] `test`: Tests only
- [ ] `build` / `ci` / `chore`: Build, CI/CD, dependencies, or tooling

## Target Branch

- [ ] Targeting `develop` (standard feature/fix/docs/chore PR)
- [ ] Targeting `main` (release merge from `develop`/`release/*` or urgent `hotfix/*` — **triggers GitHub Release**)

## Testing & Verification

<!-- List exact commands and manual/automated checks executed. -->
- [ ] `./scripts/privacy-check.sh --repo` passes
- [ ] `./gradlew testDebugUnitTest --no-daemon` passes
- [ ] `./gradlew lintDebug --no-daemon` passes
- [ ] `./gradlew assembleDebug --no-daemon` passes
- [ ] Added/updated unit tests for changed logic

## Privacy & Security Checklist (Mandatory)

- [ ] No personal, workstation, or local filesystem paths in code, comments, tests, or commit messages
- [ ] No real mobile device serials, IMEIs, model numbers, private LAN IPs, raw `dumpsys` outputs, or personal app lists
- [ ] No keystores, private keys, signing secrets, or tokens committed
- [ ] Zero external network calls or telemetry introduced
- [ ] Commit messages follow Conventional Commits (`<type>(<scope>): <summary>`)
