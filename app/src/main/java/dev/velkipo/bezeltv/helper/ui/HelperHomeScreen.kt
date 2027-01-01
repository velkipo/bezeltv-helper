package dev.velkipo.bezeltv.helper.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import dev.velkipo.bezeltv.helper.data.logging.ErrorCodes
import dev.velkipo.bezeltv.helper.data.logging.HelperDebugLogger
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.velkipo.bezeltv.helper.BuildConfig
import dev.velkipo.bezeltv.helper.R
import dev.velkipo.bezeltv.helper.data.locale.HelperLocaleManager
import dev.velkipo.bezeltv.helper.data.settings.ButtonRule
import dev.velkipo.bezeltv.helper.data.settings.CompanionUpdateLevel
import dev.velkipo.bezeltv.helper.data.settings.CompanionUpdateNotice
import dev.velkipo.bezeltv.helper.data.settings.HelperActionType
import dev.velkipo.bezeltv.helper.data.settings.HelperConfig
import dev.velkipo.bezeltv.helper.data.settings.WindowRedirectRule
import dev.velkipo.bezeltv.helper.data.system.HelperSystemActions
import dev.velkipo.bezeltv.helper.data.system.LaunchableAppTarget
import dev.velkipo.bezeltv.helper.data.system.TvInputTarget
import dev.velkipo.bezeltv.helper.security.TrustedAppStatus
import dev.velkipo.bezeltv.helper.service.CapturedKeySnapshot
import dev.velkipo.bezeltv.helper.service.CapturedWindowSnapshot
import dev.velkipo.bezeltv.helper.ui.icons.HelperIcons
import dev.velkipo.bezeltv.helper.ui.theme.HelperColors
import dev.velkipo.bezeltv.helper.ui.theme.focusBlockedWhen
import dev.velkipo.bezeltv.helper.ui.theme.focusTrap

private enum class HelperNavTab {
    OVERVIEW,
    BEHAVIOR,
    RULES,
    SYSTEM
}

private enum class SegmentedPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM
}

private sealed interface HelperModal {
    data object None : HelperModal
    data class RuleWizard(
        val editingButton: ButtonRule? = null,
        val editingWindow: WindowRedirectRule? = null
    ) : HelperModal
    data object LanguagePicker : HelperModal
    data object WebsiteQr : HelperModal
    data object UpdateGuide : HelperModal
}

/**
 * TV-optimized Material 3 Expressive 2-pane dashboard for BezelTV Helper.
 */
