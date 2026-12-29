package com.aoturbo.app.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.components.AppIcon
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.StatusMark
import com.aoturbo.app.ui.components.decorative
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.LocalMotionEnabled
import com.aoturbo.app.ui.theme.Motion
import com.aoturbo.app.ui.theme.Shapes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** What stands in the middle of the apps. */
sealed interface OrbitCenter {
    data object Logo : OrbitCenter
    data class App(val packageName: String, val appName: String) : OrbitCenter
    data object Hot : OrbitCenter
    data object Problem : OrbitCenter
}

/** The ring around the middle. */
sealed interface OrbitRing {
    data object None : OrbitRing

    /** A short arc that goes round while AOTurbo waits for an answer. */
    data object Searching : OrbitRing
    data class Progress(val fraction: Float, val isPaused: Boolean = false) : OrbitRing

    /** Full and teal, with a badge. */
    data object Complete : OrbitRing
}

/**
 * The person's own apps around the logo. The picture says nothing that the words below it don't say,
 * so screen readers skip it. Movement means that the app is working. When nothing works, nothing moves.
 */
@Composable
fun AppOrbit(
    apps: List<OrbitApp?>,
    modifier: Modifier = Modifier,
    center: OrbitCenter = OrbitCenter.Logo,
    ring: OrbitRing = OrbitRing.None,
    isTurning: Boolean = false,
    isDimmed: Boolean = false,
    scale: Float = AOTurboTheme.window.orbitScale
) {
    val seats = remember(apps.size) { OrbitLayout.seats(apps.size) }
    val turn = rememberTurn(isTurning && LocalMotionEnabled.current)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height((OrbitLayout.HEIGHT * scale).dp)
            .decorative()
    ) {
        SkyCircles(scale)
        apps.forEachIndexed { index, app ->
            if (app != null) {
                val seat = seats[index]
                key(app.packageName) {
                    OrbitIcon(app, seat, index, scale, isDimmed) {
                        // Only the inner circle turns. The icons stay upright, because only their place moves.
                        if (seat.radius == OrbitLayout.INNER_RADIUS) turn.value else 0f
                    }
                }
            }
        }
        OrbitMiddle(center, ring, scale)
    }
}

@Composable
private fun rememberTurn(isTurning: Boolean): Animatable<Float, *> {
    val turn = remember { Animatable(0f) }
    LaunchedEffect(isTurning) {
        if (isTurning) {
            while (true) {
                turn.animateTo(turn.value + 360f, tween(Motion.ORBIT_TURN, easing = LinearEasing))
                turn.snapTo(turn.value % 360f)
            }
        } else if (turn.value != 0f) {
            val nearestRest = (turn.value / 60f).roundToInt() * 60f
            turn.animateTo(nearestRest, tween(900, easing = Motion.easeOut))
        }
    }
    return turn
}

/** The two circles the apps sit on. They fade out at the top and bottom, so the picture has no edge. */
@Composable
private fun BoxScope.SkyCircles(scale: Float) {
    val colors = AOTurboTheme.colors
    Canvas(Modifier.fillMaxSize()) {
        fun fading(color: Color) = Brush.verticalGradient(
            0f to color.copy(alpha = 0f),
            0.22f to color,
            0.80f to color,
            1f to color.copy(alpha = 0f)
        )
        for (radius in listOf(OrbitLayout.OUTER_RADIUS, OrbitLayout.INNER_RADIUS)) {
            val r = (radius * scale).dp.toPx()
            drawCircle(fading(colors.orbitFill), r)
            drawCircle(fading(colors.orbitLine), r, style = Stroke(1.5.dp.toPx()))
        }
    }
}

@Composable
private fun OrbitIcon(app: OrbitApp, seat: Seat, index: Int, scale: Float, isDimmed: Boolean, turn: () -> Float) {
    val appear = rememberAppear(delayMs = index * Motion.APPEAR_STEP, durationMs = Motion.APPEAR)
    val size = (seat.iconSize * scale).dp
    Box(
        Modifier
            .offset {
                val x = seat.x(turn()) * scale
                val y = seat.y(turn()) * scale
                IntOffset(x.dp.roundToPx(), y.dp.roundToPx())
            }
            .graphicsLayer {
                val grown = 0.3f + 0.7f * appear.value
                scaleX = grown
                scaleY = grown
                alpha = appear.value.coerceIn(0f, 1f) * if (isDimmed) 0.62f else 1f
            }
            .size(size)
    ) {
        AppIcon(
            app.packageName,
            app.appName,
            size = size,
            modifier = Modifier.shadow(if (isDimmed) 0.dp else 6.dp, Shapes.appIcon, clip = false)
        )
        if (app.mark != null) {
            val mark = rememberAppear(delayMs = 500 + index * Motion.CHECK_STEP, durationMs = 350)
            StatusMark(
                status = app.mark,
                size = 21.dp * scale.coerceAtMost(1f),
                edge = AOTurboTheme.colors.card,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 7.dp, y = 7.dp)
                    .graphicsLayer {
                        scaleX = mark.value
                        scaleY = mark.value
                    }
            )
        }
    }
}

