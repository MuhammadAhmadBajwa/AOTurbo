package com.aoturbo.app.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.PhoneMaker
import com.aoturbo.app.domain.setup.SwitchState
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.ButtonKind
import com.aoturbo.app.ui.components.DoneMark
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.NumberedSteps
import com.aoturbo.app.ui.components.RowTexts
import com.aoturbo.app.ui.components.StepText
import com.aoturbo.app.ui.home.AppOrbit
import com.aoturbo.app.ui.home.OrbitApp
import com.aoturbo.app.ui.home.OrbitRing
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Space

@Immutable
class SetupActions(
    val onBack: () -> Unit = {},
    val onOpen: (SetupStep) -> Unit = {},
    val onStart: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onChangePhone: () -> Unit = {},
    /** Opens the page in Android's settings that belongs to this goal. */
    val onVisitSettings: (GuideGoal) -> Unit = {},
    val onOpenWifi: () -> Unit = {},
    val onTurnOnNotifications: () -> Unit = {},
    val onPairInApp: (code: String, port: String) -> Unit = { _, _ -> },
    val onConnectByPort: (port: String) -> Unit = {},
    val onConnect: () -> Unit = {},
    val onCancelConnect: () -> Unit = {},
    val onCloseApp: () -> Unit = {}
)

@Composable
fun SetupScreen(step: SetupStep, state: SetupUiState, apps: List<OrbitApp?>, actions: SetupActions, modifier: Modifier = Modifier) {
    when (step) {
        SetupStep.WELCOME -> WelcomePage(apps, actions, modifier)
        SetupStep.PLAN -> PlanPage(actions, modifier)
        SetupStep.DEVELOPER_OPTIONS -> DeveloperOptionsPage(state, actions, modifier)
        SetupStep.WIRELESS_DEBUGGING ->
            if (state.wifi == SwitchState.OFF) WifiPage(state, actions, modifier)
            else WirelessDebuggingPage(state, actions, modifier)
        SetupStep.PAIRING ->
            if (state.areNotificationsOn) PairingPage(state, actions, modifier)
            else PairInAppPage(state, actions, modifier)
        SetupStep.PAIR_IN_APP -> PairInAppPage(state, actions, modifier)
        SetupStep.CODE_REFUSED -> CodeRefusedPage(actions, modifier)
        SetupStep.ALL_SET -> AllSetPage(apps, actions, modifier)
        SetupStep.PORT_BY_HAND -> PortPage(state, actions, modifier)
        SetupStep.DISCONNECTED -> DisconnectedPage(state, apps, actions, modifier)
    }
}

// Welcome and plan

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomePage(apps: List<OrbitApp?>, actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(R.string.welcome_title),
    body = stringResource(R.string.welcome_body),
    modifier = modifier,
    picture = { AppOrbit(apps) },
    isPictureNeeded = true,
    content = {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.md),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 14.dp)
        ) {
            for (fact in listOf(R.string.welcome_fact_offline, R.string.welcome_fact_root, R.string.welcome_fact_banking)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    DoneMark(size = 20.dp)
                    Text(stringResource(fact), style = AOTurboTheme.type.label, color = AOTurboTheme.colors.ink)
                }
            }
        }
    },
    actions = {
        ActionButton(R.string.welcome_start, { actions.onOpen(SetupStep.PLAN) })
        TextButton(R.string.welcome_privacy, actions.onPrivacy, R.drawable.ic_lock)
    }
)

private data class PlanRow(val step: SetupStep, val title: Int, val body: Int)

private val planRows = listOf(
    PlanRow(SetupStep.DEVELOPER_OPTIONS, R.string.plan_step_1, R.string.plan_step_1_body),
    PlanRow(SetupStep.WIRELESS_DEBUGGING, R.string.plan_step_2, R.string.plan_step_2_body),
    PlanRow(SetupStep.PAIRING, R.string.plan_step_3, R.string.plan_step_3_body)
)

@Composable
private fun PlanPage(actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(R.string.plan_title),
    body = stringResource(R.string.plan_body),
    modifier = modifier,
    onBack = actions.onBack,
    content = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = Space.xl, bottom = Space.xs)) {
            planRows.forEachIndexed { index, row ->
                PlanLine(index + 1, stringResource(row.title), stringResource(row.body)) { actions.onOpen(row.step) }
            }
        }
    },
    actions = { ActionButton(R.string.plan_start, actions.onStart) }
)

