package dev.velkipo.bezeltv.helper

import dev.velkipo.bezeltv.helper.security.TrustedAppVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrustedAppVerifierTest {

    @Test
    fun normalizeDigestStripsColonsAndSpacesUpperCase() {
        val raw = " 94:46:5b:7d:90:ca:e1:d4 "
        assertEquals("94465B7D90CAE1D4", TrustedAppVerifier.normalizeDigest(raw))
    }

    @Test
    fun isDigestMatchingAcceptsFormattedAndPlainDigests() {
        val colonFormatted =
            "94:46:5B:7D:90:CA:E1:D4:5B:BB:FF:F8:59:0C:56:E6:BF:BE:73:5E:87:CB:EA:EA:A8:A5:5C:6C:6F:21:B0:8C"
        assertTrue(
            TrustedAppVerifier.isDigestMatching(
                colonFormatted.lowercase(),
                TrustedAppVerifier.BEZELTV_RELEASE_SHA256
            )
        )
    }

    @Test
    fun isDigestMatchingRejectsBlankOrMismatchedDigests() {
        assertFalse(TrustedAppVerifier.isDigestMatching("", TrustedAppVerifier.BEZELTV_RELEASE_SHA256))
        assertFalse(TrustedAppVerifier.isDigestMatching(null, TrustedAppVerifier.BEZELTV_RELEASE_SHA256))
        assertFalse(
            TrustedAppVerifier.isDigestMatching(
                TrustedAppVerifier.HELPER_RELEASE_SHA256,
                TrustedAppVerifier.BEZELTV_RELEASE_SHA256
            )
        )
    }

    @Test
    fun sha256HexComputesExpectedDigestLength() {
        val hex = TrustedAppVerifier.sha256Hex("velkipo".toByteArray())
        assertEquals(64, hex.length)
    }

    @Test
    fun isAnyDigestTrustedSupportsMultipleStoreAllowlistDigests() {
        val secondaryStoreDigest =
            "11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00"
        val allowlist = setOf(TrustedAppVerifier.BEZELTV_RELEASE_SHA256, secondaryStoreDigest)
        assertTrue(TrustedAppVerifier.isAnyDigestTrusted(listOf(secondaryStoreDigest.lowercase()), allowlist))
        assertFalse(TrustedAppVerifier.isAnyDigestTrusted(listOf("DEADBEEF"), allowlist))
    }

    @Test
    fun defaultAllowlistTrustsOfficialAndAmazonAppstoreDigests() {
        val amazonColonFormatted =
            "D9:BF:C3:F3:62:8C:1B:6C:25:BE:26:B6:C4:ED:CD:4D:3E:35:05:60:F3:AF:4A:FD:D6:68:6D:0A:A6:F5:34:08"
        assertTrue(TrustedAppVerifier.isDigestTrusted(TrustedAppVerifier.BEZELTV_RELEASE_SHA256))
        assertTrue(TrustedAppVerifier.isDigestTrusted(amazonColonFormatted.lowercase()))
        assertFalse(TrustedAppVerifier.isDigestTrusted(TrustedAppVerifier.HELPER_RELEASE_SHA256))
    }
}
