package com.aoturbo.app.domain.model

/** What ART reports about an app. The words for a person are in AppStatus. */
enum class CompileStatus(val sortOrder: Int) {
    VERIFY(0),
    QUICKEN(1),
    SPEED_PROFILE(2),
    SPEED(3),
    UNKNOWN(4),
    OTHER(5);

    companion object {
        fun fromRaw(raw: String): CompileStatus = when (raw.lowercase()) {
            "verify", "extract", "run-from-apk", "run-from-apk-fallback", "assume-verified" -> VERIFY
            "quicken", "space", "space-profile" -> QUICKEN
            "speed-profile" -> SPEED_PROFILE
            "speed", "everything", "everything-profile" -> SPEED
            "unknown", "" -> UNKNOWN
            else -> OTHER
        }
    }
}
