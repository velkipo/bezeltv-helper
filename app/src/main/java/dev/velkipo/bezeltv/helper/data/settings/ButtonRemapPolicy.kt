package dev.velkipo.bezeltv.helper.data.settings

import android.view.InputDevice
import android.view.KeyEvent

/**
 * Result of evaluating a window state change against Fire OS and user redirect rules.
 */
sealed interface WindowPolicyDecision {
    data object None : WindowPolicyDecision
    data object FireOsHomeVeilAndRedirect : WindowPolicyDecision
    data object OpenBezelLibrary : WindowPolicyDecision
    data class RedirectRule(val rule: WindowRedirectRule) : WindowPolicyDecision
}

/**
 * Pure clean-room evaluation engine for physical remote keys and window redirection rules.
 */
object ButtonRemapPolicy {

    private val FIRE_OS_LAUNCHER_PACKAGES = setOf(
        "com.amazon.tv.launcher",
        "com.amazon.firehomestarter",
        "com.amazon.fireos.launcher"
    )

    private val VOLUME_KEY_CODES = setOf(
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE
    )

    fun isVolumeKey(keyCode: Int): Boolean = keyCode in VOLUME_KEY_CODES

    fun isGamepadSource(source: Int): Boolean {
        val hasGamepad = (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoystick = (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        return hasGamepad || hasJoystick
    }

    fun shouldPassthroughGamepad(
        source: Int,
        gamepadPassthrough: Boolean
    ): Boolean = gamepadPassthrough && isGamepadSource(source)

    fun shouldThrottleVolumeRepeat(
        keyCode: Int,
        repeatCount: Int,
        preventVolumeDoubleStep: Boolean
    ): Boolean = preventVolumeDoubleStep && isVolumeKey(keyCode) && repeatCount == 1

    fun isFireOsHomeWindow(packageName: String?, className: String?): Boolean {
        if (packageName.isNullOrBlank() || packageName !in FIRE_OS_LAUNCHER_PACKAGES) return false
        val cls = className.orEmpty()
        // Never hijack Amazon's Settings screen hosted inside com.amazon.tv.launcher.
        if (cls.contains("Settings", ignoreCase = true)) return false
        return true
    }

    fun isStockAppsWindow(packageName: String?, className: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        val cls = className.orEmpty()
        return when (packageName) {
            "com.amazon.tv.launcher" -> cls.contains("AppsGrid", ignoreCase = true) ||
                cls.contains("AppGrid", ignoreCase = true) ||
                cls.contains("AllApps", ignoreCase = true) ||
                cls.contains("QuickSettingsProxy", ignoreCase = true)
            "com.mitv.tvhome" -> cls.contains("AllApps", ignoreCase = true)
            "com.google.android.apps.tv.launcherx" -> cls.contains("AppsTab", ignoreCase = true) ||
                cls.contains("AllApps", ignoreCase = true)
            "com.google.android.tvlauncher" -> cls.contains("AppsView", ignoreCase = true) ||
                cls.contains("AllApps", ignoreCase = true)
            else -> false
        }
    }

    /**
     * Resolves active SHORT/LONG rules for a key press, falling back to BezelTV's Apps vault
     * on `KEYCODE_ALL_APPS` when enabled and no explicit user rule owns that key.
     */
    fun resolveButtonRules(
        config: HelperConfig,
        keyCode: Int,
        scanCode: Int
    ): Pair<ButtonRule?, ButtonRule?> {
        val shortRule = matchButtonRule(config.buttonRules, keyCode, scanCode, TriggerType.SHORT)
        val longRule = matchButtonRule(config.buttonRules, keyCode, scanCode, TriggerType.LONG)
        val effectiveShort = shortRule ?: if (
            config.appsButtonOpensLibrary &&
            keyCode == KeyEvent.KEYCODE_ALL_APPS &&
            longRule == null
        ) {
            ButtonRule(
                id = "__default_all_apps_library",
                keyCode = keyCode,
                scanCode = scanCode,
                trigger = TriggerType.SHORT,
                action = HelperActionType.LIBRARY
            )
        } else {
            null
        }
        return effectiveShort to longRule
    }

    /**
     * Finds the highest-priority enabled rule for [keyCode]/[scanCode] and [trigger].
     * Specific `scanCode > 0` matches always take precedence over `scanCode == 0` keyCode matches.
     */
    fun matchButtonRule(
        rules: List<ButtonRule>,
        keyCode: Int,
        scanCode: Int,
        trigger: TriggerType
    ): ButtonRule? {
        val active = rules.filter { it.enabled && it.trigger == trigger }
        if (scanCode > 0) {
            active.firstOrNull { it.scanCode == scanCode && it.scanCode > 0 }?.let { return it }
        }
        return active.firstOrNull { it.scanCode == 0 && it.keyCode == keyCode }
    }

    fun hasLongPressRule(rules: List<ButtonRule>, keyCode: Int, scanCode: Int): Boolean =
        matchButtonRule(rules, keyCode, scanCode, TriggerType.LONG) != null

    fun evaluateWindowChange(
        config: HelperConfig,
        packageName: String?,
        className: String?
    ): WindowPolicyDecision {
        if (!config.enabled || packageName.isNullOrBlank()) return WindowPolicyDecision.None

        val customRule = config.windowRedirects.firstOrNull { rule ->
            rule.enabled &&
                rule.sourcePackage == packageName &&
                (rule.sourceClassPattern.isBlank() ||
                    className.orEmpty().contains(rule.sourceClassPattern, ignoreCase = true))
        }
        if (customRule != null) {
            return WindowPolicyDecision.RedirectRule(customRule)
        }

        if (config.appsButtonOpensLibrary && isStockAppsWindow(packageName, className)) {
            return WindowPolicyDecision.OpenBezelLibrary
        }

        if (config.fireOsHomeOverride && isFireOsHomeWindow(packageName, className)) {
            return WindowPolicyDecision.FireOsHomeVeilAndRedirect
        }

        return WindowPolicyDecision.None
    }
}
