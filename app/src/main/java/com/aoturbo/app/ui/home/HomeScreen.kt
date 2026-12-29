package com.aoturbo.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.setup.MissingPiece
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.ButtonKind
import com.aoturbo.app.ui.components.ChipState
import com.aoturbo.app.ui.components.HomeTopBar
import com.aoturbo.app.ui.components.StatusBarShade
import com.aoturbo.app.ui.components.announceChanges
import com.aoturbo.app.ui.components.shortDate
import com.aoturbo.app.ui.components.skyBackground
import com.aoturbo.app.ui.components.temperature
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Space

/** What can be pressed on Home. */
@Immutable
class HomeActions(
    val onOptimize: () -> Unit = {},
    val onOptimizePartial: () -> Unit = {},
    val onRetryRefused: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onCheckAgain: () -> Unit = {},
    val onStayConnected: () -> Unit = {},
    val onDisconnect: () -> Unit = {},
    val onOpenList: (AppStatus?) -> Unit = {},
    val onOpenApp: (packageName: String) -> Unit = {},
    val onOpenCleanUp: () -> Unit = {},
    val onChooseSleep: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onOpenLog: () -> Unit = {},
    val onConnect: () -> Unit = {},
    val onCancelConnect: () -> Unit = {},
    val onOpenWifi: () -> Unit = {},
    val onOpenDeveloperOptions: () -> Unit = {},
    val onHavingTrouble: () -> Unit = {}
)

/** Home answers one question: is there something to do? A picture, one line, one button. Everything else is below. */
@Composable
fun HomeScreen(state: MainUiState, actions: HomeActions, modifier: Modifier = Modifier) {
    val hero = state.homeHero()
    val window = AOTurboTheme.window
    val topInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End)

    if (window.isWide) {
        Row(modifier.fillMaxSize().skyBackground().windowInsetsPadding(topInsets)) {
            Column(
                Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 40.dp)
            ) {
                HomeBar(hero, actions)
                HeroPortrait(state, hero, actions, Modifier.align(Alignment.CenterHorizontally).padding(vertical = Space.xxl))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.xl, vertical = Space.lg)
            ) {
                BelowHero(state, hero, actions)
            }
        }
        return
    }

    Box(modifier.fillMaxSize().skyBackground()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(topInsets)
        ) {
            Column(Modifier.padding(start = window.gutter, end = window.gutter, bottom = 10.dp)) {
                HomeBar(hero, actions)
                if (window.isShort) HeroSideways(state, hero, actions) else HeroPortrait(state, hero, actions, Modifier.fillMaxWidth())
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier.padding(start = window.cardGutter, end = window.cardGutter, top = Space.xs, bottom = 22.dp)
            ) {
                BelowHero(state, hero, actions)
            }
        }
        StatusBarShade()
    }
}

@Composable
private fun HomeBar(hero: HomeHero, actions: HomeActions) {
    val chip = when (hero) {
        is HomeHero.Connecting -> ChipState.CONNECTING
        is HomeHero.NotConnected, is HomeHero.ConnectionLost -> ChipState.NOT_CONNECTED
        else -> ChipState.CONNECTED
    }
    HomeTopBar(
        chip = chip,
        onChipClick = actions.onDisconnect.takeIf { chip == ChipState.CONNECTED },
        onSettings = actions.onOpenSettings
    )
}

@Composable
private fun HeroPortrait(state: MainUiState, hero: HomeHero, actions: HomeActions, modifier: Modifier) {
    Column(modifier.widthIn(max = HERO_MAX_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
        HeroPicture(state, hero)
        HeroTitle(heroTitle(hero), Modifier.padding(top = 6.dp))
        HeroWords(hero, actions, Modifier.padding(top = 6.dp))
    }
}

/** A phone held sideways: the picture on the left, words and button on the right. */
@Composable
private fun HeroSideways(state: MainUiState, hero: HomeHero, actions: HomeActions) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
        Box(Modifier.weight(1f)) { HeroPicture(state, hero) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            HeroTitle(heroTitle(hero))
            HeroWords(hero, actions)
        }
    }
}

