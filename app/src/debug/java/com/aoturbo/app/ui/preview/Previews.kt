package com.aoturbo.app.ui.preview

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.content.res.Configuration.UI_MODE_TYPE_NORMAL
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.setup.PhoneMaker
import com.aoturbo.app.domain.setup.SwitchState
import com.aoturbo.app.ui.MainScaffold
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.apps.AppsActions
import com.aoturbo.app.ui.apps.AppsScreen
import com.aoturbo.app.ui.cleanup.CleanUpActions
import com.aoturbo.app.ui.cleanup.CleanUpScreen
import com.aoturbo.app.ui.cleanup.CleanUpUiState
import com.aoturbo.app.ui.cleanup.SleepPickerScreen
import com.aoturbo.app.ui.cleanup.SleptApp
import com.aoturbo.app.ui.components.LocalSampleIcons
import com.aoturbo.app.ui.home.HomeActions
import com.aoturbo.app.ui.home.HomeScreen
import com.aoturbo.app.ui.home.orbitApps
import com.aoturbo.app.ui.navigation.Tab
import com.aoturbo.app.ui.settings.ActivityLogScreen
import com.aoturbo.app.ui.settings.OneTapSwitchScreen
import com.aoturbo.app.ui.settings.PrivacyScreen
import com.aoturbo.app.ui.settings.SettingsActions
import com.aoturbo.app.ui.settings.SettingsScreen
import com.aoturbo.app.ui.setup.SetupActions
import com.aoturbo.app.ui.setup.SetupScreen
import com.aoturbo.app.ui.setup.SetupStep
import com.aoturbo.app.ui.setup.SetupUiState
import com.aoturbo.app.ui.theme.AOTurboTheme

/*
 * Every screen with made-up data. Look at a changed screen in all of these before you send it:
 * dark, a small phone with the largest text, a phone held sideways, and a tablet.
 */

@Preview(name = "Phone", device = "spec:width=390dp,height=844dp")
@Preview(name = "Dark", device = "spec:width=390dp,height=844dp", uiMode = UI_MODE_NIGHT_YES or UI_MODE_TYPE_NORMAL)
@Preview(name = "Small, large text", device = "spec:width=320dp,height=640dp", fontScale = 2f)
@Preview(name = "Sideways", device = "spec:width=780dp,height=360dp")
@Preview(name = "Tablet", device = "spec:width=1280dp,height=800dp")
annotation class ScreenPreviews

/** The theme with letters instead of icons, because a preview has no installed apps. */
@Composable
fun PreviewTheme(content: @Composable () -> Unit) = AOTurboTheme {
    CompositionLocalProvider(LocalSampleIcons provides { null }, content = content)
}

@Composable
private fun OnTab(tab: Tab, state: MainUiState, content: @Composable () -> Unit) = PreviewTheme {
    MainScaffold(tab, onTab = {}, run = state.run, showsNavigation = state.isConnected) { content() }
}

@Composable
private fun Home(state: MainUiState) = OnTab(Tab.HOME, state) { HomeScreen(state, HomeActions()) }

@Composable
private fun Setup(step: SetupStep, state: SetupUiState = SetupUiState()) = PreviewTheme {
    val phone = state.copy(maker = PhoneMaker.TRANSSION, wifi = if (state.wifi == SwitchState.OFF) SwitchState.OFF else SwitchState.ON)
    SetupScreen(step, phone, SampleData.offline.orbitApps(), SetupActions())
}

@ScreenPreviews
@Composable
private fun HomePreview() = Home(SampleData.connected)

@Preview
@Composable
private fun HomeRunningPreview() = Home(SampleData.running(done = 3))

@Preview
@Composable
private fun HomeCoolingDownPreview() = Home(SampleData.running(done = 7, isCoolingDown = true))

@Preview
@Composable
private fun HomeFinishedPreview() = Home(SampleData.finished)

@Preview
@Composable
private fun HomeRefusalsPreview() = Home(SampleData.finishedWithRefusals)

@Preview
@Composable
private fun HomeAllOptimizedPreview() = Home(SampleData.allOptimized)

@ScreenPreviews
@Composable
private fun HomeOfflinePreview() = Home(SampleData.offline)

@ScreenPreviews
@Composable
private fun AppsPreview() = OnTab(Tab.APPS, SampleData.connected) { AppsScreen(SampleData.connected, AppsActions()) }

@ScreenPreviews
@Composable
private fun CleanUpPreview() = OnTab(Tab.CLEAN_UP, SampleData.connected) {
    CleanUpScreen(
        CleanUpUiState(sleptApps = listOf(SleptApp("com.example.notes", 10_001, StandbyBucket.ACTIVE))),
        SampleData.connected.storage,
        SampleData.connected.awakeApps,
        isRunning = false,
        CleanUpActions()
    )
}

@Preview
@Composable
private fun SleepPickerPreview() = PreviewTheme { SleepPickerScreen(SampleData.connected.awakeApps, onBack = {}, onSleep = {}) }

@ScreenPreviews
@Composable
private fun SettingsPreview() = PreviewTheme {
    SettingsScreen(SampleData.connected.settings, isConnected = true, protectedCount = 5, batteryTempC = 34.2f, "1.2.0", SettingsActions())
}

@Preview
@Composable
private fun PrivacyPreview() = PreviewTheme { PrivacyScreen(onBack = {}) }

@Preview
@Composable
private fun ActivityLogPreview() = PreviewTheme { ActivityLogScreen(SampleData.connected.log, onBack = {}, onCopy = {}) }

@Preview
@Composable
private fun OneTapSwitchPreview() = PreviewTheme { OneTapSwitchScreen(onBack = {}, onOpenDeveloperOptions = {}) }

@ScreenPreviews
@Composable
private fun WelcomePreview() = Setup(SetupStep.WELCOME)

@ScreenPreviews
@Composable
private fun PlanPreview() = Setup(SetupStep.PLAN)

@ScreenPreviews
@Composable
private fun DeveloperOptionsPreview() = Setup(SetupStep.DEVELOPER_OPTIONS)

@ScreenPreviews
@Composable
private fun WirelessDebuggingPreview() = Setup(SetupStep.WIRELESS_DEBUGGING)

@Preview
@Composable
private fun NoWifiPreview() = Setup(SetupStep.WIRELESS_DEBUGGING, SetupUiState(wifi = SwitchState.OFF))

@ScreenPreviews
@Composable
private fun PairingPreview() = Setup(SetupStep.PAIRING)

@ScreenPreviews
@Composable
private fun PairInAppPreview() = Setup(SetupStep.PAIR_IN_APP)

@Preview
@Composable
private fun CodeRefusedPreview() = Setup(SetupStep.CODE_REFUSED)

@Preview
@Composable
private fun PortByHandPreview() = Setup(SetupStep.PORT_BY_HAND)

@Preview
@Composable
private fun DisconnectedPreview() = Setup(SetupStep.DISCONNECTED)