@Composable
fun HelperHomeScreen(
    config: HelperConfig,
    serviceSettingEnabled: Boolean,
    serviceRunning: Boolean,
    bezelTvStatus: TrustedAppStatus,
    companionUpdateNotice: CompanionUpdateNotice? = null,
    writeSecureSettingsGranted: Boolean,
    fireOsDetected: Boolean,
    capturing: Boolean,
    lastCapturedKey: CapturedKeySnapshot?,
    lastCapturedWindow: CapturedWindowSnapshot?,
    launchableApps: List<LaunchableAppTarget>,
    tvInputs: List<TvInputTarget>,
    hiddenPackages: Set<String> = emptySet(),
    currentLocaleTag: String,
    adbGrantCommand: String,
    adbEnableServiceCommand: String,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBezelTvAppInfo: () -> Unit,
    onOpenWebsite: (String) -> Unit,
    onUpdateConfig: (HelperConfig) -> Unit,
    onStartKeyCapture: () -> Unit,
    onStartUnifiedCapture: () -> Unit,
    onCancelCapture: () -> Unit,
    onRepairAdbNow: () -> Unit,
    onSelectLocale: (String) -> Unit,
    developerModeEnabled: Boolean = false,
    developerPrivacyMode: Boolean = false,
    developerLogBytes: Long = 0L,
    onToggleDeveloperMode: (Boolean) -> Unit = {},
    onToggleDeveloperPrivacyMode: (Boolean) -> Unit = {},
    onSaveDeveloperLog: () -> Unit = {},
    onShareDeveloperLog: () -> Unit = {},
    onResetConfig: () -> Unit
) {
    val context = LocalContext.current
    val supportedLocaleTags = remember(context) { HelperLocaleManager.getSupportedLocaleTags(context) }
    val hasSystemInputSwitcher = remember(context) { HelperSystemActions.hasSystemInputSwitcher(context) }
    val supportsRecents = remember { HelperSystemActions.supportsRecents() }
    val supportsWifiSettings = remember(context) { HelperSystemActions.hasWifiSettings(context) }
    val supportsSystemSettings = remember(context) { HelperSystemActions.hasSystemSettings(context) }
    val bezelTvVerified = bezelTvStatus == TrustedAppStatus.VERIFIED
    val initialFocus = remember { FocusRequester() }
    val selectedRailFocus = remember { FocusRequester() }
    val rightPaneFocus = remember { FocusRequester() }
    val systemEntryFocus = remember { FocusRequester() }
    val testerButtonFocus = remember { FocusRequester() }
    val testerCaptureWaitAnchor = remember { FocusRequester() }

    var selectedTab by remember { mutableStateOf(HelperNavTab.OVERVIEW) }
    var activeModal by remember { mutableStateOf<HelperModal>(HelperModal.None) }
    var pendingFocusRightPane by remember { mutableStateOf(false) }
    var rightPaneHasFocus by remember { mutableStateOf(false) }
    var floatingMessage by remember { mutableStateOf<String?>(null) }

    val serviceReady = serviceSettingEnabled && serviceRunning
    val engineActive = serviceReady && config.enabled
    val overviewCaptureWaiting = capturing && activeModal == HelperModal.None

    LaunchedEffect(floatingMessage) {
        if (floatingMessage != null) {
            delay(2600L)
            floatingMessage = null
        }
    }

    val adbCopiedWithPrefixFeedback = stringResource(R.string.adb_copied_with_prefix)
    val adbCopiedWithoutPrefixFeedback = stringResource(R.string.adb_copied_without_prefix)
    fun copyAdbCommands(includeAdbShellPrefix: Boolean) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val rawLines = listOf(adbGrantCommand, adbEnableServiceCommand)
        val payload = if (includeAdbShellPrefix) {
            rawLines.joinToString("\n")
        } else {
            rawLines.joinToString("\n") { it.removePrefix("adb shell ") }
        }
        clipboard?.setPrimaryClip(ClipData.newPlainText("BezelTV Helper ADB", payload))
        HelperDebugLogger.log(
            context,
            "ADB",
            "Copied ADB commands (withPrefix=$includeAdbShellPrefix)"
        )
        floatingMessage = if (includeAdbShellPrefix) {
            adbCopiedWithPrefixFeedback
        } else {
            adbCopiedWithoutPrefixFeedback
        }
    }

    BackHandler(enabled = overviewCaptureWaiting) {
        onCancelCapture()
    }

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    LaunchedEffect(selectedTab, pendingFocusRightPane) {
        if (pendingFocusRightPane) {
            withFrameNanos { }
            if (selectedTab == HelperNavTab.SYSTEM) {
                runCatching { systemEntryFocus.requestFocus() }.onFailure {
                    runCatching { rightPaneFocus.requestFocus() }
                }
            } else {
                runCatching { rightPaneFocus.requestFocus() }
            }
            pendingFocusRightPane = false
        }
    }

    var wasOverviewCaptureWaiting by remember { mutableStateOf(false) }
    LaunchedEffect(overviewCaptureWaiting) {
        if (overviewCaptureWaiting) {
            wasOverviewCaptureWaiting = true
            withFrameNanos { }
            runCatching { testerCaptureWaitAnchor.requestFocus() }
        } else if (wasOverviewCaptureWaiting) {
            wasOverviewCaptureWaiting = false
            withFrameNanos { }
            runCatching { testerButtonFocus.requestFocus() }
        }
    }

    var wasModalOpen by remember { mutableStateOf(false) }
    LaunchedEffect(activeModal) {
        val isOpen = activeModal != HelperModal.None
        if (wasModalOpen && !isOpen) {
            withFrameNanos { }
            runCatching { rightPaneFocus.requestFocus() }
        }
        wasModalOpen = isOpen
    }

    LaunchedEffect(companionUpdateNotice) {
        if (companionUpdateNotice == null && activeModal == HelperModal.UpdateGuide) {
            activeModal = HelperModal.None
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .focusTrap()
            .background(HelperColors.SurfaceTheme)
    ) {
        val compactLayout = maxWidth < 760.dp || maxHeight < 480.dp
        val effectiveRailFocus = if (compactLayout) null else selectedRailFocus

        BackHandler(
            enabled = activeModal == HelperModal.None &&
                !overviewCaptureWaiting &&
                !compactLayout &&
                rightPaneHasFocus
        ) {
            runCatching { selectedRailFocus.requestFocus() }
        }

        @Composable
        fun railItems(compact: Boolean) {
            fun railModifier(tab: HelperNavTab, base: Modifier = Modifier): Modifier {
                return if (selectedTab == tab) base.focusRequester(selectedRailFocus) else base
            }
            ExpressiveRailItem(
                icon = HelperIcons.ShieldCheck,
                label = stringResource(R.string.nav_overview),
                selected = selectedTab == HelperNavTab.OVERVIEW,
                compact = compact,
                onFocused = { selectedTab = HelperNavTab.OVERVIEW },
                onEnterPane = {
                    selectedTab = HelperNavTab.OVERVIEW
                    pendingFocusRightPane = true
                },
                modifier = railModifier(HelperNavTab.OVERVIEW, Modifier.focusRequester(initialFocus))
            )
            ExpressiveRailItem(
                icon = HelperIcons.Sliders,
                label = stringResource(R.string.nav_behavior),
                selected = selectedTab == HelperNavTab.BEHAVIOR,
                compact = compact,
                onFocused = { selectedTab = HelperNavTab.BEHAVIOR },
                onEnterPane = {
                    selectedTab = HelperNavTab.BEHAVIOR
                    pendingFocusRightPane = true
                },
                modifier = railModifier(HelperNavTab.BEHAVIOR)
            )
            ExpressiveRailItem(
                icon = HelperIcons.Remote,
                label = stringResource(R.string.nav_rules),
                selected = selectedTab == HelperNavTab.RULES,
                compact = compact,
                onFocused = { selectedTab = HelperNavTab.RULES },
                onEnterPane = {
                    selectedTab = HelperNavTab.RULES
                    pendingFocusRightPane = true
                },
                modifier = railModifier(HelperNavTab.RULES)
            )
            ExpressiveRailItem(
                icon = HelperIcons.Terminal,
                label = stringResource(R.string.nav_system),
                selected = selectedTab == HelperNavTab.SYSTEM,
                compact = compact,
                onFocused = { selectedTab = HelperNavTab.SYSTEM },
                onEnterPane = {
                    selectedTab = HelperNavTab.SYSTEM
                    pendingFocusRightPane = true
                },
                modifier = railModifier(HelperNavTab.SYSTEM)
            )
        }

        @Composable
        fun rightPaneContent(paneModifier: Modifier) {
            key(selectedTab) {
                val rightPaneScroll = rememberScrollState()
                Column(
                    modifier = paneModifier
                        .onFocusChanged { rightPaneHasFocus = it.hasFocus }
                        .focusRequester(rightPaneFocus)
                        .focusGroup()
                        .verticalScroll(rightPaneScroll),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (selectedTab) {
                        HelperNavTab.OVERVIEW -> {
                            OverviewPane(
                                config = config,
                                serviceReady = serviceReady,
                                engineActive = engineActive,
                                fireOsDetected = fireOsDetected,
                                bezelTvStatus = bezelTvStatus,
                                companionUpdateNotice = companionUpdateNotice,
                                capturing = overviewCaptureWaiting,
                                lastCapturedKey = lastCapturedKey,
                                railFocus = effectiveRailFocus,
                                testerButtonFocus = testerButtonFocus,
                                testerCaptureWaitAnchor = testerCaptureWaitAnchor,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                onOpenBezelTvAppInfo = onOpenBezelTvAppInfo,
                                onOpenUpdateGuide = { activeModal = HelperModal.UpdateGuide },
                                onStartCapture = onStartKeyCapture,
                                onCancelCapture = onCancelCapture
                            )
                        }

                        HelperNavTab.BEHAVIOR -> {
                            BehaviorPane(
                                config = config,
                                serviceReady = serviceReady,
                                engineActive = engineActive,
                                fireOsDetected = fireOsDetected,
                                writeSecureSettingsGranted = writeSecureSettingsGranted,
                                bezelTvVerified = bezelTvVerified,
                                railFocus = effectiveRailFocus,
                                onUpdateConfig = onUpdateConfig
                            )
                        }

                        HelperNavTab.RULES -> {
                            RulesPane(
                                config = config,
                                serviceReady = serviceReady,
                                engineActive = engineActive,
                                tvInputs = tvInputs,
                                railFocus = effectiveRailFocus,
                                onAddRule = { activeModal = HelperModal.RuleWizard() },
                                onEditButtonRule = { rule ->
                                    activeModal = HelperModal.RuleWizard(editingButton = rule)
                                },
                                onEditWindowRule = { rule ->
                                    activeModal = HelperModal.RuleWizard(editingWindow = rule)
                                },
                                onRemoveButtonRule = { id ->
                                    onUpdateConfig(
                                        config.copy(buttonRules = config.buttonRules.filterNot { it.id == id })
                                    )
                                },
                                onRemoveWindowRule = { id ->
                                    onUpdateConfig(
                                        config.copy(windowRedirects = config.windowRedirects.filterNot { it.id == id })
                                    )
                                }
                            )
                        }

                        HelperNavTab.SYSTEM -> {
                            SystemPane(
                                fireOsDetected = fireOsDetected,
                                writeSecureSettingsGranted = writeSecureSettingsGranted,
                                adbGrantCommand = adbGrantCommand,
                                adbEnableServiceCommand = adbEnableServiceCommand,
                                currentLocaleTag = currentLocaleTag,
                                developerModeEnabled = developerModeEnabled,
                                developerPrivacyMode = developerPrivacyMode,
                                developerLogBytes = developerLogBytes,
                                rightPaneScroll = rightPaneScroll,
                                systemEntryFocus = systemEntryFocus,
                                railFocus = effectiveRailFocus,
                                onCopyAdbWithPrefix = { copyAdbCommands(includeAdbShellPrefix = true) },
                                onCopyAdbWithoutPrefix = { copyAdbCommands(includeAdbShellPrefix = false) },
                                onRepairAdbNow = onRepairAdbNow,
                                onOpenLanguagePicker = { activeModal = HelperModal.LanguagePicker },
                                onOpenWebsiteQr = { activeModal = HelperModal.WebsiteQr },
                                onToggleDeveloperMode = onToggleDeveloperMode,
                                onToggleDeveloperPrivacyMode = onToggleDeveloperPrivacyMode,
                                onSaveDeveloperLog = onSaveDeveloperLog,
                                onShareDeveloperLog = onShareDeveloperLog,
                                onResetConfig = onResetConfig
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(
                    horizontal = if (compactLayout) 16.dp else 40.dp,
                    vertical = if (compactLayout) 16.dp else 28.dp
                )
        ) {
            if (compactLayout) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusBlockedWhen(activeModal != HelperModal.None),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusBlockedWhen(overviewCaptureWaiting)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (engineActive) HelperColors.HeroActiveContainer else HelperColors.SurfaceContainerLow)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (engineActive) HelperColors.UiOnAccentContainer else HelperColors.UiTextPrimary
                        )
                        Text(
                            text = stringResource(
                                if (engineActive) R.string.status_service_active else R.string.status_service_inactive
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (engineActive) HelperColors.UiStatusOk else HelperColors.UiTextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusBlockedWhen(overviewCaptureWaiting)
                            .horizontalScroll(rememberScrollState())
                            .focusRestorer()
                            .focusGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        railItems(compact = true)
                    }

                    rightPaneContent(
                        paneModifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusBlockedWhen(activeModal != HelperModal.None),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left Expressive Navigation Rail
                    Column(
                        modifier = Modifier
                            .width(330.dp)
                            .fillMaxHeight()
                            .focusBlockedWhen(overviewCaptureWaiting)
                            .clip(RoundedCornerShape(28.dp))
                            .background(HelperColors.SurfaceContainerLow)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HeroRailCard(
                            engineActive = engineActive,
                            serviceReady = serviceReady,
                            bezelTvStatus = bezelTvStatus,
                            writeSecureSettingsGranted = writeSecureSettingsGranted,
                            fireOsDetected = fireOsDetected
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .focusRestorer()
                                .focusGroup(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            railItems(compact = false)
                        }

                        Text(
                            text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = HelperColors.UiTextMuted,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }

                    // Right Expressive Content Pane
                    rightPaneContent(
                        paneModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        when (val modal = activeModal) {
            is HelperModal.RuleWizard -> {
                val visibleWizardApps = remember(launchableApps, hiddenPackages) {
                    launchableApps.filter { it.packageName !in hiddenPackages }
                }
                UnifiedRuleWizardDialog(
                    editingButtonRule = modal.editingButton,
                    editingWindowRule = modal.editingWindow,
                    serviceReady = serviceReady,
                    fireOsDetected = fireOsDetected,
                    bezelTvVerified = bezelTvVerified,
                    hasSystemInputSwitcher = hasSystemInputSwitcher,
                    supportsRecents = supportsRecents,
                    supportsWifiSettings = supportsWifiSettings,
                    supportsSystemSettings = supportsSystemSettings,
                    capturing = capturing,
                    lastCapturedKey = lastCapturedKey,
                    lastCapturedWindow = lastCapturedWindow,
                    launchableApps = visibleWizardApps,
                    tvInputs = tvInputs,
                    onStartUnifiedCapture = onStartUnifiedCapture,
                    onCancelCapture = onCancelCapture,
                    onSaveButtonRule = { savedRule ->
                        val updated = if (modal.editingButton != null) {
                            config.buttonRules.map { if (it.id == savedRule.id) savedRule else it }
                        } else {
                            config.buttonRules + savedRule
                        }
                        onUpdateConfig(config.copy(buttonRules = updated))
                        activeModal = HelperModal.None
                    },
                    onSaveWindowRule = { savedRule ->
                        val updated = if (modal.editingWindow != null) {
                            config.windowRedirects.map { if (it.id == savedRule.id) savedRule else it }
                        } else {
                            config.windowRedirects.filterNot { it.id == savedRule.id } + savedRule
                        }
                        onUpdateConfig(config.copy(windowRedirects = updated))
                        activeModal = HelperModal.None
                    },
                    onDismiss = {
                        if (capturing) onCancelCapture()
                        activeModal = HelperModal.None
                    }
                )
            }

            HelperModal.LanguagePicker -> {
                HelperLanguagePickerDrawer(
                    currentLocaleTag = currentLocaleTag,
                    supportedTags = supportedLocaleTags,
                    onSelectLocale = onSelectLocale,
                    onDismiss = { activeModal = HelperModal.None }
                )
            }

            HelperModal.WebsiteQr -> {
                val websiteUrl = stringResource(R.string.url_app_website)
                HelperWebsiteQrDrawer(
                    url = websiteUrl,
                    onOpenInBrowser = { onOpenWebsite(websiteUrl) },
                    onDismiss = { activeModal = HelperModal.None }
                )
            }

            HelperModal.UpdateGuide -> {
                val helperUrl = stringResource(R.string.url_helper_website)
                HelperUpdateGuideDrawer(
                    url = helperUrl,
                    installedVersionName = companionUpdateNotice?.installedVersionName ?: BuildConfig.VERSION_NAME,
                    availableVersionName = companionUpdateNotice?.knownVersionName ?: BuildConfig.VERSION_NAME,
                    onOpenInBrowser = { onOpenWebsite(helperUrl) },
                    onDismiss = { activeModal = HelperModal.None }
                )
            }

            HelperModal.None -> Unit
        }

        AnimatedVisibility(
            visible = floatingMessage != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 24.dp)
        ) {
            floatingMessage?.let { text ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = HelperColors.UiSurfaceElevated,
                    border = BorderStroke(1.5.dp, HelperColors.UiAccentFocusRing)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = HelperIcons.ShieldCheck,
                            contentDescription = null,
                            tint = HelperColors.UiStatusOk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleSmall,
                            color = HelperColors.UiTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroRailCard(
    engineActive: Boolean,
    serviceReady: Boolean,
    bezelTvStatus: TrustedAppStatus,
    writeSecureSettingsGranted: Boolean,
    fireOsDetected: Boolean
) {
    val bgColor by animateColorAsState(
        targetValue = if (engineActive) HelperColors.HeroActiveContainer else HelperColors.SurfaceContainerHigh,
        label = "heroBg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (engineActive) HelperColors.UiAccentMuted.copy(alpha = 0.28f)
                        else HelperColors.UiSurfaceCard
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = HelperIcons.ShieldCheck,
                    contentDescription = null,
                    tint = if (engineActive) HelperColors.UiAccent else HelperColors.UiTextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (engineActive) HelperColors.UiOnAccentContainer else HelperColors.UiTextPrimary
                )
                Text(
                    text = stringResource(
                        if (engineActive) R.string.status_service_active else R.string.status_service_inactive
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (engineActive) HelperColors.UiStatusOk else HelperColors.UiTextSecondary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactStatusDot(
                label = stringResource(
                    if (serviceReady) R.string.status_accessibility_active else R.string.status_accessibility_inactive
                ),
                active = serviceReady
            )
            CompactStatusDot(
                label = when (bezelTvStatus) {
                    TrustedAppStatus.VERIFIED -> stringResource(R.string.status_bezeltv_verified)
                    TrustedAppStatus.NOT_INSTALLED -> stringResource(R.string.status_bezeltv_missing)
                    TrustedAppStatus.SIGNATURE_MISMATCH -> stringResource(R.string.status_bezeltv_untrusted)
                },
                active = bezelTvStatus == TrustedAppStatus.VERIFIED
            )
            CompactStatusDot(
                label = stringResource(
                    if (writeSecureSettingsGranted) R.string.status_adb_granted else R.string.status_adb_not_granted
                ),
                active = writeSecureSettingsGranted
            )
            CompactStatusDot(
                label = stringResource(
                    if (fireOsDetected) R.string.status_fire_os_detected else R.string.status_android_tv
                ),
                active = true
            )
        }
    }
}

@Composable
private fun CompactStatusDot(label: String, active: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) HelperColors.UiStatusOk else HelperColors.UiTextMuted)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = HelperColors.UiTextSecondary
        )
    }
}

@Composable
private fun ExpressiveRailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onFocused: () -> Unit,
    onEnterPane: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "railScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            focused -> HelperColors.UiSurfaceElevated
            selected -> HelperColors.UiAccentContainer
            else -> if (compact) HelperColors.SurfaceContainerLow else Color.Transparent
        },
        label = "railBg"
    )

    Surface(
        onClick = onEnterPane,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (focused) BorderStroke(2.dp, HelperColors.UiAccentFocusRing) else null,
        modifier = modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .scale(scale)
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .onPreviewKeyEvent { keyEvent ->
                if (!compact &&
                    keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                ) {
                    onEnterPane()
                    true
                } else {
                    false
                }
            }
    ) {
        Row(
            modifier = Modifier
                .then(if (compact) Modifier else Modifier.fillMaxWidth())
                .padding(
                    horizontal = if (compact) 14.dp else 16.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    focused -> HelperColors.UiAccentFocusRing
                    selected -> HelperColors.UiAccent
                    else -> HelperColors.UiTextSecondary
                },
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    focused -> HelperColors.UiTextPrimary
                    selected -> HelperColors.UiOnAccentContainer
                    else -> HelperColors.UiTextSecondary
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewPane(
    config: HelperConfig,
    serviceReady: Boolean,
    engineActive: Boolean,
    fireOsDetected: Boolean,
    bezelTvStatus: TrustedAppStatus,
    companionUpdateNotice: CompanionUpdateNotice?,
    capturing: Boolean,
    lastCapturedKey: CapturedKeySnapshot?,
    railFocus: FocusRequester?,
    testerButtonFocus: FocusRequester,
    testerCaptureWaitAnchor: FocusRequester,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBezelTvAppInfo: () -> Unit,
    onOpenUpdateGuide: () -> Unit,
    onStartCapture: () -> Unit,
    onCancelCapture: () -> Unit
) {
    if (bezelTvStatus == TrustedAppStatus.SIGNATURE_MISMATCH) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF24171A),
            border = BorderStroke(1.5.dp, HelperColors.UiStatusError),
            modifier = Modifier.focusBlockedWhen(capturing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HelperColors.UiStatusError.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HelperIcons.Warning,
                            contentDescription = null,
                            tint = HelperColors.UiStatusError,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.warning_mismatch_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = HelperColors.UiTextPrimary
                    )
                }
                Text(
                    text = ErrorCodes.formatWithCode(
                        stringResource(R.string.warning_mismatch_body),
                        ErrorCodes.BEZELTV_SIGNATURE_MISMATCH
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HelperColors.UiTextPrimary
                )
                Text(
                    text = stringResource(
                        R.string.warning_official_source,
                        stringResource(R.string.url_app_website)
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = HelperColors.UiAccent
                )
                Text(
                    text = stringResource(
                        R.string.warning_expected_sha,
                        "94:46:5B:7D:90:CA:E1:D4:5B:BB:FF:F8:59:0C:56:E6:BF:BE:73:5E:87:CB:EA:EA:A8:A5:5C:6C:6F:21:B0:8C"
                    ),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium,
                    color = HelperColors.UiTextSecondary
                )
                Text(
                    text = stringResource(
                        R.string.warning_expected_sha_amazon,
                        "D9:BF:C3:F3:62:8C:1B:6C:25:BE:26:B6:C4:ED:CD:4D:3E:35:05:60:F3:AF:4A:FD:D6:68:6D:0A:A6:F5:34:08"
                    ),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium,
                    color = HelperColors.UiTextSecondary
                )
                ExpressivePillButton(
                    label = stringResource(R.string.action_open_bezeltv_info),
                    primary = false,
                    modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
                    onClick = onOpenBezelTvAppInfo
                )
            }
        }
    } else if (bezelTvStatus == TrustedAppStatus.NOT_INSTALLED) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = HelperColors.UiSurfaceCard,
            modifier = Modifier.focusBlockedWhen(capturing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.info_missing_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = HelperColors.UiTextPrimary
                )
                Text(
                    text = stringResource(
                        R.string.info_missing_body,
                        stringResource(R.string.url_app_website)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HelperColors.UiTextSecondary
                )
            }
        }
    } else if (bezelTvStatus == TrustedAppStatus.VERIFIED && companionUpdateNotice != null) {
        val isRequired = companionUpdateNotice.level == CompanionUpdateLevel.INCOMPATIBLE
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = HelperColors.UiSurfaceCard,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isRequired) {
                    HelperColors.UiStatusWarn.copy(alpha = 0.85f)
                } else {
                    HelperColors.UiAccentMuted
                }
            ),
            modifier = Modifier.focusBlockedWhen(capturing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isRequired) {
                                    HelperColors.UiStatusWarn.copy(alpha = 0.18f)
                                } else {
                                    HelperColors.UiAccentContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRequired) HelperIcons.Warning else HelperIcons.Globe,
                            contentDescription = null,
                            tint = if (isRequired) HelperColors.UiStatusWarn else HelperColors.UiAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            if (isRequired) {
                                R.string.update_notice_title_required
                            } else {
                                R.string.update_notice_title_available
                            }
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = HelperColors.UiTextPrimary
                    )
                }
                Text(
                    text = if (isRequired) {
                        stringResource(
                            R.string.update_notice_body_required,
                            companionUpdateNotice.installedVersionName,
                            companionUpdateNotice.bezelVersionName,
                            companionUpdateNotice.knownVersionName
                        )
                    } else {
                        stringResource(
                            R.string.update_notice_body_available,
                            companionUpdateNotice.installedVersionName,
                            companionUpdateNotice.knownVersionName
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = HelperColors.UiTextSecondary
                )
                ExpressivePillButton(
                    label = stringResource(R.string.action_how_to_update),
                    primary = true,
                    modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
                    onClick = onOpenUpdateGuide
                )
            }
        }
    }

    // Expressive Hero Service Card
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (engineActive) HelperColors.UiAccentContainer else HelperColors.UiSurfaceElevated,
        modifier = Modifier.focusBlockedWhen(capturing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(HelperColors.UiAccentMuted.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HelperIcons.ShieldCheck,
                        contentDescription = null,
                        tint = HelperColors.UiAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.section_service_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (engineActive) HelperColors.UiOnAccentContainer else HelperColors.UiTextPrimary
                    )
                    Text(
                        text = stringResource(
                            if (fireOsDetected) R.string.section_service_summary_fireos
                            else R.string.section_service_summary
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HelperColors.UiTextSecondary
                    )
                }
            }
            if (!fireOsDetected) {
                ExpressivePillButton(
                    label = stringResource(R.string.action_open_accessibility_settings),
                    primary = true,
                    enabled = true,
                    modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
                    onClick = onOpenAccessibilitySettings
                )
            }
        }
    }

    // Expressive Live Tester Card
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = HelperColors.SurfaceContainer
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Silent focus anchor when waiting for remote input so nothing visually steals focus
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .focusRequester(testerCaptureWaitAnchor)
                    .focusable(enabled = capturing)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        itemVerticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.section_capture_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = HelperColors.TextPrimary
                        )
                        if (!serviceReady) {
                            StatusBadgePill(text = stringResource(R.string.badge_requires_accessibility))
                        }
                    }
                    Text(
                        text = stringResource(R.string.section_capture_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HelperColors.TextSecondary
                    )
                    val statusLine = when {
                        capturing -> stringResource(R.string.capture_waiting)
                        lastCapturedKey != null -> stringResource(
                            R.string.capture_last_result,
                            lastCapturedKey.keyCode,
                            lastCapturedKey.scanCode,
                            lastCapturedKey.keyName
                        )
                        else -> stringResource(R.string.capture_none_yet)
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (capturing) HelperColors.UiAccentFocusRing else HelperColors.UiTextPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.rules_count_summary,
                            config.buttonRules.size,
                            config.windowRedirects.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = HelperColors.UiTextSecondary
                    )
                }
                Spacer(Modifier.width(20.dp))
                // Keep a single stable button composable so toggling capture never drops focus out of the card
                var testerFocused by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = if (capturing) onCancelCapture else onStartCapture,
                    enabled = serviceReady,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        width = if (testerFocused && !capturing) 2.dp else 1.dp,
                        color = when {
                            capturing -> HelperColors.UiAccent
                            testerFocused -> HelperColors.UiAccentFocusRing
                            else -> HelperColors.UiBorderSubtle
                        }
                    ),
                    modifier = Modifier
                        .focusBlockedWhen(capturing)
                        .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
                        .focusRequester(testerButtonFocus)
                        .alpha(if (serviceReady) 1f else 0.42f)
                        .onFocusChanged { testerFocused = it.isFocused }
                ) {
                    Text(
                        text = stringResource(
                            if (capturing) R.string.action_cancel_capture else R.string.action_start_capture
                        ),
                        color = when {
                            capturing -> HelperColors.UiAccentFocusRing
                            testerFocused -> HelperColors.UiAccentFocusRing
                            else -> HelperColors.UiTextPrimary
                        }
                    )
                }
            }
        }
    }
}

