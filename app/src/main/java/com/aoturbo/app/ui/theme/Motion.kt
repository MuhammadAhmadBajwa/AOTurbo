package com.aoturbo.app.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/** Durations in milliseconds and the curves that go with them. */
object Motion {
    const val PRESS = 90
    const val SCREEN = 220
    const val PROGRESS = 600
    const val APPEAR = 550
    const val APPEAR_STEP = 28
    const val CHECK_STEP = 70
    const val ORBIT_TURN = 34_000
    const val SEARCH_TURN = 1_300

    val easeOut = CubicBezierEasing(0.3f, 0.9f, 0.3f, 1f)
    val overshoot = CubicBezierEasing(0.2f, 1.15f, 0.4f, 1f)
    val searching = CubicBezierEasing(0.5f, 0.15f, 0.5f, 0.85f)
}

/** False when the person turned animations off on the phone. Then everything changes at once. */
val LocalMotionEnabled = staticCompositionLocalOf { true }

@Composable
internal fun rememberMotionEnabled(): Boolean = remember { ValueAnimator.areAnimatorsEnabled() }