/** Grows from 0 to 1 once, when the thing first shows. Is 1 at once when animations are off. */
@Composable
private fun rememberAppear(delayMs: Int, durationMs: Int): Animatable<Float, *> {
    val isMoving = LocalMotionEnabled.current
    val appear = remember { Animatable(if (isMoving) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (isMoving) {
            delay(delayMs.toLong())
            appear.animateTo(1f, tween(durationMs, easing = Motion.overshoot))
        }
    }
    return appear
}

@Composable
private fun OrbitMiddle(center: OrbitCenter, ring: OrbitRing, scale: Float) {
    val colors = AOTurboTheme.colors
    val logo = (OrbitLayout.LOGO * scale).dp
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size((OrbitLayout.DISC * scale).dp)) {
        if (ring == OrbitRing.Complete) FinishWave()
        Box(
            Modifier
                .fillMaxSize()
                .shadow(8.dp, Shapes.pill, clip = false)
                .background(colors.card, Shapes.pill)
        )
        Ring(ring, scale)
        when (center) {
            OrbitCenter.Logo -> Image(painterResource(R.drawable.logo_tile), null, Modifier.size(logo))
            OrbitCenter.Hot -> Signal(R.drawable.ic_temperature, logo)
            OrbitCenter.Problem -> Signal(R.drawable.ic_alert, logo)
            is OrbitCenter.App -> key(center.packageName) {
                val appear = rememberAppear(delayMs = 0, durationMs = 320)
                AppIcon(
                    center.packageName,
                    center.appName,
                    size = logo,
                    modifier = Modifier.graphicsLayer {
                        val grown = 0.6f + 0.4f * appear.value
                        scaleX = grown
                        scaleY = grown
                    }
                )
            }
        }
        if (ring == OrbitRing.Complete) {
            FinishBadge(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size((42 * scale).dp)
            )
        }
    }
}

@Composable
private fun Signal(icon: Int, size: Dp) {
    val colors = AOTurboTheme.colors
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size).clip(Shapes.pill).background(colors.heatSoft)) {
        LineIcon(icon, tint = colors.heat, size = size / 2)
    }
}

@Composable
private fun BoxScope.Ring(ring: OrbitRing, scale: Float) {
    if (ring == OrbitRing.None) return
    val colors = AOTurboTheme.colors
    val target = when (ring) {
        is OrbitRing.Progress -> ring.fraction.coerceIn(0.002f, 1f)
        OrbitRing.Searching -> 0.22f
        else -> 1f
    }
    val shown by animateFloatAsState(target, tween(Motion.PROGRESS, easing = Motion.easeOut), label = "progress")
    val start = if (ring == OrbitRing.Searching) searchingAngle() else -90f
    val color = when {
        ring == OrbitRing.Complete -> colors.optimized
        ring is OrbitRing.Progress && ring.isPaused -> colors.action.copy(alpha = 0.45f)
        else -> colors.action
    }
    Canvas(Modifier.fillMaxSize()) {
        val stroke = Stroke((8 * scale).dp.toPx(), cap = StrokeCap.Round)
        val radius = (47 * scale).dp.toPx()
        val topLeft = Offset(size.width / 2 - radius, size.height / 2 - radius)
        drawCircle(colors.cardStrong, radius, style = stroke)
        drawArc(color, start, 360f * shown, useCenter = false, topLeft, Size(radius * 2, radius * 2), style = stroke)
    }
}

@Composable
private fun searchingAngle(): Float {
    if (!LocalMotionEnabled.current) return -90f
    val angle by rememberInfiniteTransition(label = "searching").animateFloat(
        initialValue = -90f,
        targetValue = 270f,
        animationSpec = infiniteRepeatable(tween(Motion.SEARCH_TURN, easing = Motion.searching), RepeatMode.Restart),
        label = "angle"
    )
    return angle
}

/** One soft ring that runs outward when everything is done. */
@Composable
private fun FinishWave() {
    if (!LocalMotionEnabled.current) return
    val wave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(250)
        wave.animateTo(1f, tween(1_000, easing = Motion.easeOut))
    }
    val color = AOTurboTheme.colors.optimized
    Canvas(Modifier.fillMaxSize()) {
        if (wave.value > 0f && wave.value < 1f) {
            drawCircle(
                color.copy(alpha = 0.6f * (1f - wave.value)),
                radius = size.minDimension / 2 * (1f + 0.8f * wave.value),
                style = Stroke(3.dp.toPx())
            )
        }
    }
}

@Composable
private fun FinishBadge(modifier: Modifier) {
    val colors = AOTurboTheme.colors
    val appear = rememberAppear(delayMs = 350, durationMs = 500)
    Canvas(
        modifier.graphicsLayer {
            scaleX = appear.value
            scaleY = appear.value
        }
    ) {
        val unit = size.width / 60f
        val seal = Path().apply {
            for (step in 0..72) {
                val angle = step / 72f * 2 * PI.toFloat()
                val radius = 27f + 2.2f * cos(9 * angle)
                val x = (30f + radius * sin(angle)) * unit
                val y = (30f - radius * cos(angle)) * unit
                if (step == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val check = Path().apply {
            moveTo(20.5f * unit, 30.8f * unit)
            lineTo(27.1f * unit, 37.4f * unit)
            lineTo(39.9f * unit, 23.8f * unit)
        }
        drawPath(seal, colors.optimized)
        drawPath(check, colors.card, style = Stroke(5f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
