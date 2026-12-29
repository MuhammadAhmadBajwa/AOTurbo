package com.aoturbo.app.domain.parser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellRefusalParserTest {

    @Test
    fun recognizesWhatPhonesPrintWhenTheyRefuse() {
        assertTrue(
            ShellRefusalParser.isRefused(
                "Exception occurred while executing 'set-standby-bucket':\n" +
                    "java.lang.SecurityException: Example permission is required"
            )
        )
        assertTrue(ShellRefusalParser.isRefused("Security exception: Permission Denial: example"))
        assertTrue(ShellRefusalParser.isRefused("cmd: Operation not permitted"))
    }

    @Test
    fun treatsNormalOutputAsAccepted() {
        assertFalse(ShellRefusalParser.isRefused(""))
        assertFalse(ShellRefusalParser.isRefused("Success"))
        assertFalse(ShellRefusalParser.isRefused("RUN_ANY_IN_BACKGROUND: ignore; time=+1m2s ago"))
    }
}
