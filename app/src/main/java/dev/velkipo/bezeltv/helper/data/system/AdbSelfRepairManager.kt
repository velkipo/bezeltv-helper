package dev.velkipo.bezeltv.helper.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Build
import android.provider.Settings
import dev.velkipo.bezeltv.helper.R
import dev.velkipo.bezeltv.helper.data.logging.ErrorCodes
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger

/**
 * Installed app entry used when assigning LAUNCH_APP targets in Helper rules.
 */
data class LaunchableAppTarget(
    val packageName: String,
    val activityName: String,
    val label: String
)

/**
 * Discovered TV input entry used when assigning LAUNCH_TV_INPUT targets in Helper rules.
 */
data class TvInputTarget(
    val id: String,
    val label: String
)

/**
 * Optional ADB-backed (`WRITE_SECURE_SETTINGS`) accessibility self-repair and
 * Fire OS compatibility utilities. Never requires root or network access.
 */
object AdbSelfRepairManager {

    /**
     * Pure string helper that ensures [componentFlattened] appears in colon-separated
     * `enabled_accessibility_services` without duplicates.
     */
    fun mergeAccessibilityServiceEntry(
        currentSetting: String?,
        componentFlattened: String,
        shortComponent: String
    ): String {
        val entries = currentSetting.orEmpty()
            .split(':')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val alreadyPresent = entries.any {
            it.equals(componentFlattened, ignoreCase = true) ||
                it.equals(shortComponent, ignoreCase = true)
        }
        return if (alreadyPresent) {
            entries.joinToString(":")
        } else {
            (entries + componentFlattened).joinToString(":")
        }
    }

    fun repairAccessibilityService(
        context: Context,
        logMissingPermission: Boolean = false
    ): Boolean {
        if (!HelperSystemActions.hasWriteSecureSettings(context)) {
            if (logMissingPermission) {
                HelperDebugLogger.log(
                    context,
                    "ADB",
                    "code=${ErrorCodes.ADB_REPAIR_FAILED} repairAccessibilityService missing WRITE_SECURE_SETTINGS"
                )
            }
            return false
        }
        val component = HelperSystemActions.serviceComponentName(context)
        val full = component.flattenToString()
        val short = component.flattenToShortString()
        return runCatching {
            val current = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            val merged = mergeAccessibilityServiceEntry(current, full, short)
            if (merged != current) {
                Settings.Secure.putString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    merged
                )
            }
            Settings.Secure.putInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            if (HelperSystemActions.isFireOsDevice()) {
                runCatching {
                    Settings.Global.putString(
                        context.contentResolver,
                        "alarm_manager_constants",
                        "min_futurity=0"
                    )
                }
            }
            HelperDebugLogger.log(context, "ADB", "repairAccessibilityService -> true (merged=${merged != current})")
            true
        }.getOrElse { err ->
            HelperDebugLogger.log(context, "ADB", "code=${ErrorCodes.ADB_REPAIR_FAILED} repairAccessibilityService failed", err)
            false
        }
    }

    /**
     * Applies optional Fire TV BLE power / HDMI-CEC standby sync when running on Fire OS
     * with `WRITE_SECURE_SETTINGS` granted.
     */
    fun syncBlePowerOnFireTv(context: Context, enabled: Boolean): Boolean {
        if (!HelperSystemActions.isFireOsDevice()) return false
        if (!HelperSystemActions.hasWriteSecureSettings(context)) return false
        return runCatching {
            Settings.Secure.putInt(
                context.contentResolver,
                "ble_power_sync_enabled",
                if (enabled) 1 else 0
            )
            HelperDebugLogger.log(context, "ADB", "syncBlePowerOnFireTv($enabled) -> true")
            true
        }.getOrElse { err ->
            HelperDebugLogger.log(context, "ADB", "syncBlePowerOnFireTv($enabled) failed", err)
            false
        }
    }

    fun loadLaunchableApps(context: Context): List<LaunchableAppTarget> {
        val pm = context.packageManager
        val collected = LinkedHashMap<String, LaunchableAppTarget>()
        val categories = listOf(
            Intent.CATEGORY_LEANBACK_LAUNCHER,
            Intent.CATEGORY_LAUNCHER
        )
        for (category in categories) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(category)
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || pkg in collected) continue
                val act = info.activityInfo.name ?: ""
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                collected[pkg] = LaunchableAppTarget(pkg, act, label)
            }
        }
        return collected.values.sortedBy { it.label.lowercase() }
    }

    fun loadTvInputs(context: Context): List<TvInputTarget> {
        val manager = context.getSystemService(TvInputManager::class.java) ?: return emptyList()
        return runCatching {
            val tunerLabel = context.getString(R.string.inputs_tuner_default_label)
            val analogTunerLabel = context.getString(R.string.input_hw_tuner_analog)
            val digitalTunerLabel = context.getString(R.string.input_hw_tuner_digital)
            val cableTunerLabel = context.getString(R.string.input_hw_tuner_cable)
            val satelliteTunerLabel = context.getString(R.string.input_hw_tuner_satellite)
            val compositeLabel = context.getString(R.string.input_hw_composite)
            val componentLabel = context.getString(R.string.input_hw_component)
            val scartLabel = context.getString(R.string.input_hw_scart)
            val audioAuxLabel = context.getString(R.string.input_hw_audio_aux)
            val otherInputLabel = context.getString(R.string.input_hw_other)
            val seenIds = HashSet<String>()
            val items = ArrayList<Pair<Int, TvInputTarget>>()

            for (info in manager.tvInputList) {
                val id = info.id?.takeIf { it.isNotBlank() } ?: continue
                if (!seenIds.add(id)) continue
                if (info.isHidden(context)) continue

                val appFlags = info.serviceInfo?.applicationInfo?.flags ?: 0
                val isSystemService =
                    (appFlags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
                val pkgName = info.serviceInfo?.packageName
                val hasLauncher = pkgName?.let { pkg ->
                    runCatching {
                        context.packageManager.getLeanbackLaunchIntentForPackage(pkg) != null ||
                            context.packageManager.getLaunchIntentForPackage(pkg) != null
                    }.getOrDefault(false)
                } == true

                if (!TvInputFilter.isPhysicalInput(
                        isPassthrough = info.isPassthroughInput,
                        isTunerType = info.type == TvInputInfo.TYPE_TUNER,
                        isSystemService = isSystemService,
                        hasLauncherActivity = hasLauncher,
                        inputId = id,
                        parentId = info.parentId
                    )
                ) {
                    continue
                }

                val customLabel = runCatching {
                    info.loadCustomLabel(context)?.toString()?.trim()
                }.getOrNull().takeUnless { it.isNullOrEmpty() }
                val label = customLabel ?: TvInputFilter.normalizeHardwareLabel(
                    rawLabel = runCatching { info.loadLabel(context).toString().trim() }.getOrNull(),
                    androidType = info.type,
                    tunerLabel = tunerLabel,
                    compositeLabel = compositeLabel,
                    componentLabel = componentLabel,
                    scartLabel = scartLabel,
                    fallbackId = id,
                    analogTunerLabel = analogTunerLabel,
                    digitalTunerLabel = digitalTunerLabel,
                    cableTunerLabel = cableTunerLabel,
                    satelliteTunerLabel = satelliteTunerLabel,
                    audioAuxLabel = audioAuxLabel,
                    otherInputLabel = otherInputLabel
                )
                val rank = if (info.type == TvInputInfo.TYPE_TUNER) 0 else 1
                items.add(rank to TvInputTarget(id = id, label = label))
            }

            items.sortedWith(compareBy<Pair<Int, TvInputTarget>> { it.first }.thenBy { it.second.label.lowercase() })
                .map { it.second }
        }.getOrDefault(emptyList())
    }
}

