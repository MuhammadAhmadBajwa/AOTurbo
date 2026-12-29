package com.aoturbo.app.ui.navigation

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

enum class Tab { HOME, APPS, CLEAN_UP }

/** A page over the tabs, with a back button. */
enum class Page(val needsConnection: Boolean = false) {
    SETTINGS,
    PRIVACY,
    ACTIVITY_LOG,
    ONE_TAP_SWITCH,
    SLEEP_PICKER(needsConnection = true)
}

/** A short question or explanation that comes up from the bottom. */
enum class Sheet(val needsConnection: Boolean = false) {
    APP(needsConnection = true),
    DISCONNECT(needsConnection = true),
    SHIELD,
    TROUBLE,
    PHONE_MAKERS
}

/** Where the person is. Plain data, so that every way through the app can be tested without a phone. */
data class NavState(
    val tab: Tab = Tab.HOME,
    val pages: List<Page> = emptyList(),
    val sheet: Sheet? = null,
    /** The app whose details are open, in a sheet or in the second column. */
    val openApp: String? = null
) {
    val page: Page? get() = pages.lastOrNull()

    fun select(tab: Tab) = copy(tab = tab, sheet = null)

    fun open(page: Page) = copy(pages = pages - page + page, sheet = null)

    fun open(sheet: Sheet) = copy(sheet = sheet)

    /** With room for two columns the details show beside the list instead of in a sheet. */
    fun openApp(packageName: String, hasTwoColumns: Boolean) =
        copy(openApp = packageName, sheet = Sheet.APP.takeUnless { hasTwoColumns && tab == Tab.APPS })

    fun closeSheet() = copy(sheet = null)

    /** Null when there is nothing to go back to. Then Android closes the app. */
    fun back(): NavState? = when {
        sheet != null -> closeSheet()
        pages.isNotEmpty() -> copy(pages = pages.dropLast(1))
        tab != Tab.HOME -> copy(tab = Tab.HOME)
        else -> null
    }

    /** Without a connection there are no app details, no sleep list and no other tab, only Home. */
    fun afterDisconnect() = copy(
        tab = Tab.HOME,
        pages = pages.filterNot { it.needsConnection },
        sheet = sheet?.takeUnless { it.needsConnection },
        openApp = null
    )

    companion object {
        val Saver: Saver<NavState, Any> = listSaver(
            save = { state ->
                listOf(state.tab.name, state.sheet?.name.orEmpty(), state.openApp.orEmpty()) + state.pages.map { it.name }
            },
            restore = { saved ->
                NavState(
                    tab = Tab.valueOf(saved[0]),
                    sheet = saved[1].ifEmpty { null }?.let(Sheet::valueOf),
                    openApp = saved[2].ifEmpty { null },
                    pages = saved.drop(3).map(Page::valueOf)
                )
            }
        )
    }
}
