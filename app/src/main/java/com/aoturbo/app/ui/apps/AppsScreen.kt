package com.aoturbo.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.AppIcon
import com.aoturbo.app.ui.components.ButtonKind
import com.aoturbo.app.ui.components.ChipState
import com.aoturbo.app.ui.components.ConnectionChip
import com.aoturbo.app.ui.components.EmptyState
import com.aoturbo.app.ui.components.IconAction
import com.aoturbo.app.ui.components.LeadText
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.StatusBarShade
import com.aoturbo.app.ui.components.StatusText
import com.aoturbo.app.ui.components.TabHeader
import com.aoturbo.app.ui.components.label
import com.aoturbo.app.ui.components.shortDate
import com.aoturbo.app.ui.components.skyBackground
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.AOTurboWeights
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

@Immutable
class AppsActions(
    val onFilter: (AppFilter) -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onOpen: (AppDexInfo) -> Unit = {},
    val onOptimize: (AppDexInfo) -> Unit = {},
    val onOptimizeAll: (List<AppDexInfo>) -> Unit = {},
    val onCheckAgain: () -> Unit = {},
    val onDisconnect: () -> Unit = {}
)

/** All apps, by status. A tap on a row opens the app, the small button optimizes it at once. */
@Composable
fun AppsScreen(
    state: MainUiState,
    actions: AppsActions,
    modifier: Modifier = Modifier,
    selectedPackage: String? = null
) {
    val apps = state.shownApps
    val window = AOTurboTheme.window
    val canOptimize = apps.filter(state.rules::needsOptimizing)
    val showsBatchButton = canOptimize.isNotEmpty() && !state.run.isRunning && state.filter.hasBatchAction

    Box(modifier.fillMaxSize().skyBackground()) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues(),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                item(key = "header") {
                    TabHeader(
                        stringResource(R.string.apps_title),
                        Modifier.padding(start = window.gutter, end = Space.xs, top = Space.xs)
                    ) {
                        ConnectionChip(ChipState.CONNECTED, actions.onDisconnect)
                        IconAction(R.drawable.ic_refresh, stringResource(R.string.action_check_again), actions.onCheckAgain)
                    }
                }
                item(key = "search") {
                    SearchField(state.searchQuery, actions.onSearch, Modifier.padding(horizontal = window.gutter, vertical = Space.xs))
                }
                item(key = "filters") { FilterChips(state, actions.onFilter) }
                if (state.filter == AppFilter.PROTECTED && apps.isNotEmpty()) {
                    item(key = "note") {
                        LeadText(
                            stringResource(R.string.apps_protected_note),
                            Modifier.padding(horizontal = window.gutter).padding(bottom = Space.xs)
                        )
                    }
                }
                if (apps.isEmpty()) {
                    item(key = "empty") { EmptyList(state, actions) }
                } else {
                    itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                        AppRow(
                            app = app,
                            state = state,
                            shape = Shapes.listRow(index, apps.size),
                            isSelected = app.packageName == selectedPackage,
                            onOpen = { actions.onOpen(app) },
                            onOptimize = { actions.onOptimize(app) },
                            modifier = Modifier
                                .padding(horizontal = window.cardGutter)
                                .padding(bottom = if (index == apps.lastIndex) Space.md else 3.dp)
                        )
                    }
                }
            }
            if (showsBatchButton) {
                BatchButton(state.filter, canOptimize.size) { actions.onOptimizeAll(canOptimize) }
            }
        }
        StatusBarShade()
    }
}

@Composable
private fun BatchButton(filter: AppFilter, count: Int, onClick: () -> Unit) {
    val text = if (filter == AppFilter.PINNED) R.plurals.action_optimize_pinned else R.plurals.action_optimize_apps
    AppButton(
        pluralStringResource(text, count, count),
        onClick,
        Modifier
            .padding(horizontal = AOTurboTheme.window.gutter)
            .padding(top = 10.dp, bottom = Space.sm)
            .fillMaxWidth(),
        ButtonKind.ACTION
    )
}

@Composable
private fun SearchField(query: String, onSearch: (String) -> Unit, modifier: Modifier) {
    val colors = AOTurboTheme.colors
    val type = AOTurboTheme.type
    val focus = LocalFocusManager.current
    val name = stringResource(R.string.apps_search)
    BasicTextField(
        value = query,
        onValueChange = onSearch,
        singleLine = true,
        textStyle = type.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.brand),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = name },
        decorationBox = { field ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                modifier = Modifier
                    .clip(Shapes.pill)
                    .background(colors.card)
                    .heightIn(min = 54.dp)
                    .padding(start = 18.dp, end = Space.xxs)
            ) {
                LineIcon(R.drawable.ic_search, tint = colors.inkSoft)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(name, style = type.body, color = colors.inkSoft)
                    field()
                }
                if (query.isNotEmpty()) {
                    IconAction(R.drawable.ic_close, stringResource(R.string.apps_clear_search), { onSearch("") }, tint = colors.inkSoft)
                }
            }
        }
    )
}

