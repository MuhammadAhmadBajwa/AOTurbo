package com.aoturbo.app.core.security

import com.aoturbo.app.core.adb.LocalAdbManager
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.ui.isSelfPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {

    @Test
    fun localNetworkGuard_allowsOnlyLocalDeviceAddresses() {
        val deviceAddrs = setOf("127.0.0.1", "::1", "0:0:0:0:0:0:0:1", "localhost", "192.0.2.15")

        assertTrue(LocalNetworkGuard.isLocalDeviceHost("127.0.0.1", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("localhost", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("::1", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("[::1]", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("0:0:0:0:0:0:0:1", deviceAddrs))
        assertTrue(LocalNetworkGuard.isLocalDeviceHost("192.0.2.15", deviceAddrs))

        // Reject IPv6/IPv4 zone-ID suffixes and IPv6 link-local addresses (even if in deviceAddrs)
        val deviceAddrsWithLinkLocal = deviceAddrs + "fe80::1"
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("192.0.2.15%wlan0", deviceAddrsWithLinkLocal))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("127.0.0.1%foo", deviceAddrsWithLinkLocal))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("fe80::1", deviceAddrsWithLinkLocal))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("fe80::1%wlan0", deviceAddrsWithLinkLocal))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("[fe80::1%wlan0]", deviceAddrsWithLinkLocal))

        // Canonicalizes localhost to numeric 127.0.0.1 so /etc/hosts cannot redirect off-device
        assertEquals("127.0.0.1", LocalNetworkGuard.canonicalConnectHost("localhost"))
        assertEquals("::1", LocalNetworkGuard.canonicalConnectHost("[::1]"))

        // Reject other LAN peers, public IPs, IPv4-mapped remote IPv6, octal/int encodings, and hostnames
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("192.0.2.99", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("8.8.8.8", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("::ffff:8.8.8.8", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("0177.0.0.1", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("2130706433", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("localhost.evil.com", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("example.com", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost("", deviceAddrs))
        assertFalse(LocalNetworkGuard.isLocalDeviceHost(null, deviceAddrs))
    }

    @Test
    fun localNetworkGuard_parsesIpv4Ipv6AndPortOnly() {
        assertEquals(null to 41823, LocalNetworkGuard.parseHostAndPort("41823"))
        assertEquals("127.0.0.1" to 41823, LocalNetworkGuard.parseHostAndPort("127.0.0.1:41823"))
        assertEquals("::1" to 41823, LocalNetworkGuard.parseHostAndPort("[::1]:41823"))
        assertEquals("8.8.8.8" to 5555, LocalNetworkGuard.parseHostAndPort("8.8.8.8:5555"))
        assertEquals(null to null, LocalNetworkGuard.parseHostAndPort(""))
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

    @Test
    fun packageNameValidator_enforcesMultiUserApplicationUidRange() {
        // Primary user (user 0) normal apps
        assertTrue(PackageNameValidator.isUserApplicationUid(10000))
        assertTrue(PackageNameValidator.isUserApplicationUid(10150))
        assertTrue(PackageNameValidator.isUserApplicationUid(19999))

        // Work profile (user 10) and Secure Folder (user 150) normal apps
        assertTrue(PackageNameValidator.isUserApplicationUid(1010150))
        assertTrue(PackageNameValidator.isUserApplicationUid(15010234))

        // Reject root, system, shell, isolated processes, and secondary-user system UIDs
        assertFalse(PackageNameValidator.isUserApplicationUid(-1))
        assertFalse(PackageNameValidator.isUserApplicationUid(0))
        assertFalse(PackageNameValidator.isUserApplicationUid(1000))
        assertFalse(PackageNameValidator.isUserApplicationUid(2000))
        assertFalse(PackageNameValidator.isUserApplicationUid(99000))
        assertFalse(PackageNameValidator.isUserApplicationUid(1001000))
        assertFalse(PackageNameValidator.isUserApplicationUid(15001000))
    }

    @Test
    fun selfPackageGuard_matchesOnlyAoturboVariants() {
        assertTrue(isSelfPackage("com.aoturbo.app"))
        assertTrue(isSelfPackage("com.aoturbo.app.debug"))
        assertFalse(isSelfPackage("com.aoturbo.app.evil"))
        assertFalse(isSelfPackage("com.aoturbo.app.other"))
        assertFalse(isSelfPackage("com.aoturbo.appfake"))
        assertFalse(isSelfPackage("com.example.app"))
    }

    @Test
    fun mdnsServiceNameFilter_acceptsOnlyAdbPrefix() {
        assertTrue(LocalAdbManager.isValidAdbMdnsServiceName("adb-12345-abcdef"))
        assertFalse(LocalAdbManager.isValidAdbMdnsServiceName("evil-123"))
        assertFalse(LocalAdbManager.isValidAdbMdnsServiceName("adb-"))
        assertFalse(LocalAdbManager.isValidAdbMdnsServiceName(""))
        assertFalse(LocalAdbManager.isValidAdbMdnsServiceName(null))
    }

    @Test
    fun sanitizeAppLabel_stripsControlAndBidiCharsAndTruncates() {
        assertEquals(
            "My Safe App",
            DexOptRepository.sanitizeAppLabel("My\n\r\u202E\u2066\u0007  Safe\tApp", "com.example.app")
        )
        assertEquals(
            "com.example.app",
            DexOptRepository.sanitizeAppLabel("\u202E\u2066\n\u0007  ", "com.example.app")
        )
        val longLabel = "A".repeat(120)
        assertEquals(80, DexOptRepository.sanitizeAppLabel(longLabel, "com.example.app").length)
    }
}
