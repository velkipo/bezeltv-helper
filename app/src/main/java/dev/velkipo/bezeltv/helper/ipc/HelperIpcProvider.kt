package dev.velkipo.bezeltv.helper.ipc

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import dev.velkipo.bezeltv.helper.BuildConfig
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger
import dev.velkipo.bezeltv.helper.data.settings.HelperConfigRepository
import dev.velkipo.bezeltv.helper.data.system.HelperSystemActions
import dev.velkipo.bezeltv.helper.security.TrustedAppVerifier
import dev.velkipo.bezeltv.helper.service.HelperServiceState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString

/**
 * Passive IPC ContentProvider exposed to the verified BezelTV launcher.
 * Every call enforces package + SHA-256 certificate verification.
 */
class HelperIpcProvider : ContentProvider() {

    private val json = HelperConfigRepository.jsonFormatter

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val ctx = context ?: return Bundle().apply { putBoolean(HelperContract.KEY_OK, false) }
        if (!TrustedAppVerifier.isTrustedCaller(ctx, callingPackage)) {
            HelperDebugLogger.log(ctx, "IPC", "Rejected untrusted caller pkg=$callingPackage method=$method")
            throw SecurityException("Untrusted IPC caller: ${callingPackage ?: "unknown"}")
        }
        HelperDebugLogger.log(ctx, "IPC", "call method=$method caller=$callingPackage")

        return try {
            val repo = HelperConfigRepository(ctx.applicationContext)
            when (method) {
                HelperContract.METHOD_GET_STATUS -> {
                    val payload = HelperStatusPayload(
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE,
                        accessibilitySettingEnabled = HelperSystemActions.isAccessibilityServiceEnabled(ctx),
                        accessibilityServiceRunning = HelperServiceState.serviceRunning.value,
                        writeSecureSettingsGranted = HelperSystemActions.hasWriteSecureSettings(ctx),
                        fireOsDetected = HelperSystemActions.isFireOsDevice()
                    )
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, true)
                        putString(HelperContract.KEY_STATUS_JSON, json.encodeToString(payload))
                    }
                }

                HelperContract.METHOD_GET_CONFIG -> {
                    val configJson = runBlocking { repo.getConfigJson() }
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, true)
                        putString(HelperContract.KEY_CONFIG_JSON, configJson)
                    }
                }

                HelperContract.METHOD_SET_CONFIG -> {
                    val raw = arg ?: extras?.getString(HelperContract.KEY_CONFIG_JSON)
                    val saved = if (raw != null) {
                        runBlocking { repo.saveConfigJson(raw) }
                    } else {
                        false
                    }
                    HelperDebugLogger.log(ctx, "IPC", "set_config ok=$saved bytes=${raw?.length ?: 0}")
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, saved)
                    }
                }

                HelperContract.METHOD_START_CAPTURE -> {
                    val running = HelperServiceState.serviceRunning.value
                    if (running) {
                        HelperServiceState.startCapture()
                    }
                    HelperDebugLogger.log(ctx, "IPC", "start_key_capture running=$running")
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, running)
                        putBoolean(HelperContract.KEY_CAPTURING, running)
                    }
                }

                HelperContract.METHOD_POLL_CAPTURE -> {
                    val poll = CapturePollPayload(
                        capturing = HelperServiceState.isCaptureActive(),
                        capturedKey = HelperServiceState.lastCapturedKey.value
                    )
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, true)
                        putBoolean(HelperContract.KEY_CAPTURING, poll.capturing)
                        putString(HelperContract.KEY_CAPTURED_KEY_JSON, json.encodeToString(poll))
                    }
                }

                HelperContract.METHOD_CANCEL_CAPTURE -> {
                    HelperServiceState.cancelCapture()
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, true)
                        putBoolean(HelperContract.KEY_CAPTURING, false)
                    }
                }

                HelperContract.METHOD_NOTIFY_HOME_FOCUSED -> {
                    HelperServiceState.markHomeFocused()
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, true)
                    }
                }

                HelperContract.METHOD_SET_HIDDEN_PACKAGES -> {
                    val raw = arg ?: extras?.getString(HelperContract.KEY_CONFIG_JSON)
                    val saved = if (raw != null) {
                        runBlocking { repo.saveHiddenPackagesJson(raw) }
                    } else {
                        false
                    }
                    HelperDebugLogger.log(ctx, "IPC", "set_hidden_packages ok=$saved")
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, saved)
                    }
                }

                HelperContract.METHOD_SYNC_COMPANION_INFO -> {
                    val raw = arg ?: extras?.getString(HelperContract.KEY_CONFIG_JSON)
                    val saved = if (raw != null) {
                        runBlocking { repo.saveCompanionUpdateInfoJson(raw) }
                    } else {
                        false
                    }
                    HelperDebugLogger.log(ctx, "IPC", "sync_companion_info ok=$saved")
                    Bundle().apply {
                        putBoolean(HelperContract.KEY_OK, saved)
                    }
                }

                else -> {
                    HelperDebugLogger.log(ctx, "IPC", "Unknown IPC method=$method")
                    Bundle().apply { putBoolean(HelperContract.KEY_OK, false) }
                }
            }
        } catch (err: Throwable) {
            HelperDebugLogger.log(ctx, "IPC", "IPC call failed method=$method", err)
            Bundle().apply { putBoolean(HelperContract.KEY_OK, false) }
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
