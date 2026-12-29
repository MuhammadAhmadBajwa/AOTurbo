package com.aoturbo.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

/** A white card. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(Space.md),
    spacing: Dp = Space.sm,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(AOTurboTheme.colors.card)
            .padding(padding),
        content = content
    )
}

/** Setting rows that belong together, on one card with thin lines between them. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, vararg rows: (@Composable () -> Unit)?) {
    val shown = rows.filterNotNull()
    if (shown.isEmpty()) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(AOTurboTheme.colors.card)
    ) {
        shown.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = AOTurboTheme.colors.line)
            row()
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AOTurboTheme.type.label,
        color = AOTurboTheme.colors.inkSoft,
        modifier = modifier
            .padding(start = 6.dp, end = 6.dp, top = 22.dp, bottom = 8.dp)
            .semantics { heading() }
    )
}

@Composable
fun RowTexts(title: String, body: String?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, style = AOTurboTheme.type.bodyStrong, color = AOTurboTheme.colors.ink)
        if (!body.isNullOrEmpty()) {
            Text(body, style = AOTurboTheme.type.small, color = AOTurboTheme.colors.inkSoft)
        }
    }
}

private val rowPadding = PaddingValues(horizontal = Space.md, vertical = 10.dp)

@Composable
private fun RowLayout(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.settingRow)
            .padding(rowPadding),
        content = content
    )
}

/** Opens a page, a sheet or another app. The [end] icon says which. */
@Composable
fun LinkRow(
    @DrawableRes icon: Int,
    title: String,
    body: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes end: Int = R.drawable.ic_next
) {
    RowLayout(modifier.clickable(role = Role.Button, onClick = onClick)) {
        IconTile(icon)
        RowTexts(title, body, Modifier.weight(1f))
        LineIcon(end, tint = AOTurboTheme.colors.inkSoft)
    }
}

/** A fact that cannot be changed here. */
@Composable
fun FactRow(@DrawableRes icon: Int, title: String, body: String?, modifier: Modifier = Modifier) {
    RowLayout(modifier.semantics(mergeDescendants = true) { }) {
        IconTile(icon)
        RowTexts(title, body, Modifier.weight(1f))
    }
}

@Composable
fun SwitchRow(
    title: String,
    body: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = AOTurboTheme.colors
    RowLayout(modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)) {
        RowTexts(title, body, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                uncheckedTrackColor = Color.Transparent,
                uncheckedThumbColor = colors.control,
                uncheckedBorderColor = colors.control
            )
        )
    }
}

@Composable
fun ChoiceRow(
    title: String,
    body: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    RowLayout(modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(unselectedColor = AOTurboTheme.colors.control)
        )
        RowTexts(title, body, Modifier.weight(1f))
    }
}

/** "Technical details": facts for the curious, folded away so that nobody has to read them. */
@Composable
fun TechnicalDetails(facts: List<Pair<String, String>>, modifier: Modifier = Modifier, isInset: Boolean = true) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (isOpen) 180f else 0f, label = "turn")
    val state = stringResource(if (isOpen) R.string.cd_expanded else R.string.cd_collapsed)
    val colors = AOTurboTheme.colors
    val type = AOTurboTheme.type
    val sidePadding = if (isInset) Space.md else 0.dp
    Column(modifier.fillMaxWidth().animateContentSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { isOpen = !isOpen }
                .semantics { stateDescription = state }
                .heightIn(min = Sizes.settingRow)
                .padding(horizontal = sidePadding)
        ) {
            Text(
                stringResource(R.string.label_technical_details),
                style = type.bodyStrong,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            LineIcon(R.drawable.ic_expand, Modifier.rotate(turn), tint = colors.inkSoft)
        }
        if (isOpen) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier.padding(start = sidePadding, end = sidePadding, bottom = 14.dp)
            ) {
                facts.forEach { (name, value) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.md),
                        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }
                    ) {
                        Text(name, style = type.small, color = colors.inkSoft)
                        Text(
                            value,
                            style = type.small,
                            color = colors.ink,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/** How full something is. [description] says the number for people who don't see the bar. */
@Composable
fun Meter(
    fraction: Float,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
    description: String? = null,
    height: Dp = 14.dp
) {
    val colors = AOTurboTheme.colors
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "meter")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(Shapes.pill)
            .background(colors.cardStrong)
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description })
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(shown)
                .clip(Shapes.pill)
                .background(if (isWarning) colors.heat else colors.optimized)
        )
    }
}

/** One line that says how something went, read out by screen readers when it appears. */
@Composable
fun Notice(text: String, modifier: Modifier = Modifier, isProblem: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = if (isProblem) Alignment.Top else Alignment.CenterVertically,
        modifier = modifier.announceChanges()
    ) {
        if (isProblem) {
            LineIcon(R.drawable.ic_alert, tint = AOTurboTheme.colors.heat)
        } else {
            DoneMark()
        }
        Text(
            text,
            style = AOTurboTheme.type.bodyStrong,
            color = if (isProblem) AOTurboTheme.colors.heat else AOTurboTheme.colors.ink
        )
    }
}

/** What a list says when it is empty: why, and what fills it. */
@Composable
fun EmptyState(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val colors = AOTurboTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.xxl, vertical = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).clip(Shapes.field).background(colors.card)
        ) {
            LineIcon(icon, tint = colors.brand, size = 30.dp)
        }
        Text(title, style = AOTurboTheme.type.heading, color = colors.ink, textAlign = TextAlign.Center)
        Text(body, style = AOTurboTheme.type.body, color = colors.inkSoft, textAlign = TextAlign.Center)
        action?.invoke()
    }
}
