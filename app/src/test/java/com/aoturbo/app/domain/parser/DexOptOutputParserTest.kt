package com.aoturbo.app.domain.parser

import com.aoturbo.app.domain.model.CompileStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DexOptOutputParserTest {

    private val sampleDump = """
        Dexopt state:
          [com.example.fastapp]
            path: /data/app/~~abc==/com.example.fastapp-xyz==/base.apk
              arm64: [status=speed] [reason=cmdline]
          [com.example.updatedapp]
            path: /data/app/~~def==/com.example.updatedapp-uvw==/base.apk
              arm64: [status=verify] [reason=install]
            path: /data/app/~~def==/com.example.updatedapp-uvw==/split_config.arm64_v8a.apk
              arm64: [status=verify] [reason=install]
          [com.android.systemui]
            path: /system_ext/priv-app/SystemUI/SystemUI.apk
              arm64: [status=speed-profile] [reason=bg-dexopt]
          [com.example.overlay]
            path: /vendor/overlay/ExampleOverlay.apk
              arm64: [status=unknown] [reason=unknown]
    """.trimIndent()

    @Test
    fun parseAll_extractsStatusesAbisAndPathsCorrectly() {
        val entries = DexOptOutputParser.parseAll(sampleDump)
        assertEquals(4, entries.size)

        val fast = entries.first { it.packageName == "com.example.fastapp" }
        assertEquals(CompileStatus.SPEED, fast.status)
        assertEquals("arm64", fast.abi)
        assertEquals("cmdline", fast.reason)
        assertTrue(fast.isDataAppPath)
        assertEquals(1, fast.splitCount)

        val updated = entries.first { it.packageName == "com.example.updatedapp" }
        assertEquals(CompileStatus.VERIFY, updated.status)
        assertEquals(2, updated.splitCount)
        assertTrue(updated.isDataAppPath)

        val sysUi = entries.first { it.packageName == "com.android.systemui" }
        assertEquals(CompileStatus.SPEED_PROFILE, sysUi.status)
        assertFalse(sysUi.isDataAppPath)

        val overlay = entries.first { it.packageName == "com.example.overlay" }
        assertEquals(CompileStatus.UNKNOWN, overlay.status)
    }

    @Test
    fun extractPackageStatus_returnsExactStatusForTargetPackage() {
        assertEquals("speed", DexOptOutputParser.extractPackageStatus(sampleDump, "com.example.fastapp"))
        assertEquals("verify", DexOptOutputParser.extractPackageStatus(sampleDump, "com.example.updatedapp"))
        assertEquals(null, DexOptOutputParser.extractPackageStatus(sampleDump, "com.missing.app"))
    }
}
