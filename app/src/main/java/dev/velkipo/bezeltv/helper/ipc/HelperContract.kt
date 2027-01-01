package dev.velkipo.bezeltv.helper.ipc

import dev.velkipo.bezeltv.helper.service.CapturedKeySnapshot
import kotlinx.serialization.Serializable

/**
 * Shared IPC contract constants and JSON payloads for passive communication
 * between BezelTV and BezelTV Helper.
 */
object HelperContract {

    const val HELPER_PACKAGE = "dev.velkipo.bezeltv.helper"
    const val HELPER_DEBUG_PACKAGE = "dev.velkipo.bezeltv.helper.debug"
    const val HELPER_SCREENSHOTS_PACKAGE = "dev.velkipo.bezeltv.helper.screenshots"

    const val AUTHORITY_SUFFIX = ".ipc"

    const val METHOD_GET_STATUS = "get_status"
    const val METHOD_GET_CONFIG = "get_config"
    const val METHOD_SET_CONFIG = "set_config"
    const val METHOD_START_CAPTURE = "start_key_capture"
    const val METHOD_POLL_CAPTURE = "poll_key_capture"
    const val METHOD_CANCEL_CAPTURE = "cancel_key_capture"
    const val METHOD_NOTIFY_HOME_FOCUSED = "notify_home_focused"
    const val METHOD_SET_HIDDEN_PACKAGES = "set_hidden_packages"
    const val METHOD_SYNC_COMPANION_INFO = "sync_companion_info"

    const val KEY_OK = "ok"
    const val KEY_STATUS_JSON = "status_json"
    const val KEY_CONFIG_JSON = "config_json"
    const val KEY_CAPTURING = "capturing"
    const val KEY_CAPTURED_KEY_JSON = "captured_key_json"

    fun authorityFor(packageName: String): String = "$packageName$AUTHORITY_SUFFIX"
}

@Serializable
data class HelperStatusPayload(
    val versionName: String,
    val versionCode: Int,
    val accessibilitySettingEnabled: Boolean,
    val accessibilityServiceRunning: Boolean,
    val writeSecureSettingsGranted: Boolean,
    val fireOsDetected: Boolean
)

@Serializable
data class CapturePollPayload(
    val capturing: Boolean,
    val capturedKey: CapturedKeySnapshot? = null
)

@Serializable
data class CompanionUpdateInfoPayload(
    val bezelVersionCode: Long,
    val bezelVersionName: String,
    val knownHelperVersionCode: Long,
    val knownHelperVersionName: String,
    val minCompatibleHelperVersionCode: Long
)
