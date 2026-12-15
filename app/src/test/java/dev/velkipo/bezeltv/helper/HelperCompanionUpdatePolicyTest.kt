package dev.velkipo.bezeltv.helper

import dev.velkipo.bezeltv.helper.data.qr.QrMatrixGenerator
import dev.velkipo.bezeltv.helper.data.settings.CompanionUpdateLevel
import dev.velkipo.bezeltv.helper.data.settings.HelperCompanionUpdatePolicy
import dev.velkipo.bezeltv.helper.data.settings.HelperConfigRepository
import dev.velkipo.bezeltv.helper.ipc.CompanionUpdateInfoPayload
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HelperCompanionUpdatePolicyTest {

    @Test
    fun returnsNullWhenMissingOrInvalidKnownCode() {
        assertNull(HelperCompanionUpdatePolicy.evaluate(10000L, "1.0.0", null))
        assertNull(
            HelperCompanionUpdatePolicy.evaluate(
                installedVersionCode = 10000L,
                installedVersionName = "1.0.0",
                info = CompanionUpdateInfoPayload(
                    bezelVersionCode = 10000L,
                    bezelVersionName = "1.0.0",
                    knownHelperVersionCode = 0L,
                    knownHelperVersionName = "0",
                    minCompatibleHelperVersionCode = 0L
                )
            )
        )
    }

    @Test
    fun autoClearsWhenInstalledMatchesOrExceedsKnownVersion() {
        val payload = CompanionUpdateInfoPayload(
            bezelVersionCode = 10100L,
            bezelVersionName = "1.1.0",
            knownHelperVersionCode = 10100L,
            knownHelperVersionName = "1.1.0",
            minCompatibleHelperVersionCode = 10000L
        )
        assertNull(HelperCompanionUpdatePolicy.evaluate(10100L, "1.1.0", payload))
        assertNull(HelperCompanionUpdatePolicy.evaluate(10200L, "1.2.0", payload))
    }

    @Test
    fun returnsUpdateAvailableWhenCompatibleButOlderThanKnown() {
        val payload = CompanionUpdateInfoPayload(
            bezelVersionCode = 10100L,
            bezelVersionName = "1.1.0",
            knownHelperVersionCode = 10100L,
            knownHelperVersionName = "1.1.0",
            minCompatibleHelperVersionCode = 10000L
        )
        val notice = HelperCompanionUpdatePolicy.evaluate(10000L, "1.0.0", payload)
        assertNotNull(notice)
        assertEquals(CompanionUpdateLevel.UPDATE_AVAILABLE, notice!!.level)
        assertEquals("1.0.0", notice.installedVersionName)
        assertEquals("1.1.0", notice.knownVersionName)
    }

    @Test
    fun returnsIncompatibleWhenBelowMinCompatibleVersion() {
        val payload = CompanionUpdateInfoPayload(
            bezelVersionCode = 20000L,
            bezelVersionName = "2.0.0",
            knownHelperVersionCode = 20000L,
            knownHelperVersionName = "2.0.0",
            minCompatibleHelperVersionCode = 10200L
        )
        val notice = HelperCompanionUpdatePolicy.evaluate(10000L, "1.0.0", payload)
        assertNotNull(notice)
        assertEquals(CompanionUpdateLevel.INCOMPATIBLE, notice!!.level)
        assertEquals("2.0.0", notice.bezelVersionName)
    }

    @Test
    fun companionPayloadJsonDecodesSafely() {
        val original = CompanionUpdateInfoPayload(
            bezelVersionCode = 10000L,
            bezelVersionName = "1.0.0",
            knownHelperVersionCode = 10100L,
            knownHelperVersionName = "1.1.0",
            minCompatibleHelperVersionCode = 10000L
        )
        val encoded = HelperConfigRepository.jsonFormatter.encodeToString(original)
        assertEquals(original, HelperConfigRepository.decodeCompanionInfoOrNull(encoded))
        assertNull(HelperConfigRepository.decodeCompanionInfoOrNull("{bad"))
        assertNull(HelperConfigRepository.decodeCompanionInfoOrNull(null))
    }

    @Test
    fun helperWebsiteUrlFitsCompact25x25QrMatrix() {
        val matrix = QrMatrixGenerator.encode("https://bezeltv.app/helper")
        assertEquals(25, matrix.size)
    }
}
