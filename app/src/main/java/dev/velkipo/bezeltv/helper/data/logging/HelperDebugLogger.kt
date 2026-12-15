package dev.velkipo.bezeltv.helper.data.logging

import android.content.Context
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.ViewConfiguration
import dev.velkipo.bezeltv.helper.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Privacy-preserving local diagnostic logger controlled strictly by Developer mode.
 * Writes nothing unless enabled, uses a non-blocking single-thread writer, caps size at 4 MB
 * (retaining latest 2 MB on rotation), captures uncaught crashes synchronously when enabled,
 * supports optional per-export Privacy Mode anonymization (off by default),
 * and wipes all logs when disabled.
 */
object HelperDebugLogger {

    private const val PREFS_NAME = "helper_developer_prefs"
    private const val KEY_ENABLED = "developer_logging_enabled"
    private const val KEY_PRIVACY_MODE = "developer_privacy_mode"
    private const val LOG_SUBDIR = "debug_logs"
    private const val LOG_FILE_NAME = "bezeltv_helper_debug.txt"
    private const val ANON_SHARE_FILE_NAME = "bezeltv_helper_debug_anon.txt"
    private const val MAX_LOG_BYTES = 4 * 1024 * 1024
    private const val FLUSH_TIMEOUT_MS = 2_000L

