package com.aoturbo.app.domain.model

/** Android's own background levels, by the code and the name that its commands use. */
enum class StandbyBucket(val code: Int, val cliName: String) {
    EXEMPTED(5, "exempted"),
    ACTIVE(10, "active"),
    WORKING_SET(20, "working_set"),
    FREQUENT(30, "frequent"),
    RARE(40, "rare"),
    RESTRICTED(45, "restricted"),
    NEVER(50, "never"),
    UNKNOWN(-1, "working_set");

    val isAwakeBucket: Boolean
        get() = this == ACTIVE || this == WORKING_SET

    companion object {
        fun fromRaw(raw: String): StandbyBucket {
            val clean = raw.trim().lowercase()
            clean.toIntOrNull()?.let { numeric ->
                return entries.firstOrNull { it.code == numeric } ?: UNKNOWN
            }
            return entries.firstOrNull { it.cliName == clean } ?: UNKNOWN
        }
    }
}

data class AppPowerInfo(
    val packageName: String,
    val uid: Int,
    val standbyBucket: StandbyBucket,
    val backgroundRunRestricted: Boolean,
    val backgroundDataBlocked: Boolean
)
