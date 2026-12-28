package com.aoturbo.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.AOTurboWeights
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes

/** Previews and screenshots put made-up icons here, so that they never show anyone's real apps. */
val LocalSampleIcons = staticCompositionLocalOf<((packageName: String) -> Painter?)?> { null }

/** An app's own icon, cut to AOTurbo's rounded square. Shows the first letter while there is none. */
@Composable
fun AppIcon(packageName: String, appName: String, modifier: Modifier = Modifier, size: Dp = Sizes.appIcon) {
    val shape = modifier.size(size).clip(Shapes.appIcon)
    val sampleIcons = LocalSampleIcons.current
    if (isSelfPackage(packageName)) {
        Image(painterResource(R.drawable.logo_tile), contentDescription = null, modifier = modifier.size(size))
        return
    }
    if (sampleIcons != null) {
        val sample = sampleIcons(packageName)
        if (sample != null) Image(sample, contentDescription = null, modifier = shape) else LetterIcon(appName, shape, size)
        return
    }

    val context = LocalContext.current.applicationContext
    val icon by produceState<ImageBitmap?>(AppIconLoader.cached(packageName), packageName) {
        value = AppIconLoader.load(context, packageName)
    }
    val loaded = icon
    if (loaded != null) Image(loaded, contentDescription = null, modifier = shape) else LetterIcon(appName, shape, size)
}

@Composable
private fun LetterIcon(appName: String, modifier: Modifier, size: Dp) {
    val colors = AOTurboTheme.colors
    Box(contentAlignment = Alignment.Center, modifier = modifier.background(colors.cardStrong)) {
        // The letter is a picture here, so it grows with the icon and not with the text size.
        val letterSize = with(LocalDensity.current) { (size * 0.46f).toSp() }
        Text(
            text = appName.trim().firstOrNull()?.uppercase() ?: "?",
            style = AOTurboTheme.type.bodyStrong.copy(
                fontSize = letterSize,
                lineHeight = letterSize,
                fontWeight = AOTurboWeights.Strong
            ),
            color = colors.ink,
            modifier = Modifier.decorative()
        )
    }
}

/** An app icon with the mark of its status at the corner. */
@Composable
fun AppIconWithStatus(
    packageName: String,
    appName: String,
    status: AppStatus?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    edge: androidx.compose.ui.graphics.Color = AOTurboTheme.colors.ground
) {
    Box(modifier.size(size)) {
        AppIcon(packageName, appName, Modifier.fillMaxSize(), size)
        if (status != null) {
            StatusMark(
                status = status,
                size = 20.dp,
                edge = edge,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = 8.dp)
            )
        }
    }
}

/** A few icons that overlap, with the number of the rest. */
@Composable
fun IconStack(apps: List<Pair<String, String>>, modifier: Modifier = Modifier, shown: Int = 3, showRest: Boolean = false) {
    if (apps.isEmpty()) return
    val colors = AOTurboTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((-9).dp),
        modifier = modifier.decorative()
    ) {
        apps.take(shown).forEach { (packageName, appName) ->
            Box(Modifier.clip(Shapes.appIcon).background(colors.card).padding(2.dp)) {
                AppIcon(packageName, appName, size = 28.dp)
            }
        }
        if (showRest && apps.size > shown) {
            Text(
                text = "+${apps.size - shown}",
                style = AOTurboTheme.type.small,
                color = colors.inkSoft,
                modifier = Modifier.padding(start = 16.dp)
            )
        }
    }
}
