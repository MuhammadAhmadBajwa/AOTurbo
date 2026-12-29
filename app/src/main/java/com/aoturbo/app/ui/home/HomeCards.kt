package com.aoturbo.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.core.thermal.ThermalSnapshot
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.StorageSpace
import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.domain.setup.SwitchState
import com.aoturbo.app.ui.components.AppIcon
import com.aoturbo.app.ui.components.AppIconWithStatus
import com.aoturbo.app.ui.components.DoneMark
import com.aoturbo.app.ui.components.IconStack
import com.aoturbo.app.ui.components.IconTile
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.Meter
import com.aoturbo.app.ui.components.StatusMark
import com.aoturbo.app.ui.components.gigabytes
import com.aoturbo.app.ui.components.label
import com.aoturbo.app.ui.components.temperature
import com.aoturbo.app.ui.components.wholeGigabytes
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.AOTurboWeights
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Space

/** A number, what it counts, and the mark that its apps carry. Null as status means all apps. */
data class CountCard(val count: Int, val status: AppStatus?)

@Composable
fun CountCards(cards: List<CountCard>, onOpen: (AppStatus?) -> Unit, modifier: Modifier = Modifier) {
    if (AOTurboTheme.window.hasLargeText) {
        Column(modifier.clip(Shapes.count), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            cards.forEach { CountLine(it, onOpen) }
        }
        return
    }
    // Four cards are easier to compare in two rows than squeezed into one.
    val rows = if (cards.size == 4) cards.chunked(2) else listOf(cards)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            ) {
                row.forEach { CountTile(it, isRoomy = row.size < 3, onOpen) }
            }
        }
    }
}

@Composable
private fun RowScope.CountTile(card: CountCard, isRoomy: Boolean, onOpen: (AppStatus?) -> Unit) {
    val colors = AOTurboTheme.colors
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(Shapes.count)
            .background(colors.card)
            .clickable(role = Role.Button) { onOpen(card.status) }
            .heightIn(min = if (isRoomy) 78.dp else 96.dp)
            .padding(start = 13.dp, end = 9.dp, top = 12.dp, bottom = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(count(card.count), style = AOTurboTheme.type.number, color = colors.ink, modifier = Modifier.weight(1f))
            CountMark(card.status, Modifier.padding(top = Space.xxs, end = 3.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            countLabel(card.status),
            style = AOTurboTheme.type.small.copy(fontWeight = AOTurboWeights.Medium),
            color = colors.inkSoft
        )
    }
}

@Composable
private fun CountLine(card: CountCard, onOpen: (AppStatus?) -> Unit) {
    val colors = AOTurboTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card)
            .clickable(role = Role.Button) { onOpen(card.status) }
            .heightIn(min = 58.dp)
            .padding(horizontal = 14.dp, vertical = Space.xs)
    ) {
        Text(count(card.count), style = AOTurboTheme.type.number, color = colors.ink)
        Text(
            countLabel(card.status),
            style = AOTurboTheme.type.small.copy(fontWeight = AOTurboWeights.Medium),
            color = colors.inkSoft,
            modifier = Modifier.weight(1f)
        )
        CountMark(card.status)
    }
}

@Composable
private fun countLabel(status: AppStatus?): String =
    stringResource(status?.label ?: R.string.card_all_apps)

@Composable
private fun count(value: Int): String = stringResource(R.string.number, value)

@Composable
private fun CountMark(status: AppStatus?, modifier: Modifier = Modifier) {
    if (status == null) LineIcon(R.drawable.ic_apps, modifier, size = 21.dp) else StatusMark(status, modifier)
}

/** Storage and apps awake: the two things that Clean up looks after. */
@Composable
fun PhoneCards(
    storage: StorageSpace?,
    awakeApps: List<Pair<String, String>>,
    isAwakeKnown: Boolean,
    onStorage: () -> Unit,
    onAwake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cards = buildList<@Composable (Modifier) -> Unit> {
        if (storage != null) add { StorageCard(storage, onStorage, it) }
        if (isAwakeKnown) add { AwakeCard(awakeApps, onAwake, it) }
    }
    if (AOTurboTheme.window.hasHugeText) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            cards.forEach { it(Modifier.fillMaxWidth()) }
        }
    } else {
        Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            cards.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun StorageCard(storage: StorageSpace, onClick: () -> Unit, modifier: Modifier) {
    PhoneCard(
        title = stringResource(R.string.card_storage_free, gigabytes(storage.freeBytes)),
        note = if (storage.isNearlyFull) {
            stringResource(R.string.card_storage_full, storage.usedPercent)
        } else {
            stringResource(R.string.card_storage_total, wholeGigabytes(storage.totalBytes))
        },
        onClick = onClick,
        modifier = modifier
    ) {
        IconTile(R.drawable.ic_storage)
        Meter(storage.usedPercent / 100f, Modifier.weight(1f), isWarning = storage.isNearlyFull, height = 12.dp)
    }
}

@Composable
private fun AwakeCard(apps: List<Pair<String, String>>, onClick: () -> Unit, modifier: Modifier) {
    PhoneCard(
        title = pluralStringResource(R.plurals.card_awake, apps.size, apps.size),
        note = stringResource(R.string.card_awake_note),
        onClick = onClick,
        modifier = modifier
    ) {
        IconTile(R.drawable.ic_sleep)
        Spacer(Modifier.weight(1f))
        IconStack(apps)
    }
}

@Composable
private fun PhoneCard(title: String, note: String, onClick: () -> Unit, modifier: Modifier, top: @Composable RowScope.() -> Unit) {
    val colors = AOTurboTheme.colors
    Column(
        modifier
            .clip(Shapes.card)
            .background(colors.card)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 112.dp)
            .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            content = top
        )
        Spacer(Modifier.height(10.dp))
        Text(title, style = AOTurboTheme.type.heading, color = colors.ink)
        Text(note, style = AOTurboTheme.type.small, color = colors.inkSoft)
    }
}

