package dev.velkipo.bezeltv.helper

import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger
import dev.velkipo.bezeltv.helper.data.logging.HelperLogAnonymizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HelperDebugLoggerTest {

    @Test
    fun formatSizeAndSuggestedNameWorkCleanly() {
        assertEquals("0 B", HelperDebugLogger.formatSize(0L))
        assertEquals("700 B", HelperDebugLogger.formatSize(700L))
        assertEquals("2.0 KB", HelperDebugLogger.formatSize(2048L))
        assertEquals("2.50 MB", HelperDebugLogger.formatSize(2_621_440L))
        val standard = HelperDebugLogger.suggestedExportFileName(privacyMode = false)
        assertTrue(standard.startsWith("bezeltv_helper_debug_"))
        assertFalse(standard.contains("_anon_"))
        assertTrue(standard.endsWith(".txt"))

        val anon = HelperDebugLogger.suggestedExportFileName(privacyMode = true)
        assertTrue(anon.startsWith("bezeltv_helper_debug_anon_"))
        assertTrue(anon.endsWith(".txt"))
    }

    @Test
    fun appendLineBoundedTruncatesOlderHalfWhenExceedingMax() {
        val temp = File.createTempFile("helper_log_test", ".txt")
        try {
            val line = "FEDCBA9876543210"
            repeat(8) {
                HelperDebugLogger.appendLineBounded(temp, line, maxBytes = 64)
            }
            val text = temp.readText(Charsets.UTF_8)
            assertTrue(text.contains("[truncated older logs]"))
            assertTrue(text.endsWith("$line\n"))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun anonymizerScrubsThirdPartyPackagesAndIdentifiersConsistently() {
        val sample = buildString {
            appendLine("Action executeAction action=LAUNCH_APP pkg=com.plexapp.android -> true")
            appendLine("Window stateChanged pkg=com.plexapp.android cls=com.plexapp.android.Main label=Mi Plex")
            appendLine("Caller IP=10.0.0.15 MAC=11:22:33:44:55:66 email=test@home.local")
            appendLine("Redirect com.amazon.tv.launcher -> dev.velkipo.bezeltv")
            appendLine("InputDevices (1): id=2 devName=Mando BT Salon vid=0x1949 pid=0x0406 src=0x301 kbd=nonAlpha ext=true virt=false hasOk=true")
        }
        val salt = ByteArray(16) { 0x11 }
        val result = HelperLogAnonymizer.anonymize(sample, saltBytes = salt)

        assertTrue(result.contains("[PRIVACY MODE:"))
        assertFalse(result.contains("com.plexapp.android"))
        assertFalse(result.contains("Mi Plex"))
        assertFalse(result.contains("10.0.0.15"))
        assertFalse(result.contains("11:22:33:44:55:66"))
        assertFalse(result.contains("test@home.local"))
        assertFalse(result.contains("Mando BT Salon"))
        assertTrue(result.contains("dev_"))
        assertTrue(result.contains("vid=0x1949"))
        assertTrue(result.contains("com.amazon.tv.launcher"))
        assertTrue(result.contains("dev.velkipo.bezeltv"))

        val tokens = Regex("app_[0-9a-f]{6}").findAll(result).map { it.value }.toList()
        assertTrue(tokens.size >= 3)
        assertEquals(tokens[0], tokens[1])

        val diffSalt = HelperLogAnonymizer.anonymize(sample, saltBytes = ByteArray(16) { 0x55 })
        val diffToken = Regex("app_[0-9a-f]{6}").find(diffSalt)?.value
        assertNotEquals(tokens[0], diffToken)
    }
}
