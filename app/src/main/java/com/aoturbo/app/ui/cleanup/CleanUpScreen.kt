package com.aoturbo.app.ui.cleanup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.StorageHealthInfo
import com.aoturbo.app.domain.model.StorageSpace
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.AppCard
import com.aoturbo.app.ui.components.ButtonKind
import com.aoturbo.app.ui.components.ChipState
import com.aoturbo.app.ui.components.ConnectionChip
import com.aoturbo.app.ui.components.IconStack
import com.aoturbo.app.ui.components.IconTile
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.Meter
import com.aoturbo.app.ui.components.Notice
import com.aoturbo.app.ui.components.RowTexts
import com.aoturbo.app.ui.components.StatusBarShade
import com.aoturbo.app.ui.components.TabHeader
import com.aoturbo.app.ui.components.TechnicalDetails
import com.aoturbo.app.ui.components.freedSize
import com.aoturbo.app.ui.components.gigabytes
import com.aoturbo.app.ui.components.skyBackground
import com.aoturbo.app.ui.components.wholeGigabytes
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

@Immutable
class CleanUpActions(
    val onClearFiles: () -> Unit = {},
    val onTrimStorage: () -> Unit = {},
    val onChooseSleep: () -> Unit = {},
    val onWakeAgain: () -> Unit = {},
    val onDisconnect: () -> Unit = {}
)

/** Two cards: storage, and the apps that run in the background. */
@Composable
fun CleanUpScreen(
    state: CleanUpUiState,
    storage: StorageSpace?,
    awakeApps: List<AppDexInfo>,
    isRunning: Boolean,
    actions: CleanUpActions,
    modifier: Modifier = Modifier
) {
    val window = AOTurboTheme.window
    Box(modifier.fillMaxSize().skyBackground()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
        ) {
            TabHeader(
                stringResource(R.string.clean_title),
                Modifier.padding(start = window.gutter, end = Space.md, top = Space.xs)
            ) {
                ConnectionChip(ChipState.CONNECTED, actions.onDisconnect)
            }
            val cards = listOf<@Composable (Modifier) -> Unit>(
                { StorageCard(state, storage, isRunning, actions, it) },
                { SleepCard(state, awakeApps, isRunning, actions, it) }
            )
            val area = Modifier.padding(start = window.cardGutter, end = window.cardGutter, top = 10.dp, bottom = Space.xl)
            if (window.hasRail) {
                Row(area, horizontalArrangement = Arrangement.spacedBy(10.dp)) { cards.forEach { it(Modifier.weight(1f)) } }
            } else {
                Column(area, verticalArrangement = Arrangement.spacedBy(10.dp)) { cards.forEach { it(Modifier) } }
            }
        }
        StatusBarShade()
    }
}