@Composable
private fun HeroPicture(state: MainUiState, hero: HomeHero) {
    val center = when (hero) {
        is HomeHero.Running -> OrbitCenter.App(hero.app.packageName, hero.app.appName)
        is HomeHero.CoolingDown -> OrbitCenter.Hot
        is HomeHero.CheckFailed, is HomeHero.Refused -> OrbitCenter.Problem
        else -> OrbitCenter.Logo
    }
    val ring = when (hero) {
        is HomeHero.Checking, is HomeHero.Connecting -> OrbitRing.Searching
        is HomeHero.Running ->
            if (hero.total == 1) OrbitRing.Searching else OrbitRing.Progress(hero.done / hero.total.toFloat())
        is HomeHero.CoolingDown -> OrbitRing.Progress(hero.done / hero.total.toFloat(), isPaused = true)
        is HomeHero.Finished, is HomeHero.AllDone -> OrbitRing.Complete
        else -> OrbitRing.None
    }
    AppOrbit(
        apps = state.orbitApps(),
        center = center,
        ring = ring,
        isTurning = hero.isWorking,
        isDimmed = hero is HomeHero.NotConnected || hero is HomeHero.ConnectionLost
    )
}

@Composable
private fun HeroTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = AOTurboTheme.type.display,
        color = AOTurboTheme.colors.ink,
        textAlign = TextAlign.Center,
        modifier = modifier
            .widthIn(max = 420.dp)
            .semantics { heading() }
            .announceChanges()
    )
}

@Composable
private fun heroTitle(hero: HomeHero): String = when (hero) {
    HomeHero.Checking -> stringResource(R.string.home_checking_title)
    HomeHero.CheckFailed -> stringResource(R.string.home_failed_title)
    is HomeHero.Running -> when {
        hero.total == 1 -> stringResource(R.string.home_running_one_title, hero.app.appName)
        hero.mode == CompileMode.SPEED -> stringResource(R.string.home_running_count, hero.done, hero.total)
        else -> stringResource(R.string.home_running_count_partial, hero.done, hero.total)
    }
    is HomeHero.CoolingDown -> stringResource(R.string.home_hot_title, temperature(hero.tempC))
    is HomeHero.Finished -> pluralStringResource(
        if (hero.mode == CompileMode.SPEED) R.plurals.home_all_done_title else R.plurals.home_finished_title_partial,
        hero.done,
        hero.done
    )
    is HomeHero.Refused -> hero.apps.singleOrNull()?.let { stringResource(R.string.home_refused_one_title, it.appName) }
        ?: pluralStringResource(R.plurals.home_refused_title, hero.apps.size, hero.apps.size)
    is HomeHero.Stopped -> stringResource(
        if (hero.mode == CompileMode.SPEED) R.string.home_running_count else R.string.home_running_count_partial,
        hero.done,
        hero.total
    )
    is HomeHero.Unoptimized -> pluralStringResource(R.plurals.home_unoptimized_title, hero.count, hero.count)
    is HomeHero.Partial -> pluralStringResource(R.plurals.home_partial_title, hero.count, hero.count)
    is HomeHero.AllDone -> pluralStringResource(R.plurals.home_all_done_title, hero.count, hero.count)
    HomeHero.Connecting -> stringResource(R.string.off_connecting_title)
    is HomeHero.NotConnected -> offlineTitle(hero.headline)
    is HomeHero.ConnectionLost -> offlineTitle(hero.headline)
}

@Composable
private fun offlineTitle(headline: OfflineHeadline): String = when (headline) {
    is OfflineHeadline.UpdatedSinceLastTime ->
        pluralStringResource(R.plurals.off_updated_title, headline.count, headline.count)
    is OfflineHeadline.OptimizedLastTime ->
        pluralStringResource(R.plurals.off_optimized_title, headline.count, headline.count)
    OfflineHeadline.Unknown -> stringResource(R.string.off_plain_title)
}

@Composable
private fun HeroWords(hero: HomeHero, actions: HomeActions, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.widthIn(max = 420.dp).fillMaxWidth()
    ) {
        HeroSentence(hero)
        Spacer(Modifier.height(14.dp))
        HeroButtons(hero, actions)
    }
}

