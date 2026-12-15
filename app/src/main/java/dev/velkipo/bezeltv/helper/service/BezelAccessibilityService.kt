package dev.velkipo.bezeltv.helper.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.view.KeyEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityEvent
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger
import dev.velkipo.bezeltv.helper.data.settings.ButtonRemapPolicy
import dev.velkipo.bezeltv.helper.data.settings.ButtonRule
import dev.velkipo.bezeltv.helper.data.settings.HelperActionType
import dev.velkipo.bezeltv.helper.data.settings.HelperConfig
import dev.velkipo.bezeltv.helper.data.settings.HelperConfigRepository
import dev.velkipo.bezeltv.helper.data.settings.TriggerType
import dev.velkipo.bezeltv.helper.data.settings.WindowPolicyDecision
import dev.velkipo.bezeltv.helper.data.system.AdbSelfRepairManager
import dev.velkipo.bezeltv.helper.data.system.HelperSystemActions
import dev.velkipo.bezeltv.helper.security.TrustedAppVerifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean-room AccessibilityService handling physical remote remapping, Fire OS Home
 * veil/redirection, window-change rules, and optional wake-to-Home behavior.
 */
class BezelAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var configRepository: HelperConfigRepository
    private lateinit var veilOverlay: HomeVeilOverlay

    @Volatile
    private var currentConfig: HelperConfig = HelperConfig()

    private var activePressKeyCode: Int? = null
    private var longPressJob: Job? = null
    private var longPressFired: Boolean = false
    private var capturedDownKeyCode: Int? = null
    private var homeRedirectJob: Job? = null
    private var windowCaptureReturnJob: Job? = null
    private var lastRedirectWindowKey: String = ""
    private var lastRedirectWindowUptimeMs: Long = 0L
    private var lastHomeRedirectUptimeMs: Long = 0L

    private val wakeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_ON) {
                val repaired = AdbSelfRepairManager.repairAccessibilityService(applicationContext)
                HelperDebugLogger.log(
                    applicationContext,
                    "Power",
                    "ACTION_SCREEN_ON repaired=$repaired enabled=${currentConfig.enabled} powerOnHome=${currentConfig.powerOnHome}"
                )
                if (currentConfig.enabled && currentConfig.powerOnHome) {
                    HelperSystemActions.launchBezelTv(this@BezelAccessibilityService, fastRedirect = true)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (HelperDebugLogger.isEnabled(applicationContext)) {
            HelperDebugLogger.installCrashHandler(applicationContext)
            HelperDebugLogger.log(applicationContext, "Service", "onCreate")
        }
        configRepository = HelperConfigRepository(applicationContext)
        // TYPE_ACCESSIBILITY_OVERLAY requires the AccessibilityService context window token, not applicationContext.
        veilOverlay = HomeVeilOverlay(this)

        serviceScope.launch {
            configRepository.configFlow.collect { latest ->
                currentConfig = latest
                AdbSelfRepairManager.syncBlePowerOnFireTv(applicationContext, latest.blePowerSync)
            }
        }

        registerReceiver(wakeReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo?.apply {
            flags = flags or
                AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }
        veilOverlay.prime()
        HelperServiceState.setServiceRunning(true)
        val repaired = AdbSelfRepairManager.repairAccessibilityService(applicationContext)
        val bleSynced = AdbSelfRepairManager.syncBlePowerOnFireTv(applicationContext, currentConfig.blePowerSync)
        HelperDebugLogger.log(
            applicationContext,
            "Service",
            "onServiceConnected fireOs=${HelperSystemActions.isFireOsDevice()} adbRepair=$repaired bleSynced=$bleSynced enabled=${currentConfig.enabled}\n${HelperDebugLogger.describeInputEnvironment(applicationContext)}"
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()
        val cls = event.className?.toString()

        if (pkg == packageName) {
            cancelWindowCaptureReturn()
        }

        if (HelperServiceState.isWindowCaptureActive()) {
            HelperDebugLogger.log(applicationContext, "Capture", "Window candidate pkg=$pkg cls=$cls")
            handleWindowCapture(pkg, cls)
            return
        }

        val bezelPkg = TrustedAppVerifier.resolveTargetPackage(this)
        if (pkg == bezelPkg) {
            cancelFireOsRedirect()
            veilOverlay.hide()
            return
        }

        if (pkg.isNullOrBlank() || pkg in SYSTEM_OVERLAY_PACKAGES) {
            return
        }

        val decision = ButtonRemapPolicy.evaluateWindowChange(currentConfig, pkg, cls)
        if (decision != WindowPolicyDecision.None || HelperDebugLogger.isEnabled(applicationContext)) {
            HelperDebugLogger.log(
                applicationContext,
                "Window",
                "stateChanged pkg=$pkg cls=$cls -> ${decision::class.simpleName}"
            )
        }
        when (decision) {
            WindowPolicyDecision.None -> {
                // If user opened another real app or Amazon Settings, stop any in-flight Home redirect.
                if (pkg != packageName) {
                    cancelFireOsRedirect()
                    veilOverlay.hide()
                }
            }
            WindowPolicyDecision.FireOsHomeVeilAndRedirect -> {
                triggerFireOsHomeVeilAndRedirect()
            }
            WindowPolicyDecision.OpenBezelLibrary -> {
                val redirectKey = "__stock_apps|$pkg|$cls"
                val now = SystemClock.uptimeMillis()
                if (redirectKey == lastRedirectWindowKey && now - lastRedirectWindowUptimeMs < REDIRECT_COOLDOWN_MS) {
                    return
                }
                lastRedirectWindowKey = redirectKey
                lastRedirectWindowUptimeMs = now
                cancelFireOsRedirect()
                if (HelperSystemActions.isFireOsDevice()) {
                    veilOverlay.showBriefly(1100L)
                }
                HelperSystemActions.executeAction(
                    context = this,
                    action = HelperActionType.LIBRARY,
                    fastRedirect = true,
                    performGlobalAction = ::performGlobalAction
                )
            }
            is WindowPolicyDecision.RedirectRule -> {
                val rule = decision.rule
                val redirectKey = "${rule.id}|$pkg|$cls"
                val now = SystemClock.uptimeMillis()
                if (redirectKey == lastRedirectWindowKey && now - lastRedirectWindowUptimeMs < REDIRECT_COOLDOWN_MS) {
                    return
                }
                lastRedirectWindowKey = redirectKey
                lastRedirectWindowUptimeMs = now
                cancelFireOsRedirect()
                if (rule.action in VEILED_BEZEL_ACTIONS) {
                    veilOverlay.showBriefly(1200L)
                }
                HelperSystemActions.executeAction(
                    context = this,
                    action = rule.action,
                    targetPackage = rule.targetPackage,
                    targetActivity = rule.targetActivity,
                    targetInputId = rule.targetInputId,
                    fastRedirect = true,
                    performGlobalAction = ::performGlobalAction
                )
            }
        }
    }

    private fun handleWindowCapture(pkg: String?, cls: String?) {
        if (pkg.isNullOrBlank() ||
            pkg == packageName ||
            pkg in SYSTEM_OVERLAY_PACKAGES ||
            cls == VENEZIA_APP_LAUNCH_CLASS
        ) {
            return
        }
        HelperServiceState.completeWindowCapture(pkg, cls.orEmpty())
        cancelWindowCaptureReturn()
        windowCaptureReturnJob = serviceScope.launch {
            HelperSystemActions.bringHelperToFront(this@BezelAccessibilityService)
            listOf(260L, 460L, 700L).forEach { waitMs ->
                delay(waitMs)
                HelperSystemActions.bringHelperToFront(this@BezelAccessibilityService)
            }
        }
    }

    private fun cancelWindowCaptureReturn() {
        windowCaptureReturnJob?.cancel()
        windowCaptureReturnJob = null
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false

        if (HelperServiceState.isCaptureActive()) {
            return handleInteractiveCapture(event)
        }
        if (capturedDownKeyCode == event.keyCode && event.action == KeyEvent.ACTION_UP) {
            capturedDownKeyCode = null
            return true
        }

        val config = currentConfig
        if (!config.enabled) return false

        if (ButtonRemapPolicy.shouldPassthroughGamepad(event.source, config.gamepadPassthrough)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                HelperDebugLogger.log(applicationContext, "Key", "Gamepad passthrough key=${event.keyCode} source=0x${event.source.toString(16)}")
            }
            return false
        }

        if (ButtonRemapPolicy.shouldThrottleVolumeRepeat(
                keyCode = event.keyCode,
                repeatCount = event.repeatCount,
                preventVolumeDoubleStep = config.preventVolumeDoubleStep
            )
        ) {
            HelperDebugLogger.log(applicationContext, "Key", "Volume throttle repeat=${event.repeatCount} key=${event.keyCode}")
            return true
        }

        val (shortRule, longRule) = ButtonRemapPolicy.resolveButtonRules(
            config = config,
            keyCode = event.keyCode,
            scanCode = event.scanCode
        )

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            HelperDebugLogger.log(
                applicationContext,
                "Key",
                "key=${KeyEvent.keyCodeToString(event.keyCode)}(${event.keyCode}) scan=${event.scanCode} shortRule=${shortRule?.action} longRule=${longRule?.action}"
            )
        }

        if (shortRule == null && longRule == null) {
            // Fallback for Fire OS Home key presses when Amazon's launcher is already foreground
            // (or delays TYPE_WINDOW_STATE_CHANGED): let long-press open system menu, redirect short press.
            if (event.keyCode == KeyEvent.KEYCODE_HOME &&
                config.fireOsHomeOverride &&
                HelperSystemActions.isFireOsDevice()
            ) {
                handleFireOsHomeKey(event)
            }
            return false
        }

        return when (event.action) {
            KeyEvent.ACTION_DOWN -> handleMappedKeyDown(event, config.longPressTimeoutMs, longRule)
            KeyEvent.ACTION_UP -> handleMappedKeyUp(event, shortRule)
            else -> true
        }
    }

    private fun handleFireOsHomeKey(event: KeyEvent) {
        if (event.action != KeyEvent.ACTION_UP || event.isCanceled) return
        val pressDuration = event.eventTime - event.downTime
        val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong().coerceAtLeast(450L)
        HelperDebugLogger.log(
            applicationContext,
            "HomeKey",
            "KEYCODE_HOME up dur=${pressDuration}ms threshold=${longPressTimeout}ms canceled=${event.isCanceled}"
        )
        if (pressDuration >= longPressTimeout) return

        val keyUpWallMs = System.currentTimeMillis()
        veilOverlay.showBriefly(1400L)
        cancelFireOsRedirect()
        homeRedirectJob = serviceScope.launch {
            HelperSystemActions.launchBezelTv(this@BezelAccessibilityService, fastRedirect = true)
            repeat(2) {
                delay(380L)
                if (HelperServiceState.lastHomeFocusedMs() >= keyUpWallMs) {
                    veilOverlay.hide()
                    return@launch
                }
                HelperSystemActions.launchBezelTv(this@BezelAccessibilityService, fastRedirect = true)
            }
        }
    }

    private fun triggerFireOsHomeVeilAndRedirect() {
        val nowUptime = SystemClock.uptimeMillis()
        if (nowUptime - lastHomeRedirectUptimeMs < REDIRECT_COOLDOWN_MS && homeRedirectJob?.isActive == true) {
            HelperDebugLogger.log(applicationContext, "Redirect", "Fire OS Home redirect skipped (cooldown)")
            return
        }
        lastHomeRedirectUptimeMs = nowUptime
        val triggeredWallMs = System.currentTimeMillis()
        HelperDebugLogger.log(applicationContext, "Redirect", "Fire OS Home redirect triggered")
        veilOverlay.showBriefly(1600L)
        cancelFireOsRedirect()
        homeRedirectJob = serviceScope.launch {
            HelperSystemActions.launchBezelTv(this@BezelAccessibilityService, fastRedirect = true)
            repeat(2) {
                delay(380L)
                if (HelperServiceState.lastHomeFocusedMs() >= triggeredWallMs) {
                    veilOverlay.hide()
                    return@launch
                }
                HelperSystemActions.launchBezelTv(this@BezelAccessibilityService, fastRedirect = true)
            }
        }
    }

    private fun cancelFireOsRedirect() {
        homeRedirectJob?.cancel()
        homeRedirectJob = null
    }

    override fun onInterrupt() {
        HelperDebugLogger.log(applicationContext, "Service", "onInterrupt")
        cancelPendingPress()
        cancelFireOsRedirect()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        HelperDebugLogger.log(applicationContext, "Service", "onUnbind")
        HelperServiceState.setServiceRunning(false)
        cancelPendingPress()
        cancelFireOsRedirect()
        cancelWindowCaptureReturn()
        veilOverlay.dismiss()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        HelperServiceState.setServiceRunning(false)
        cancelPendingPress()
        cancelFireOsRedirect()
        cancelWindowCaptureReturn()
        veilOverlay.dismiss()
        runCatching { unregisterReceiver(wakeReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleInteractiveCapture(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            capturedDownKeyCode = event.keyCode
            HelperServiceState.completeCapture(
                keyCode = event.keyCode,
                scanCode = event.scanCode,
                keyName = KeyEvent.keyCodeToString(event.keyCode)
            )
        }
        return true
    }

    private fun handleMappedKeyDown(
        event: KeyEvent,
        longPressTimeoutMs: Long,
        longRule: ButtonRule?
    ): Boolean {
        if (event.repeatCount > 0) return true

        cancelPendingPress()
        activePressKeyCode = event.keyCode
        longPressFired = false

        if (longRule != null) {
            longPressJob = serviceScope.launch {
                val effectiveTimeout = longPressTimeoutMs.coerceIn(250L, 2000L)
                delay(effectiveTimeout)
                if (activePressKeyCode == event.keyCode) {
                    longPressFired = true
                    HelperDebugLogger.log(
                        applicationContext,
                        "Key",
                        "key=${KeyEvent.keyCodeToString(event.keyCode)} timer=${effectiveTimeout}ms -> LONG_RULE(${longRule.action})"
                    )
                    executeRule(longRule)
                }
            }
        }
        return true
    }

    private fun handleMappedKeyUp(event: KeyEvent, shortRule: ButtonRule?): Boolean {
        val pressDur = (event.eventTime - event.downTime).coerceAtLeast(0L)
        if (activePressKeyCode != event.keyCode) {
            HelperDebugLogger.log(
                applicationContext,
                "Key",
                "key=${KeyEvent.keyCodeToString(event.keyCode)} dur=${pressDur}ms staleKeyUp active=$activePressKeyCode"
            )
            return true
        }
        val alreadyFiredLong = longPressFired
        cancelPendingPress()
        HelperDebugLogger.log(
            applicationContext,
            "Key",
            "key=${KeyEvent.keyCodeToString(event.keyCode)} dur=${pressDur}ms firedLong=$alreadyFiredLong -> ${if (!alreadyFiredLong) shortRule?.action ?: "NONE" else "LONG_ALREADY_FIRED"}"
        )
        if (!alreadyFiredLong && shortRule != null) {
            executeRule(shortRule)
        }
        return true
    }

    private fun cancelPendingPress() {
        longPressJob?.cancel()
        longPressJob = null
        activePressKeyCode = null
        longPressFired = false
    }

    private fun executeRule(rule: ButtonRule) {
        if (rule.action in VEILED_BEZEL_ACTIONS) {
            veilOverlay.showBriefly(1100L)
        }
        HelperSystemActions.executeAction(
            context = this,
            action = rule.action,
            targetPackage = rule.targetPackage,
            targetActivity = rule.targetActivity,
            targetInputId = rule.targetInputId,
            fastRedirect = true,
            performGlobalAction = ::performGlobalAction
        )
    }

    private companion object {
        const val REDIRECT_COOLDOWN_MS = 900L
        const val VENEZIA_APP_LAUNCH_CLASS = "com.amazon.venezia.pdi.AppLaunchActivity"
        val SYSTEM_OVERLAY_PACKAGES = setOf("android", "com.android.systemui")
        val VEILED_BEZEL_ACTIONS = setOf(
            HelperActionType.HOME,
            HelperActionType.LIBRARY,
            HelperActionType.INPUTS
        )
    }
}
