package com.aoturbo.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aoturbo.app.BuildConfig
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.PhoneMaker
import com.aoturbo.app.ui.apps.AppDetail
import com.aoturbo.app.ui.apps.AppDetailActions
import com.aoturbo.app.ui.apps.AppDetailPane
import com.aoturbo.app.ui.apps.AppFilter
import com.aoturbo.app.ui.apps.AppPowerViewModel
import com.aoturbo.app.ui.apps.AppsActions
import com.aoturbo.app.ui.apps.AppsScreen
import com.aoturbo.app.ui.cleanup.CleanUpActions
import com.aoturbo.app.ui.cleanup.CleanUpScreen
import com.aoturbo.app.ui.cleanup.CleanUpViewModel
import com.aoturbo.app.ui.cleanup.SleepPickerScreen
import com.aoturbo.app.ui.components.AppSheet
import com.aoturbo.app.ui.home.HomeActions
import com.aoturbo.app.ui.home.HomeScreen
import com.aoturbo.app.ui.home.orbitApps
import com.aoturbo.app.ui.navigation.NavState
import com.aoturbo.app.ui.navigation.Page
import com.aoturbo.app.ui.navigation.Sheet
import com.aoturbo.app.ui.navigation.Tab
import com.aoturbo.app.ui.settings.ActivityLogScreen
import com.aoturbo.app.ui.settings.OneTapSwitchScreen
import com.aoturbo.app.ui.settings.PrivacyScreen
import com.aoturbo.app.ui.settings.SettingsActions
import com.aoturbo.app.ui.settings.SettingsScreen
import com.aoturbo.app.ui.setup.SetupActions
import com.aoturbo.app.ui.setup.SetupScreen
import com.aoturbo.app.ui.setup.SetupStep
import com.aoturbo.app.ui.setup.SetupViewModel
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.LocalMotionEnabled
import com.aoturbo.app.ui.theme.Motion

/** The view models and phone actions that the screens are wired to. */
class RootDependencies(
    val main: MainViewModel,
    val setup: SetupViewModel,
    val power: AppPowerViewModel,
    val cleanUp: CleanUpViewModel,
    val messages: UiMessages,
    val phone: PhoneActions
)

/**
 * Decides which screen shows and connects each one to its view model. This is the only composable that
 * knows view models. Every screen below it gets plain state and callbacks.
 */
@Composable
fun AOTurboRoot(dependencies: RootDependencies) {
    val main = dependencies.main
    val setup = dependencies.setup
    val phone = dependencies.phone
    val state by main.ui.collectAsStateWithLifecycle()
    val setupState by setup.ui.collectAsStateWithLifecycle()
    val isRefusalShown by dependencies.messages.isRefusalShown.collectAsStateWithLifecycle()
    var nav by rememberSaveable(stateSaver = NavState.Saver) { mutableStateOf(NavState()) }

    val askForNotifications = rememberNotificationRequest(setupState.areNotificationsOn)
    val visitSettings: (GuideGoal) -> Unit = { goal ->
        setup.onLeaveFor(goal)
        phone.openSettingsFor(goal, setupState.maker)
    }
    val setupActions = SetupActions(
        onBack = { setup.back() },
        onOpen = { step -> if (step in guidedSteps) askForNotifications { setup.open(step) } else setup.open(step) },
        onStart = { askForNotifications(setup::start) },
        onSkip = setup::skip,
        onPrivacy = { nav = nav.open(Page.PRIVACY) },
        onChangePhone = { nav = nav.open(Sheet.PHONE_MAKERS) },
        onVisitSettings = visitSettings,
        onOpenWifi = phone::openWifi,
        onTurnOnNotifications = phone::openNotificationSettings,
        onPairInApp = setup::pairInApp,
        onConnectByPort = setup::connectByPort,
        onConnect = setup::connect,
        onCancelConnect = setup::cancelConnect,
        onCloseApp = {
            setup.closeDisconnected()
            phone.closeApp()
        }
    )

    LaunchedEffect(state.isConnected) { if (!state.isConnected) nav = nav.afterDisconnect() }
    // Runs only while there is something to go back to. Otherwise Android's own back gesture closes the app.
    val previous = nav.back()
    val step = setupState.step
    val canGoBackInSetup = step != null && step != SetupStep.WELCOME
    BackHandler(enabled = nav.page != null || previous != null || canGoBackInSetup) {
        when {
            nav.sheet != null || nav.pages.isNotEmpty() -> previous?.let { nav = it }
            canGoBackInSetup -> setup.back()
            previous != null -> nav = previous
        }
    }

    Box(Modifier.fillMaxSize()) {
        val duration = if (LocalMotionEnabled.current) Motion.SCREEN else 0
        Crossfade(nav.page to step, animationSpec = tween(duration), label = "screen") { (page, setupStep) ->
            when {
                page != null -> PageContent(page, state, dependencies, nav) { nav = it }
                setupStep != null -> SetupScreen(setupStep, setupState, state.orbitApps(), setupActions)
                else -> TabContent(state, dependencies, nav, visitSettings) { nav = it }
            }
        }
        Messages(state.run, nav, step, dependencies.messages)
    }

    Sheets(state, dependencies, nav, setupState.maker, visitSettings) { nav = it }
    if (isRefusalShown) {
        RefusedSheet(
            maker = setupState.maker,
            onDismiss = dependencies.messages::dismissRefusal,
            onOpenDeveloperOptions = {
                dependencies.messages.dismissRefusal()
                phone.openDeveloperOptions()
            }
        )
    }
}

