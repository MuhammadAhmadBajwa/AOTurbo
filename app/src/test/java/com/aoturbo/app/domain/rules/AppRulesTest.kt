package com.aoturbo.app.domain.rules

import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.testApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRulesTest {

    private val shielded = AppRules(shieldOn = true, mode = CompileMode.SPEED)
    private val unshielded = AppRules(shieldOn = false, mode = CompileMode.SPEED)
    private val partialOnly = AppRules(shieldOn = true, mode = CompileMode.SPEED_PROFILE)

    private fun app(
        packageName: String = "com.example.notes",
        status: CompileStatus = CompileStatus.VERIFY,
        uid: Int = 10_123,
        isUserApp: Boolean = true,
        isProtected: Boolean = false,
        isUserProtected: Boolean = false,
        isFavorite: Boolean = false,
        bucket: StandbyBucket = StandbyBucket.WORKING_SET
    ) = testApp(
        packageName = packageName,
        status = status,
        uid = uid,
        isUserApp = isUserApp,
        isProtected = isProtected,
        isUserProtected = isUserProtected,
        isFavorite = isFavorite,
        standbyBucket = bucket
    )

    @Test
    fun everyCompileStatusHasOneWord() {
        assertEquals(AppStatus.UNOPTIMIZED, shielded.statusOf(app(status = CompileStatus.VERIFY)))
        assertEquals(AppStatus.PARTIALLY_OPTIMIZED, shielded.statusOf(app(status = CompileStatus.QUICKEN)))
        assertEquals(AppStatus.PARTIALLY_OPTIMIZED, shielded.statusOf(app(status = CompileStatus.SPEED_PROFILE)))
        assertEquals(AppStatus.OPTIMIZED, shielded.statusOf(app(status = CompileStatus.SPEED)))
        assertEquals(AppStatus.UNKNOWN, shielded.statusOf(app(status = CompileStatus.UNKNOWN)))
        assertEquals(AppStatus.UNKNOWN, shielded.statusOf(app(status = CompileStatus.OTHER)))
    }

    @Test
    fun systemAppsAreNeverTouched() {
        val system = app(isUserApp = false, status = CompileStatus.VERIFY)
        assertEquals(AppStatus.MANAGED_BY_ANDROID, shielded.statusOf(system))
        assertFalse(shielded.mayOptimize(system))
        assertFalse(shielded.needsOptimizing(system))
        assertFalse(shielded.mayChangePower(system))
        assertFalse(shielded.maySleep(system))
    }

    @Test
    fun systemUidsOfOtherUsersAreNeverTouched() {
        val workProfileSystem = app(uid = 1_001_000)
        assertFalse(shielded.mayOptimize(workProfileSystem))
        assertFalse(shielded.mayChangePower(workProfileSystem))
        assertTrue(shielded.mayOptimize(app(uid = 1_010_123)))
    }

    @Test
    fun shieldLocksBankingAppsUntilItIsTurnedOff() {
        val bank = app(packageName = "com.example.bank", isProtected = true)
        assertEquals(AppStatus.PROTECTED, shielded.statusOf(bank))
        assertFalse(shielded.mayOptimize(bank))
        assertFalse(shielded.mayChangePower(bank))
        assertFalse(shielded.maySleep(bank))

        assertEquals(AppStatus.UNOPTIMIZED, unshielded.statusOf(bank))
        assertTrue(unshielded.mayOptimize(bank))
        assertTrue(unshielded.maySleep(bank))
    }

    @Test
    fun appProtectedByThePersonStaysLockedWithoutTheShield() {
        val mine = app(isUserProtected = true)
        for (rules in listOf(shielded, unshielded)) {
            assertEquals(AppStatus.PROTECTED, rules.statusOf(mine))
            assertFalse(rules.mayOptimize(mine))
            assertFalse(rules.needsOptimizing(mine))
            assertFalse(rules.mayChangePower(mine))
        }
    }

    @Test
    fun partialOptimizationIsEnoughOnlyWhenThatIsTheSetting() {
        val partial = app(status = CompileStatus.SPEED_PROFILE)
        assertTrue(shielded.needsOptimizing(partial))
        assertFalse(partialOnly.needsOptimizing(partial))
        assertTrue(partialOnly.needsOptimizing(app(status = CompileStatus.VERIFY)))
        assertFalse(shielded.needsOptimizing(app(status = CompileStatus.SPEED)))
    }

    @Test
    fun appWithoutAKnownStatusCanStillBeOptimized() {
        assertTrue(shielded.needsOptimizing(app(status = CompileStatus.UNKNOWN)))
    }

    @Test
    fun onlyAwakeAppsThatAreNotPinnedMaySleep() {
        assertTrue(shielded.maySleep(app(bucket = StandbyBucket.ACTIVE)))
        assertTrue(shielded.maySleep(app(bucket = StandbyBucket.WORKING_SET)))
        assertFalse(shielded.maySleep(app(bucket = StandbyBucket.RARE)))
        assertFalse(shielded.maySleep(app(bucket = StandbyBucket.UNKNOWN)))
        assertFalse(shielded.maySleep(app(isFavorite = true)))
    }

    @Test
    fun aoturboNeverRestrictsItself() {
        for (self in listOf("com.aoturbo.app", "com.aoturbo.app.debug")) {
            assertTrue(shielded.mayOptimize(app(packageName = self)))
            assertFalse(shielded.mayChangePower(app(packageName = self)))
            assertFalse(shielded.maySleep(app(packageName = self)))
        }
        assertTrue(shielded.maySleep(app(packageName = "com.aoturbo.app.other")))
    }
}
