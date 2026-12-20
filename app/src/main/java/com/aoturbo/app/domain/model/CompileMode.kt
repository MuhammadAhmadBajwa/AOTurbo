package com.aoturbo.app.domain.model

enum class CompileMode(val flag: String, val label: String) {
    SPEED("speed", "Full AOT (speed)"),
    SPEED_PROFILE("speed-profile", "Profile (speed-profile)")
}