@Composable
private fun PlanLine(number: Int, title: String, body: String, onClick: () -> Unit) {
    val colors = AOTurboTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.count)
            .background(colors.card)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 14.dp, vertical = Space.sm)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(Shapes.pill).background(colors.tint)) {
            Text(stringResource(R.string.number, number), style = AOTurboTheme.type.bodyStrong, color = colors.onTint)
        }
        RowTexts(title, body, Modifier.weight(1f))
        LineIcon(R.drawable.ic_next, tint = colors.inkSoft)
    }
}

// Step 1

@Composable
private fun DeveloperOptionsPage(state: SetupUiState, actions: SetupActions, modifier: Modifier) {
    val guide = phoneGuide(state.maker)
    SetupPage(
        title = stringResource(if (state.isStillOff) R.string.step1_early_title else R.string.step1_title),
        body = stringResource(if (state.isStillOff) R.string.step1_early_body else R.string.step1_body),
        modifier = modifier,
        onBack = actions.onBack,
        step = 1,
        picture = { BuildNumberPicture(guide, isCompact = isPictureCompact()) },
        content = {
            NumberedSteps(guide.steps(), Modifier.padding(top = Space.md))
            if (state.isStillOff) SetupTip(stringResource(R.string.setup_hidden_by_android), Modifier.padding(top = 14.dp))
            SetupChoice(
                stringResource(R.string.step1_steps_for, stringResource(state.maker.label)),
                stringResource(R.string.step1_change),
                actions.onChangePhone,
                Modifier.padding(top = Space.xs)
            )
        },
        actions = {
            AppButton(
                stringResource(R.string.open_page, guide.firstPage),
                { actions.onVisitSettings(GuideGoal.SHOW_DEVELOPER_OPTIONS) },
                Modifier.fillMaxWidth(),
                ButtonKind.ACTION
            )
            TextButton(if (state.isStillOff) R.string.setup_go_on_anyway else R.string.setup_done_before, actions.onSkip)
        }
    )
}

// Step 2

@Composable
private fun WifiPage(state: SetupUiState, actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(R.string.nowifi_title),
    body = stringResource(R.string.nowifi_body),
    modifier = modifier,
    onBack = actions.onBack,
    step = 2,
    news = state.news,
    picture = { WifiOffPicture() },
    isPictureNeeded = true,
    actions = { ActionButton(R.string.nowifi_action, actions.onOpenWifi, R.drawable.ic_wifi) }
)

@Composable
private fun WirelessDebuggingPage(state: SetupUiState, actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(if (state.isStillOff) R.string.step2_early_title else R.string.step2_title),
    body = stringResource(if (state.isStillOff) R.string.step2_early_body else R.string.step2_body),
    modifier = modifier,
    onBack = actions.onBack,
    step = 2,
    news = state.news,
    picture = { WirelessDebuggingPicture(isCompact = isPictureCompact()) },
    content = {
        WifiNeeded(state.wifi, Modifier.padding(top = Space.md))
        NumberedSteps(
            listOf(StepText(stringResource(R.string.step2_switch_on)), StepText(stringResource(R.string.step2_allow))),
            Modifier.padding(top = Space.md)
        )
        if (state.isStillOff) {
            val tip = if (state.maker == PhoneMaker.SAMSUNG) R.string.step2_samsung else R.string.setup_hidden_by_android
            SetupTip(stringResource(tip), Modifier.padding(top = 14.dp))
        }
        Spacer(Modifier.height(Space.xs))
    },
    actions = {
        ActionButton(R.string.step2_open, { actions.onVisitSettings(GuideGoal.TURN_ON_WIRELESS_DEBUGGING) })
        TextButton(if (state.isStillOff) R.string.setup_go_on_anyway else R.string.setup_done_before, actions.onSkip)
    }
)

/** Said on its own, because Android only shows a dead switch when Wi-Fi is missing. */
@Composable
private fun WifiNeeded(wifi: SwitchState, modifier: Modifier) {
    val colors = AOTurboTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.field)
            .background(colors.card)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { }
    ) {
        LineIcon(R.drawable.ic_wifi)
        RowTexts(
            stringResource(R.string.step2_wifi_needed),
            stringResource(if (wifi == SwitchState.ON) R.string.step2_wifi_ok else R.string.step2_wifi_unknown),
            Modifier.weight(1f)
        )
        if (wifi == SwitchState.ON) DoneMark()
    }
}

