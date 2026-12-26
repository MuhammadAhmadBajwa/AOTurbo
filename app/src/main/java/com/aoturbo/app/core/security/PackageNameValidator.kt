package com.aoturbo.app.core.security

/**
 * Strict allowlist validator for Android package identifiers passed to local shell commands.
 * Prevents leading-hyphen flag injection (e.g. "-a") and all shell metacharacters.
 */
object PackageNameValidator {
    private val validPackageRegex = Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$""")

    // Standard Android per-user application ID range (Process.FIRST_APPLICATION_UID..LAST_APPLICATION_UID)
    private const val PER_USER_RANGE = 100_000
    private const val FIRST_APP_UID = 10_000
    private const val LAST_APP_UID = 19_999

    fun isValid(packageName: String): Boolean {
        if (packageName.length !in 3..255) return false
        return validPackageRegex.matches(packageName)
    }

    /**
     * Verifies a UID belongs to a normal user application (and not a system/root/shell UID),
     * including secondary users and Android Work Profiles (where system UID is e.g. 1001000).
     */
    fun isUserApplicationUid(uid: Int): Boolean {
        if (uid < FIRST_APP_UID) return false
        val appId = uid % PER_USER_RANGE
        return appId in FIRST_APP_UID..LAST_APP_UID
    }
}