/** An app in the row "Recently updated". [status] is null while AOTurbo cannot know it. */
data class RecentApp(val packageName: String, val appName: String, val status: AppStatus?)

@Composable
fun RecentlyUpdated(
    apps: List<RecentApp>,
    onOpen: ((RecentApp) -> Unit)?,
    onOpenAll: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (apps.isEmpty()) return
    val colors = AOTurboTheme.colors
    val sideSpace = AOTurboTheme.window.cardGutter
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
            CardTitle(stringResource(R.string.home_recently_updated), Modifier.weight(1f))
            if (onOpenAll != null) {
                Text(
                    stringResource(R.string.card_all_apps),
                    style = AOTurboTheme.type.label,
                    color = colors.brand,
                    modifier = Modifier
                        .clip(Shapes.pill)
                        .clickable(role = Role.Button, onClick = onOpenAll)
                        .padding(horizontal = 6.dp, vertical = 14.dp)
                )
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Space.xxs),
            contentPadding = PaddingValues(horizontal = sideSpace),
            modifier = Modifier.reachingBothEdges(sideSpace)
        ) {
            items(apps, key = { it.packageName }) { app -> RecentTile(app, onOpen) }
        }
        Spacer(Modifier.height(sideSpace / 2))
    }
}

/** Lets a row run to the edges of the screen, so that people see there is more. */
private fun Modifier.reachingBothEdges(space: Dp) = layout { measurable, constraints ->
    val extra = space.roundToPx() * 2
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Composable
private fun RecentTile(app: RecentApp, onOpen: ((RecentApp) -> Unit)?) {
    val spoken = app.status?.let { stringResource(R.string.cd_app_with_status, app.appName, stringResource(it.label)) }
        ?: app.appName
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
        modifier = Modifier
            .width(76.dp * AOTurboTheme.window.fontScale.coerceIn(1f, 1.4f))
            .clip(Shapes.count)
            .then(if (onOpen == null) Modifier else Modifier.clickable(role = Role.Button) { onOpen(app) })
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(vertical = 6.dp)
    ) {
        AppIconWithStatus(app.packageName, app.appName, app.status)
        Text(
            app.appName,
            style = AOTurboTheme.type.small.copy(fontWeight = AOTurboWeights.Medium, lineHeight = AOTurboTheme.type.small.fontSize * 1.2f),
            color = AOTurboTheme.colors.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = AOTurboTheme.type.heading,
        color = AOTurboTheme.colors.ink,
        modifier = modifier.padding(vertical = 6.dp).semantics { heading() }
    )
}

/** An app with one line about it, and what belongs at the end. */
@Composable
fun AppLines(apps: List<AppLine>, modifier: Modifier = Modifier) {
    val colors = AOTurboTheme.colors
    Column(modifier.clip(Shapes.card).background(colors.card).padding(horizontal = 14.dp, vertical = Space.xxs)) {
        apps.forEachIndexed { index, app ->
            if (index > 0) HorizontalDivider(color = colors.line)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(vertical = Space.xs)
                    .semantics(mergeDescendants = true) { }
            ) {
                AppIcon(app.packageName, app.appName)
                Column(Modifier.weight(1f)) {
                    Text(app.appName, style = AOTurboTheme.type.bodyStrong, color = colors.ink)
                    if (app.note != null) Text(app.note, style = AOTurboTheme.type.small, color = colors.inkSoft)
                }
                if (app.isDone) DoneMark()
            }
        }
    }
}

data class AppLine(val packageName: String, val appName: String, val note: String? = null, val isDone: Boolean = false)

