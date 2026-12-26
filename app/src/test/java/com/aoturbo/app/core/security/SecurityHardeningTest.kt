package com.aoturbo.app.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {

    @Test
    fun localNetworkGuard_allowsOnlyLocalDeviceAddresses() {
        val deviceAddrs = setOf("127.0.0.1", "::1", "localhost", "192.0.2.15")

        assertTrue(LocalNetworkGuard.isLocalDeviceHost("127.0.0.1", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("localhost", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("::1", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("192.0.2.15", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("192.0.2.15%wlan0", deviceAddrs))

        // Reject other LAN peers, public IPs, and hostnames
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("192.0.2.99", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("8.8.8.8", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("example.com", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost(null, deviceAddrs))
    }

    @Test
    fun packageNameValidator_acceptsValidAndroidPackagesOnly() {
        assertTrue(PackageNameValidator.isValid("com.example.app"))
        assertTrue(PackageNameValidator.isValid("com.google.android.apps.youtube.music"))
        assertTrue(PackageNameValidator.isValid("org.open_source.tool_2"))

        // Reject leading hyphens (flag injection), shell metacharacters, and single segments
        assertFalse(PackageNameValidator.isValid("-a"))
        assertFalse(PackageNameValidator.isValid("--force"))
        assertFalse(PackageNameValidator.isValid("com.example.app;rm -rf /"))
        assertFalse(PackageNameValidator.isValid("com.example.app && id"))
        assertFalse(PackageNameValidator.isValid("com.example.app\$(whoami)"))
        assertFalse(PackageNameValidator.isValid("com.example..app"))
        assertFalse(PackageNameValidator.isValid("singleword"))
        assertFalse(PackageNameValidator.isValid(""))
    }
}
