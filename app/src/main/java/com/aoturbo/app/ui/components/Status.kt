package com.aoturbo.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.AOTurboWeights
import com.aoturbo.app.ui.theme.Shapes

/** The one word for a status. Never write a status word anywhere else. */
@get:StringRes
val AppStatus.label: Int
    get() = when (this) {
        AppStatus.OPTIMIZED -> R.string.status_optimized
        AppStatus.PARTIALLY_OPTIMIZED -> R.string.status_partial
        AppStatus.UNOPTIMIZED -> R.string.status_unoptimized
        AppStatus.PROTECTED -> R.string.status_protected
        AppStatus.MANAGED_BY_ANDROID -> R.string.status_system
        AppStatus.UNKNOWN -> R.string.status_unknown
    }

/**
 * The round mark of a status, the same on app icons and on counts: a check, a dash, an orange dot or a
 * lock. It always stands beside a word or an app that a screen reader names, so it is silent itself.
 *
 * @param edge the color around the mark, so that it stands out from the icon below it.
 */
@Composable
fun StatusMark(status: AppStatus, modifier: Modifier = Modifier, size: Dp = 21.dp, edge: Color? = null) {
    val colors = AOTurboTheme.colors
    val (fill, icon) = when (status) {
        AppStatus.OPTIMIZED -> colors.optimized to R.drawable.ic_check
        AppStatus.PARTIALLY_OPTIMIZED -> colors.partial to R.drawable.ic_partial
        AppStatus.UNOPTIMIZED -> colors.action to null
        AppStatus.PROTECTED -> colors.inkSoft to R.drawable.ic_lock
        AppStatus.MANAGED_BY_ANDROID, AppStatus.UNKNOWN -> return
    }
    val edgeWidth = if (edge == null) 0.dp else 3.dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size + edgeWidth * 2)
            .clip(Shapes.pill)
            .background(edge ?: Color.Transparent)
            .padding(edgeWidth)
            .clip(Shapes.pill)
            .background(fill)
    ) {
        if (icon != null) {
            Icon(painterResource(icon), null, tint = colors.ground, modifier = Modifier.size(size * 0.66f))
        }
    }
}

/** A check in a circle, in front of a sentence that says what went well. */
@Composable
fun DoneMark(modifier: Modifier = Modifier, size: Dp = 24.dp) =
    StatusMark(AppStatus.OPTIMIZED, modifier, size)

/** The status in words. Unoptimized is orange text, because there is something to do. */
@Composable
fun StatusText(status: AppStatus, modifier: Modifier = Modifier, text: String = stringResource(status.label)) {
    val colors = AOTurboTheme.colors
    val isWaiting = status == AppStatus.UNOPTIMIZED
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
    ) {
        if (status == AppStatus.PROTECTED) LineIcon(R.drawable.ic_lock, tint = colors.inkSoft, size = 15.dp)
        val style = AOTurboTheme.type.small
        Text(
            text = text,
            style = if (isWaiting) style.copy(fontWeight = AOTurboWeights.Label) else style,
            color = if (isWaiting) colors.onActionSoft else colors.inkSoft
        )
    }
}