    private val writeLock = Any()
    private val writerExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "helper-debug-log").apply { isDaemon = true }
    }

    @Volatile
    private var cachedEnabled: Boolean? = null

    @Volatile
    private var cachedPrivacyMode: Boolean? = null

    @Volatile
    private var crashHandlerInstalled: Boolean = false

    private fun logDir(context: Context): File =
        File(context.applicationContext.filesDir, LOG_SUBDIR).apply { mkdirs() }

    private fun logFile(context: Context): File =
        File(logDir(context), LOG_FILE_NAME)

    private fun anonShareFile(context: Context): File =
        File(logDir(context), ANON_SHARE_FILE_NAME)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean {
        val cached = cachedEnabled
        if (cached != null) return cached
        val stored = prefs(context).getBoolean(KEY_ENABLED, false)
        cachedEnabled = stored
        return stored
    }

    fun isPrivacyMode(context: Context): Boolean {
        val cached = cachedPrivacyMode
        if (cached != null) return cached
        val stored = prefs(context).getBoolean(KEY_PRIVACY_MODE, false)
        cachedPrivacyMode = stored
        return stored
    }

    fun setPrivacyMode(context: Context, enabled: Boolean) {
        cachedPrivacyMode = enabled
        prefs(context).edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
        if (!enabled) {
            flushPending()
            synchronized(writeLock) {
                runCatching { anonShareFile(context).delete() }
            }
        }
    }

    fun installCrashHandler(context: Context) {
        if (crashHandlerInstalled) return
        val appCtx = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                logSync(appCtx, "Crash", "Uncaught exception on thread=${thread.name}", throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
        crashHandlerInstalled = true
    }

    fun setEnabled(context: Context, enabled: Boolean, snapshotHeader: String = "") {
        cachedEnabled = enabled
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            installCrashHandler(context)
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            val header = buildString {
                appendLine("=== BezelTV Helper Developer Log Started ===")
                appendLine("Timestamp: $timestamp")
                appendLine("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} [${Build.DEVICE}/${Build.BOARD}] (SDK ${Build.VERSION.SDK_INT}, Android ${Build.VERSION.RELEASE})")
                if (snapshotHeader.isNotBlank()) {
                    appendLine(snapshotHeader.trim())
                }
                append("============================================")
            }
            enqueueWrite(context, header)
        } else {
            clear(context)
        }
    }

    fun log(context: Context, tag: String, message: String, error: Throwable? = null) {
        if (!isEnabled(context)) return
        enqueueWrite(context, formatLogLine(tag, message, error))
    }

    fun logSync(context: Context, tag: String, message: String, error: Throwable? = null) {
        if (!isEnabled(context)) return
        val formatted = formatLogLine(tag, message, error)
        flushPending()
        synchronized(writeLock) {
            if (!isEnabled(context)) return
            appendRawLine(context, formatted)
        }
    }

    private fun formatLogLine(tag: String, message: String, error: Throwable?): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        return buildString {
            append(timestamp)
            append(" [")
            append(tag)
            append("] ")
            append(message)
            if (error != null) {
                append('\n')
                append(error.stackTraceToString())
            }
        }
    }

    private fun enqueueWrite(context: Context, line: String) {
        val appCtx = context.applicationContext
        runCatching {
            writerExecutor.execute {
                synchronized(writeLock) {
                    if (!isEnabled(appCtx)) return@synchronized
                    appendRawLine(appCtx, line)
                }
            }
        }
    }

    private fun flushPending() {
        runCatching {
            writerExecutor.submit { }.get(FLUSH_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }
    }

    fun describeInputEnvironment(context: Context): String = buildString {
        val vc = runCatching { ViewConfiguration.get(context) }.getOrNull()
        val cfg = context.resources.configuration
        val touchscreenStr = when (cfg.touchscreen) {
            Configuration.TOUCHSCREEN_NOTOUCH -> "NOTOUCH"
            Configuration.TOUCHSCREEN_FINGER -> "FINGER"
            Configuration.TOUCHSCREEN_STYLUS -> "STYLUS"
            Configuration.TOUCHSCREEN_UNDEFINED -> "UNDEFINED"
            else -> cfg.touchscreen.toString()
        }
        val uiModeType = cfg.uiMode and Configuration.UI_MODE_TYPE_MASK
        appendLine(
            "InputEnv: longPress=${ViewConfiguration.getLongPressTimeout()}ms " +
                "keyRepeat=${ViewConfiguration.getKeyRepeatTimeout()}ms/${ViewConfiguration.getKeyRepeatDelay()}ms " +
                "touchscreen=$touchscreenStr uiModeType=$uiModeType scaledTouchSlop=${vc?.scaledTouchSlop ?: -1}"
        )
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val devicesDesc: List<String> = runCatching {
            val ids = inputManager?.inputDeviceIds ?: IntArray(0)
            ids.toList().mapNotNull { id ->
                inputManager?.getInputDevice(id)?.let { dev ->
                    val hasDpadOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                        runCatching { dev.hasKeys(KeyEvent.KEYCODE_DPAD_CENTER).firstOrNull() }.getOrNull()
                    } else {
                        null
                    }
                    val ext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) dev.isExternal else !dev.isVirtual
                    val kbd = when (dev.keyboardType) {
                        InputDevice.KEYBOARD_TYPE_ALPHABETIC -> "alpha"
                        InputDevice.KEYBOARD_TYPE_NON_ALPHABETIC -> "nonAlpha"
                        else -> "none"
                    }
                    "id=$id devName=${dev.name} vid=0x${dev.vendorId.toString(16)} pid=0x${dev.productId.toString(16)} src=0x${dev.sources.toString(16)} kbd=$kbd ext=$ext virt=${dev.isVirtual} hasOk=$hasDpadOk"
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
        append("InputDevices (${devicesDesc.size}): ${devicesDesc.joinToString(" | ").ifBlank { "none" }}")
    }

    fun getLogSizeBytes(context: Context): Long {
        flushPending()
        synchronized(writeLock) {
            val file = logFile(context)
            return if (file.exists()) file.length() else 0L
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }

    fun suggestedExportFileName(privacyMode: Boolean = false): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val suffix = if (privacyMode) "_anon" else ""
        return "bezeltv_helper_debug${suffix}_$stamp.txt"
    }

    private fun readExportContent(context: Context): String? {
        flushPending()
        val raw = synchronized(writeLock) {
            val src = logFile(context)
            if (!src.exists() || src.length() == 0L) return null
            runCatching { src.readText(Charsets.UTF_8) }.getOrNull()
        } ?: return null
        return if (isPrivacyMode(context)) HelperLogAnonymizer.anonymize(raw) else raw
    }

    fun getLogFileForShare(context: Context): File? {
        flushPending()
        synchronized(writeLock) {
            val src = logFile(context)
            if (!src.exists() || src.length() == 0L) return null
            if (!isPrivacyMode(context)) return src
        }
        val anonymized = readExportContent(context) ?: return null
        return synchronized(writeLock) {
            runCatching {
                val dest = anonShareFile(context)
                dest.writeText(anonymized, Charsets.UTF_8)
                dest
            }.getOrNull()
        }
    }

    fun writeToUri(context: Context, uri: Uri): Boolean {
        val content = readExportContent(context) ?: return false
        return runCatching {
            context.applicationContext.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun exportToExternalFile(
        context: Context,
        fileName: String = suggestedExportFileName(isPrivacyMode(context))
    ): String? {
        val content = readExportContent(context) ?: return null
        val baseDir = context.applicationContext.getExternalFilesDir(null) ?: return null
        return runCatching {
            val exportDir = File(baseDir, LOG_SUBDIR).apply { mkdirs() }
            val dest = File(exportDir, fileName)
            dest.writeText(content, Charsets.UTF_8)
            dest.absolutePath
        }.getOrNull()
    }

    fun clear(context: Context) {
        flushPending()
        synchronized(writeLock) {
            runCatching {
                logFile(context).delete()
                anonShareFile(context).delete()
            }
        }
    }

    internal fun resetCacheForTests() {
        cachedEnabled = null
        cachedPrivacyMode = null
    }

    internal fun appendLineBounded(file: File, line: String, maxBytes: Int = MAX_LOG_BYTES) {
        if (file.exists() && file.length() > maxBytes) {
            val tail = file.readText(Charsets.UTF_8).takeLast(maxBytes / 2)
            file.writeText("... [truncated older logs] ...\n$tail", Charsets.UTF_8)
        }
        file.appendText(line + "\n", Charsets.UTF_8)
    }

    private fun appendRawLine(context: Context, line: String) {
        runCatching {
            appendLineBounded(logFile(context), line)
        }
    }
}
