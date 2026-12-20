package com.aoturbo.app.core.security

/**
 * Universal protection heuristic for sensitive banking, wallet, payment, authenticator,
 * password manager, and device-security apps. Prevents accidental batch operations unless
 * the user explicitly disables the shield.
 */
object ProtectedAppPolicy {
    private val sensitivePackagePattern = Regex(
        pattern = "(^|\\.)(" +
            "bank|banking|wallet|pay|payment|payments|fintech|finance|credit|loan|raast|" +
            "auth|authenticator|otp|2fa|passkey|password|bitwarden|onepassword|1password|keepass|" +
            "knox|security|antivirus|protect|mdm|devicepolicy" +
            ")|\\b(bank|wallet|easypaisa|jazzcash|sadapay|nayapay|meezan|faysal|allied|hbl|ubl|mcb|alfalah|chase|paypal|venmo|revolut|wise|cashapp|gpay)\\b",
        option = RegexOption.IGNORE_CASE
    )

    private val broadSensitiveTokens = Regex(
        pattern = "bank|wallet|easypaisa|jazzcash|sadapay|nayapay|meezan|faysal|allied|alfalah|zindigi|raast|" +
            "paypal|revolut|authenticator|bitwarden|1password|keepass|knox|antivirus",
        option = RegexOption.IGNORE_CASE
    )

    fun isProtected(packageName: String, customProtected: Set<String> = emptySet()): Boolean {
        if (packageName in customProtected) return true
        return sensitivePackagePattern.containsMatchIn(packageName) ||
            broadSensitiveTokens.containsMatchIn(packageName)
    }
}
