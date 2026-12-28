package com.aoturbo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.AOTurboWeights
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

/** The pale sky at the top of every screen, which fades into the ground. */
@Composable
fun Modifier.skyBackground(): Modifier {
    val colors = AOTurboTheme.colors
    return drawBehind {
        val end = minOf(size.height * 0.46f, 380.dp.toPx())
        drawRect(colors.ground)
        drawRect(Brush.verticalGradient(listOf(colors.sky, colors.ground), startY = 0f, endY = end))
    }
}

/** Keeps the clock and the battery readable while a list scrolls below them. */
@Composable
fun StatusBarShade(modifier: Modifier = Modifier) {
    val sky = AOTurboTheme.colors.sky
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(Brush.verticalGradient(0.55f to sky, 1f to sky.copy(alpha = 0f)))
    )
}

@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    val name = stringResource(R.string.app_name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = name }
    ) {
        Image(painterResource(R.drawable.logo_tile), contentDescription = null, modifier = Modifier.size(26.dp))
        Icon(
            painterResource(R.drawable.wordmark),
            contentDescription = null,
            tint = AOTurboTheme.colors.ink,
            modifier = Modifier.size(width = 95.dp, height = 14.4.dp)
        )
    }
}

enum class ChipState { CONNECTED, CONNECTING, NOT_CONNECTED }

/** Says whether AOTurbo is connected, in the same place on every tab. While it is, a tap leads to Disconnect. */
@Composable
fun ConnectionChip(state: ChipState, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = AOTurboTheme.colors
    val window = AOTurboTheme.window
    val isConnected = state == ChipState.CONNECTED
    val label = stringResource(
        when (state) {
            ChipState.CONNECTED -> R.string.chip_connected
            ChipState.CONNECTING -> R.string.chip_connecting
            ChipState.NOT_CONNECTED -> R.string.chip_not_connected
        }
    )
    val spoken = if (isConnected) stringResource(R.string.cd_chip_connected) else label
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = Sizes.touch)
            .clip(Shapes.pill)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            modifier = Modifier
                .clip(Shapes.pill)
                .background(colors.card)
                .heightIn(min = 36.dp)
                .padding(horizontal = 13.dp)
        ) {
            Box(Modifier.size(9.dp).clip(Shapes.pill).background(if (isConnected) colors.optimized else colors.actionEdge))
            // On small phones and with large text the dot is enough. Screen readers still say the words.
            if (!window.isNarrow && !window.hasLargeText) {
                Text(
                    label,
                    style = AOTurboTheme.type.small.copy(fontWeight = AOTurboWeights.Label),
                    color = colors.ink,
                    modifier = Modifier.decorative()
                )
            }
        }
    }
}

/** The bar on Home: name, connection, settings. */
@Composable
fun HomeTopBar(chip: ChipState?, onChipClick: (() -> Unit)?, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp)) {
        Wordmark()
        Spacer(Modifier.weight(1f))
        if (chip != null) ConnectionChip(chip, onChipClick)
        IconAction(R.drawable.ic_settings, stringResource(R.string.action_settings), onSettings)
    }
}

/** The title of a tab, with what belongs to the whole tab at the end. */
@Composable
fun TabHeader(title: String, modifier: Modifier = Modifier, end: @Composable () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xxs),
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.button)
    ) {
        Text(
            title,
            style = AOTurboTheme.type.title,
            color = AOTurboTheme.colors.ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        end()
    }
}

/** The bar of a page that was opened from another screen. */
@Composable
fun PageHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, end: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().heightIn(min = 60.dp)) {
        IconAction(R.drawable.ic_back, stringResource(R.string.action_back), onBack)
        Text(
            title,
            style = AOTurboTheme.type.pageTitle,
            color = AOTurboTheme.colors.ink,
            modifier = Modifier.weight(1f).padding(start = Space.xxs).semantics { heading() }
        )
        end()
    }
}

data class NavigationItem(@DrawableRes val icon: Int, val label: String, val isSelected: Boolean, val onClick: () -> Unit)

/** The three tabs, at the bottom of a phone. */
@Composable
fun BottomNavigation(items: List<NavigationItem>, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.xxs),
        modifier = modifier
            .fillMaxWidth()
            .background(AOTurboTheme.colors.card)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 14.dp)
            .padding(top = 6.dp, bottom = 4.dp)
            .selectableGroup()
    ) {
        items.forEach { NavigationButton(it, Modifier.weight(1f)) }
    }
}

/** The same tabs at the side, for tablets, unfolded phones and phones held sideways. */
@Composable
fun SideNavigation(items: List<NavigationItem>, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
        modifier = modifier
            .fillMaxHeight()
            .background(AOTurboTheme.colors.card)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .width(88.dp)
            .padding(horizontal = Space.xs)
            .selectableGroup()
    ) {
        items.forEach { NavigationButton(it, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun NavigationButton(item: NavigationItem, modifier: Modifier) {
    val colors = AOTurboTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        modifier = modifier
            .clip(Shapes.iconTile)
            .selectable(item.isSelected, role = Role.Tab, onClick = item.onClick)
            .heightIn(min = Sizes.button)
            .padding(vertical = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 60.dp, height = 32.dp)
                .clip(Shapes.pill)
                .background(if (item.isSelected) colors.tint else Color.Transparent)
        ) {
            LineIcon(item.icon, tint = if (item.isSelected) colors.onTint else colors.inkSoft)
        }
        // Tab names grow only so far. They have to stay on one line, or they push the page away.
        val size = AOTurboTheme.type.small.fontSize * (1.4f / AOTurboTheme.window.fontScale).coerceAtMost(1f)
        Text(
            item.label,
            style = AOTurboTheme.type.small.copy(fontWeight = AOTurboWeights.Label, fontSize = size, lineHeight = size * 1.2f),
            maxLines = 1,
            color = if (item.isSelected) colors.ink else colors.inkSoft,
            textAlign = TextAlign.Center
        )
    }
}

/** The part of a page that stays at the bottom and holds its main button. */
@Composable
fun BottomActionBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AOTurboTheme.window.gutter)
            .padding(top = 10.dp, bottom = 12.dp)
    ) {
        Box(Modifier.widthIn(max = 640.dp)) { content() }
    }
}
