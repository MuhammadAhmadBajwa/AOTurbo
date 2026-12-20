package com.aoturbo.app.domain.model

enum class CompileStatus(val displayLabel: String, val sortOrder: Int) {
    VERIFY("verify", 0),
    QUICKEN("quicken", 1),
    SPEED_PROFILE("speed-profile", 2),
    SPEED("speed", 3),
    UNKNOWN("unknown", 4),
    OTHER("other", 5);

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