@Composable
private fun HeroSentence(hero: HomeHero) {
    val (lead, body) = when (hero) {
        HomeHero.Checking -> null to stringResource(R.string.home_checking_body)
        HomeHero.CheckFailed -> null to stringResource(R.string.home_failed_body)
        is HomeHero.Running ->
            if (hero.total == 1) null to stringResource(R.string.home_running_one_body)
            else hero.app.appName to stringResource(R.string.home_running_now)
        is HomeHero.CoolingDown ->
            stringResource(R.string.home_hot_lead) to stringResource(R.string.home_hot_body, hero.done, hero.total)
        is HomeHero.Finished -> null to buildString {
            append(pluralStringResource(R.plurals.home_finished_body, hero.done))
            if (hero.refused > 0) {
                append(' ')
                append(pluralStringResource(R.plurals.home_finished_refused, hero.refused, hero.refused))
            }
        }
        is HomeHero.Refused -> null to pluralStringResource(R.plurals.home_refused_body, hero.apps.size)
        is HomeHero.Stopped ->
            null to stringResource(if (hero.done == 0) R.string.home_stopped_none else R.string.home_stopped_body)
        is HomeHero.Unoptimized -> null to pluralStringResource(R.plurals.home_unoptimized_body, hero.count)
        is HomeHero.Partial -> null to stringResource(R.string.home_partial_body)
        is HomeHero.AllDone -> null to stringResource(R.string.home_all_done_body)
        HomeHero.Connecting -> null to stringResource(R.string.off_connecting_body)
        is HomeHero.ConnectionLost -> stringResource(R.string.off_lost_lead) to stringResource(R.string.off_lost_body)
        is HomeHero.NotConnected -> when (hero.missing) {
            MissingPiece.WIFI -> stringResource(R.string.off_wifi_lead) to stringResource(R.string.off_wifi_body)
            MissingPiece.DEVELOPER_OPTIONS ->
                stringResource(R.string.off_developer_lead) to stringResource(R.string.off_developer_body)
            MissingPiece.WIRELESS_DEBUGGING ->
                stringResource(R.string.off_wireless_lead) to stringResource(R.string.off_wireless_body)
            MissingPiece.NOTHING -> stringResource(R.string.off_ready_lead) to stringResource(R.string.off_ready_body)
            MissingPiece.CANNOT_TELL ->
                stringResource(R.string.off_unknown_lead) to stringResource(R.string.off_unknown_body)
        }
    }
    val type = AOTurboTheme.type
    val colors = AOTurboTheme.colors
    if (lead != null) Text(lead, style = type.rowTitle, color = colors.ink, textAlign = TextAlign.Center)
    Text(
        body,
        style = type.body.copy(fontSize = type.label.fontSize),
        color = colors.inkSoft,
        textAlign = TextAlign.Center
    )
}

