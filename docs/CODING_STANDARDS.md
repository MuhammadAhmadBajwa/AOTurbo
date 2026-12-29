# AOTurbo Coding Standards & Engineering Guidelines

Consistent code style, strong architecture boundaries, and privacy-first discipline keep AOTurbo maintainable and trustworthy for all users.

---

## 1. Kotlin Style & Formatting

- Follow the official Kotlin coding conventions (`kotlin.code.style=official` in `gradle.properties`) and `.editorconfig`:
  - 4-space indentation for Kotlin, Java, XML; 2-space indentation for YAML and JSON.
  - LF line endings, UTF-8 encoding, trailing newline at EOF, max line length 120 chars.
- Prefer `val` over `var` and immutable data structures (`List`, `Set`, `data class`) across state and domain models.
- Avoid `!!` (non-null assertion) in production code unless guarded immediately prior and clearly justified; prefer safe calls (`?.`), `requireNotNull`, or early returns.
- Keep functions small and cohesive. Avoid God-classes or deeply nested blocks.
- Avoid wildcard imports (`import foo.*`) except when standard in Compose/Gradle DSLs where needed.

---

## 2. Jetpack Compose & UI Guidelines

- **Unidirectional Data Flow (UDF):** screens observe an immutable state via `collectAsStateWithLifecycle()` and send actions to the view model of their area. State that outlives a screen (the connection, the app list, a run) belongs to `data/`, not to a view model.
- **Stateless Composables:** Screens take a state and a class of callbacks (`HomeActions`, `AppsActions`), components take explicit parameters. Only `AOTurboRoot` knows view models.
- **Decisions are plain Kotlin:** Where to go next (`NavState`, `SetupFlow`), what a screen says (`HomeHero`) and what may happen to an app (`AppRules`) are pure functions with unit tests, not `if`s in a composable.
- **Design system:** Follow [DESIGN_GUIDELINES.md](DESIGN_GUIDELINES.md). Colors, text styles and distances come from `AOTurboTheme`, `Space`, `Sizes` and `Shapes`.
- **Material 3 & Accessibility:**
  - Always provide `contentDescription` (backed by `strings.xml`) for interactive `Icon` and `IconButton` elements.
  - Support both dark and light themes via `AOTurboTheme.colors`; no hardcoded colors outside `ui/theme/Color.kt`.
  - Every screen gets a preview with `@ScreenPreviews` and made-up data from `SampleData`.
- **Performance:** Use stable keys in `LazyColumn` (`key = { it.packageName }`) and avoid allocating heavy objects or regexes inside composable bodies.

---

## 3. Coroutines & Concurrency

- Use structured concurrency (`viewModelScope`, `withContext(Dispatchers.IO)`). Never use `GlobalScope`.
- Serialize ADB shell operations via `Mutex` (`shellMutex` in `LocalAdbManager`) to prevent interleaved socket streams.
- Respect cooperative cancellation: check `currentCoroutineContext().isActive` or `ensureActive()` inside long-running loops (such as batch compilation), and never swallow `CancellationException`.

---

## 4. Security, Privacy & Shell Safety

- **Zero External Network Calls:** Do not add analytics, crash reporting, remote config, update-check HTTP calls, or ad SDKs.
- **Shell Injection Prevention:** Every argument passed to `adbClient.runShell(...)` must come from fixed literals or pass strict allowlist validation (e.g., `PACKAGE_NAME_REGEX`).
- **Sensitive App Protection:** Keep `ProtectedAppPolicy` generic and international — never add a contributor's personal private package list or user-identifying comments.
- **No Leaked Info:** Never log or commit personal paths, device serials, IMEIs, real LAN IPs, pairing codes, or private keys.

---

## 5. Testing Standards

- **Unit Tests (`app/src/test/java/com/aoturbo/app/`):**
  - Mirror the exact package structure of `app/src/main/java/com/aoturbo/app/`.
  - Name test classes `<ClassName>Test.kt` and use clear, descriptive test method names.
  - Test happy paths, empty/malformed inputs, boundary conditions, and error paths.
  - Use synthetic package names (`com.example.*`, `com.acme.*`) and synthetic test data only.
- **Zero Test Weakening:** Never skip, delete, or weaken existing assertions to force a green build. Fix the underlying bug or update expectations intentionally with justification.

---

## 6. Dependencies & Build Hygiene

- Declare every plugin and library version in `gradle/libs.versions.toml`.
- Keep dependencies minimal — AOTurbo is a lightweight utility app. Justify any new dependency in the PR description (size impact, license compatibility with Apache-2.0, maintenance status).
- Verify ProGuard/R8 rules (`app/proguard-rules.pro`) whenever adding libraries that use reflection or JNI.