/** These steps leave the app, so AOTurbo needs its notification to show what to do there. */
private val guidedSteps = setOf(SetupStep.DEVELOPER_OPTIONS, SetupStep.WIRELESS_DEBUGGING, SetupStep.PAIRING)

/** Asks once, right before the first step that uses a notification, and goes on with either answer. */
@Composable
private fun rememberNotificationRequest(areNotificationsOn: Boolean): (then: () -> Unit) -> Unit {
    var wasAsked by rememberSaveable { mutableStateOf(false) }
    var next by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        next?.invoke()
        next = null
    }
    return { then ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !areNotificationsOn && !wasAsked) {
            wasAsked = true
            next = then
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            then()
        }
    }
}

@Composable
private fun TabContent(
    state: MainUiState,
    dependencies: RootDependencies,
    nav: NavState,
    visitSettings: (GuideGoal) -> Unit,
    onNavigate: (NavState) -> Unit
) {
    val main = dependencies.main
    val hasTwoColumns = AOTurboTheme.window.isWide
    val openApp = { packageName: String -> onNavigate(nav.openApp(packageName, hasTwoColumns)) }
    val openDisconnect = { onNavigate(nav.open(Sheet.DISCONNECT)) }
    // Each tab keeps its place in the list while another one is open.
    val tabStates = rememberSaveableStateHolder()

    MainScaffold(
        tab = nav.tab,
        onTab = { tab ->
            // The result of a run stays on Home until the person has seen it and goes on.
            if (nav.tab == Tab.HOME && tab != Tab.HOME) main.dismissResult()
            onNavigate(nav.select(tab))
        },
        run = state.run,
        showsNavigation = state.isConnected
    ) { tab ->
        tabStates.SaveableStateProvider(tab) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    state,
                    homeActions(state, dependencies, nav, visitSettings, openApp, openDisconnect, onNavigate)
                )
                Tab.APPS -> AppsTab(state, dependencies, nav.openApp.takeIf { hasTwoColumns }, hasTwoColumns, openApp, openDisconnect)
                Tab.CLEAN_UP -> {
                    val cleanUp = dependencies.cleanUp
                    val cleanUpState by cleanUp.ui.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { cleanUp.refresh() }
                    CleanUpScreen(
                        state = cleanUpState,
                        storage = state.storage,
                        awakeApps = state.awakeApps,
                        isRunning = state.run.isRunning,
                        actions = CleanUpActions(
                            onClearFiles = cleanUp::clearTemporaryFiles,
                            onTrimStorage = cleanUp::trimStorage,
                            onChooseSleep = { onNavigate(nav.open(Page.SLEEP_PICKER)) },
                            onWakeAgain = cleanUp::wakeAgain,
                            onDisconnect = openDisconnect
                        )
                    )
                }
            }
        }
    }
}

