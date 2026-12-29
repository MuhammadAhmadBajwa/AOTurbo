package com.aoturbo.app.domain.model

/** How much of an app is compiled. The flag is what Android's compile command takes. */
enum class CompileMode(val flag: String) {
    SPEED("speed"),
    SPEED_PROFILE("speed-profile")
}
