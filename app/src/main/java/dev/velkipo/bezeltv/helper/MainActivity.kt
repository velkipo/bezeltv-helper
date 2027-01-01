package dev.velkipo.bezeltv.helper

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.AssetManager
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.velkipo.bezeltv.helper.data.locale.HelperLocaleManager
import dev.velkipo.bezeltv.helper.data.logging.ErrorCodes
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger
import dev.velkipo.bezeltv.helper.data.settings.HelperCompanionUpdatePolicy
import dev.velkipo.bezeltv.helper.data.settings.HelperConfig
import dev.velkipo.bezeltv.helper.data.settings.HelperConfigRepository
import dev.velkipo.bezeltv.helper.data.system.AdbSelfRepairManager
import dev.velkipo.bezeltv.helper.data.system.HelperSystemActions
import dev.velkipo.bezeltv.helper.data.system.LaunchableAppTarget
import dev.velkipo.bezeltv.helper.data.system.TvInputTarget
import dev.velkipo.bezeltv.helper.security.TrustedAppVerifier
import dev.velkipo.bezeltv.helper.service.HelperServiceState
import dev.velkipo.bezeltv.helper.ui.HelperHomeScreen
import dev.velkipo.bezeltv.helper.ui.theme.HelperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Companion TV configuration and diagnostic screen for BezelTV Helper.
 */
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(HelperLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (HelperDebugLogger.isEnabled(applicationContext)) {
            HelperDebugLogger.installCrashHandler(applicationContext)
            HelperDebugLogger.log(
                applicationContext,
                "Session",
                "onCreate action=${intent?.action}\n${HelperDebugLogger.describeInputEnvironment(applicationContext)}"
            )
        }

        val configRepository = HelperConfigRepository(applicationContext)
        val componentShort = HelperSystemActions.serviceComponentName(this).flattenToShortString()
        val adbGrantCmd = getString(R.string.adb_grant_command, packageName)
        val adbEnableCmd = getString(R.string.adb_enable_service_command, componentShort)

        setContent {
            val scope = rememberCoroutineScope()
            val config by configRepository.configFlow.collectAsState(initial = HelperConfig())
            val hiddenPackages by configRepository.hiddenPackagesFlow.collectAsState(initial = emptySet())
            val companionUpdatePayload by configRepository.companionUpdateInfoFlow.collectAsState(initial = null)
            val companionUpdateNotice = remember(companionUpdatePayload) {
                HelperCompanionUpdatePolicy.evaluate(
                    installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                    installedVersionName = BuildConfig.VERSION_NAME,
                    info = companionUpdatePayload
                )
            }
            val serviceRunning by HelperServiceState.serviceRunning.collectAsState()
            val capturing by HelperServiceState.capturing.collectAsState()
            val lastCapturedKey by HelperServiceState.lastCapturedKey.collectAsState()
            val lastCapturedWindow by HelperServiceState.lastCapturedWindow.collectAsState()

            var serviceSettingEnabled by remember {
                mutableStateOf(HelperSystemActions.isAccessibilityServiceEnabled(this))
            }
            var bezelTvStatus by remember {
                mutableStateOf(TrustedAppVerifier.checkBezelTvStatus(this))
            }
            var writeSecureGranted by remember {
                mutableStateOf(HelperSystemActions.hasWriteSecureSettings(this))
            }
            var launchableApps by remember {
                mutableStateOf(emptyList<LaunchableAppTarget>())
            }
            var tvInputs by remember {
                mutableStateOf(emptyList<TvInputTarget>())
            }
            val fireOsDetected = remember { HelperSystemActions.isFireOsDevice() }
            var currentLocaleTag by remember {
                mutableStateOf(HelperLocaleManager.getSavedLocaleTag(this))
            }
            var developerModeEnabled by remember {
                mutableStateOf(HelperDebugLogger.isEnabled(applicationContext))
            }
            var developerPrivacyMode by remember {
                mutableStateOf(HelperDebugLogger.isPrivacyMode(applicationContext))
            }
            var developerLogBytes by remember {
                mutableLongStateOf(HelperDebugLogger.getLogSizeBytes(applicationContext))
            }
            val localizedContext = remember(currentLocaleTag) {
                val configContext = HelperLocaleManager.createLocalizedContext(this@MainActivity, currentLocaleTag)
                object : ContextWrapper(this@MainActivity) {
                    override fun getResources(): Resources = configContext.resources
                    override fun getAssets(): AssetManager = configContext.assets
                }
            }

            fun refreshDeveloperLogState() {
                developerModeEnabled = HelperDebugLogger.isEnabled(applicationContext)
                developerPrivacyMode = HelperDebugLogger.isPrivacyMode(applicationContext)
                developerLogBytes = HelperDebugLogger.getLogSizeBytes(applicationContext)
            }

            fun buildHelperSnapshot(): String = buildString {
                val dm = resources.displayMetrics
                val alarmConsts = runCatching {
                    android.provider.Settings.Global.getString(contentResolver, "alarm_manager_constants")
                }.getOrNull()
                appendLine("FireOS=$fireOsDetected | Locale=${currentLocaleTag.ifBlank { "system" }} | Screen=${dm.widthPixels}x${dm.heightPixels}@${dm.densityDpi}dpi | ABIs=${android.os.Build.SUPPORTED_ABIS.joinToString(",")}")
                appendLine(HelperDebugLogger.describeInputEnvironment(this@MainActivity))
                val companionDiag = companionUpdateNotice?.let {
                    "installedCode=${it.installedVersionCode} knownCode=${it.knownVersionCode} minCode=${it.minCompatibleVersionCode} level=${it.level}"
                } ?: "up_to_date(installedCode=${BuildConfig.VERSION_CODE}, knownCode=${companionUpdatePayload?.knownHelperVersionCode ?: -1})"
                appendLine("Service: setting=$serviceSettingEnabled running=$serviceRunning writeSecure=$writeSecureGranted bezelTv=$bezelTvStatus alarmConsts=${alarmConsts ?: "none"}")
                appendLine("CompanionUpdate: $companionDiag")
                appendLine(
                    "Capabilities: inputSwitcher=${HelperSystemActions.hasSystemInputSwitcher(this@MainActivity)} " +
                        "recents=${HelperSystemActions.supportsRecents()} " +
                        "wifi=${HelperSystemActions.hasWifiSettings(this@MainActivity)} " +
                        "settings=${HelperSystemActions.hasSystemSettings(this@MainActivity)}"
                )
                appendLine("Config: enabled=${config.enabled} fireOsHome=${config.fireOsHomeOverride} appsLib=${config.appsButtonOpensLibrary} blePower=${config.blePowerSync} powerOnHome=${config.powerOnHome} volGuard=${config.preventVolumeDoubleStep} gamepad=${config.gamepadPassthrough} longPress=${config.longPressTimeoutMs}ms")
                appendLine("Targets: launchableApps=${launchableApps.size} hiddenPackages=${hiddenPackages.size} tvInputs=${tvInputs.size} (${tvInputs.joinToString(", ") { "${it.label}:${it.id}" }.ifBlank { "none" }})")
                appendLine("ButtonRules (${config.buttonRules.size}): ${config.buttonRules.joinToString("; ") { "key=${it.keyCode}/scan=${it.scanCode}/${it.trigger}->${it.action}(${it.targetPackage ?: it.targetInputId ?: ""})" }.ifBlank { "none" }}")
                append("WindowRules (${config.windowRedirects.size}): ${config.windowRedirects.joinToString("; ") { "${it.sourcePackage}(${it.sourceClassPattern})->${it.action}(${it.targetPackage ?: it.targetInputId ?: ""})" }.ifBlank { "none" }}")
            }

            val developerLogSaver = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/plain")
            ) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                val ok = HelperDebugLogger.writeToUri(applicationContext, uri)
                if (!ok) {
                    HelperDebugLogger.log(
                        applicationContext,
                        "Log",
                        "code=${ErrorCodes.LOG_EXPORT_FAILED} writeToUri failed"
                    )
                }
                val toastMessage = if (ok) {
                    localizedContext.getString(R.string.settings_developer_saved_ok)
                } else {
                    ErrorCodes.formatWithCode(
                        localizedContext.getString(R.string.settings_developer_saved_err),
                        ErrorCodes.LOG_EXPORT_FAILED
                    )
                }
                Toast.makeText(
                    localizedContext,
                    toastMessage,
                    Toast.LENGTH_LONG
                ).show()
            }

            androidx.compose.runtime.LaunchedEffect(serviceRunning) {
                serviceSettingEnabled = HelperSystemActions.isAccessibilityServiceEnabled(this@MainActivity)
                writeSecureGranted = HelperSystemActions.hasWriteSecureSettings(this@MainActivity)
            }

            androidx.compose.runtime.LaunchedEffect(bezelTvStatus) {
                if (bezelTvStatus == dev.velkipo.bezeltv.helper.security.TrustedAppStatus.SIGNATURE_MISMATCH) {
                    HelperDebugLogger.log(
                        applicationContext,
                        "Security",
                        "code=${ErrorCodes.BEZELTV_SIGNATURE_MISMATCH} BezelTV signature mismatch detected"
                    )
                }
            }

            androidx.compose.runtime.LaunchedEffect(Unit) {
                launchableApps = withContext(Dispatchers.IO) {
                    AdbSelfRepairManager.loadLaunchableApps(applicationContext)
                }
                tvInputs = withContext(Dispatchers.IO) {
                    AdbSelfRepairManager.loadTvInputs(applicationContext)
                }
            }

            androidx.compose.runtime.DisposableEffect(lifecycle) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        AdbSelfRepairManager.repairAccessibilityService(this@MainActivity)
                        serviceSettingEnabled = HelperSystemActions.isAccessibilityServiceEnabled(this@MainActivity)
                        bezelTvStatus = TrustedAppVerifier.checkBezelTvStatus(this@MainActivity)
                        writeSecureGranted = HelperSystemActions.hasWriteSecureSettings(this@MainActivity)
                        refreshDeveloperLogState()
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                HelperTheme {
                    HelperHomeScreen(
                        config = config,
                        serviceSettingEnabled = serviceSettingEnabled,
                        serviceRunning = serviceRunning,
                        bezelTvStatus = bezelTvStatus,
                        companionUpdateNotice = companionUpdateNotice,
                        writeSecureSettingsGranted = writeSecureGranted,
                        fireOsDetected = fireOsDetected,
                        capturing = capturing,
                        lastCapturedKey = lastCapturedKey,
                        lastCapturedWindow = lastCapturedWindow,
                        launchableApps = launchableApps,
                        hiddenPackages = hiddenPackages,
                        tvInputs = tvInputs,
                        currentLocaleTag = currentLocaleTag,
                        adbGrantCommand = adbGrantCmd,
                        adbEnableServiceCommand = adbEnableCmd,
                        onOpenAccessibilitySettings = {
                            HelperSystemActions.openAccessibilitySettings(this)
                        },
                        onOpenBezelTvAppInfo = {
                            HelperSystemActions.openBezelTvAppInfo(this)
                        },
                        onOpenWebsite = { url ->
                            if (!HelperSystemActions.openWebUrl(this, url)) {
                                HelperDebugLogger.log(
                                    applicationContext,
                                    "System",
                                    "code=${ErrorCodes.SYSTEM_OPEN_FAILED} Failed to open website URL"
                                )
                                Toast.makeText(
                                    localizedContext,
                                    ErrorCodes.formatWithCode(
                                        localizedContext.getString(
                                            R.string.error_cannot_open,
                                            localizedContext.getString(R.string.settings_website_label)
                                        ),
                                        ErrorCodes.SYSTEM_OPEN_FAILED
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onUpdateConfig = { updated ->
                            scope.launch { configRepository.saveConfig(updated) }
                        },
                        onStartKeyCapture = {
                            HelperServiceState.startCapture(includeWindow = false)
                        },
                        onStartUnifiedCapture = {
                            HelperServiceState.startCapture(includeWindow = true)
                        },
                        onCancelCapture = {
                            HelperServiceState.cancelCapture()
                        },
                        onRepairAdbNow = {
                            val ok = AdbSelfRepairManager.repairAccessibilityService(this, logMissingPermission = true)
                            serviceSettingEnabled = HelperSystemActions.isAccessibilityServiceEnabled(this)
                            val toastMessage = if (ok) {
                                localizedContext.getString(R.string.adb_repair_success)
                            } else {
                                ErrorCodes.formatWithCode(
                                    localizedContext.getString(R.string.adb_repair_failed),
                                    ErrorCodes.ADB_REPAIR_FAILED
                                )
                            }
                            Toast.makeText(
                                localizedContext,
                                toastMessage,
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onSelectLocale = { tag ->
                            if (tag != currentLocaleTag) {
                                HelperDebugLogger.log(
                                    applicationContext,
                                    "Locale",
                                    "Changed locale from '${currentLocaleTag.ifBlank { "system" }}' to '${tag.ifBlank { "system" }}'"
                                )
                                HelperLocaleManager.setLocaleTag(this, tag)
                                currentLocaleTag = HelperLocaleManager.getSavedLocaleTag(this)
                                refreshDeveloperLogState()
                            }
                        },
                        developerModeEnabled = developerModeEnabled,
                        developerPrivacyMode = developerPrivacyMode,
                        developerLogBytes = developerLogBytes,
                        onToggleDeveloperMode = { enabled ->
                            HelperDebugLogger.setEnabled(
                                context = applicationContext,
                                enabled = enabled,
                                snapshotHeader = if (enabled) buildHelperSnapshot() else ""
                            )
                            refreshDeveloperLogState()
                        },
                        onToggleDeveloperPrivacyMode = { enabled ->
                            HelperDebugLogger.setPrivacyMode(applicationContext, enabled)
                            refreshDeveloperLogState()
                        },
                        onSaveDeveloperLog = {
                            if (HelperDebugLogger.getLogFileForShare(applicationContext) == null) {
                                Toast.makeText(
                                    localizedContext,
                                    localizedContext.getString(R.string.settings_developer_empty),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                try {
                                    developerLogSaver.launch(
                                        HelperDebugLogger.suggestedExportFileName(developerPrivacyMode)
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    val exportedPath = HelperDebugLogger.exportToExternalFile(applicationContext)
                                    if (exportedPath == null) {
                                        HelperDebugLogger.log(
                                            applicationContext,
                                            "Log",
                                            "code=${ErrorCodes.LOG_EXPORT_FAILED} exportToExternalFile failed"
                                        )
                                    }
                                    Toast.makeText(
                                        localizedContext,
                                        if (exportedPath != null) {
                                            localizedContext.getString(R.string.settings_developer_saved_path, exportedPath)
                                        } else {
                                            ErrorCodes.formatWithCode(
                                                localizedContext.getString(R.string.settings_developer_saved_err),
                                                ErrorCodes.LOG_EXPORT_FAILED
                                            )
                                        },
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onShareDeveloperLog = {
                            val logFile = HelperDebugLogger.getLogFileForShare(applicationContext)
                            if (logFile == null) {
                                Toast.makeText(
                                    localizedContext,
                                    localizedContext.getString(R.string.settings_developer_empty),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val uri = FileProvider.getUriForFile(
                                    this@MainActivity,
                                    "${packageName}.fileprovider",
                                    logFile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                try {
                                    startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            localizedContext.getString(R.string.settings_developer_share_chooser)
                                        )
                                    )
                                } catch (err: Exception) {
                                    HelperDebugLogger.log(
                                        applicationContext,
                                        "Log",
                                        "code=${ErrorCodes.LOG_EXPORT_FAILED} Failed to launch share chooser",
                                        err
                                    )
                                    Toast.makeText(
                                        localizedContext,
                                        ErrorCodes.formatWithCode(
                                            localizedContext.getString(
                                                R.string.error_cannot_open,
                                                localizedContext.getString(R.string.settings_developer_share_btn)
                                            ),
                                            ErrorCodes.LOG_EXPORT_FAILED
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onResetConfig = {
                            scope.launch {
                                HelperDebugLogger.setEnabled(applicationContext, false)
                                HelperDebugLogger.setPrivacyMode(applicationContext, false)
                                refreshDeveloperLogState()
                                configRepository.resetToDefaults()
                                AdbSelfRepairManager.syncBlePowerOnFireTv(
                                    applicationContext,
                                    HelperConfig().blePowerSync
                                )
                                HelperServiceState.clearCaptures()
                                val resetLocale = if (currentLocaleTag.isNotEmpty()) {
                                    HelperLocaleManager.setLocaleTag(this@MainActivity, HelperLocaleManager.TAG_SYSTEM)
                                    val updatedTag = HelperLocaleManager.getSavedLocaleTag(this@MainActivity)
                                    currentLocaleTag = updatedTag
                                    HelperLocaleManager.createLocalizedContext(this@MainActivity, updatedTag)
                                } else {
                                    localizedContext
                                }
                                Toast.makeText(
                                    resetLocale,
                                    resetLocale.getString(R.string.settings_reset_done),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
            }
        }
    }
}
