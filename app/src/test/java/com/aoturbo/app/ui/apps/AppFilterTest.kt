package com.aoturbo.app.ui.apps

import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.rules.AppRules
import com.aoturbo.app.testApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterTest {
    private val rules = AppRules(shieldOn = true, mode = CompileMode.SPEED)

    private val apps = listOf(
        testApp("com.example.zebra", "Zebra", CompileStatus.VERIFY),
        testApp("com.example.atlas", "Atlas", CompileStatus.SPEED, isFavorite = true),
        testApp("com.example.bank", "Bank", CompileStatus.VERIFY, isProtected = true),
        testApp("com.example.light", "Light", CompileStatus.SPEED_PROFILE),
        testApp("com.example.system", "System thing", CompileStatus.VERIFY, isUserApp = false)
    )

    private fun names(filter: AppFilter, query: String = "") = apps.shownFor(filter, query, rules).map { it.appName }

    @Test
    fun everyAppHasExactlyOnePlaceAmongTheStatusChips() {
        val chips = listOf(AppFilter.UNOPTIMIZED, AppFilter.OPTIMIZED, AppFilter.PARTIALLY_OPTIMIZED, AppFilter.PROTECTED, AppFilter.SYSTEM)
        for (app in apps) assertEquals(app.appName, 1, chips.count { it.matches(app, rules) })
    }

    @Test
    fun aProtectedAppIsNeverListedAsUnoptimized() {
        assertEquals(listOf("Zebra"), names(AppFilter.UNOPTIMIZED))
        assertEquals(listOf("Bank"), names(AppFilter.PROTECTED))
    }

    @Test
    fun allIsSortedByNameAndLeavesOutSystemApps() {
        assertEquals(listOf("Atlas", "Bank", "Light", "Zebra"), names(AppFilter.ALL))
    }

    @Test
    fun searchLooksAtNameAndPackage() {
        assertEquals(listOf("Atlas"), names(AppFilter.ALL, " ATL "))
        assertEquals(listOf("Light"), names(AppFilter.ALL, "example.light"))
        assertTrue(names(AppFilter.OPTIMIZED, "zebra").isEmpty())
    }

    @Test
    fun theListForAStatusContainsThatStatus() {
        for (app in apps) {
            val status = rules.statusOf(app)
            assertTrue(status.name, AppFilter.of(status).matches(app, rules))
        }
        assertEquals(AppFilter.ALL, AppFilter.of(AppStatus.UNKNOWN))
    }

    @Test
    fun oneButtonForManyAppsOnlyWhereEveryAppMayBeOptimized() {
        assertFalse(AppFilter.PROTECTED.hasBatchAction)
        assertFalse(AppFilter.SYSTEM.hasBatchAction)
        assertFalse(AppFilter.ALL.hasBatchAction)
    }
}