@Composable
private fun CardHeading(icon: Int, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        IconTile(icon)
        Text(
            title,
            style = AOTurboTheme.type.heading,
            color = AOTurboTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** A large number with the words that belong to it, read out as one. */
@Composable
private fun NumberLine(number: String, words: String) {
    val colors = AOTurboTheme.colors
    Column(Modifier.semantics(mergeDescendants = true) { }) {
        Text(number, style = AOTurboTheme.type.number, color = colors.ink)
        Text(words, style = AOTurboTheme.type.body, color = colors.ink)
    }
}

@Composable
private fun StorageCard(
    state: CleanUpUiState,
    storage: StorageSpace?,
    isRunning: Boolean,
    actions: CleanUpActions,
    modifier: Modifier
) {
    AppCard(modifier) {
        CardHeading(R.drawable.ic_storage, stringResource(R.string.clean_storage))
        if (storage != null) {
            NumberLine(
                gigabytes(storage.freeBytes),
                stringResource(R.string.clean_storage_free, wholeGigabytes(storage.totalBytes))
            )
            Meter(
                storage.usedPercent / 100f,
                isWarning = storage.isNearlyFull,
                description = stringResource(R.string.cd_storage_used, storage.usedPercent)
            )
            if (storage.isNearlyFull) {
                Notice(stringResource(R.string.clean_storage_full, storage.usedPercent), isProblem = true)
            }
        }
        state.result?.let { StorageResult(it) }

        val canStart = state.running == null && !isRunning
        AppButton(
            stringResource(
                when (state.running) {
                    CleanUpTask.CLEAR_FILES -> R.string.clean_clearing
                    CleanUpTask.TRIM_STORAGE -> R.string.clean_trimming
                    null -> R.string.clean_clear
                }
            ),
            actions.onClearFiles,
            Modifier.fillMaxWidth(),
            enabled = canStart,
            isBusy = state.running != null
        )
        Text(
            stringResource(R.string.clean_clear_note),
            style = AOTurboTheme.type.small,
            color = AOTurboTheme.colors.inkSoft
        )
        HorizontalDivider(color = AOTurboTheme.colors.line)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = canStart, role = Role.Button, onClick = actions.onTrimStorage)
                .heightIn(min = Sizes.settingRow)
        ) {
            RowTexts(stringResource(R.string.clean_trim), stringResource(R.string.clean_trim_body), Modifier.weight(1f))
            LineIcon(R.drawable.ic_next, tint = AOTurboTheme.colors.inkSoft)
        }
        HorizontalDivider(color = AOTurboTheme.colors.line)
        TechnicalDetails(factsAbout(state.health), isInset = false)
    }
}

@Composable
private fun StorageResult(result: CleanUpResult) = when (result) {
    is CleanUpResult.FilesCleared ->
        if (result.freedBytes > 0) Notice(stringResource(R.string.clean_cleared, freedSize(result.freedBytes)))
        else Notice(stringResource(R.string.clean_cleared_nothing))
    CleanUpResult.StorageTrimmed -> Notice(stringResource(R.string.clean_trimmed))
    CleanUpResult.Failed -> Notice(stringResource(R.string.clean_failed), isProblem = true)
}

@Composable
private fun factsAbout(health: StorageHealthInfo?): List<Pair<String, String>> {
    val unknown = stringResource(R.string.clean_not_reported)
    val traffic = when {
        health == null || health.ioPressureSomeAvg60 == null && health.ioPressureFullAvg60 == null -> unknown
        health.isIoBusy -> stringResource(R.string.clean_traffic_busy)
        else -> stringResource(R.string.clean_traffic_smooth)
    }
    val speed = health?.writeSpeedMbPerSec?.let { stringResource(R.string.clean_write_speed_value, it) } ?: unknown
    return listOf(
        stringResource(R.string.clean_traffic) to traffic,
        stringResource(R.string.clean_write_speed) to speed
    )
}

@Composable
private fun SleepCard(
    state: CleanUpUiState,
    awakeApps: List<AppDexInfo>,
    isRunning: Boolean,
    actions: CleanUpActions,
    modifier: Modifier
) {
    AppCard(modifier) {
        CardHeading(R.drawable.ic_sleep, stringResource(R.string.clean_sleeping))
        if (state.sleptApps.isNotEmpty()) {
            Notice(pluralStringResource(R.plurals.clean_slept, state.sleptApps.size, state.sleptApps.size))
            AppButton(
                stringResource(R.string.clean_wake),
                actions.onWakeAgain,
                Modifier.fillMaxWidth(),
                ButtonKind.QUIET,
                R.drawable.ic_undo,
                isBusy = state.isChangingSleep
            )
        }
        NumberLine(
            stringResource(R.string.number, awakeApps.size),
            pluralStringResource(R.plurals.clean_awake, awakeApps.size)
        )
        IconStack(awakeApps.map { it.packageName to it.appName }, shown = 7, showRest = true)
        Text(
            stringResource(R.string.clean_sleep_note),
            style = AOTurboTheme.type.small,
            color = AOTurboTheme.colors.inkSoft
        )
        AppButton(
            stringResource(R.string.clean_choose),
            actions.onChooseSleep,
            Modifier.fillMaxWidth(),
            enabled = awakeApps.isNotEmpty() && !isRunning && !state.isChangingSleep
        )
    }
}
