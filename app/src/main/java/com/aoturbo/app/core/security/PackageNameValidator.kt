package com.aoturbo.app.core.security

/**
 * Strict allowlist validator for Android package identifiers passed to local shell commands.
 * Prevents leading-hyphen flag injection (e.g. "-a") and all shell metacharacters.
 */
object PackageNameValidator {
    private val validPackageRegex = Regex("""^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$""")

    fun isValid(packageName: String): Boolean {
        if (packageName.length !in 3..255) return false
        return validPackageRegex.matches(packageName)
    }
}