/** At most one orange button. A second one is only words. */
@Composable
private fun ColumnScope.HeroButtons(hero: HomeHero, actions: HomeActions) {
    val full = Modifier.fillMaxWidth()
    when (hero) {
        HomeHero.Checking -> Spacer(Modifier.heightIn(min = 1.dp))
        HomeHero.CheckFailed -> {
            AppButton(stringResource(R.string.action_try_again), actions.onCheckAgain, full, icon = R.drawable.ic_refresh)
            TextAction(stringResource(R.string.home_failed_details), actions.onOpenLog)
        }
        is HomeHero.Running, is HomeHero.CoolingDown ->
            AppButton(stringResource(R.string.action_stop), actions.onStop, full, ButtonKind.QUIET, R.drawable.ic_stop)
        is HomeHero.Finished -> {
            AppButton(stringResource(R.string.action_disconnect), actions.onDisconnect, full, icon = R.drawable.ic_power)
            TextAction(stringResource(R.string.action_stay_connected), actions.onStayConnected)
        }
        is HomeHero.Refused -> {
            AppButton(stringResource(R.string.action_try_again), actions.onRetryRefused, full, icon = R.drawable.ic_refresh)
            TextAction(stringResource(R.string.action_stay_connected), actions.onStayConnected)
        }
        is HomeHero.Stopped -> {
            if (hero.waiting > 0) {
                val text = if (hero.done > 0) R.plurals.action_optimize_the_other else R.plurals.action_optimize_apps
                OptimizeButton(pluralStringResource(text, hero.waiting, hero.waiting), actions.onOptimize)
            }
            TextAction(stringResource(R.string.action_disconnect), actions.onDisconnect)
        }
        is HomeHero.Unoptimized ->
            OptimizeButton(pluralStringResource(R.plurals.action_optimize_apps, hero.count, hero.count), actions.onOptimize)
        is HomeHero.Partial ->
            OptimizeButton(pluralStringResource(R.plurals.action_optimize_fully, hero.count, hero.count), actions.onOptimizePartial)
        is HomeHero.AllDone ->
            AppButton(stringResource(R.string.action_check_again), actions.onCheckAgain, full, ButtonKind.CARD, R.drawable.ic_refresh)
        HomeHero.Connecting ->
            AppButton(stringResource(R.string.action_cancel), actions.onCancelConnect, full, ButtonKind.CARD)
        is HomeHero.ConnectionLost -> {
            AppButton(stringResource(R.string.action_connect_again), actions.onConnect, full, ButtonKind.ACTION, R.drawable.ic_refresh)
            TextAction(stringResource(R.string.action_open_developer_options), actions.onOpenDeveloperOptions)
        }
        is HomeHero.NotConnected -> when (hero.missing) {
            MissingPiece.WIFI ->
                AppButton(stringResource(R.string.off_wifi_action), actions.onOpenWifi, full, ButtonKind.ACTION, R.drawable.ic_wifi)
            MissingPiece.DEVELOPER_OPTIONS, MissingPiece.WIRELESS_DEBUGGING ->
                AppButton(stringResource(R.string.action_open_developer_options), actions.onOpenDeveloperOptions, full, ButtonKind.ACTION)
            MissingPiece.NOTHING ->
                AppButton(stringResource(R.string.action_connect), actions.onConnect, full, ButtonKind.ACTION)
            MissingPiece.CANNOT_TELL -> {
                AppButton(stringResource(R.string.action_connect), actions.onConnect, full, ButtonKind.ACTION)
                TextAction(stringResource(R.string.action_open_developer_options), actions.onOpenDeveloperOptions)
            }
        }
    }
}

@Composable
private fun OptimizeButton(text: String, onClick: () -> Unit) =
    AppButton(text, onClick, Modifier.fillMaxWidth(), ButtonKind.ACTION, R.drawable.ic_optimize)

@Composable
private fun TextAction(text: String, onClick: () -> Unit) =
    AppButton(text, onClick, Modifier.fillMaxWidth().padding(top = Space.xxs), ButtonKind.TEXT)

@Composable
private fun ColumnScope.BelowHero(state: MainUiState, hero: HomeHero, actions: HomeActions) {
    when (hero) {
        HomeHero.Checking -> WaitingCards()
        HomeHero.CheckFailed -> StorageOnly(state, actions)
        is HomeHero.Running, is HomeHero.CoolingDown -> RunCards(state, hero is HomeHero.CoolingDown)
        HomeHero.Connecting -> RecentlyUpdated(state.recentApps(), onOpen = null, onOpenAll = null)
        is HomeHero.NotConnected, is HomeHero.ConnectionLost -> {
            if (hero is HomeHero.NotConnected) {
                ReadinessList(state.readiness)
                AppButton(
                    stringResource(R.string.action_having_trouble),
                    actions.onHavingTrouble,
                    Modifier.fillMaxWidth(),
                    ButtonKind.TEXT
                )
            }
            RecentlyUpdated(state.recentApps(), onOpen = null, onOpenAll = null)
        }
        else -> {
            if (hero is HomeHero.Finished && hero.refused > 0) RefusedApps(state, actions)
            CountCards(state.countCards(hero), actions.onOpenList)
            PhoneCards(
                storage = state.storage,
                awakeApps = state.awakeApps.map { it.packageName to it.appName },
                isAwakeKnown = true,
                onStorage = actions.onOpenCleanUp,
                onAwake = if (state.awakeApps.isEmpty()) actions.onOpenCleanUp else actions.onChooseSleep
            )
            RecentlyUpdated(
                apps = state.recentApps(),
                onOpen = { actions.onOpenApp(it.packageName) },
                onOpenAll = { actions.onOpenList(null) }
            )
        }
    }
}