private fun homeActions(
    state: MainUiState,
    dependencies: RootDependencies,
    nav: NavState,
    visitSettings: (GuideGoal) -> Unit,
    openApp: (String) -> Unit,
    openDisconnect: () -> Unit,
    onNavigate: (NavState) -> Unit
): HomeActions {
    val main = dependencies.main
    return HomeActions(
        onOptimize = main::optimizeUnoptimized,
        onOptimizePartial = main::optimizePartial,
        onRetryRefused = main::retryRefused,
        onStop = main::stopRun,
        onCheckAgain = main::checkAgain,
        onStayConnected = main::dismissResult,
        onDisconnect = openDisconnect,
        onOpenList = { status ->
            main.setSearchQuery("")
            main.setFilter(status?.let(AppFilter::of) ?: AppFilter.ALL)
            main.dismissResult()
            onNavigate(nav.select(Tab.APPS))
        },
        onOpenApp = openApp,
        onOpenCleanUp = { onNavigate(nav.select(Tab.CLEAN_UP)) },
        onChooseSleep = { onNavigate(nav.open(Page.SLEEP_PICKER)) },
        onOpenSettings = { onNavigate(nav.open(Page.SETTINGS)) },
        onOpenLog = { onNavigate(nav.open(Page.ACTIVITY_LOG)) },
        onConnect = dependencies.setup::connect,
        onCancelConnect = dependencies.setup::cancelConnect,
        onOpenWifi = dependencies.phone::openWifi,
        onOpenDeveloperOptions = { visitSettings(GuideGoal.TURN_ON_AGAIN) },
        onHavingTrouble = { onNavigate(nav.open(Sheet.TROUBLE)) }
    )
}

@Composable
private fun AppsTab(
    state: MainUiState,
    dependencies: RootDependencies,
    selected: String?,
    hasTwoColumns: Boolean,
    openApp: (String) -> Unit,
    openDisconnect: () -> Unit
) {
    val main = dependencies.main
    val actions = AppsActions(
        onFilter = main::setFilter,
        onSearch = main::setSearchQuery,
        onOpen = { openApp(it.packageName) },
        onOptimize = main::compileSingle,
        onOptimizeAll = main::optimize,
        onCheckAgain = main::checkAgain,
        onDisconnect = openDisconnect
    )
    if (!hasTwoColumns) {
        AppsScreen(state, actions)
        return
    }
    val app = state.appWith(selected) ?: state.shownApps.firstOrNull()
    Row(Modifier.fillMaxSize()) {
        AppsScreen(state, actions, Modifier.weight(1f), selectedPackage = app?.packageName)
        AppDetailPane(Modifier.weight(1f)) {
            if (app != null) AppDetailContent(app, state, dependencies, onClose = null)
        }
    }
}

@Composable
private fun AppDetailContent(app: AppDexInfo, state: MainUiState, dependencies: RootDependencies, onClose: (() -> Unit)?) {
    val main = dependencies.main
    val powerViewModel = dependencies.power
    val power by powerViewModel.power.collectAsStateWithLifecycle()
    val mayChangePower = state.rules.mayChangePower(app)
    LaunchedEffect(app.packageName, mayChangePower) { powerViewModel.load(app) }
    AppDetail(
        app = app,
        rules = state.rules,
        power = power,
        isRunning = state.run.isRunning,
        actions = AppDetailActions(
            onOptimize = {
                main.compileSingle(app)
                onClose?.invoke()
            },
            onPin = { main.setPinned(app, it) },
            onProtect = { main.setProtected(app, it) },
            onSetBucket = { powerViewModel.setAppStandbyBucket(app, it) },
            onStopBackgroundWork = { powerViewModel.setAppBackgroundRestricted(app, it) },
            onBlockBackgroundData = { powerViewModel.setAppBackgroundDataBlocked(app, it) },
            onResetPower = { powerViewModel.resetAppPower(app) }
        ),
        onClose = onClose
    )
}

private fun MainUiState.appWith(packageName: String?): AppDexInfo? =
    packageName?.let { name -> catalog.apps.firstOrNull { it.packageName == name } }

