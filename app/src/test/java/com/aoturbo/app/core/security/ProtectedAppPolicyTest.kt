package com.aoturbo.app.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedAppPolicyTest {

    @Test
    fun identifiesBankingWalletAndSecurityPackages() {
        assertTrue(ProtectedAppPolicy.isProtected("com.google.android.apps.walletnfcrel"))
        assertTrue(ProtectedAppPolicy.isProtected("com.example.mobilebanking"))
        assertTrue(ProtectedAppPolicy.isProtected("com.google.android.apps.authenticator2"))
        assertTrue(ProtectedAppPolicy.isProtected("com.x8bit.bitwarden"))
        assertTrue(ProtectedAppPolicy.isProtected("com.samsung.knox.securefolder"))
    }

    @Test
    fun allowsNormalEverydayApps() {
        assertFalse(ProtectedAppPolicy.isProtected("com.instagram.android"))
        assertFalse(ProtectedAppPolicy.isProtected("com.whatsapp"))
        assertFalse(ProtectedAppPolicy.isProtected("com.google.android.apps.youtube.music"))
        assertFalse(ProtectedAppPolicy.isProtected("com.microsoft.office.outlook"))
    }

    @Test
    fun respectsCustomProtectedPackages() {
        assertTrue(
            ProtectedAppPolicy.isProtected(
                packageName = "com.custom.privateapp",
                customProtected = setOf("com.custom.privateapp")
            )
        )
    }
}
