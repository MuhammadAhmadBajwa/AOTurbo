package com.aoturbo.app.ui.apps

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppPowerInfo
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.rules.AppRules
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.AppIcon
import com.aoturbo.app.ui.components.ButtonKind
import com.aoturbo.app.ui.components.ChoiceRow
import com.aoturbo.app.ui.components.FactRow
import com.aoturbo.app.ui.components.IconAction
import com.aoturbo.app.ui.components.LeadText
import com.aoturbo.app.ui.components.RowGroup
import com.aoturbo.app.ui.components.SectionTitle
import com.aoturbo.app.ui.components.StatusText
import com.aoturbo.app.ui.components.SwitchRow
import com.aoturbo.app.ui.components.TechnicalDetails
import com.aoturbo.app.ui.components.shortDate
import com.aoturbo.app.ui.components.skyBackground
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Space

@Immutable
class AppDetailActions(
    val onOptimize: () -> Unit = {},
    val onPin: (Boolean) -> Unit = {},
    val onProtect: (Boolean) -> Unit = {},
    val onSetBucket: (StandbyBucket) -> Unit = {},
    val onStopBackgroundWork: (Boolean) -> Unit = {},
    val onBlockBackgroundData: (Boolean) -> Unit = {},
    val onResetPower: () -> Unit = {}
)

/** What Android says about the background level of the app that is open. */
@Immutable
data class AppPowerState(
    val info: AppPowerInfo? = null,
    val isLoading: Boolean = false,
    /** True after the person picked a level here. Until then it was Android's own choice. */
    val isChosenHere: Boolean = false
)

/** One app: its status in a sentence, what can be done about it, and what it may do in the background. */
@Composable
fun AppDetail(
    app: AppDexInfo,
    rules: AppRules,
    power: AppPowerState,
    isRunning: Boolean,
    actions: AppDetailActions,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    val status = rules.statusOf(app)
    val isSelf = isSelfPackage(app.packageName)
    Column(modifier.fillMaxWidth()) {
        DetailHeader(app, status, onClose)
        LeadText(stringResource(sentenceFor(app, status)), Modifier.padding(top = 14.dp, bottom = Space.md))

        if (rules.mayOptimize(app)) OptimizeButton(status, enabled = !isRunning, actions.onOptimize)

        if (isSelf) {
            RowGroup(Modifier.padding(top = Space.sm), {
                FactRow(R.drawable.ic_shield, stringResource(R.string.app_self_title), stringResource(R.string.app_self_body))
            })
        } else if (app.isUserApp) {
            RowGroup(
                Modifier.padding(top = Space.sm),
                {
                    SwitchRow(
                        stringResource(R.string.app_pin_title),
                        stringResource(R.string.app_pin_body),
                        app.isFavorite,
                        actions.onPin
                    )
                },
                // The shield already protects this one, so a second switch would only confuse.
                if (rules.isLocked(app) && !app.isUserProtected) null else ({
                    SwitchRow(
                        stringResource(R.string.app_protect_title),
                        stringResource(R.string.app_protect_body),
                        app.isUserProtected,
                        actions.onProtect
                    )
                })
            )
        }

        if (rules.mayChangePower(app)) PowerSection(app, power, actions)

        RowGroup(Modifier.padding(top = Space.sm), { TechnicalDetails(factsAbout(app)) })
    }
}

/** The second column on tablets and unfolded phones. */
@Composable
fun AppDetailPane(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxHeight()
            .skyBackground()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
            .padding(horizontal = Space.xl, vertical = Space.lg),
        content = content
    )
}