@Composable
private fun PageContent(
    page: Page,
    state: MainUiState,
    dependencies: RootDependencies,
    nav: NavState,
    onNavigate: (NavState) -> Unit
) {
    val main = dependencies.main
    val phone = dependencies.phone
    val back = { nav.back()?.let(onNavigate) ?: Unit }
    when (page) {
        Page.SETTINGS -> SettingsScreen(
            settings = state.settings,
            isConnected = state.isConnected,
            protectedCount = state.protectedCount,
            batteryTempC = state.batteryTempC,
            versionName = BuildConfig.VERSION_NAME,
            actions = SettingsActions(
                onBack = back,
                onMode = main::setCompileMode,
                onAddOnParts = main::setIncludeSecondaryDex,
                onShield = { isOn -> if (isOn) main.setProtectSensitiveApps(true) else onNavigate(nav.open(Sheet.SHIELD)) },
                onTheme = main::setTheme,
                onDisconnect = { onNavigate(nav.open(Sheet.DISCONNECT)) },
                onOneTapSwitch = { onNavigate(nav.open(Page.ONE_TAP_SWITCH)) },
                onDeveloperOptions = phone::openDeveloperOptions,
                onPrivacy = { onNavigate(nav.open(Page.PRIVACY)) },
                onActivityLog = { onNavigate(nav.open(Page.ACTIVITY_LOG)) }
            )
        )
        Page.PRIVACY -> PrivacyScreen(back)
        Page.ACTIVITY_LOG -> {
            val label = stringResource(R.string.log_title)
            ActivityLogScreen(
                entries = state.log,
                onBack = back,
                onCopy = { text ->
                    phone.copy(label, text)
                    dependencies.messages.show(UiMessage.LOG_COPIED)
                }
            )
        }
        Page.ONE_TAP_SWITCH -> OneTapSwitchScreen(back, phone::openDeveloperOptions)
        Page.SLEEP_PICKER -> SleepPickerScreen(
            apps = state.awakeApps,
            onBack = back,
            onSleep = { apps ->
                dependencies.cleanUp.putToSleep(apps)
                onNavigate((nav.back() ?: nav).select(Tab.CLEAN_UP))
            }
        )
    }
}

@Composable
private fun Sheets(
    state: MainUiState,
    dependencies: RootDependencies,
    nav: NavState,
    maker: PhoneMaker,
    visitSettings: (GuideGoal) -> Unit,
    onNavigate: (NavState) -> Unit
) {
    val setup = dependencies.setup
    val close = { onNavigate(nav.closeSheet()) }
    /** Closes the sheet and every page below it, then goes on. */
    fun leaveFor(action: () -> Unit) {
        onNavigate(NavState())
        action()
    }
    when (nav.sheet) {
        Sheet.APP -> {
            val app = state.appWith(nav.openApp) ?: return
            AppSheet(close) { AppDetailContent(app, state, dependencies, onClose = close) }
        }
        Sheet.DISCONNECT -> DisconnectSheet(
            onDismiss = {
                dependencies.main.dismissResult()
                close()
            },
            onDisconnect = {
                leaveFor {
                    setup.disconnect()
                    visitSettings(GuideGoal.TURN_OFF)
                }
            },
            onOneTapSwitch = { onNavigate(nav.open(Page.ONE_TAP_SWITCH)) }
        )
        Sheet.SHIELD -> ShieldSheet(
            onDismiss = close,
            onTurnOff = {
                dependencies.main.setProtectSensitiveApps(false)
                close()
            }
        )
        Sheet.TROUBLE -> TroubleSheet(
            maker = maker,
            onDismiss = close,
            onLookAgain = { leaveFor(setup::connect) },
            onTypePort = { leaveFor { setup.open(SetupStep.PORT_BY_HAND) } },
            onPairAgain = { leaveFor { setup.open(SetupStep.PAIRING) } },
            onFindDeveloperOptions = { leaveFor { setup.open(SetupStep.DEVELOPER_OPTIONS) } }
        )
        Sheet.PHONE_MAKERS -> PhoneMakerSheet(
            selected = maker,
            onDismiss = close,
            onSelect = {
                setup.choosePhoneMaker(it)
                close()
            }
        )
        null -> Unit
    }
}

/** Short messages, and one line when a run ends while another tab is open. */
@Composable
private fun BoxScope.Messages(
    run: OptimizationRun,
    nav: NavState,
    step: SetupStep?,
    messages: UiMessages
) {
    val message by messages.current.collectAsStateWithLifecycle()
    var wasRunning by remember { mutableStateOf(run.isRunning) }
    var endedElsewhere by remember { mutableStateOf<OptimizationRun?>(null) }
    LaunchedEffect(run.phase) {
        if (wasRunning && run.phase == OptimizationRun.Phase.FINISHED && nav.tab != Tab.HOME) endedElsewhere = run
        wasRunning = run.isRunning
    }
    val ended = endedElsewhere?.let {
        val words = if (it.mode == CompileMode.SPEED) R.plurals.note_done_title else R.plurals.note_done_title_partial
        pluralStringResource(words, it.doneCount, it.doneCount)
    }
    val hasBottomTabs = step == null && nav.page == null && !AOTurboTheme.window.hasRail
    MessageBar(
        text = message?.let { stringResource(it.text) } ?: ended,
        onGone = {
            messages.dismiss()
            endedElsewhere = null
        },
        bottomSpace = if (hasBottomTabs) 88.dp else 20.dp
    )
}
