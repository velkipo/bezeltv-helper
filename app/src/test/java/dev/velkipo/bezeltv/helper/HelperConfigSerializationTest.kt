package dev.velkipo.bezeltv.helper

import android.view.KeyEvent
import dev.velkipo.bezeltv.helper.data.settings.ButtonRule
import dev.velkipo.bezeltv.helper.data.settings.HelperActionType
import dev.velkipo.bezeltv.helper.data.settings.HelperConfig
import dev.velkipo.bezeltv.helper.data.settings.HelperConfigRepository
import dev.velkipo.bezeltv.helper.data.settings.TriggerType
import dev.velkipo.bezeltv.helper.data.settings.WindowRedirectRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelperConfigSerializationTest {

    @Test
    fun roundTripPreservesRulesAndFlags() {
        val original = HelperConfig(
            enabled = true,
            fireOsHomeOverride = false,
            powerOnHome = true,
            preventVolumeDoubleStep = false,
            gamepadPassthrough = true,
            longPressTimeoutMs = 700L,
            buttonRules = listOf(
                ButtonRule(
                    id = "btn-1",
                    label = "Netflix -> Bezel Inputs",
                    keyCode = KeyEvent.KEYCODE_BUTTON_1,
                    scanCode = 240,
                    trigger = TriggerType.LONG,
                    action = HelperActionType.INPUTS
                )
            ),
            windowRedirects = listOf(
                WindowRedirectRule(
                    id = "win-1",
                    sourcePackage = "com.amazon.tv.launcher",
                    sourceClassPattern = "AppsGrid",
                    action = HelperActionType.LIBRARY
                )
            )
        )

        val encoded = HelperConfigRepository.encode(original)
        val decoded = HelperConfigRepository.decodeOrNull(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun decodeOrDefaultFallsBackSafelyOnCorruptJson() {
        assertNull(HelperConfigRepository.decodeOrNull("{invalid"))
        val defaults = HelperConfigRepository.decodeOrDefault("{invalid")
        assertEquals(HelperConfig(), defaults)
        assertTrue(defaults.blePowerSync)
    }

    @Test
    fun decodeStringSetSanitizesAndHandlesInvalidJson() {
        assertEquals(
            setOf("com.example.one", "com.example.two"),
            HelperConfigRepository.decodeStringSet("""[" com.example.one ", "", "com.example.two", "com.example.one"]""")
        )
        assertEquals(emptySet<String>(), HelperConfigRepository.decodeStringSet("{corrupt"))
        assertEquals(emptySet<String>(), HelperConfigRepository.decodeStringSet(null))
    }
}
