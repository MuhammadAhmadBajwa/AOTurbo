package com.aoturbo.app.domain.model

enum class StandbyBucket(
    val code: Int,
    val cliName: String,
    val friendlyLabel: String,
    val description: String
) {
    EXEMPTED(5, "exempted", "Exempt", "System-exempted from battery restrictions"),
    ACTIVE(10, "active", "Active", "Full background access; highest battery use"),
    WORKING_SET(20, "working_set", "Standard", "Balanced everyday background sync"),
    FREQUENT(30, "frequent", "Frequent", "Moderately limited background jobs"),
    RARE(40, "rare", "Sleeping", "Strict background limits; wakes rarely"),
    RESTRICTED(45, "restricted", "Deep sleep", "Heaviest idle savings; runs only when opened"),
    NEVER(50, "never", "Unused", "Never launched; completely paused"),
    UNKNOWN(-1, "working_set", "Unknown", "Status not reported");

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