/** How warm the phone is, and where a run would pause. */
@Composable
fun HeatCard(tempC: Float, isCoolingDown: Boolean, modifier: Modifier = Modifier) {
    val colors = AOTurboTheme.colors
    val limit = ThermalSnapshot.DEFAULT_PAUSE_TEMP_C.toInt()
    val texts: @Composable (Modifier) -> Unit = {
        Column(it) {
            Text(
                if (isCoolingDown) stringResource(R.string.heat_cooling) else stringResource(R.string.heat_now, temperature(tempC)),
                style = AOTurboTheme.type.rowTitle,
                color = colors.ink
            )
            Text(
                stringResource(if (isCoolingDown) R.string.heat_goes_on else R.string.heat_limit, limit),
                style = AOTurboTheme.type.small,
                color = colors.inkSoft
            )
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(Space.sm),
        modifier = modifier
            .clip(Shapes.card)
            .background(colors.card)
            .padding(start = 14.dp, end = Space.md, top = 13.dp, bottom = 13.dp)
            .semantics(mergeDescendants = true) { }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            IconTile(
                R.drawable.ic_temperature,
                background = if (isCoolingDown) colors.heatSoft else colors.tint,
                tint = if (isCoolingDown) colors.heat else colors.onTint
            )
            texts(Modifier.weight(1f))
            if (!AOTurboTheme.window.hasHugeText) HeatGauge(tempC, isCoolingDown, Modifier.weight(0.55f))
        }
        if (AOTurboTheme.window.hasHugeText) HeatGauge(tempC, isCoolingDown, Modifier.fillMaxWidth())
    }
}

/** From 25 to 45 °C, with a line at the temperature where a run pauses. */
@Composable
private fun HeatGauge(tempC: Float, isHot: Boolean, modifier: Modifier) {
    val ink = AOTurboTheme.colors.ink
    val limit = gaugePosition(ThermalSnapshot.DEFAULT_PAUSE_TEMP_C)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(20.dp)
            .drawWithContent {
                drawContent()
                val width = 3.dp.toPx()
                val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) size.width * limit
                else size.width * (1f - limit) - width
                drawRoundRect(ink, Offset(x, 0f), Size(width, size.height), CornerRadius(width / 2))
            }
    ) {
        Meter(gaugePosition(tempC).coerceAtLeast(0.06f), isWarning = isHot, height = 12.dp)
    }
}

private fun gaugePosition(tempC: Float): Float = ((tempC - 25f) / 20f).coerceIn(0f, 1f)

/** The three switches that a connection needs, with the next one to turn on marked. */
@Composable
fun ReadinessList(readiness: DeviceReadiness, modifier: Modifier = Modifier) {
    val colors = AOTurboTheme.colors
    val rows = listOf(
        Triple(R.drawable.ic_wifi, R.string.check_wifi, readiness.wifi),
        Triple(R.drawable.ic_developer, R.string.check_developer, readiness.developerOptions),
        Triple(R.drawable.ic_wireless_debugging, R.string.check_wireless, readiness.wirelessDebugging)
    )
    val next = rows.indexOfFirst { it.third == SwitchState.OFF }
    Column(modifier.clip(Shapes.card).background(colors.card).padding(horizontal = 14.dp, vertical = Space.xxs)) {
        rows.forEachIndexed { index, (icon, name, state) ->
            if (index > 0) HorizontalDivider(color = colors.line)
            val isNext = index == next
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (AOTurboTheme.window.isShort) 50.dp else 60.dp)
                    .padding(vertical = Space.xs)
                    .semantics(mergeDescendants = true) { }
            ) {
                if (!AOTurboTheme.window.hasHugeText) {
                    IconTile(
                        icon,
                        background = if (isNext) colors.actionSoft else colors.tint,
                        tint = if (isNext) colors.onActionSoft else colors.onTint
                    )
                }
                Text(stringResource(name), style = AOTurboTheme.type.bodyStrong, color = colors.ink, modifier = Modifier.weight(1f))
                Text(
                    stringResource(
                        when (state) {
                            SwitchState.ON -> R.string.switch_on
                            SwitchState.OFF -> R.string.switch_off
                            SwitchState.UNKNOWN -> R.string.switch_unknown
                        }
                    ),
                    style = AOTurboTheme.type.small.copy(fontWeight = AOTurboWeights.Label),
                    color = if (isNext) colors.onActionSoft else colors.inkSoft
                )
                if (state == SwitchState.ON) DoneMark() else OpenCircle(isNext)
            }
        }
    }
}

@Composable
private fun OpenCircle(isNext: Boolean) {
    val colors = AOTurboTheme.colors
    val color = if (isNext) colors.actionEdge else colors.control
    androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
        val stroke = (if (isNext) 3.dp else 2.dp).toPx()
        drawCircle(color, radius = (size.minDimension - stroke) / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
    }
}

/** Empty cards in the places where the counts will be, so that nothing jumps when they arrive. */
@Composable
fun WaitingCards(modifier: Modifier = Modifier) {
    val color = AOTurboTheme.colors.card.copy(alpha = 0.55f)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            repeat(3) { Box(Modifier.weight(1f).height(96.dp).clip(Shapes.count).background(color)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            repeat(2) { Box(Modifier.weight(1f).height(118.dp).clip(Shapes.card).background(color)) }
        }
    }
}
