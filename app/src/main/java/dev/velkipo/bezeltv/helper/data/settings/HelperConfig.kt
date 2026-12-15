package dev.velkipo.bezeltv.helper.data.settings

import kotlinx.serialization.Serializable

/**
 * Press duration mode for a remapped remote control button.
 */
@Serializable
enum class TriggerType {
    SHORT,
    LONG
}

/**
 * Action executed by BezelTV Helper when a button or window rule matches.
 */
@Serializable
enum class HelperActionType {
    HOME,
    BACK,
    RECENTS,
    MUTE,
    SETTINGS,
    WIFI,
    INPUTS,
    LIBRARY,
    LAUNCH_APP,
    LAUNCH_TV_INPUT,
    IGNORE
}

/**
 * Single physical remote button mapping rule.
 * When [scanCode] > 0, it takes precedence over generic [keyCode] matching.
 */
@Serializable
data class ButtonRule(
    val id: String,
    val label: String = "",
    val keyCode: Int,
    val scanCode: Int = 0,
    val trigger: TriggerType = TriggerType.SHORT,
    val action: HelperActionType = HelperActionType.IGNORE,
    val targetPackage: String? = null,
    val targetActivity: String? = null,
    val targetInputId: String? = null,
    val enabled: Boolean = true
)

/**
 * Window-state redirection rule (e.g. stock TV launcher, Xiaomi AllApps, Fire OS Apps grid).
 */
@Serializable
data class WindowRedirectRule(
    val id: String,
    val sourcePackage: String,
    val sourceClassPattern: String = "",
    val action: HelperActionType = HelperActionType.HOME,
    val targetPackage: String? = null,
    val targetActivity: String? = null,
    val targetInputId: String? = null,
    val enabled: Boolean = true
)

/**
 * Complete persistent configuration of BezelTV Helper shared across IPC with BezelTV.
 */
@Serializable
data class HelperConfig(
    val schemaVersion: Int = 1,
    val enabled: Boolean = true,
    val fireOsHomeOverride: Boolean = true,
    val appsButtonOpensLibrary: Boolean = true,
    val powerOnHome: Boolean = true,
    val preventVolumeDoubleStep: Boolean = true,
    val gamepadPassthrough: Boolean = true,
    val blePowerSync: Boolean = true,
    val longPressTimeoutMs: Long = 550L,
    val buttonRules: List<ButtonRule> = emptyList(),
    val windowRedirects: List<WindowRedirectRule> = emptyList()
)