@Composable
private fun DetailHeader(app: AppDexInfo, status: AppStatus, onClose: (() -> Unit)?) {
    val hasHugeText = AOTurboTheme.window.hasHugeText
    val names: @Composable (Modifier) -> Unit = {
        Column(it) {
            Text(
                app.appName,
                style = AOTurboTheme.type.pageTitle,
                color = AOTurboTheme.colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            StatusText(status)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        AppIcon(app.packageName, app.appName, size = 56.dp)
        // Huge text needs the whole width, or words break in the middle.
        if (hasHugeText) Spacer(Modifier.weight(1f)) else names(Modifier.weight(1f))
        if (onClose != null) IconAction(R.drawable.ic_close, stringResource(R.string.action_close), onClose)
    }
    if (hasHugeText) names(Modifier.padding(top = Space.sm))
}

@StringRes
private fun sentenceFor(app: AppDexInfo, status: AppStatus): Int = when (status) {
    AppStatus.UNOPTIMIZED -> R.string.app_unoptimized_body
    AppStatus.PARTIALLY_OPTIMIZED -> R.string.app_partial_body
    AppStatus.OPTIMIZED -> R.string.app_optimized_body
    AppStatus.PROTECTED -> if (app.isUserProtected) R.string.app_protected_by_you_body else R.string.app_protected_body
    AppStatus.MANAGED_BY_ANDROID -> R.string.app_system_body
    AppStatus.UNKNOWN -> R.string.app_unknown_body
}

@Composable
private fun OptimizeButton(status: AppStatus, enabled: Boolean, onOptimize: () -> Unit) {
    val (text, kind) = when (status) {
        AppStatus.OPTIMIZED -> R.string.app_action_optimize_again to ButtonKind.QUIET
        AppStatus.PARTIALLY_OPTIMIZED -> R.string.app_action_optimize_fully to ButtonKind.ACTION
        else -> R.string.app_action_optimize to ButtonKind.ACTION
    }
    AppButton(stringResource(text), onOptimize, Modifier.fillMaxWidth(), kind, enabled = enabled)
}

private data class PowerLevel(val bucket: StandbyBucket, @StringRes val title: Int, @StringRes val body: Int)

private val powerLevels = listOf(
    PowerLevel(StandbyBucket.ACTIVE, R.string.power_active, R.string.power_active_body),
    PowerLevel(StandbyBucket.WORKING_SET, R.string.power_normal, R.string.power_normal_body),
    PowerLevel(StandbyBucket.RARE, R.string.power_asleep, R.string.power_asleep_body),
    PowerLevel(StandbyBucket.RESTRICTED, R.string.power_deep, R.string.power_deep_body)
)

@Composable
private fun PowerSection(app: AppDexInfo, power: AppPowerState, actions: AppDetailActions) {
    val bucket = power.info?.standbyBucket ?: app.standbyBucket
    val isReady = power.info != null && !power.isLoading
    SectionTitle(stringResource(R.string.power_title))
    RowGroup(
        Modifier.selectableGroup(),
        {
            Text(
                stringResource(if (isReady) noteFor(bucket, power.isChosenHere) else R.string.power_loading),
                style = AOTurboTheme.type.small,
                color = AOTurboTheme.colors.inkSoft,
                modifier = Modifier.padding(horizontal = Space.md, vertical = 14.dp)
            )
        },
        *powerLevels.map<PowerLevel, @Composable () -> Unit> { level ->
            {
                ChoiceRow(
                    stringResource(level.title),
                    stringResource(level.body),
                    selected = bucket == level.bucket,
                    onSelect = { actions.onSetBucket(level.bucket) },
                    enabled = isReady
                )
            }
        }.toTypedArray()
    )
    RowGroup(
        Modifier.padding(top = Space.sm),
        {
            SwitchRow(
                stringResource(R.string.power_stop_title),
                stringResource(R.string.power_stop_body),
                power.info?.backgroundRunRestricted == true,
                actions.onStopBackgroundWork,
                enabled = isReady
            )
        },
        {
            SwitchRow(
                stringResource(R.string.power_data_title),
                stringResource(R.string.power_data_body),
                power.info?.backgroundDataBlocked == true,
                actions.onBlockBackgroundData,
                enabled = isReady
            )
        }
    )
    Spacer(Modifier.height(Space.xxs))
    AppButton(
        stringResource(R.string.power_reset),
        actions.onResetPower,
        Modifier.fillMaxWidth(),
        ButtonKind.TEXT,
        R.drawable.ic_undo,
        enabled = isReady
    )
}

@StringRes
private fun noteFor(bucket: StandbyBucket, isChosenHere: Boolean): Int = when {
    isChosenHere -> R.string.power_note_you
    bucket == StandbyBucket.FREQUENT -> R.string.power_note_between
    bucket == StandbyBucket.NEVER -> R.string.power_note_never
    bucket == StandbyBucket.EXEMPTED -> R.string.power_note_exempt
    bucket == StandbyBucket.UNKNOWN -> R.string.power_note_unknown
    else -> R.string.power_note_android
}

@Composable
private fun factsAbout(app: AppDexInfo): List<Pair<String, String>> = buildList {
    add(stringResource(R.string.detail_package) to app.packageName)
    if (app.versionName.isNotBlank()) add(stringResource(R.string.detail_version) to app.versionName)
    if (app.lastUpdateTimeMs > 0L) add(stringResource(R.string.detail_updated) to shortDate(app.lastUpdateTimeMs))
    add(stringResource(R.string.detail_status) to app.rawStatus)
    if (app.reason.isNotBlank()) add(stringResource(R.string.detail_reason) to app.reason)
    if (app.abi.isNotBlank()) add(stringResource(R.string.detail_architecture) to app.abi)
}
