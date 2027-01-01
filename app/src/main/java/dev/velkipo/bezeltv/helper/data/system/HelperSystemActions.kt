package dev.velkipo.bezeltv.helper.data.system

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.tv.TvContract
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import dev.velkipo.bezeltv.helper.MainActivity
import dev.velkipo.bezeltv.helper.R
import dev.velkipo.bezeltv.helper.data.logging.ErrorCodes
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger
import dev.velkipo.bezeltv.helper.data.settings.HelperActionType
import dev.velkipo.bezeltv.helper.security.TrustedAppStatus
import dev.velkipo.bezeltv.helper.security.TrustedAppVerifier
import dev.velkipo.bezeltv.helper.service.BezelAccessibilityService

/**
 * Clean-room system queries and action dispatchers for BezelTV Helper.
 */
object HelperSystemActions {

    private const val ACTION_VIEW_TV_INPUTS = "com.android.tv.action.VIEW_INPUTS"
    private const val ACTION_BEZEL_OPEN_INPUTS = "dev.velkipo.bezeltv.action.OPEN_INPUTS"
    private const val ACTION_BEZEL_OPEN_LIBRARY = "dev.velkipo.bezeltv.action.OPEN_LIBRARY"
    private const val REQUEST_CODE_FIRE_HOME_ALARM = 7421
    private const val REQUEST_CODE_BRING_HELPER_ALARM = 7422

    fun serviceComponentName(context: Context): ComponentName =
        ComponentName(context.packageName, BezelAccessibilityService::class.java.name)

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        if (enabled.isBlank()) return false