@Composable
private fun StorageOnly(state: MainUiState, actions: HomeActions) {
    PhoneCards(state.storage, emptyList(), isAwakeKnown = false, actions.onOpenCleanUp, onAwake = {})
}

@Composable
private fun RunCards(state: MainUiState, isCoolingDown: Boolean) {
    val run = state.run
    HeatCard(run.batteryTempC, isCoolingDown)
    if (run.finished.isNotEmpty()) {
        CardTitle(stringResource(R.string.home_just_optimized), Modifier.padding(horizontal = 6.dp))
        AppLines(
            run.finished.takeLast(LINES_SHOWN).reversed().map {
                val seconds = stringResource(R.string.home_took, it.durationMs / 1000f)
                AppLine(it.app.packageName, it.app.appName, seconds, isDone = true)
            }
        )
    }
    if (run.upNext.isNotEmpty()) {
        val updatedAt = state.catalog.apps.associate { it.packageName to it.lastUpdateTimeMs }
        CardTitle(stringResource(R.string.home_up_next), Modifier.padding(horizontal = 6.dp))
        AppLines(
            run.upNext.take(LINES_SHOWN).map { app ->
                val time = updatedAt[app.packageName] ?: 0L
                val note = if (time > 0L) stringResource(R.string.home_updated_on, shortDate(time)) else null
                AppLine(app.packageName, app.appName, note)
            }
        )
    }
}

@Composable
private fun RefusedApps(state: MainUiState, actions: HomeActions) {
    val note = stringResource(R.string.home_refused_row)
    CardTitle(stringResource(R.string.home_still_unoptimized), Modifier.padding(horizontal = 6.dp))
    AppLines(state.run.failed.take(REFUSED_SHOWN).map { AppLine(it.packageName, it.appName, note) })
    AppButton(
        stringResource(R.string.action_try_again),
        actions.onRetryRefused,
        Modifier.fillMaxWidth(),
        ButtonKind.QUIET,
        R.drawable.ic_refresh
    )
}

/** Every status except the one that the line above already counts. */
internal fun MainUiState.countCards(hero: HomeHero): List<CountCard> {
    val inHeadline = when (hero) {
        is HomeHero.Unoptimized -> AppStatus.UNOPTIMIZED
        is HomeHero.Partial -> AppStatus.PARTIALLY_OPTIMIZED
        is HomeHero.AllDone -> AppStatus.OPTIMIZED
        else -> null
    }
    val cards = listOf(
        AppStatus.OPTIMIZED,
        AppStatus.PARTIALLY_OPTIMIZED,
        AppStatus.UNOPTIMIZED,
        AppStatus.PROTECTED
    ).filter { it != inHeadline }
        .map { CountCard(count(it), it) }
        .filter { it.count > 0 }
    return if (cards.size < 3) cards + CountCard(userApps.size, status = null) else cards
}

/** The person's own apps by date, with a status only where AOTurbo knows it. */
internal fun MainUiState.recentApps(): List<RecentApp> {
    if (catalog.apps.isNotEmpty()) {
        return userApps
            .filterNot { isSelfPackage(it.packageName) }
            .sortedByDescending { it.lastUpdateTimeMs }
            .take(RECENT_SHOWN)
            .map { RecentApp(it.packageName, it.appName, rules.statusOf(it)) }
    }
    val lastCheckTime = settings.lastCheck?.timeMs ?: Long.MAX_VALUE
    return installedApps.take(RECENT_SHOWN).map { app ->
        val isLocked = app.packageName in settings.protectedApps || (settings.protectSensitiveApps && app.isProtected)
        val status = when {
            isLocked -> AppStatus.PROTECTED
            // An update always makes an app unoptimized. For the others, only a check can tell.
            app.lastUpdateTimeMs > lastCheckTime -> AppStatus.UNOPTIMIZED
            else -> null
        }
        RecentApp(app.packageName, app.appName, status)
    }
}

private val HERO_MAX_WIDTH = 560.dp
private const val LINES_SHOWN = 3
private const val REFUSED_SHOWN = 5
private const val RECENT_SHOWN = 12
