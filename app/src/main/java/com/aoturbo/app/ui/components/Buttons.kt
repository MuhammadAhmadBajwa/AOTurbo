package com.aoturbo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Motion
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

/** Which button to use is decided by what it does, see docs/DESIGN_GUIDELINES.md, "Buttons". */
enum class ButtonKind {
    /** The next step. Orange, and at most one on a screen. */
    ACTION,

    /** The main button where nothing is waiting to be optimized or set up. */
    BRAND,

    /** A second choice that is still a full button. */
    QUIET,

    /** The same on the pale sky, where [QUIET] would look switched off. */
    CARD,

    /** The way out: skip, later, cancel. */
    TEXT,

    /** A small orange button inside a list row. */
    ROW_ACTION
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.BRAND,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    isBusy: Boolean = false,
    spokenText: String? = null
) {
    val colors = AOTurboTheme.colors
    val type = AOTurboTheme.type
    val isUsable = enabled && !isBusy
    val background = when {
        kind == ButtonKind.TEXT -> Color.Transparent
        !isUsable -> colors.cardStrong
        kind == ButtonKind.ACTION -> colors.action
        kind == ButtonKind.BRAND -> colors.brand
        kind == ButtonKind.QUIET -> colors.cardStrong
        kind == ButtonKind.CARD -> colors.card
        else -> colors.actionSoft
    }
    val foreground = when {
        !isUsable -> colors.inkSoft
        kind == ButtonKind.ACTION -> colors.onAction
        kind == ButtonKind.BRAND -> colors.onBrand
        kind == ButtonKind.TEXT -> colors.brand
        kind == ButtonKind.ROW_ACTION -> colors.onActionSoft
        else -> colors.ink
    }
    val minHeight = when (kind) {
        ButtonKind.ACTION -> Sizes.mainButton
        ButtonKind.TEXT, ButtonKind.ROW_ACTION -> Sizes.touch
        else -> Sizes.button
    }
    val style = when (kind) {
        ButtonKind.ACTION -> type.buttonLarge
        ButtonKind.ROW_ACTION -> type.label
        else -> type.button
    }
    val padding = if (kind == ButtonKind.ROW_ACTION) 12.dp else 22.dp

    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.98f else 1f, tween(Motion.PRESS), label = "press")

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(Shapes.pill)
            .background(background)
            .clickable(interaction, ripple(), enabled = isUsable, role = Role.Button, onClick = onClick)
            .then(if (spokenText == null) Modifier else Modifier.semantics { contentDescription = spokenText })
            .heightIn(min = minHeight)
            .padding(horizontal = padding, vertical = if (kind == ButtonKind.TEXT) 8.dp else 10.dp)
    ) {
        if (isBusy) {
            CircularProgressIndicator(color = foreground, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
        } else if (icon != null && !AOTurboTheme.window.hasHugeText) {
            LineIcon(icon, tint = foreground, size = 22.dp)
        }
        Text(text = text, style = style, color = foreground, textAlign = TextAlign.Center)
    }
}

/** An icon that can be pressed. [label] says what happens, for people who don't see the icon. */
@Composable
fun IconAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AOTurboTheme.colors.ink
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(Sizes.touch)
            .clip(Shapes.pill)
            .clickable(role = Role.Button, onClickLabel = null, onClick = onClick)
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = tint, modifier = Modifier.size(Sizes.icon))
    }
}

/** An icon next to words that already say it. Screen readers skip it. */
@Composable
fun LineIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    tint: Color = AOTurboTheme.colors.ink,
    size: Dp = Sizes.icon
) {
    Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** An icon on its pale tile, at the start of a card or a row. */
@Composable
fun IconTile(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    background: Color = AOTurboTheme.colors.tint,
    tint: Color = AOTurboTheme.colors.onTint
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(Sizes.iconTile)
            .clip(Shapes.iconTile)
            .background(background)
    ) {
        LineIcon(icon, tint = tint)
    }
}

/** Puts two buttons next to each other when there is room, for example on a phone held sideways. */
@Composable
fun ButtonRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
        content = content
    )
}
