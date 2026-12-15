package dev.velkipo.bezeltv.helper.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/**
 * Snapshot of a captured remote button event for UI and IPC callers.
 */
@Serializable
data class CapturedKeySnapshot(
    val keyCode: Int,
    val scanCode: Int,
    val keyName: String,
    val timestampMs: Long
)

/**
 * Snapshot of a captured external window event for unified rule creation.
 */
@Serializable
data class CapturedWindowSnapshot(
    val packageName: String,
    val className: String,
    val timestampMs: Long
)

/**
 * Shared in-process state between [BezelAccessibilityService], [HelperIpcProvider], and the UI.
 */
object HelperServiceState {

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    private val _capturing = MutableStateFlow(false)
    val capturing: StateFlow<Boolean> = _capturing.asStateFlow()

    private val _windowCapturing = MutableStateFlow(false)
    val windowCapturing: StateFlow<Boolean> = _windowCapturing.asStateFlow()

    private val _lastCapturedKey = MutableStateFlow<CapturedKeySnapshot?>(null)
    val lastCapturedKey: StateFlow<CapturedKeySnapshot?> = _lastCapturedKey.asStateFlow()

    private val _lastCapturedWindow = MutableStateFlow<CapturedWindowSnapshot?>(null)
    val lastCapturedWindow: StateFlow<CapturedWindowSnapshot?> = _lastCapturedWindow.asStateFlow()

    @Volatile
    private var captureSessionId: Long = 0L

    @Volatile
    private var homeFocusedAtMs: Long = 0L

    fun setServiceRunning(running: Boolean) {
        _serviceRunning.value = running
        if (!running) {
            _capturing.value = false
            _windowCapturing.value = false
        }
    }

    /**
     * Starts key-only capture (used by the Overview remote tester and legacy IPC callers).
     */
    fun startCapture(includeWindow: Boolean = false): Long {
        _lastCapturedKey.value = null
        if (includeWindow) {
            _lastCapturedWindow.value = null
        }
        captureSessionId += 1L
        _capturing.value = true
        _windowCapturing.value = includeWindow
        return captureSessionId
    }

    fun cancelCapture() {
        _capturing.value = false
        _windowCapturing.value = false
    }

    fun isCaptureActive(): Boolean = _capturing.value

    fun isWindowCaptureActive(): Boolean = _windowCapturing.value

    fun completeCapture(keyCode: Int, scanCode: Int, keyName: String) {
        _lastCapturedKey.value = CapturedKeySnapshot(
            keyCode = keyCode,
            scanCode = scanCode,
            keyName = keyName,
            timestampMs = System.currentTimeMillis()
        )
        _capturing.value = false
        _windowCapturing.value = false
    }

    fun completeWindowCapture(packageName: String, className: String) {
        _lastCapturedWindow.value = CapturedWindowSnapshot(
            packageName = packageName,
            className = className,
            timestampMs = System.currentTimeMillis()
        )
        _capturing.value = false
        _windowCapturing.value = false
    }

    fun clearLastCapturedWindow() {
        _lastCapturedWindow.value = null
    }

    fun clearCaptures() {
        _capturing.value = false
        _windowCapturing.value = false
        _lastCapturedKey.value = null
        _lastCapturedWindow.value = null
    }

    fun markHomeFocused() {
        homeFocusedAtMs = System.currentTimeMillis()
    }

    fun lastHomeFocusedMs(): Long = homeFocusedAtMs
}
