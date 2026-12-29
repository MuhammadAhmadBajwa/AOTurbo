package com.aoturbo.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.data.log.LogEntry
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.BottomActionBar
import com.aoturbo.app.ui.components.IconAction
import com.aoturbo.app.ui.components.IconTile
import com.aoturbo.app.ui.components.LazyPage
import com.aoturbo.app.ui.components.LeadText
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.NumberedSteps
import com.aoturbo.app.ui.components.Page
import com.aoturbo.app.ui.components.StepText
import com.aoturbo.app.ui.components.decorative
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.AOTurboWeights
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What AOTurbo does with data, in plain words. Every sentence here must stay true, see THREAT-MODEL.md. */
@Composable
fun PrivacyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Page(stringResource(R.string.privacy_title), onBack, modifier) {
        Text(
            stringResource(R.string.privacy_lead),
            style = AOTurboTheme.type.title,
            color = AOTurboTheme.colors.ink,
            modifier = Modifier.padding(top = 6.dp, bottom = Space.lg)
        )
        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            PrivacyFact(R.drawable.ic_lock, R.string.privacy_tracking, R.string.privacy_tracking_body)
            PrivacyFact(R.drawable.ic_wifi, R.string.privacy_network, R.string.privacy_network_body)
            PrivacyFact(R.drawable.ic_shield, R.string.privacy_shield, R.string.privacy_shield_body)
            PrivacyFact(R.drawable.ic_check, R.string.privacy_tools, R.string.privacy_tools_body)
        }
    }
}

@Composable
private fun PrivacyFact(icon: Int, title: Int, body: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconTile(icon)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(title),
                style = AOTurboTheme.type.heading,
                color = AOTurboTheme.colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            LeadText(stringResource(body))
        }
    }
}

/** For bug reports. The lines hold no addresses and no codes, see ActivityLog. */
@Composable
fun ActivityLogScreen(entries: List<LogEntry>, onBack: () -> Unit, onCopy: (String) -> Unit, modifier: Modifier = Modifier) {
    val clock = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val newestFirst = remember(entries) { entries.asReversed() }
    LazyPage(
        title = stringResource(R.string.log_title),
        onBack = onBack,
        modifier = modifier,
        headerAction = {
            if (entries.isNotEmpty()) {
                IconAction(
                    R.drawable.ic_copy,
                    stringResource(R.string.log_copy),
                    { onCopy(entries.joinToString("\n") { "${clock.format(Date(it.timeMs))}  ${it.text}" }) }
                )
            }
        }
    ) {
        item {
            LeadText(
                stringResource(R.string.log_lead),
                Modifier.padding(horizontal = Space.xs).padding(bottom = Space.md)
            )
        }
        if (entries.isEmpty()) {
            item { LeadText(stringResource(R.string.log_empty), Modifier.padding(horizontal = Space.xs)) }
        }
        items(newestFirst) { entry ->
            HorizontalDivider(color = AOTurboTheme.colors.line)
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.xs, vertical = 10.dp)
            ) {
                Text(
                    clock.format(Date(entry.timeMs)),
                    style = AOTurboTheme.type.small.copy(fontFeatureSettings = "tnum"),
                    color = AOTurboTheme.colors.inkSoft
                )
                Text(entry.text, style = AOTurboTheme.type.small, color = AOTurboTheme.colors.ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** How to put Android's own Wireless debugging switch next to the Wi-Fi switch. */
@Composable
fun OneTapSwitchScreen(onBack: () -> Unit, onOpenDeveloperOptions: () -> Unit, modifier: Modifier = Modifier) {
    Page(
        stringResource(R.string.tile_title),
        onBack,
        modifier,
        bottomBar = {
            BottomActionBar {
                AppButton(
                    stringResource(R.string.action_open_developer_options),
                    onOpenDeveloperOptions,
                    Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_open_outside
                )
            }
        }
    ) {
        LeadText(stringResource(R.string.tile_lead))
        QuickSettingsPicture(Modifier.padding(vertical = Space.md))
        NumberedSteps(
            listOf(
                StepText(stringResource(R.string.tile_step_1)),
                StepText(stringResource(R.string.tile_step_2)),
                StepText(stringResource(R.string.tile_step_3))
            )
        )
        LeadText(stringResource(R.string.tile_note), Modifier.padding(top = Space.md))
    }
}

@Composable
private fun QuickSettingsPicture(modifier: Modifier) {
    val colors = AOTurboTheme.colors
    val window = AOTurboTheme.window
    // Fewer tiles for larger text, so that no word is cut in two.
    val shown = if (window.hasHugeText) 2 else if (window.hasLargeText) 3 else 4
    val tiles = listOf(
        Triple(R.drawable.ic_wifi, R.string.check_wifi, colors.brand to colors.onBrand),
        Triple(R.drawable.ic_wireless_debugging, R.string.check_wireless, colors.action to colors.onAction),
        Triple(R.drawable.ic_bell, R.string.tile_silent, colors.cardStrong to colors.inkSoft),
        Triple(R.drawable.ic_sleep, R.string.tile_dark, colors.cardStrong to colors.inkSoft)
    ).take(shown)
    Row(
        modifier
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(colors.card)
            .padding(horizontal = Space.xxs, vertical = 18.dp)
            .decorative()
    ) {
        tiles.forEachIndexed { index, (icon, name, look) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier.weight(if (index == 1) 1.5f else 1f).heightIn(min = 80.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(52.dp).clip(Shapes.pill).background(look.first)
                ) { LineIcon(icon, tint = look.second) }
                Text(
                    stringResource(name),
                    style = AOTurboTheme.type.small.copy(
                        fontWeight = if (index == 1) AOTurboWeights.Strong else AOTurboWeights.Small,
                        lineHeight = AOTurboTheme.type.small.fontSize * 1.2f
                    ),
                    color = if (index == 1) colors.ink else colors.inkSoft,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