private data class BehaviorToggleItem(
    val icon: ImageVector,
    val titleRes: Int,
    val subtitleRes: Int,
    val checked: Boolean,
    val onToggle: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BehaviorPane(
    config: HelperConfig,
    serviceReady: Boolean,
    engineActive: Boolean,
    fireOsDetected: Boolean,
    writeSecureSettingsGranted: Boolean,
    bezelTvVerified: Boolean,
    railFocus: FocusRequester?,
    onUpdateConfig: (HelperConfig) -> Unit
) {
    Text(
        text = stringResource(R.string.section_behavior_title),
        style = MaterialTheme.typography.headlineSmall,
        color = HelperColors.TextPrimary
    )

    val engineLockBadge = when {
        !serviceReady -> stringResource(R.string.badge_requires_accessibility)
        !config.enabled -> stringResource(R.string.badge_requires_engine)
        else -> null
    }

    // Master switch stands apart cleanly as its own top card controlling everything below it.
    SegmentedToggleRow(
        icon = HelperIcons.ShieldCheck,
        title = stringResource(R.string.toggle_master_label),
        subtitle = stringResource(R.string.toggle_master_desc),
        checked = config.enabled,
        enabled = serviceReady,
        badgeText = if (!serviceReady) stringResource(R.string.badge_requires_accessibility) else null,
        position = SegmentedPosition.SINGLE,
        railFocus = railFocus,
        onToggle = { onUpdateConfig(config.copy(enabled = !config.enabled)) }
    )

    if (!engineActive) {
        EngineLockedNoticeCard(
            serviceReady = serviceReady,
            inBehaviorPane = true
        )
    }

    val visibleToggles = buildList {
        if (fireOsDetected) {
            add(
                BehaviorToggleItem(
                    icon = HelperIcons.Flame,
                    titleRes = R.string.toggle_fire_os_label,
                    subtitleRes = R.string.toggle_fire_os_desc,
                    checked = config.fireOsHomeOverride,
                    onToggle = {
                        onUpdateConfig(config.copy(fireOsHomeOverride = !config.fireOsHomeOverride))
                    }
                )
            )
        }
        if (bezelTvVerified) {
            add(
                BehaviorToggleItem(
                    icon = HelperIcons.Remote,
                    titleRes = R.string.toggle_apps_library_label,
                    subtitleRes = R.string.toggle_apps_library_desc,
                    checked = config.appsButtonOpensLibrary,
                    onToggle = {
                        onUpdateConfig(config.copy(appsButtonOpensLibrary = !config.appsButtonOpensLibrary))
                    }
                )
            )
        }
        if (fireOsDetected && writeSecureSettingsGranted) {
            add(
                BehaviorToggleItem(
                    icon = HelperIcons.Power,
                    titleRes = R.string.toggle_ble_power_label,
                    subtitleRes = R.string.toggle_ble_power_desc,
                    checked = config.blePowerSync,
                    onToggle = { onUpdateConfig(config.copy(blePowerSync = !config.blePowerSync)) }
                )
            )
        }
        if (bezelTvVerified) {
            add(
                BehaviorToggleItem(
                    icon = HelperIcons.Power,
                    titleRes = R.string.toggle_power_home_label,
                    subtitleRes = R.string.toggle_power_home_desc,
                    checked = config.powerOnHome,
                    onToggle = { onUpdateConfig(config.copy(powerOnHome = !config.powerOnHome)) }
                )
            )
        }
        add(
            BehaviorToggleItem(
                icon = HelperIcons.Volume,
                titleRes = R.string.toggle_volume_guard_label,
                subtitleRes = R.string.toggle_volume_guard_desc,
                checked = config.preventVolumeDoubleStep,
                onToggle = {
                    onUpdateConfig(config.copy(preventVolumeDoubleStep = !config.preventVolumeDoubleStep))
                }
            )
        )
        add(
            BehaviorToggleItem(
                icon = HelperIcons.Gamepad,
                titleRes = R.string.toggle_gamepad_passthrough_label,
                subtitleRes = R.string.toggle_gamepad_passthrough_desc,
                checked = config.gamepadPassthrough,
                onToggle = {
                    onUpdateConfig(config.copy(gamepadPassthrough = !config.gamepadPassthrough))
                }
            )
        )
    }

    val timeoutOptions = remember { listOf(400L, 550L, 750L, 1000L) }
    val activeTimeoutMs = remember(config.longPressTimeoutMs, timeoutOptions) {
        if (config.longPressTimeoutMs in timeoutOptions) config.longPressTimeoutMs else 550L
    }
    val selectedTimeoutFocus = remember { FocusRequester() }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        visibleToggles.forEachIndexed { idx, item ->
            val pos = when {
                visibleToggles.size == 1 -> SegmentedPosition.SINGLE
                idx == 0 -> SegmentedPosition.TOP
                idx == visibleToggles.lastIndex -> SegmentedPosition.BOTTOM
                else -> SegmentedPosition.MIDDLE
            }
            SegmentedToggleRow(
                icon = item.icon,
                title = stringResource(item.titleRes),
                subtitle = stringResource(item.subtitleRes),
                checked = item.checked,
                enabled = engineActive,
                badgeText = engineLockBadge,
                position = pos,
                railFocus = railFocus,
                downFocus = if (engineActive && idx == visibleToggles.lastIndex) selectedTimeoutFocus else null,
                onToggle = item.onToggle
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (engineActive) HelperColors.SurfaceContainer else HelperColors.SurfaceContainerLow,
        modifier = Modifier.alpha(if (engineActive) 1f else 0.42f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.long_press_timeout_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = HelperColors.TextPrimary
                )
                Text(
                    text = stringResource(R.string.long_press_timeout_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HelperColors.UiTextSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timeoutOptions.forEachIndexed { idx, timeoutMs ->
                    val isConfigured = activeTimeoutMs == timeoutMs
                    val chipModifier = Modifier
                        .then(if (isConfigured) Modifier.focusRequester(selectedTimeoutFocus) else Modifier)
                        .then(if (idx == 0 && railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
                    MorphingChoiceChip(
                        label = "$timeoutMs ms",
                        selected = config.longPressTimeoutMs == timeoutMs,
                        enabled = engineActive,
                        modifier = chipModifier,
                        onClick = { onUpdateConfig(config.copy(longPressTimeoutMs = timeoutMs)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RulesPane(
    config: HelperConfig,
    serviceReady: Boolean,
    engineActive: Boolean,
    tvInputs: List<TvInputTarget>,
    railFocus: FocusRequester?,
    onAddRule: () -> Unit,
    onEditButtonRule: (ButtonRule) -> Unit,
    onEditWindowRule: (WindowRedirectRule) -> Unit,
    onRemoveButtonRule: (String) -> Unit,
    onRemoveWindowRule: (String) -> Unit
) {
    Text(
        text = stringResource(R.string.section_rules_title),
        style = MaterialTheme.typography.headlineSmall,
        color = HelperColors.TextPrimary
    )

    if (!engineActive) {
        EngineLockedNoticeCard(
            serviceReady = serviceReady,
            inBehaviorPane = false
        )
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExpressivePillButton(
            label = stringResource(R.string.action_add_rule),
            primary = true,
            enabled = engineActive,
            modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
            onClick = onAddRule
        )
    }

    if (config.buttonRules.isEmpty() && config.windowRedirects.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = HelperColors.SurfaceContainer
        ) {
            Text(
                text = stringResource(R.string.rules_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = HelperColors.TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            )
        }
    } else {
        val total = config.buttonRules.size + config.windowRedirects.size
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            config.buttonRules.forEachIndexed { idx, rule ->
                val pos = segmentedPosFor(idx, total)
                SegmentedRuleRow(
                    title = rule.label.ifBlank {
                        "keyCode=${rule.keyCode} → ${stringResource(helperActionLabelRes(rule.action))}"
                    },
                    subtitle = "keyCode=${rule.keyCode}, scanCode=${rule.scanCode}, ${rule.trigger.name}",
                    position = pos,
                    editEnabled = engineActive,
                    railFocus = railFocus,
                    onEdit = { onEditButtonRule(rule) },
                    onRemove = { onRemoveButtonRule(rule.id) }
                )
            }
            config.windowRedirects.forEachIndexed { idx, rule ->
                val pos = segmentedPosFor(config.buttonRules.size + idx, total)
                val matchedInputLabel = rule.targetInputId?.let { targetId ->
                    tvInputs.firstOrNull { it.id == targetId }?.label ?: targetId
                }
                val targetName = rule.targetPackage
                    ?: matchedInputLabel
                    ?: if (rule.action == HelperActionType.LAUNCH_TV_INPUT) {
                        stringResource(R.string.rule_input_system_switcher)
                    } else {
                        stringResource(helperActionLabelRes(rule.action))
                    }
                SegmentedRuleRow(
                    title = "${rule.sourcePackage} (${rule.sourceClassPattern.ifBlank { "*" }})",
                    subtitle = "→ $targetName",
                    position = pos,
                    editEnabled = engineActive,
                    railFocus = railFocus,
                    onEdit = { onEditWindowRule(rule) },
                    onRemove = { onRemoveWindowRule(rule.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SystemPane(
    fireOsDetected: Boolean,
    writeSecureSettingsGranted: Boolean,
    adbGrantCommand: String,
    adbEnableServiceCommand: String,
    currentLocaleTag: String,
    developerModeEnabled: Boolean,
    developerPrivacyMode: Boolean,
    developerLogBytes: Long,
    rightPaneScroll: ScrollState,
    systemEntryFocus: FocusRequester,
    railFocus: FocusRequester?,
    onCopyAdbWithPrefix: () -> Unit,
    onCopyAdbWithoutPrefix: () -> Unit,
    onRepairAdbNow: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenWebsiteQr: () -> Unit,
    onToggleDeveloperMode: (Boolean) -> Unit,
    onToggleDeveloperPrivacyMode: (Boolean) -> Unit,
    onSaveDeveloperLog: () -> Unit,
    onShareDeveloperLog: () -> Unit,
    onResetConfig: () -> Unit
) {
    var confirmingReset by remember { mutableStateOf(false) }
    var wasConfirmingReset by remember { mutableStateOf(false) }
    val resetNoFocus = remember { FocusRequester() }
    val resetTriggerFocus = remember { FocusRequester() }

    LaunchedEffect(confirmingReset) {
        if (confirmingReset) {
            wasConfirmingReset = true
            withFrameNanos { }
            runCatching { resetNoFocus.requestFocus() }
        } else if (wasConfirmingReset) {
            wasConfirmingReset = false
            withFrameNanos { }
            runCatching { resetTriggerFocus.requestFocus() }
        }
    }

    var adbCardHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(adbCardHasFocus) {
        if (adbCardHasFocus) {
            withFrameNanos { }
            withFrameNanos { }
            rightPaneScroll.scrollTo(0)
        }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = HelperColors.SurfaceContainer,
        modifier = Modifier.onFocusChanged { adbCardHasFocus = it.hasFocus }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.section_adb_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = HelperColors.TextPrimary
                    )
                    StatusBadgePill(
                        text = stringResource(
                            if (fireOsDetected) R.string.badge_required_fireos else R.string.badge_optional
                        )
                    )
                }
                Text(
                    text = stringResource(
                        if (fireOsDetected) R.string.section_adb_summary_fireos else R.string.section_adb_summary
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HelperColors.TextSecondary
                )
            }
            if (writeSecureSettingsGranted) {
                ExpressivePillButton(
                    label = stringResource(R.string.action_repair_now),
                    primary = true,
                    modifier = Modifier
                        .focusRequester(systemEntryFocus)
                        .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier),
                    onClick = onRepairAdbNow
                )
            }
            Surface(
                color = HelperColors.SurfaceTheme,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = adbGrantCommand,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelMedium,
                        color = HelperColors.UiAccent
                    )
                    Text(
                        text = adbEnableServiceCommand,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelMedium,
                        color = HelperColors.UiTextSecondary
                    )
                }
            }
            Text(
                text = stringResource(R.string.adb_copy_guide),
                style = MaterialTheme.typography.bodySmall,
                color = HelperColors.UiTextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressivePillButton(
                    label = stringResource(R.string.adb_copy_with_prefix),
                    primary = false,
                    modifier = Modifier
                        .then(if (!writeSecureSettingsGranted) Modifier.focusRequester(systemEntryFocus) else Modifier)
                        .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier),
                    onClick = onCopyAdbWithPrefix
                )
                ExpressivePillButton(
                    label = stringResource(R.string.adb_copy_without_prefix),
                    primary = false,
                    onClick = onCopyAdbWithoutPrefix
                )
            }
        }
    }

    val currentLanguageLabel = if (currentLocaleTag.isBlank()) {
        stringResource(R.string.language_system)
    } else {
        HelperLocaleManager.formatLocaleDisplayName(currentLocaleTag)
            .ifEmpty { stringResource(R.string.language_system) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SegmentedActionRow(
            icon = HelperIcons.Globe,
            title = stringResource(R.string.section_language_title),
            subtitle = currentLanguageLabel,
            position = SegmentedPosition.TOP,
            railFocus = railFocus,
            onClick = onOpenLanguagePicker
        )
        SegmentedActionRow(
            icon = HelperIcons.Globe,
            title = stringResource(R.string.settings_website_label),
            subtitle = stringResource(R.string.settings_website_hint),
            position = SegmentedPosition.MIDDLE,
            railFocus = railFocus,
            onClick = onOpenWebsiteQr
        )
        if (confirmingReset) {
            Surface(
                shape = animatedSegmentedShape(SegmentedPosition.BOTTOM, focused = false),
                color = HelperColors.UiSurfaceElevated,
                border = BorderStroke(1.dp, HelperColors.UiStatusError.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_confirm),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HelperColors.UiTextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExpressivePillButton(
                            label = stringResource(R.string.action_confirm_yes),
                            primary = true,
                            destructive = true,
                            modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
                            onClick = {
                                confirmingReset = false
                                onResetConfig()
                            }
                        )
                        ExpressivePillButton(
                            label = stringResource(R.string.action_confirm_no),
                            primary = false,
                            onClick = { confirmingReset = false },
                            modifier = Modifier.focusRequester(resetNoFocus)
                        )
                    }
                }
            }
        } else {
            SegmentedActionRow(
                icon = HelperIcons.ResetIcon,
                title = stringResource(R.string.settings_reset_label),
                subtitle = stringResource(R.string.settings_reset_hint),
                position = SegmentedPosition.BOTTOM,
                railFocus = railFocus,
                onClick = { confirmingReset = true },
                modifier = Modifier.focusRequester(resetTriggerFocus)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = HelperColors.SurfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SegmentedToggleRow(
                icon = HelperIcons.Sliders,
                title = stringResource(R.string.settings_developer_title),
                subtitle = stringResource(R.string.settings_developer_desc),
                checked = developerModeEnabled,
                position = SegmentedPosition.SINGLE,
                railFocus = railFocus,
                onToggle = { onToggleDeveloperMode(!developerModeEnabled) }
            )
            if (developerModeEnabled) {
                SegmentedToggleRow(
                    icon = HelperIcons.ShieldCheck,
                    title = stringResource(R.string.settings_developer_privacy_title),
                    subtitle = stringResource(R.string.settings_developer_privacy_desc),
                    checked = developerPrivacyMode,
                    position = SegmentedPosition.SINGLE,
                    railFocus = railFocus,
                    onToggle = { onToggleDeveloperPrivacyMode(!developerPrivacyMode) }
                )
                Text(
                    text = stringResource(
                        R.string.settings_developer_size,
                        HelperDebugLogger.formatSize(developerLogBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = HelperColors.UiTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressivePillButton(
                        label = stringResource(R.string.settings_developer_save_btn),
                        primary = true,
                        enabled = developerLogBytes > 0L,
                        modifier = if (railFocus != null) {
                            Modifier.focusProperties { left = railFocus }
                        } else {
                            Modifier
                        },
                        onClick = onSaveDeveloperLog
                    )
                    ExpressivePillButton(
                        label = stringResource(R.string.settings_developer_share_btn),
                        primary = false,
                        enabled = developerLogBytes > 0L,
                        onClick = onShareDeveloperLog
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineLockedNoticeCard(
    serviceReady: Boolean,
    inBehaviorPane: Boolean
) {
    val messageRes = when {
        inBehaviorPane && !serviceReady -> R.string.notice_behavior_need_accessibility
        inBehaviorPane -> R.string.notice_behavior_need_engine
        !serviceReady -> R.string.notice_rules_need_accessibility
        else -> R.string.notice_rules_need_engine
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = HelperColors.SurfaceContainerLow,
        border = BorderStroke(1.dp, HelperColors.UiBorderSubtle)
    ) {
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = HelperColors.UiTextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }
}

internal fun helperActionLabelRes(action: HelperActionType): Int = when (action) {
    HelperActionType.LAUNCH_APP -> R.string.action_type_launch_app
    HelperActionType.LAUNCH_TV_INPUT -> R.string.action_type_launch_input
    HelperActionType.HOME -> R.string.action_type_home
    HelperActionType.LIBRARY -> R.string.action_type_library
    HelperActionType.INPUTS -> R.string.action_type_inputs
    HelperActionType.SETTINGS -> R.string.action_type_settings
    HelperActionType.WIFI -> R.string.action_type_wifi
    HelperActionType.BACK -> R.string.action_type_back
    HelperActionType.RECENTS -> R.string.action_type_recents
    HelperActionType.MUTE -> R.string.action_type_mute
    HelperActionType.IGNORE -> R.string.action_type_ignore
}

@Composable
private fun StatusBadgePill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = HelperColors.UiSurfaceElevated
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = HelperColors.UiTextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SegmentedToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    position: SegmentedPosition,
    enabled: Boolean = true,
    badgeText: String? = null,
    railFocus: FocusRequester? = null,
    downFocus: FocusRequester? = null,
    onToggle: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = animatedSegmentedShape(position, focused && enabled)
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) 1.012f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "segToggleScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> HelperColors.SurfaceContainerLow
            focused -> HelperColors.SurfaceContainerHighest
            else -> HelperColors.SurfaceContainerHigh
        },
        label = "segToggleBg"
    )

    Surface(
        onClick = onToggle,
        enabled = enabled,
        shape = shape,
        color = bgColor,
        border = if (focused && enabled) BorderStroke(2.dp, HelperColors.UiAccentFocusRing) else null,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (railFocus != null || downFocus != null) {
                    Modifier.focusProperties {
                        if (railFocus != null) left = railFocus
                        if (downFocus != null) down = downFocus
                    }
                } else {
                    Modifier
                }
            )
            .scale(scale)
            .alpha(if (enabled) 1f else 0.42f)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked && enabled)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked && enabled) HelperColors.UiAccent else HelperColors.UiTextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FlowRow(
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = HelperColors.UiTextPrimary
                    )
                    if (badgeText != null) {
                        StatusBadgePill(text = badgeText)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HelperColors.UiTextSecondary
                )
            }
            HelperExpressiveSwitch(
                checked = checked && enabled,
                enabled = enabled,
                focused = focused
            )
        }
    }
}

@Composable
private fun HelperExpressiveSwitch(
    checked: Boolean,
    enabled: Boolean,
    focused: Boolean
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> HelperColors.UiAccent
            !enabled -> HelperColors.SurfaceContainerLow
            else -> HelperColors.SurfaceContainer
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "helperSwitchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> HelperColors.UiAccent
            focused && enabled -> HelperColors.UiTextMuted
            else -> HelperColors.UiBorderSubtle
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "helperSwitchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked && enabled) HelperColors.UiOnAccent else HelperColors.UiTextSecondary,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "helperSwitchThumbColor"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked && enabled) 24.dp else 16.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "helperSwitchThumbSize"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked && enabled) 24.dp else 8.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "helperSwitchThumbOffset"
    )
    val thumbTopOffset = (32.dp - thumbSize) / 2

    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {}
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = thumbTopOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun SegmentedRuleRow(
    title: String,
    subtitle: String,
    position: SegmentedPosition,
    editEnabled: Boolean,
    railFocus: FocusRequester?,
    onEdit: (() -> Unit)?,
    onRemove: () -> Unit
) {
    val shape = animatedSegmentedShape(position, focused = false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (editEnabled) HelperColors.SurfaceContainerHigh else HelperColors.SurfaceContainerLow)
            .alpha(if (editEnabled) 1f else 0.6f)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HelperColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = HelperColors.TextSecondary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onEdit != null) {
                ExpressivePillButton(
                    label = stringResource(R.string.action_edit_rule),
                    primary = false,
                    enabled = editEnabled,
                    modifier = if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
                    onClick = onEdit
                )
            }
            ExpressivePillButton(
                label = stringResource(R.string.action_remove_rule),
                primary = false,
                enabled = editEnabled,
                modifier = if (onEdit == null && railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier,
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun SegmentedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    position: SegmentedPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    railFocus: FocusRequester? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = animatedSegmentedShape(position, focused)
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.012f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "helperActionScale"
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (focused) HelperColors.SurfaceContainerHighest else HelperColors.SurfaceContainer,
        border = if (focused) BorderStroke(2.dp, HelperColors.UiAccentFocusRing) else null,
        modifier = modifier
            .fillMaxWidth()
            .then(if (railFocus != null) Modifier.focusProperties { left = railFocus } else Modifier)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (focused) HelperColors.UiAccentFocusRing else HelperColors.UiAccent,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = HelperColors.UiTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HelperColors.UiTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ExpressivePillButton(
    label: String,
    primary: Boolean,
    enabled: Boolean = true,
    destructive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillScale"
    )
    if (primary) {
        val bg = if (destructive) HelperColors.UiStatusError else HelperColors.UiAccent
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(50),
            border = if (focused && enabled) BorderStroke(2.dp, HelperColors.UiOnAccentContainer) else null,
            colors = ButtonDefaults.buttonColors(
                containerColor = bg,
                contentColor = HelperColors.UiOnAccent,
                disabledContainerColor = HelperColors.UiSurfaceElevated,
                disabledContentColor = HelperColors.UiTextMuted
            ),
            modifier = modifier
                .scale(scale)
                .alpha(if (enabled) 1f else 0.48f)
                .onFocusChanged { focused = it.isFocused }
        ) {
            Text(text = label, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(50),
            border = BorderStroke(
                width = if (focused && enabled) 2.dp else 1.dp,
                color = if (focused && enabled) HelperColors.UiAccentFocusRing else HelperColors.UiBorderSubtle
            ),
            modifier = modifier
                .scale(scale)
                .alpha(if (enabled) 1f else 0.48f)
                .onFocusChanged { focused = it.isFocused }
        ) {
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                color = if (focused && enabled) HelperColors.UiAccentFocusRing else HelperColors.UiTextPrimary
            )
        }
    }
}

@Composable
private fun MorphingChoiceChip(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chipMorph"
    )
    val shape = RoundedCornerShape(corner)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = when {
            !enabled -> HelperColors.SurfaceContainerLow
            selected -> HelperColors.UiAccentContainer
            focused -> HelperColors.SurfaceContainerHighest
            else -> HelperColors.UiSurfaceElevated
        },
        border = BorderStroke(
            width = if ((focused || selected) && enabled) 1.8.dp else 1.dp,
            color = when {
                !enabled -> HelperColors.UiBorderSubtle
                focused -> HelperColors.UiAccentFocusRing
                selected -> HelperColors.UiAccentMuted
                else -> HelperColors.UiBorderSubtle
            }
        ),
        modifier = modifier
            .alpha(if (enabled) 1f else 0.55f)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            softWrap = false,
            color = when {
                focused && enabled -> HelperColors.UiAccentFocusRing
                selected -> HelperColors.UiOnAccentContainer
                else -> HelperColors.UiTextPrimary
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun animatedSegmentedShape(
    position: SegmentedPosition,
    focused: Boolean
): RoundedCornerShape {
    val topTarget = when {
        focused -> 22.dp
        position == SegmentedPosition.SINGLE || position == SegmentedPosition.TOP -> 24.dp
        else -> 6.dp
    }
    val bottomTarget = when {
        focused -> 22.dp
        position == SegmentedPosition.SINGLE || position == SegmentedPosition.BOTTOM -> 24.dp
        else -> 6.dp
    }
    val top by animateDpAsState(
        targetValue = topTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "segTop"
    )
    val bottom by animateDpAsState(
        targetValue = bottomTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "segBottom"
    )
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

private fun segmentedPosFor(index: Int, total: Int): SegmentedPosition = when {
    total <= 1 -> SegmentedPosition.SINGLE
    index == 0 -> SegmentedPosition.TOP
    index == total - 1 -> SegmentedPosition.BOTTOM
    else -> SegmentedPosition.MIDDLE
}
