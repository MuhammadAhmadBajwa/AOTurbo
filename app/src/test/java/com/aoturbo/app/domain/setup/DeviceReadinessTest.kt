package com.aoturbo.app.domain.setup

import com.aoturbo.app.domain.setup.SwitchState.OFF
import com.aoturbo.app.domain.setup.SwitchState.ON
import com.aoturbo.app.domain.setup.SwitchState.UNKNOWN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceReadinessTest {

    @Test
    fun asksForOneThingAtATimeInTheOrderAndroidNeeds() {
        assertEquals(MissingPiece.WIFI, DeviceReadiness(OFF, OFF, OFF).missingPiece())
        assertEquals(MissingPiece.WIFI, DeviceReadiness(OFF, ON, ON).missingPiece())
        assertEquals(MissingPiece.DEVELOPER_OPTIONS, DeviceReadiness(ON, OFF, OFF).missingPiece())
        assertEquals(MissingPiece.WIRELESS_DEBUGGING, DeviceReadiness(ON, ON, OFF).missingPiece())
        assertEquals(MissingPiece.NOTHING, DeviceReadiness(ON, ON, ON).missingPiece())
    }

    @Test
    fun saysThatItCannotTellWhenAndroidHidesTheSwitches() {
        assertEquals(MissingPiece.CANNOT_TELL, DeviceReadiness(ON, UNKNOWN, UNKNOWN).missingPiece())
        assertEquals(MissingPiece.CANNOT_TELL, DeviceReadiness(ON, ON, UNKNOWN).missingPiece())
        assertEquals(MissingPiece.WIRELESS_DEBUGGING, DeviceReadiness(ON, UNKNOWN, OFF).missingPiece())
        assertEquals(MissingPiece.NOTHING, DeviceReadiness(UNKNOWN, UNKNOWN, ON).missingPiece())
    }

    @Test
    fun everyGoalWaitsForItsOwnSwitch() {
        val before = DeviceReadiness(ON, OFF, OFF)
        val unlocked = DeviceReadiness(ON, ON, OFF)
        val ready = DeviceReadiness(ON, ON, ON)

        assertFalse(GuideGoal.SHOW_DEVELOPER_OPTIONS.isReached(before))
        assertTrue(GuideGoal.SHOW_DEVELOPER_OPTIONS.isReached(unlocked))
        assertFalse(GuideGoal.TURN_ON_WIRELESS_DEBUGGING.isReached(unlocked))
        assertTrue(GuideGoal.TURN_ON_WIRELESS_DEBUGGING.isReached(ready))
        assertTrue(GuideGoal.TURN_ON_AGAIN.isReached(ready))
        assertFalse(GuideGoal.TURN_OFF.isReached(ready))
        assertTrue(GuideGoal.TURN_OFF.isReached(unlocked))
    }

    @Test
    fun aHiddenSwitchNeverCountsAsReached() {
        val hidden = DeviceReadiness(UNKNOWN, UNKNOWN, UNKNOWN)
        GuideGoal.entries.forEach { goal -> assertFalse(goal.name, goal.isReached(hidden)) }
    }

    @Test
    fun switchesAloneNeverProveThatThePhoneIsPaired() {
        assertFalse(GuideGoal.PAIR.isReached(DeviceReadiness(ON, ON, ON)))
    }
}
