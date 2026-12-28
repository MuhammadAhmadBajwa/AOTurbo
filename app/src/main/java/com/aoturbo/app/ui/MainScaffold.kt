package com.aoturbo.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.ui.components.BottomNavigation
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.Meter
import com.aoturbo.app.ui.components.NavigationItem
import com.aoturbo.app.ui.components.SideNavigation
import com.aoturbo.app.ui.components.announceChanges
import com.aoturbo.app.ui.navigation.Tab
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space
import kotlinx.coroutines.delay

/** The three tabs with their navigation: at the bottom on phones, at the side where the window is wide or low. */
@Composable
fun MainScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    run: OptimizationRun,
    showsNavigation: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Tab) -> Unit
) {
    if (!showsNavigation) {
        val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        Box(modifier.fillMaxSize().windowInsetsPadding(insets)) { content(Tab.HOME) }
        return
    }
    val items = listOf(
        NavigationItem(R.drawable.ic_home, stringResource(R.string.nav_home), tab == Tab.HOME) { onTab(Tab.HOME) },
        NavigationItem(R.drawable.ic_apps, stringResource(R.string.nav_apps), tab == Tab.APPS) { onTab(Tab.APPS) },
        NavigationItem(R.drawable.ic_clean_up, stringResource(R.string.nav_clean_up), tab == Tab.CLEAN_UP) { onTab(Tab.CLEAN_UP) }
    )
    val body: @Composable (Modifier) -> Unit = {
        Column(it) {
            Box(Modifier.weight(1f)) { content(tab) }
            if (tab != Tab.HOME && run.isRunning) RunStrip(run) { onTab(Tab.HOME) }
        }
    }
    if (AOTurboTheme.window.hasRail) {
        Row(modifier.fillMaxSize().background(AOTurboTheme.colors.ground)) {
            SideNavigation(items)
            body(
                Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
            )
        }
    } else {
        Column(modifier.fillMaxSize().background(AOTurboTheme.colors.ground)) {
            body(Modifier.weight(1f))
            BottomNavigation(items)
        }
    }
}

/** Keeps a run in sight on the other tabs. A tap leads back to Home. */
@Composable
private fun RunStrip(run: OptimizationRun, onClick: () -> Unit) {
    val text = if (run.isCoolingDown) R.plurals.strip_cooling else R.plurals.strip_running
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        modifier = Modifier
            .padding(horizontal = Space.sm, vertical = Space.xs)
            .fillMaxWidth()
            .clip(Shapes.count)
            .background(AOTurboTheme.colors.tint)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = Sizes.touch)
            .padding(horizontal = Space.md, vertical = 10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                pluralStringResource(text, run.total, run.doneCount, run.total),
                style = AOTurboTheme.type.label,
                color = AOTurboTheme.colors.onTint
            )
            Meter(run.doneCount / run.total.coerceAtLeast(1).toFloat(), height = 6.dp)
        }
        LineIcon(R.drawable.ic_next, tint = AOTurboTheme.colors.onTint)
    }
}

/** One line that shows for a moment and goes by itself. Never the only place where something important is said. */
@Composable
fun BoxScope.MessageBar(text: String?, onGone: () -> Unit, bottomSpace: Dp) {
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(text) {
        if (text != null) {
            shown = text
            delay(MESSAGE_MS)
            onGone()
        }
    }
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = Space.lg, end = Space.lg, bottom = bottomSpace)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .clip(Shapes.pill)
                .background(AOTurboTheme.colors.ink)
                .heightIn(min = Sizes.touch)
                .padding(horizontal = Space.lg, vertical = Space.sm)
        ) {
            LineIcon(R.drawable.ic_check, tint = AOTurboTheme.colors.ground, modifier = Modifier.size(20.dp))
            Text(
                shown,
                style = AOTurboTheme.type.label,
                color = AOTurboTheme.colors.ground,
                modifier = Modifier.announceChanges()
            )
        }
    }
}

private const val MESSAGE_MS = 2_600L
