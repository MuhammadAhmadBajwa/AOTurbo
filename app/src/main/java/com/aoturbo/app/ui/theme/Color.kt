package com.aoturbo.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * AOTurbo's colors by what they mean, not by what they look like. The rules for using them are in
 * docs/DESIGN_GUIDELINES.md, "Color". Two of them matter most:
 *
 * - [action] (orange) always means "what to do next". It is never decoration.
 * - A status is never told by color alone. There is always a word or a mark beside it.
 */
@Immutable
data class AOTurboColors(
    /** The top of every screen. It fades into [ground]. */
    val sky: Color,
    val ground: Color,
    val card: Color,
    /** Tracks, quiet buttons and everything that lies on a card. */
    val cardStrong: Color,
    val ink: Color,
    val inkSoft: Color,
    val line: Color,
    /** Edges of switches, check boxes and text fields. */
    val control: Color,
    val brand: Color,
    val onBrand: Color,
    /** Behind icons and the selected tab. */
    val tint: Color,
    val onTint: Color,
    val action: Color,
    val onAction: Color,
    /** Orange that is dark enough for thin lines and focus rings. */
    val actionEdge: Color,
    val actionSoft: Color,
    val onActionSoft: Color,
    val optimized: Color,
    val partial: Color,
    /** Red is only for heat and for things that failed. */
    val heat: Color,
    val heatSoft: Color,
    /** The two circles behind the apps on Home. */
    val orbitFill: Color,
    val orbitLine: Color,
    /** Over the screen while a sheet is open. */
    val scrim: Color
)

val LightAOTurboColors = AOTurboColors(
    sky = Color(0xFFC3EDE7),
    ground = Color(0xFFEDF4F3),
    card = Color(0xFFFFFFFF),
    cardStrong = Color(0xFFDBE8E6),
    ink = Color(0xFF0B1F24),
    inkSoft = Color(0xFF465A5F),
    line = Color(0xFFD9E5E4),
    control = Color(0xFF6E8286),
    brand = Color(0xFF0B5C68),
    onBrand = Color(0xFFFFFFFF),
    tint = Color(0xFFC5ECE7),
    onTint = Color(0xFF07343C),
    action = Color(0xFFFF7A1F),
    onAction = Color(0xFF231003),
    actionEdge = Color(0xFFD65A00),
    actionSoft = Color(0xFFFFE6D3),
    onActionSoft = Color(0xFFA24100),
    optimized = Color(0xFF0B7A78),
    partial = Color(0xFF4C8B90),
    heat = Color(0xFFC22D2A),
    heatSoft = Color(0xFFFCE5E2),
    orbitFill = Color(0x57FFFFFF),
    orbitLine = Color(0x1F0B4A54),
    scrim = Color(0x8F030E11)
)

val DarkAOTurboColors = AOTurboColors(
    sky = Color(0xFF0E4650),
    ground = Color(0xFF081214),
    card = Color(0xFF142528),
    cardStrong = Color(0xFF21373B),
    ink = Color(0xFFE8F1F1),
    inkSoft = Color(0xFFA5B9BC),
    line = Color(0xFF24393D),
    control = Color(0xFF7C9397),
    brand = Color(0xFF7FD3DA),
    onBrand = Color(0xFF04252B),
    tint = Color(0xFF17505A),
    onTint = Color(0xFFC9F3EE),
    action = Color(0xFFFF8A3A),
    onAction = Color(0xFF231003),
    actionEdge = Color(0xFFFF8A3A),
    actionSoft = Color(0xFF3E2413),
    onActionSoft = Color(0xFFFFB381),
    optimized = Color(0xFF5FD0C5),
    partial = Color(0xFF4F9296),
    heat = Color(0xFFFF8E85),
    heatSoft = Color(0xFF421B1A),
    orbitFill = Color(0x0BFFFFFF),
    orbitLine = Color(0x1AFFFFFF),
    scrim = Color(0x8F030E11)
)

/** Android's own screens in the setup pictures. Plain on purpose, so nobody takes them for AOTurbo's. */
@Immutable
data class SystemPictureColors(val paper: Color, val ink: Color, val inkSoft: Color, val switchOn: Color, val switchOff: Color)

val LightSystemPictureColors = SystemPictureColors(
    paper = Color(0xFFFFFFFF),
    ink = Color(0xFF1C1F20),
    inkSoft = Color(0xFF5B6163),
    switchOn = Color(0xFF3A6FD8),
    switchOff = Color(0xFFC4C9CA)
)

val DarkSystemPictureColors = SystemPictureColors(
    paper = Color(0xFF22292C),
    ink = Color(0xFFE4E7E8),
    inkSoft = Color(0xFFA9B0B3),
    switchOn = Color(0xFF3A6FD8),
    switchOff = Color(0xFF5B6163)
)
