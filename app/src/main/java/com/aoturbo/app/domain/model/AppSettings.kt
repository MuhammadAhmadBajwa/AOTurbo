package com.aoturbo.app.domain.model

import com.aoturbo.app.domain.setup.PhoneMaker

enum class ThemeChoice { SAME_AS_PHONE, LIGHT, DARK }

/** Everything the person can choose, and what AOTurbo remembers between two starts. Stays on the phone. */
data class AppSettings(
    val compileMode: CompileMode = CompileMode.SPEED,
    val includeSecondaryDex: Boolean = true,
    val protectSensitiveApps: Boolean = true,
    val theme: ThemeChoice = ThemeChoice.SAME_AS_PHONE,
    val pinnedApps: Set<String> = emptySet(),
    val protectedApps: Set<String> = emptySet(),
    /** Null until the person picks one. Then the phone itself decides. */
    val phoneMaker: PhoneMaker? = null,
    /** True once the phone accepted AOTurbo's key, so the next visit needs no code. */
    val isPaired: Boolean = false,
    val lastCheck: LastCheck? = null
)

/** What the last check found. Only the time and one number are kept, never a list of apps. */
data class LastCheck(val timeMs: Long, val optimizedCount: Int)