/**
 * Pure filtering and label normalization helpers matching BezelTV's physical TV input rules.
 */
internal object TvInputFilter {
    private val HARDWARE_INPUT_ID_REGEX = Regex(".*/HW\\d+$")
    private val HDMI_CEC_LOGICAL_ID_REGEX = Regex(".*/HDMI[0-9A-Fa-f]{4,}$")
    private val GENERIC_TUNER_LABELS = setOf(
        "tv", "tuner", "adtv", "live tv", "antenna", "antenna / tv", "air", "aerial",
        "broadcast tv", "terrestrial", "channels", "channel"
    )
    private val TUNER_ANALOG_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:atv|analog)\\s*\\)?|atv|analog(?:\\s+tv)?|cable\\s*\\(\\s*atv\\s*\\))$",
        RegexOption.IGNORE_CASE
    )
    private val TUNER_DIGITAL_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:dtv|digital|tdt|dvb-?t2?)\\s*\\)?|dtv|digital(?:\\s+tv)?|dvb-?t2?|tdt|atsc|isdb-?t?)$",
        RegexOption.IGNORE_CASE
    )
    private val TUNER_CABLE_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:c|cable|catv|dvb-?c)\\s*\\)?|cable(?:\\s+tv)?|catv|dvb-?c)$",
        RegexOption.IGNORE_CASE
    )
    private val TUNER_SATELLITE_REGEX = Regex(
        "^(?:tuner\\s*\\(?\\s*(?:s|sat|satellite|dvb-?s2?)\\s*\\)?|sat(?:ellite)?(?:\\s+tv)?|dvb-?s2?)$",
        RegexOption.IGNORE_CASE
    )
    private val PORT_COMPOSITE_REGEX = Regex("^(composite(?:\\s+video)?|av(?:\\s+in)?|cvbs|rca|video)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_COMPONENT_REGEX = Regex("^(component|ypbpr|ycbcr)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_SCART_REGEX = Regex("^(scart|euroconector|ext)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_SVIDEO_REGEX = Regex("^s[-\\s]?video\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_HDMI_REGEX = Regex("^hdmi\\s*([0-9]+)$", RegexOption.IGNORE_CASE)
    private val PORT_VGA_REGEX = Regex("^(?:vga|pc|d[-\\s]?sub|rgb)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_DVI_REGEX = Regex("^dvi\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_DP_REGEX = Regex("^(display\\s*port|dp)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)
    private val PORT_AUDIO_REGEX = Regex("^(audio(?:\\s+in)?|aux(?:iliary)?|line\\s+in)\\s*([0-9]*)$", RegexOption.IGNORE_CASE)

    fun isPhysicalInput(
        isPassthrough: Boolean,
        isTunerType: Boolean,
        isSystemService: Boolean = true,
        hasLauncherActivity: Boolean = false,
        inputId: String = "",
        parentId: String? = null
    ): Boolean {
        if (!parentId.isNullOrBlank()) return false
        if (inputId.isNotEmpty() && HDMI_CEC_LOGICAL_ID_REGEX.matches(inputId)) return false
        if (isPassthrough) return true
        return isTunerType &&
            isSystemService &&
            !hasLauncherActivity &&
            HARDWARE_INPUT_ID_REGEX.matches(inputId)
    }

    fun normalizeHardwareLabel(
        rawLabel: String?,
        androidType: Int,
        tunerLabel: String,
        compositeLabel: String,
        componentLabel: String,
        scartLabel: String,
        fallbackId: String,
        analogTunerLabel: String = tunerLabel,
        digitalTunerLabel: String = tunerLabel,
        cableTunerLabel: String = tunerLabel,
        satelliteTunerLabel: String = tunerLabel,
        audioAuxLabel: String = "Audio / AUX",
        otherInputLabel: String = fallbackId
    ): String {
        val cleaned = rawLabel?.trim().orEmpty()
        val lower = cleaned.lowercase()
        if (cleaned.isEmpty() ||
            lower.contains("droidlogic") ||
            lower.contains("tvinputservice") ||
            lower == "tvinput"
        ) {
            return when (androidType) {
                TvInputInfo.TYPE_TUNER -> tunerLabel
                TvInputInfo.TYPE_HDMI -> "HDMI"
                TvInputInfo.TYPE_COMPOSITE -> compositeLabel
                TvInputInfo.TYPE_COMPONENT -> componentLabel
                TvInputInfo.TYPE_SCART -> scartLabel
                TvInputInfo.TYPE_VGA -> "VGA"
                TvInputInfo.TYPE_DVI -> "DVI"
                TvInputInfo.TYPE_DISPLAY_PORT -> "DisplayPort"
                else -> otherInputLabel.ifEmpty { fallbackId }
            }
        }

        if (androidType == TvInputInfo.TYPE_TUNER) {
            when {
                TUNER_ANALOG_REGEX.matches(cleaned) -> return analogTunerLabel
                TUNER_DIGITAL_REGEX.matches(cleaned) -> return digitalTunerLabel
                TUNER_CABLE_REGEX.matches(cleaned) -> return cableTunerLabel
                TUNER_SATELLITE_REGEX.matches(cleaned) -> return satelliteTunerLabel
                lower in GENERIC_TUNER_LABELS -> return tunerLabel
            }
        }

        PORT_COMPOSITE_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$compositeLabel $num" else compositeLabel
        }
        PORT_COMPONENT_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$componentLabel $num" else componentLabel
        }
        PORT_SCART_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$scartLabel $num" else scartLabel
        }
        PORT_SVIDEO_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[1].trim()
            return if (num.isNotEmpty()) "S-Video $num" else "S-Video"
        }
        PORT_HDMI_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[1].trim()
            return "HDMI $num"
        }
        PORT_VGA_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[1].trim()
            return if (num.isNotEmpty()) "VGA $num" else "VGA"
        }
        PORT_DVI_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[1].trim()
            return if (num.isNotEmpty()) "DVI $num" else "DVI"
        }
        PORT_DP_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "DisplayPort $num" else "DisplayPort"
        }
        PORT_AUDIO_REGEX.matchEntire(cleaned)?.let { match ->
            val num = match.groupValues[2].trim()
            return if (num.isNotEmpty()) "$audioAuxLabel $num" else audioAuxLabel
        }
        if (lower == "other" || lower == "unknown") {
            return otherInputLabel.ifEmpty { cleaned }
        }
        return cleaned
    }
}
