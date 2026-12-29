package com.aoturbo.app.domain.model

/**
 * What a person is told about an app. One app has exactly one status, and every screen
 * uses the same word for it (see docs/DESIGN_GUIDELINES.md, "Words").
 */
enum class AppStatus {
    /** Installed or updated, and not compiled yet. Opens slower. */
    UNOPTIMIZED,

    /** Android compiled only the parts that are used most. */
    PARTIALLY_OPTIMIZED,

    /** The whole app is compiled. */
    OPTIMIZED,

    /** AOTurbo leaves this app alone: a banking or security app, or one the person protected. */
    PROTECTED,

    /** Part of Android, which looks after it. */
    MANAGED_BY_ANDROID,

    /** Android did not report a status that AOTurbo knows. */
    UNKNOWN
}