        val component = serviceComponentName(context)
        val full = component.flattenToString()
        val short = component.flattenToShortString()
        return enabled.split(':').any { entry ->
            entry.equals(full, ignoreCase = true) || entry.equals(short, ignoreCase = true)
        }
    }

    fun hasWriteSecureSettings(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun isFireOsDevice(): Boolean =
        Build.MANUFACTURER.equals("Amazon", ignoreCase = true) ||
            Build.BRAND.equals("Amazon", ignoreCase = true)

    fun supportsRecents(): Boolean = !isFireOsDevice()

    fun hasSystemInputSwitcher(context: Context): Boolean =
        resolvesExportedActivity(context, Intent(ACTION_VIEW_TV_INPUTS))

    fun hasWifiSettings(context: Context): Boolean {
        if (resolvesExportedActivity(context, Intent(Settings.ACTION_WIFI_SETTINGS))) return true
        if (isFireOsDevice() && resolvesComponent(
                context,
                ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity")
            )
        ) {
            return true
        }
        return resolvesExportedActivity(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun hasSystemSettings(context: Context): Boolean {
        if (isFireOsDevice()) {
            val fireCandidates = listOf(
                ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity"),
                ComponentName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.device.DeviceActivity")
            )
            if (fireCandidates.any { resolvesComponent(context, it) }) return true
        }
        return resolvesExportedActivity(context, Intent(Settings.ACTION_SETTINGS))
    }

    private fun resolvesComponent(context: Context, component: ComponentName): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).setComponent(component)
        return resolvesExportedActivity(context, intent)
    }

    @Suppress("DEPRECATION")
    private fun resolvesExportedActivity(context: Context, intent: Intent): Boolean {
        val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return matches.any { info ->
            val activityInfo = info.activityInfo ?: return@any false
            activityInfo.exported &&
                activityInfo.permission == null &&
                activityInfo.packageName != "android"
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, intent)) return

        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!tryStartActivity(context, fallback)) {
            HelperDebugLogger.log(context, "System", "code=${ErrorCodes.SYSTEM_OPEN_FAILED} Failed to open Accessibility settings")
            Toast.makeText(
                context,
                ErrorCodes.formatWithCode(
                    context.getString(R.string.error_cannot_open, context.getString(R.string.section_service_title)),
                    ErrorCodes.SYSTEM_OPEN_FAILED
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openBezelTvAppInfo(context: Context) {
        val pkg = TrustedAppVerifier.resolveTargetPackage(context)
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", pkg, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(context, intent)) {
            HelperDebugLogger.log(context, "System", "code=${ErrorCodes.SYSTEM_OPEN_FAILED} Failed to open BezelTV app info")
            Toast.makeText(
                context,
                ErrorCodes.formatWithCode(
                    context.getString(R.string.error_cannot_open, context.getString(R.string.parent_app_name)),
                    ErrorCodes.SYSTEM_OPEN_FAILED
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openWebUrl(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, intent)
    }

    fun bringHelperToFront(context: Context): Boolean {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        val noAnim = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
        var alarmDispatched = false
        if (isFireOsDevice()) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            if (alarms != null) {
                runCatching {
                    val pi = PendingIntent.getActivity(
                        context,
                        REQUEST_CODE_BRING_HELPER_ALARM,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        noAnim
                    )
                    alarms.setExact(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime(), pi)
                    alarmDispatched = true
                }
            }
        }
        val directStarted = runCatching {
            context.startActivity(intent, noAnim)
            true
        }.getOrElse {
            tryStartActivity(context, intent)
        }
        val brought = directStarted || alarmDispatched
        HelperDebugLogger.log(
            context,
            "Launch",
            "bringHelperToFront direct=$directStarted alarm=$alarmDispatched -> $brought"
        )
        return brought
    }

    fun launchBezelTv(
        context: Context,
        customAction: String? = null,
        fastRedirect: Boolean = false
    ): Boolean {
        val trustStatus = TrustedAppVerifier.checkBezelTvStatus(context)
        if (trustStatus != TrustedAppStatus.VERIFIED) {
            val codePrefix = if (trustStatus == TrustedAppStatus.SIGNATURE_MISMATCH) {
                "code=${ErrorCodes.BEZELTV_SIGNATURE_MISMATCH} "
            } else {
                ""
            }
            HelperDebugLogger.log(
                context,
                "Launch",
                "${codePrefix}launchBezelTv blocked trust=$trustStatus action=$customAction"
            )
            return false
        }
        val pkg = TrustedAppVerifier.resolveTargetPackage(context)
        val intent = if (!customAction.isNullOrBlank()) {
            Intent(customAction).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        } else {
            context.packageManager.getLeanbackLaunchIntentForPackage(pkg)
                ?: context.packageManager.getLaunchIntentForPackage(pkg)
                ?: Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    setPackage(pkg)
                }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        if (fastRedirect) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }

        val noAnimOptions = if (fastRedirect) {
            ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
        } else {
            null
        }

        // On Fire OS 7 (Android 9), pressing Home triggers stopAppSwitches() which delays plain
        // startActivity calls from background services. Dispatching via AlarmManager (paired with
        // min_futurity=0 when ADB-granted) bypasses that delay while direct startActivity handles
        // Android 10+ devices immediately.
        var alarmDispatched = false
        if (fastRedirect && customAction == null && isFireOsDevice()) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            if (alarms != null) {
                runCatching {
                    val pi = PendingIntent.getActivity(
                        context,
                        REQUEST_CODE_FIRE_HOME_ALARM,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        noAnimOptions
                    )
                    alarms.setExact(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime(), pi)
                    alarmDispatched = true
                }
            }
        }

        val directStarted = if (noAnimOptions != null) {
            runCatching {
                context.startActivity(intent, noAnimOptions)
                true
            }.getOrElse { tryStartActivity(context, intent) }
        } else {
            tryStartActivity(context, intent)
        }
        if (directStarted || alarmDispatched) {
            HelperDebugLogger.log(
                context,
                "Launch",
                "launchBezelTv pkg=$pkg action=${customAction ?: "HOME"} fast=$fastRedirect direct=$directStarted alarm=$alarmDispatched -> true"
            )
            return true
        }

        val fallback = context.packageManager.getLeanbackLaunchIntentForPackage(pkg)
            ?: context.packageManager.getLaunchIntentForPackage(pkg)
        if (fallback == null) {
            HelperDebugLogger.log(
                context,
                "Launch",
                "launchBezelTv pkg=$pkg fallback missing -> false"
            )
            return false
        }
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (fastRedirect) fallback.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        val ok = tryStartActivity(context, fallback)
        HelperDebugLogger.log(
            context,
            "Launch",
            "launchBezelTv pkg=$pkg fallback action=${customAction ?: "HOME"} -> $ok"
        )
        return ok
    }

    fun executeAction(
        context: Context,
        action: HelperActionType,
        targetPackage: String? = null,
        targetActivity: String? = null,
        targetInputId: String? = null,
        fastRedirect: Boolean = false,
        performGlobalAction: (Int) -> Boolean
    ): Boolean {
        val result = when (action) {
            HelperActionType.IGNORE -> true
            HelperActionType.HOME -> {
                if (isFireOsDevice() && launchBezelTv(context, fastRedirect = fastRedirect)) true
                else performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
            HelperActionType.BACK -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            HelperActionType.RECENTS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            HelperActionType.MUTE -> toggleMute(context)
            HelperActionType.SETTINGS -> openSystemSettings(context)
            HelperActionType.WIFI -> openWifiSettings(context)
            HelperActionType.INPUTS -> {
                launchBezelTv(context, ACTION_BEZEL_OPEN_INPUTS, fastRedirect = fastRedirect) ||
                    tryStartActivity(
                        context,
                        Intent(ACTION_VIEW_TV_INPUTS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
            }
            HelperActionType.LIBRARY -> launchBezelTv(context, ACTION_BEZEL_OPEN_LIBRARY, fastRedirect = fastRedirect)
            HelperActionType.LAUNCH_APP -> launchAppTarget(context, targetPackage, targetActivity)
            HelperActionType.LAUNCH_TV_INPUT -> launchTvInputTarget(context, targetInputId)
        }
        HelperDebugLogger.log(
            context,
            "Action",
            "executeAction action=$action pkg=$targetPackage input=$targetInputId fast=$fastRedirect -> $result"
        )
        return result
    }

    private fun openWifiSettings(context: Context): Boolean {
        if (tryStartActivity(
                context,
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        ) {
            return true
        }
        if (isFireOsDevice()) {
            val fireNetwork = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, fireNetwork)) return true
        }
        return tryStartActivity(
            context,
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun toggleMute(context: Context): Boolean {
        val audio = context.getSystemService(AudioManager::class.java) ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0)
        } else {
            @Suppress("DEPRECATION")
            audio.setStreamMute(AudioManager.STREAM_MUSIC, true)
        }
        return true
    }

    private fun launchAppTarget(
        context: Context,
        packageName: String?,
        activityName: String?
    ): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (!activityName.isNullOrBlank()) {
            val explicit = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(packageName, activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (tryStartActivity(context, explicit)) return true
        }
        val leanback = context.packageManager.getLeanbackLaunchIntentForPackage(packageName)
        if (leanback != null && tryStartActivity(context, leanback)) return true
        val standard = context.packageManager.getLaunchIntentForPackage(packageName)
        if (standard != null && tryStartActivity(context, standard)) return true
        return false
    }

    private fun launchTvInputTarget(context: Context, inputId: String?): Boolean {
        if (!inputId.isNullOrBlank()) {
            val uri = runCatching { TvContract.buildChannelUriForPassthroughInput(inputId) }.getOrNull()
            if (uri != null) {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStartActivity(context, intent)) return true
            }
        }
        return tryStartActivity(
            context,
            Intent(ACTION_VIEW_TV_INPUTS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun openSystemSettings(context: Context): Boolean {
        if (isFireOsDevice()) {
            val fireCandidates = listOf(
                ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity"),
                ComponentName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.device.DeviceActivity")
            )
            for (cmp in fireCandidates) {
                val fireIntent = Intent(Intent.ACTION_MAIN).apply {
                    component = cmp
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStartActivity(context, fireIntent)) return true
            }
        }
        return tryStartActivity(
            context,
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
