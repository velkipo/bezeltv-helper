package dev.velkipo.bezeltv.helper

import android.view.InputDevice
import android.view.KeyEvent
import dev.velkipo.bezeltv.helper.data.settings.ButtonRemapPolicy
import dev.velkipo.bezeltv.helper.data.settings.ButtonRule
import dev.velkipo.bezeltv.helper.data.settings.HelperActionType
import dev.velkipo.bezeltv.helper.data.settings.HelperConfig
import dev.velkipo.bezeltv.helper.data.settings.TriggerType
import dev.velkipo.bezeltv.helper.data.settings.WindowPolicyDecision
import dev.velkipo.bezeltv.helper.data.settings.WindowRedirectRule
import dev.velkipo.bezeltv.helper.data.system.AdbSelfRepairManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonRemapPolicyTest {

    @Test
    fun scanCodeRuleTakesPrecedenceOverGenericKeyCodeRule() {
        val genericRule = ButtonRule(
            id = "generic",
            keyCode = KeyEvent.KEYCODE_PROG_RED,
            scanCode = 0,
            trigger = TriggerType.SHORT,
            action = HelperActionType.SETTINGS
        )
        val specificRule = ButtonRule(
            id = "specific",
            keyCode = KeyEvent.KEYCODE_PROG_RED,
            scanCode = 398,
            trigger = TriggerType.SHORT,
            action = HelperActionType.INPUTS
        )

        val matched = ButtonRemapPolicy.matchButtonRule(
            rules = listOf(genericRule, specificRule),
            keyCode = KeyEvent.KEYCODE_PROG_RED,
            scanCode = 398,
            trigger = TriggerType.SHORT
        )

        assertEquals("specific", matched?.id)
    }

    @Test
    fun disabledRulesAndMismatchedTriggersAreIgnored() {
        val rules = listOf(
            ButtonRule(
                id = "disabled",
                keyCode = KeyEvent.KEYCODE_GUIDE,
                trigger = TriggerType.SHORT,
                action = HelperActionType.LIBRARY,
                enabled = false
            ),
            ButtonRule(
                id = "long-only",
                keyCode = KeyEvent.KEYCODE_GUIDE,
                trigger = TriggerType.LONG,
                action = HelperActionType.MUTE
            )
        )

        assertNull(
            ButtonRemapPolicy.matchButtonRule(rules, KeyEvent.KEYCODE_GUIDE, 0, TriggerType.SHORT)
        )
        assertEquals(
            "long-only",
            ButtonRemapPolicy.matchButtonRule(rules, KeyEvent.KEYCODE_GUIDE, 0, TriggerType.LONG)?.id
        )
    }

    @Test
    fun volumeGuardOnlyThrottlesFirstRepeatEvent() {
        assertFalse(ButtonRemapPolicy.shouldThrottleVolumeRepeat(KeyEvent.KEYCODE_VOLUME_UP, 0, true))
        assertTrue(ButtonRemapPolicy.shouldThrottleVolumeRepeat(KeyEvent.KEYCODE_VOLUME_UP, 1, true))
        assertFalse(ButtonRemapPolicy.shouldThrottleVolumeRepeat(KeyEvent.KEYCODE_VOLUME_UP, 2, true))
        assertFalse(ButtonRemapPolicy.shouldThrottleVolumeRepeat(KeyEvent.KEYCODE_VOLUME_UP, 1, false))
        assertFalse(ButtonRemapPolicy.shouldThrottleVolumeRepeat(KeyEvent.KEYCODE_DPAD_UP, 1, true))
    }

    @Test
    fun gamepadPassthroughDetectsGamepadAndJoystickSources() {
        assertTrue(ButtonRemapPolicy.shouldPassthroughGamepad(InputDevice.SOURCE_GAMEPAD, true))
        assertTrue(ButtonRemapPolicy.shouldPassthroughGamepad(InputDevice.SOURCE_JOYSTICK, true))
        assertFalse(ButtonRemapPolicy.shouldPassthroughGamepad(InputDevice.SOURCE_DPAD, true))
        assertFalse(ButtonRemapPolicy.shouldPassthroughGamepad(InputDevice.SOURCE_GAMEPAD, false))
    }

    @Test
    fun windowPolicyPrioritizesCustomRedirectsOverDefaultFireOsHomeOverride() {
        val custom = WindowRedirectRule(
            id = "xiaomi-all-apps",
            sourcePackage = "com.mitv.tvhome",
            sourceClassPattern = "AllApps",
            action = HelperActionType.LIBRARY
        )
        val config = HelperConfig(
            enabled = true,
            fireOsHomeOverride = true,
            windowRedirects = listOf(custom)
        )

        val customDecision = ButtonRemapPolicy.evaluateWindowChange(
            config,
            "com.mitv.tvhome",
            "com.mitv.tvhome.AllAppsActivity"
        )
        assertTrue(customDecision is WindowPolicyDecision.RedirectRule)

        val fireDecision = ButtonRemapPolicy.evaluateWindowChange(
            config,
            "com.amazon.tv.launcher",
            "com.amazon.tv.launcher.ui.HomeActivity_vNext"
        )
        assertEquals(WindowPolicyDecision.FireOsHomeVeilAndRedirect, fireDecision)

        val fireStarterDecision = ButtonRemapPolicy.evaluateWindowChange(
            config,
            "com.amazon.firehomestarter",
            "com.amazon.firehomestarter.FireHomeStarterActivity"
        )
        assertEquals(WindowPolicyDecision.FireOsHomeVeilAndRedirect, fireStarterDecision)

        val fireSettingsDecision = ButtonRemapPolicy.evaluateWindowChange(
            config,
            "com.amazon.tv.launcher",
            "com.amazon.tv.launcher.ui.MainSettingsActivity"
        )
        assertEquals(WindowPolicyDecision.None, fireSettingsDecision)
    }

    @Test
    fun mergeAccessibilityServiceEntryAvoidsDuplicates() {
        val full = "dev.velkipo.bezeltv.helper/dev.velkipo.bezeltv.helper.service.BezelAccessibilityService"
        val short = "dev.velkipo.bezeltv.helper/.service.BezelAccessibilityService"

        assertEquals(full, AdbSelfRepairManager.mergeAccessibilityServiceEntry(null, full, short))
        assertEquals(
            "com.other/.Svc:$full",
            AdbSelfRepairManager.mergeAccessibilityServiceEntry("com.other/.Svc", full, short)
        )
        assertEquals(
            "com.other/.Svc:$short",
            AdbSelfRepairManager.mergeAccessibilityServiceEntry("com.other/.Svc:$short", full, short)
        )
    }

    @Test
    fun allAppsKeyDefaultsToLibraryUnlessDisabledOrOverridden() {
        val defaultConfig = HelperConfig(appsButtonOpensLibrary = true)
        val (defaultShort, defaultLong) = ButtonRemapPolicy.resolveButtonRules(
            config = defaultConfig,
            keyCode = KeyEvent.KEYCODE_ALL_APPS,
            scanCode = 0
        )
        assertEquals(HelperActionType.LIBRARY, defaultShort?.action)
        assertNull(defaultLong)

        val disabledConfig = HelperConfig(appsButtonOpensLibrary = false)
        val (disabledShort, _) = ButtonRemapPolicy.resolveButtonRules(
            config = disabledConfig,
            keyCode = KeyEvent.KEYCODE_ALL_APPS,
            scanCode = 0
        )
        assertNull(disabledShort)

        val customRule = ButtonRule(
            id = "custom-all-apps",
            keyCode = KeyEvent.KEYCODE_ALL_APPS,
            trigger = TriggerType.SHORT,
            action = HelperActionType.SETTINGS
        )
        val (overriddenShort, _) = ButtonRemapPolicy.resolveButtonRules(
            config = HelperConfig(appsButtonOpensLibrary = true, buttonRules = listOf(customRule)),
            keyCode = KeyEvent.KEYCODE_ALL_APPS,
            scanCode = 0
        )
        assertEquals(HelperActionType.SETTINGS, overriddenShort?.action)
    }

    @Test
    fun stockAppsWindowsRedirectToLibraryBeforeFireOsHome() {
        val config = HelperConfig(appsButtonOpensLibrary = true, fireOsHomeOverride = true)
        assertEquals(
            WindowPolicyDecision.OpenBezelLibrary,
            ButtonRemapPolicy.evaluateWindowChange(
                config,
                "com.amazon.tv.launcher",
                "com.amazon.tv.launcher.ui.AppsGridActivity"
            )
        )
        assertEquals(
            WindowPolicyDecision.OpenBezelLibrary,
            ButtonRemapPolicy.evaluateWindowChange(
                config,
                "com.amazon.tv.launcher",
                "com.amazon.tv.launcher.util.QuickSettingsProxyActivity"
            )
        )
        assertEquals(
            WindowPolicyDecision.OpenBezelLibrary,
            ButtonRemapPolicy.evaluateWindowChange(
                config,
                "com.google.android.apps.tv.launcherx",
                "AppsTabActivity"
            )
        )
        assertEquals(
            WindowPolicyDecision.OpenBezelLibrary,
            ButtonRemapPolicy.evaluateWindowChange(
                config,
                "com.mitv.tvhome",
                "com.mitv.tvhome.AllAppsActivity"
            )
        )
        assertEquals(
            WindowPolicyDecision.None,
            ButtonRemapPolicy.evaluateWindowChange(
                config,
                "com.amazon.tv.launcher",
                "com.amazon.tv.launcher.ui.MainSettingsActivity"
            )
        )
    }
}
