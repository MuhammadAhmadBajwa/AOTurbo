package com.aoturbo.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Distances. If none of these fits, the layout is probably the thing to change. */
object Space {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object Sizes {
    /** Nothing that can be pressed is smaller than this. */
    val touch = 48.dp
    val button = 56.dp
    val mainButton = 60.dp
    val row = 72.dp
    val settingRow = 60.dp
    val icon = 24.dp
    val iconTile = 40.dp
    val appIcon = 44.dp

    /** Text is hard to read in longer lines. */
    val textMaxWidth = 560.dp
}

/** Round and generous. Rows in one list share a shape: large corners outside, small ones between. */
object Shapes {
    val pill = CircleShape
    val card = RoundedCornerShape(26.dp)
    val count = RoundedCornerShape(24.dp)
    val iconTile = RoundedCornerShape(14.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val field = RoundedCornerShape(18.dp)
    val appIcon = RoundedCornerShape(percent = 29)

    private val rowOuter = 26.dp
    private val rowInner = 9.dp

    fun listRow(index: Int, count: Int): RoundedCornerShape {
        val top = if (index == 0) rowOuter else rowInner
        val bottom = if (index == count - 1) rowOuter else rowInner
        return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    }
}
