package com.aoturbo.app.core.security

/**
 * Universal protection heuristic for sensitive banking, wallet, payment, authenticator,
 * password manager, and device-security apps. Evaluates both package name and human-readable
 * display name to catch obscure banking package IDs while minimizing false positives.
 */
object ProtectedAppPolicy {

    // Exact dot-delimited package segments (e.g. com.foo.bank.app, com.google.wallet)
    private val packageSegmentPattern = Regex(
        pattern = "(^|\\.)(" +
            "bank|banking|mbanking|ebanking|wallet|ewallet|pay|payment|payments|gpay|" +
            "fintech|finance|credit|loan|raast|remit|brokerage|" +
            "auth|authenticator|authy|otp|2fa|passkey|password|passwords|vault|" +
            "bitwarden|onepassword|1password|keepass|lastpass|dashlane|" +
            "knox|security|antivirus|protect|mdm|devicepolicy" +
            ")(\\.|$)",
        option = RegexOption.IGNORE_CASE
    )

    // Substring brand / domain tokens inside package names (carefully chosen to avoid false positives)
    private val packageBrandPattern = Regex(
        pattern = "bank|wallet|easypaisa|jazzcash|sadapay|nayapay|meezan|faysal|allied|" +
            "alfalah|zindigi|raast|askari|jsbank|habib|ubldigital|hblmobile|mcblive|bopdigital|" +
            "paypal|revolut|venmo|cashapp|chase|citibank|hsbc|barclays|monzo|n26|" +
            "authenticator|authy|bitwarden|1password|onepassword|keepass|knox|antivirus",
        option = RegexOption.IGNORE_CASE
    )

    // Word-boundary patterns on human-readable display names (avoids matching "Player" or "Display")
    private val displayNamePattern = Regex(
        pattern = "\\b(" +
            "bank|banking|banks|wallet|wallets|pay|payments|fintech|finance|credit union|" +
            "authenticator|authy|passkey|password|passwords|2fa|otp|totp|" +
            "bitwarden|1password|keepass|lastpass|dashlane|duo mobile|" +
            "knox|secure folder|antivirus|mobile security|" +
            "easypaisa|jazzcash|sadapay|nayapay|meezan|faysal|allied|alfalah|zindigi|raast|" +
            "hbl|ubl|mcb|bop|bank of punjab|askari|habib|" +
            "paypal|revolut|wise|venmo|cash app|chase|citibank|hsbc|barclays|monzo|gpay" +
            ")\\b",
        option = RegexOption.IGNORE_CASE
    )

    fun isProtected(
        packageName: String,
        appName: String = "",
        customProtected: Set<String> = emptySet()
    ): Boolean {
        if (packageName in customProtected) return true
        if (packageSegmentPattern.containsMatchIn(packageName)) return true
        if (packageBrandPattern.containsMatchIn(packageName)) return true
        if (appName.isNotBlank() && displayNamePattern.containsMatchIn(appName)) return true
        return false
    }
}