@Composable
private fun FilterChips(state: MainUiState, onFilter: (AppFilter) -> Unit) {
    val colors = AOTurboTheme.colors
    val style = AOTurboTheme.type.label
    // The chosen chip is always in sight, also when Home opened this list.
    val chips = rememberLazyListState(initialFirstVisibleItemIndex = state.filter.ordinal)
    LaunchedEffect(state.filter) {
        val visible = chips.layoutInfo.visibleItemsInfo.firstOrNull { it.index == state.filter.ordinal }
        val isInSight = visible != null && visible.offset >= 0 && visible.offset + visible.size <= chips.layoutInfo.viewportSize.width
        if (!isInSight) chips.animateScrollToItem(state.filter.ordinal)
    }
    LazyRow(
        state = chips,
        contentPadding = PaddingValues(horizontal = AOTurboTheme.window.gutter),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.xxs, bottom = Space.sm)
            .selectableGroup()
    ) {
        items(AppFilter.entries, key = { it }) { filter ->
            val isSelected = filter == state.filter
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                modifier = Modifier
                    .clip(Shapes.pill)
                    .background(if (isSelected) colors.brand else colors.card)
                    .selectable(isSelected, role = Role.Tab) { onFilter(filter) }
                    .heightIn(min = Sizes.touch)
                    .padding(horizontal = Space.md)
            ) {
                Text(stringResource(filter.label), style = style, color = if (isSelected) colors.onBrand else colors.ink)
                Text(
                    stringResource(R.string.number, state.count(filter)),
                    style = style.copy(fontWeight = AOTurboWeights.Medium),
                    color = if (isSelected) colors.onBrand.copy(alpha = 0.85f) else colors.inkSoft
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppDexInfo,
    state: MainUiState,
    shape: Shape,
    isSelected: Boolean,
    onOpen: () -> Unit,
    onOptimize: () -> Unit,
    modifier: Modifier
) {
    val colors = AOTurboTheme.colors
    val window = AOTurboTheme.window
    val canOptimize = state.rules.needsOptimizing(app)
    // With large text the name needs the whole line, so the button moves below it.
    val isStacked = window.hasHugeText || (window.hasLargeText && window.width <= 400.dp)
    val button: @Composable (Modifier) -> Unit = {
        AppButton(
            stringResource(R.string.action_optimize),
            onOptimize,
            it,
            ButtonKind.ROW_ACTION,
            enabled = !state.run.isRunning,
            spokenText = stringResource(R.string.cd_optimize_app, app.appName)
        )
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) colors.tint else colors.card)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (window.isNarrow) 10.dp else 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .heightIn(min = Sizes.row)
                    .padding(start = 14.dp, end = Space.xs, top = Space.xs, bottom = Space.xs)
            ) {
                AppIcon(app.packageName, app.appName)
                Column(Modifier.weight(1f)) {
                    Text(
                        app.appName,
                        style = AOTurboTheme.type.rowTitle,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    AppRowNote(app, state)
                }
                if (app.isFavorite) {
                    Icon(
                        painterResource(R.drawable.ic_pin),
                        contentDescription = stringResource(R.string.cd_pinned),
                        tint = colors.inkSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (canOptimize && !isStacked) button(Modifier.padding(end = Space.sm))
        }
        if (canOptimize && isStacked) button(Modifier.padding(start = 72.dp, bottom = Space.sm))
    }
}

/** Under a chip that already says "Unoptimized", the date tells more than the same word again. */
@Composable
private fun AppRowNote(app: AppDexInfo, state: MainUiState) {
    val status = state.rules.statusOf(app)
    val word = stringResource(status.label)
    if (state.filter == AppFilter.UNOPTIMIZED && app.lastUpdateTimeMs > 0L) {
        val date = stringResource(R.string.apps_updated_on, shortDate(app.lastUpdateTimeMs))
        Text(
            date,
            style = AOTurboTheme.type.small,
            color = AOTurboTheme.colors.inkSoft,
            modifier = Modifier.semantics { contentDescription = "$word, $date" }
        )
        return
    }
    val isAsleep = app.isUserApp && (app.standbyBucket == StandbyBucket.RARE || app.standbyBucket == StandbyBucket.RESTRICTED)
    val text = if (isAsleep && status != AppStatus.UNOPTIMIZED) stringResource(R.string.status_and_asleep, word) else word
    StatusText(status, text = text)
}

@Composable
private fun EmptyList(state: MainUiState, actions: AppsActions) {
    val query = state.searchQuery.trim()
    if (query.isNotEmpty()) {
        EmptyState(
            R.drawable.ic_search,
            stringResource(R.string.apps_no_match, query),
            stringResource(R.string.apps_no_match_body)
        ) {
            if (state.filter != AppFilter.ALL) {
                AppButton(stringResource(R.string.apps_look_in_all), { actions.onFilter(AppFilter.ALL) }, kind = ButtonKind.CARD)
            }
        }
        return
    }
    val (icon, title, body) = when (state.filter) {
        AppFilter.UNOPTIMIZED ->
            Triple(R.drawable.ic_check, R.string.apps_empty_unoptimized, R.string.apps_empty_unoptimized_body)
        AppFilter.OPTIMIZED -> Triple(R.drawable.ic_apps, R.string.apps_empty_optimized, R.string.apps_empty_optimized_body)
        AppFilter.PARTIALLY_OPTIMIZED -> Triple(R.drawable.ic_apps, R.string.apps_empty_partial, R.string.apps_empty_partial_body)
        AppFilter.PINNED -> Triple(R.drawable.ic_pin, R.string.apps_empty_pinned, R.string.apps_empty_pinned_body)
        AppFilter.PROTECTED -> Triple(R.drawable.ic_lock, R.string.apps_empty_protected, R.string.apps_empty_protected_body)
        AppFilter.ALL, AppFilter.SYSTEM -> Triple(R.drawable.ic_apps, R.string.apps_empty_all, R.string.apps_empty_all_body)
    }
    EmptyState(icon, stringResource(title), stringResource(body))
}
