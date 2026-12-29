package com.aoturbo.app.ui.setup

import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.SwitchState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetupFlowTest {

    private fun after(goal: GuideGoal, isReached: Boolean, wasCodeRefused: Boolean = false, isPaired: Boolean = false) =
        SetupFlow.afterVisit(goal, isReached, wasCodeRefused, isPaired)

    @Test
    fun onlyAPhoneThatWasNeverPairedSeesSetup() {
        assertEquals(SetupStep.WELCOME, SetupFlow.firstStep(isPaired = false))
        assertNull(SetupFlow.firstStep(isPaired = true))
    }

    @Test
    fun startJumpsOverWhatIsAlreadyOn() {
        val off = DeviceReadiness(SwitchState.ON, SwitchState.OFF, SwitchState.OFF)
        assertEquals(SetupMove.GoTo(SetupStep.DEVELOPER_OPTIONS), SetupFlow.start(off))
        assertEquals(
            SetupMove.GoTo(SetupStep.WIRELESS_DEBUGGING, SetupNews.DEVELOPER_OPTIONS_ON),
            SetupFlow.start(off.copy(developerOptions = SwitchState.ON))
        )
        assertEquals(
            SetupMove.GoTo(SetupStep.PAIRING, SetupNews.WIRELESS_DEBUGGING_ON),
            SetupFlow.start(off.copy(developerOptions = SwitchState.ON, wirelessDebugging = SwitchState.ON))
        )
        assertEquals(
            "a phone that hides its switches starts at the beginning",
            SetupMove.GoTo(SetupStep.DEVELOPER_OPTIONS),
            SetupFlow.start(DeviceReadiness())
        )
    }

    @Test
    fun eachFinishedStepLeadsToTheNextOne() {
        assertEquals(
            SetupMove.GoTo(SetupStep.WIRELESS_DEBUGGING, SetupNews.DEVELOPER_OPTIONS_ON),
            after(GuideGoal.SHOW_DEVELOPER_OPTIONS, isReached = true)
        )
        assertEquals(
            SetupMove.GoTo(SetupStep.PAIRING, SetupNews.WIRELESS_DEBUGGING_ON),
            after(GuideGoal.TURN_ON_WIRELESS_DEBUGGING, isReached = true)
        )
        assertEquals(SetupMove.Connect, after(GuideGoal.PAIR, isReached = true))
    }

    @Test
    fun comingBackTooEarlyKeepsTheStepAndSaysSo() {
        assertEquals(SetupMove.StillOff, after(GuideGoal.SHOW_DEVELOPER_OPTIONS, isReached = false))
        assertEquals(SetupMove.StillOff, after(GuideGoal.TURN_ON_WIRELESS_DEBUGGING, isReached = false))
        assertEquals(SetupMove.Stay, after(GuideGoal.PAIR, isReached = false))
        assertEquals(SetupMove.GoTo(SetupStep.CODE_REFUSED), after(GuideGoal.PAIR, isReached = false, wasCodeRefused = true))
    }

    @Test
    fun aPairedPhoneConnectsWithoutACode() {
        assertEquals(SetupMove.Connect, after(GuideGoal.TURN_ON_WIRELESS_DEBUGGING, isReached = true, isPaired = true))
        assertEquals(SetupMove.Connect, after(GuideGoal.TURN_ON_AGAIN, isReached = true, isPaired = true))
        assertEquals(SetupMove.Connect, SetupFlow.skip(SetupStep.WIRELESS_DEBUGGING, isPaired = true))
    }

    @Test
    fun everyStepCanBeSkipped() {
        assertEquals(SetupMove.GoTo(SetupStep.WIRELESS_DEBUGGING), SetupFlow.skip(SetupStep.DEVELOPER_OPTIONS, isPaired = false))
        assertEquals(SetupMove.GoTo(SetupStep.PAIRING), SetupFlow.skip(SetupStep.WIRELESS_DEBUGGING, isPaired = false))
        assertEquals(SetupMove.Connect, SetupFlow.skip(SetupStep.PAIRING, isPaired = false))
    }

    @Test
    fun backAlwaysEndsAtWelcomeOrHome() {
        for (isPaired in listOf(true, false)) for (start in SetupStep.entries) {
            var step: SetupStep? = start
            var presses = 0
            while (step != null) {
                step = SetupFlow.back(step, isPaired)
                presses++
                check(presses <= SetupStep.entries.size) { "Back goes round in circles from $start" }
            }
        }
        assertNull("a paired person lands on Home", SetupFlow.back(SetupStep.PAIRING, isPaired = true))
    }

    @Test
    fun onlySixDigitsAndARealPortAreSent() {
        assertNull(PairingInput.problemIn(code = "123456", port = "37123"))
        assertEquals(PairingInput.Problem.CODE, PairingInput.problemIn(code = "12345", port = "37123"))
        assertEquals(PairingInput.Problem.CODE, PairingInput.problemIn(code = "12345a", port = "37123"))
        assertEquals("digits of another script", PairingInput.Problem.CODE, PairingInput.problemIn(code = "۱۲۳۴۵۶", port = "37123"))
        assertEquals(PairingInput.Problem.PORT, PairingInput.problemIn(code = "123456", port = "99999"))
        assertEquals(PairingInput.Problem.PORT, PairingInput.problemIn(code = "123456", port = ""))
        assertEquals(PairingInput.Problem.PORT, PairingInput.problemIn(port = "80"))
    }
}