// Step 3

@Composable
private fun PairingPage(state: SetupUiState, actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(R.string.step3_title),
    body = stringResource(R.string.step3_body),
    modifier = modifier,
    onBack = actions.onBack,
    step = 3,
    news = state.news,
    picture = {
        CodePicture()
        if (!isPictureCompact()) CodeNotificationPicture(Modifier.padding(top = Space.xs))
    },
    content = {
        NumberedSteps(
            listOf(
                StepText(stringResource(R.string.step3_tap_pair)),
                StepText(stringResource(R.string.step3_type), stringResource(R.string.step3_type_hint))
            ),
            Modifier.padding(top = Space.md)
        )
        if (state.maker == PhoneMaker.XIAOMI) {
            SetupTip(stringResource(R.string.step3_xiaomi), Modifier.padding(top = 14.dp))
        }
        SetupChoice(
            stringResource(R.string.step3_by_hand),
            stringResource(R.string.step3_by_hand_action),
            { actions.onOpen(SetupStep.PAIR_IN_APP) },
            Modifier.padding(top = Space.xs)
        )
    },
    actions = {
        ActionButton(R.string.step3_get_code, { actions.onVisitSettings(GuideGoal.PAIR) })
        TextButton(R.string.step3_paired_before, actions.onConnect)
    }
)

@Composable
private fun CodeRefusedPage(actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(R.string.refused_code_title),
    body = stringResource(R.string.refused_code_body),
    modifier = modifier,
    onBack = actions.onBack,
    step = 3,
    picture = { CodePicture(isOld = true) },
    actions = {
        ActionButton(R.string.refused_code_again, { actions.onVisitSettings(GuideGoal.PAIR) }, R.drawable.ic_refresh)
        TextButton(R.string.refused_code_by_hand, { actions.onOpen(SetupStep.PAIR_IN_APP) })
    }
)

@Composable
private fun AllSetPage(apps: List<OrbitApp?>, actions: SetupActions, modifier: Modifier) = SetupPage(
    title = stringResource(R.string.allset_title),
    body = stringResource(R.string.allset_body),
    modifier = modifier,
    step = ALL_STEPS_DONE,
    picture = { AppOrbit(apps, ring = OrbitRing.Searching, isTurning = true) },
    isPictureNeeded = true,
    actions = { TextButton(R.string.action_cancel, actions.onCancelConnect) }
)

// After Disconnect

@Composable
private fun DisconnectedPage(state: SetupUiState, apps: List<OrbitApp?>, actions: SetupActions, modifier: Modifier) {
    val isStillOn = state.wirelessDebugging == SwitchState.ON
    SetupPage(
        title = stringResource(R.string.disconnected_title),
        body = stringResource(if (isStillOn) R.string.disconnected_still_on else R.string.disconnected_body),
        modifier = modifier,
        picture = { AppOrbit(apps, isDimmed = true) },
        isPictureNeeded = true,
        actions = {
            if (isStillOn) {
                AppButton(
                    stringResource(R.string.action_open_developer_options),
                    { actions.onVisitSettings(GuideGoal.TURN_OFF) },
                    Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_open_outside
                )
            } else {
                AppButton(stringResource(R.string.disconnected_close), actions.onCloseApp, Modifier.fillMaxWidth())
            }
            TextButton(R.string.action_connect_again, actions.onConnect)
        }
    )
}

@Composable
internal fun ActionButton(text: Int, onClick: () -> Unit, icon: Int? = null, isBusy: Boolean = false) =
    AppButton(stringResource(text), onClick, Modifier.fillMaxWidth(), ButtonKind.ACTION, icon, isBusy = isBusy)

@Composable
internal fun TextButton(text: Int, onClick: () -> Unit, icon: Int? = null) =
    AppButton(stringResource(text), onClick, Modifier.fillMaxWidth(), ButtonKind.TEXT, icon)

/** On phones of middle height only the part of the picture that has to be pressed stays. */
@Composable
private fun isPictureCompact(): Boolean = AOTurboTheme.window.height < 800.dp
