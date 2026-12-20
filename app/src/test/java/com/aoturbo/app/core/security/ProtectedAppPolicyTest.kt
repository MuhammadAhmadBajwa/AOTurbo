package com.aoturbo.app.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedAppPolicyTest {

    @Test
    fun identifiesSensitiveAppsByPackageName() {
        assertTrue(ProtectedAppPolicy.isProtected("com.google.android.apps.walletnfcrel", "Wallet"))
        assertTrue(ProtectedAppPolicy.isProtected("com.example.mobilebanking", "Example"))
        assertTrue(ProtectedAppPolicy.isProtected("com.google.android.apps.authenticator2", "Authenticator"))
        assertTrue(ProtectedAppPolicy.isProtected("com.x8bit.bitwarden", "Bitwarden"))
        assertTrue(ProtectedAppPolicy.isProtected("com.samsung.knox.securefolder", "Secure Folder"))
    }

    @Test
    fun identifiesObscurePackagesByDisplayName() {
        assertTrue(ProtectedAppPolicy.isProtected("pk.com.xyz.digital", "Bank of Punjab"))
        assertTrue(ProtectedAppPolicy.isProtected("com.acme.mobile.app", "Meezan Mobile"))
        assertTrue(ProtectedAppPolicy.isProtected("com.acme.app", "Google Pay"))
        assertTrue(ProtectedAppPolicy.isProtected("com.acme.verify", "2FA OTP"))
        assertTrue(ProtectedAppPolicy.isProtected("com.acme.client", "HBL Mobile"))
        assertTrue(ProtectedAppPolicy.isProtected("com.acme.duo", "Duo Mobile"))
    }

    @Test
    fun avoidsFalsePositivesOnEverydayApps() {
        assertFalse(ProtectedAppPolicy.isProtected("com.instagram.android", "Instagram"))
        assertFalse(ProtectedAppPolicy.isProtected("com.whatsapp", "WhatsApp"))
        assertFalse(ProtectedAppPolicy.isProtected("com.google.android.apps.youtube.music", "YT Music"))
        assertFalse(ProtectedAppPolicy.isProtected("com.microsoft.office.outlook", "Outlook"))
        assertFalse(ProtectedAppPolicy.isProtected("sinet.startup.inDriver", "inDrive"))
        assertFalse(ProtectedAppPolicy.isProtected("com.mxtech.videoplayer.ad", "MX Player"))
        assertFalse(ProtectedAppPolicy.isProtected("com.example.displaytools", "Display Settings"))
        assertFalse(ProtectedAppPolicy.isProtected("com.example.replayvideo", "Replay Editor"))
    }

    @Test
    fun respectsCustomProtectedPackages() {
        assertTrue(
            ProtectedAppPolicy.isProtected(
                packageName = "com.custom.privateapp",
                appName = "My Private App",
                customProtected = setOf("com.custom.privateapp")
            )
        )
    }
}
