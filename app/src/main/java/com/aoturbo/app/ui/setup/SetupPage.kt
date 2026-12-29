package com.aoturbo.app.ui.setup

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.components.IconAction
import com.aoturbo.app.ui.components.LeadText
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.Notice
import com.aoturbo.app.ui.components.Wordmark
import com.aoturbo.app.ui.components.skyBackground
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

private val PAGE_MAX_WIDTH = 480.dp
private val SIDEWAYS_MAX_WIDTH = 900.dp

/** The number of a step, or [ALL_STEPS_DONE]. */
internal const val ALL_STEPS_DONE = 4

/**
 * One page of setup: a picture, a title, a few words, and one orange button at the same place on every page.
 * On a low screen the picture gives way first, unless [isPictureNeeded].
 */
@Composable
internal fun SetupPage(
    title: String,
    body: String,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    step: Int? = null,
    news: SetupNews? = null,
    picture: (@Composable ColumnScope.() -> Unit)? = null,
    isPictureNeeded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val window = AOTurboTheme.window
    val showsPicture = picture != null && (isPictureNeeded || !(window.isLow || window.hasHugeText || window.isShort))
    val head: @Composable ColumnScope.() -> Unit = {
        if (news != null) Notice(stringResource(news.text), Modifier.padding(bottom = Space.sm))
    }
    val words: @Composable ColumnScope.() -> Unit = {
        Text(
            title,
            style = AOTurboTheme.type.display,
            color = AOTurboTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        LeadText(body, Modifier.padding(top = Space.xs))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().skyBackground().windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        SetupTopBar(onBack, step, Modifier.widthIn(max = if (window.isShort) SIDEWAYS_MAX_WIDTH else PAGE_MAX_WIDTH + 48.dp))
        if (window.isShort) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.xxl),
                modifier = Modifier.weight(1f).widthIn(max = SIDEWAYS_MAX_WIDTH).padding(horizontal = 28.dp)
            ) {
                ScrollingColumn(Modifier.weight(1f)) {
                    head()
                    if (showsPicture) picture?.invoke(this) else words()
                }
                Column(Modifier.weight(1f)) {
                    ScrollingColumn(Modifier.weight(1f)) {
                        if (showsPicture) words()
                        content()
                    }
                    ActionArea(actions)
                }
            }
        } else {
            Column(Modifier.weight(1f).widthIn(max = PAGE_MAX_WIDTH + 40.dp).padding(horizontal = 20.dp)) {
                // The picture sits in the middle of the free space, the words right above the button.
                val arrangement = if (picture == null) Arrangement.Center else Arrangement.SpaceBetween
                ScrollingColumn(Modifier.weight(1f), arrangement) {
                    Column(Modifier.fillMaxWidth().padding(top = Space.xs)) { head() }
                    if (showsPicture) Column(Modifier.fillMaxWidth()) { picture?.invoke(this) }
                    Column(Modifier.fillMaxWidth().padding(vertical = Space.sm)) {
                        words()
                        content()
                    }
                }
                ActionArea(actions)
            }
        }
    }
}

/** Fills the space it gets, and scrolls when its content needs more. */
@Composable
private fun ScrollingColumn(
    modifier: Modifier,
    arrangement: Arrangement.Vertical = Arrangement.Center,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier) {
        Column(
            verticalArrangement = arrangement,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            content = content
        )
    }
}

@Composable
private fun ActionArea(content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Space.xxs),
        modifier = Modifier.fillMaxWidth().padding(top = Space.xs, bottom = Space.sm),
        content = content
    )
}

@Composable
private fun SetupTopBar(onBack: (() -> Unit)?, step: Int?, modifier: Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = Space.xs, end = Space.lg)
    ) {
        if (onBack != null) IconAction(R.drawable.ic_back, stringResource(R.string.action_back), onBack)
        else Wordmark(Modifier.padding(start = Space.sm))
        Spacer(Modifier.weight(1f))
        val window = AOTurboTheme.window
        // Next to the name there is no room for words on a small phone. The three full bars say it too.
        val hasRoom = onBack != null || !(window.isNarrow || window.hasLargeText)
        if (step != null) StepBar(step, showsText = hasRoom)
    }
}

@Composable
private fun StepBar(step: Int, showsText: Boolean) {
    val colors = AOTurboTheme.colors
    val isDone = step == ALL_STEPS_DONE
    val text = if (isDone) stringResource(R.string.setup_all_done) else stringResource(R.string.setup_step, step)
    val spoken = if (isDone) stringResource(R.string.cd_setup_all_done) else text
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }
    ) {
        for (number in 1..3) {
            val color = when {
                number < step -> colors.optimized
                number == step -> colors.action
                else -> colors.ink.copy(alpha = 0.18f)
            }
            Box(Modifier.size(width = 22.dp, height = 6.dp).clip(Shapes.pill).background(color))
        }
        if (showsText) {
            Text(text, style = AOTurboTheme.type.label, color = colors.inkSoft, modifier = Modifier.padding(start = 2.dp))
        }
    }
}

private val SetupNews.text: Int
    get() = when (this) {
        SetupNews.DEVELOPER_OPTIONS_ON -> R.string.step1_done
        SetupNews.WIFI_CONNECTED -> R.string.nowifi_done
        SetupNews.WIRELESS_DEBUGGING_ON -> R.string.step2_done
    }

/** One thing that some people need to know here, on a white card. */
@Composable
internal fun SetupTip(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int = R.drawable.ic_info) {
    val colors = AOTurboTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.field)
            .background(colors.card)
            .padding(horizontal = 14.dp, vertical = Space.sm)
    ) {
        LineIcon(icon, tint = colors.inkSoft, size = 20.dp)
        Text(text, style = AOTurboTheme.type.small, color = colors.ink)
    }
}

/** A quiet line with a choice at its end, like "Steps for Samsung. Change". */
@Composable
internal fun SetupChoice(text: String, action: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AOTurboTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.field)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = Sizes.touch)
    ) {
        Text(text, style = AOTurboTheme.type.small, color = colors.inkSoft, modifier = Modifier.weight(1f, fill = false))
        Text(
            action,
            style = AOTurboTheme.type.label.copy(textDecoration = TextDecoration.Underline),
            color = colors.ink
        )
    }
}
