package com.aoturbo.app.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavStateTest {

    @Test
    fun backClosesTheSheetThenThePageThenTheTab() {
        var state = NavState(tab = Tab.APPS).open(Page.SETTINGS).open(Page.PRIVACY).open(Sheet.SHIELD)
        state = state.back()!!
        assertNull(state.sheet)
        assertEquals(Page.PRIVACY, state.page)
        state = state.back()!!
        assertEquals(Page.SETTINGS, state.page)
        state = state.back()!!
        assertNull(state.page)
        assertEquals(Tab.APPS, state.tab)
        state = state.back()!!
        assertEquals(Tab.HOME, state.tab)
        assertNull("then Android closes the app", state.back())
    }

    @Test
    fun aPageIsNeverOpenTwice() {
        val state = NavState().open(Page.SETTINGS).open(Page.ONE_TAP_SWITCH).open(Page.SETTINGS)
        assertEquals(listOf(Page.ONE_TAP_SWITCH, Page.SETTINGS), state.pages)
    }

    @Test
    fun detailsOpenBesideTheListWhereThereIsRoom() {
        assertEquals(Sheet.APP, NavState(tab = Tab.APPS).openApp("com.example.notes", hasTwoColumns = false).sheet)
        assertNull(NavState(tab = Tab.APPS).openApp("com.example.notes", hasTwoColumns = true).sheet)
        assertEquals("Home has no second column for them", Sheet.APP, NavState().openApp("com.example.notes", true).sheet)
    }

    @Test
    fun nothingAboutAnAppStaysOpenWithoutAConnection() {
        val state = NavState(tab = Tab.CLEAN_UP, pages = listOf(Page.SETTINGS, Page.SLEEP_PICKER), openApp = "com.example.notes")
            .open(Sheet.APP)
            .afterDisconnect()
        assertEquals(NavState(pages = listOf(Page.SETTINGS)), state)
    }

    @Test
    fun thePlaceSurvivesARestart() {
        val scope = SaverScope { true }
        val states = listOf(
            NavState(),
            NavState(Tab.APPS, listOf(Page.SETTINGS, Page.PRIVACY), Sheet.APP, "com.example.notes")
        )
        for (state in states) {
            val saved = with(NavState.Saver) { scope.save(state) }!!
            assertEquals(state, NavState.Saver.restore(saved))
        }
    }
}
