package dev.velkipo.bezeltv.helper.ui

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.velkipo.bezeltv.helper.R
import dev.velkipo.bezeltv.helper.data.locale.HelperLocaleManager
import dev.velkipo.bezeltv.helper.data.qr.QrMatrixGenerator
import dev.velkipo.bezeltv.helper.data.settings.ButtonRule
import dev.velkipo.bezeltv.helper.data.settings.HelperActionType
import dev.velkipo.bezeltv.helper.data.settings.TriggerType
import dev.velkipo.bezeltv.helper.data.settings.WindowRedirectRule
import dev.velkipo.bezeltv.helper.data.system.LaunchableAppTarget
import dev.velkipo.bezeltv.helper.data.system.TvInputTarget
import dev.velkipo.bezeltv.helper.service.CapturedKeySnapshot
import dev.velkipo.bezeltv.helper.service.CapturedWindowSnapshot
import dev.velkipo.bezeltv.helper.ui.theme.HelperColors
import dev.velkipo.bezeltv.helper.ui.theme.consumeTouchTap
import dev.velkipo.bezeltv.helper.ui.theme.focusBlockedWhen
import dev.velkipo.bezeltv.helper.ui.theme.focusTrap
import dev.velkipo.bezeltv.helper.ui.theme.touchBackdropDismiss
import java.util.UUID

private enum class RuleSourceKind {
    BUTTON,
    WINDOW
}

private enum class WizardStep {
    STEP_1_SOURCE,
    STEP_2_TRIGGER,
    STEP_3_ACTION,
    STEP_4_TARGET,
    STEP_5_SUMMARY
}

private enum class TvInputTargetMode {
    PHYSICAL_PORT,
    BEZELTV_LIST,
    SYSTEM_LIST
}

private data class PlatformWindowPreset(
    val id: String,
    val title: String,
    val sourcePackage: String,
    val sourceClassPattern: String,
    val fireOsOnly: Boolean,
    val androidTvOnly: Boolean,
    val defaultAction: HelperActionType = HelperActionType.HOME
)

/**
 * Step-by-step unified wizard for creating or editing both button rules and window redirect rules.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedRuleWizardDialog(
    editingButtonRule: ButtonRule?,
    editingWindowRule: WindowRedirectRule?,
    serviceReady: Boolean,
    fireOsDetected: Boolean,
    bezelTvVerified: Boolean,
    hasSystemInputSwitcher: Boolean,
    supportsRecents: Boolean,
    supportsWifiSettings: Boolean,
    supportsSystemSettings: Boolean,
    capturing: Boolean,
    lastCapturedKey: CapturedKeySnapshot?,
    lastCapturedWindow: CapturedWindowSnapshot?,
    launchableApps: List<LaunchableAppTarget>,
    tvInputs: List<TvInputTarget>,
    onStartUnifiedCapture: () -> Unit,
    onCancelCapture: () -> Unit,
    onSaveButtonRule: (ButtonRule) -> Unit,
    onSaveWindowRule: (WindowRedirectRule) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = editingButtonRule != null || editingWindowRule != null
    val supportsTvInputMenu = tvInputs.isNotEmpty() || bezelTvVerified || hasSystemInputSwitcher
    val supportsHomeAction = bezelTvVerified || !fireOsDetected

    var step by remember(editingButtonRule, editingWindowRule) {
        mutableStateOf(
            if (isEditing) WizardStep.STEP_2_TRIGGER else WizardStep.STEP_1_SOURCE
        )
    }
    var sourceKind by remember(editingButtonRule, editingWindowRule) {
        mutableStateOf(
            if (editingWindowRule != null) RuleSourceKind.WINDOW else RuleSourceKind.BUTTON
        )
    }

    // Button source state
    var selectedKeyCode by remember(editingButtonRule) {
        mutableIntStateOf(editingButtonRule?.keyCode ?: KeyEvent.KEYCODE_PROG_RED)
    }
    var selectedScanCode by remember(editingButtonRule) {
        mutableIntStateOf(editingButtonRule?.scanCode ?: 0)
    }
    var selectedKeyName by remember(editingButtonRule) {
        mutableStateOf(
            editingButtonRule?.let { KeyEvent.keyCodeToString(it.keyCode) }
                ?: KeyEvent.keyCodeToString(KeyEvent.KEYCODE_PROG_RED)
        )
    }
    var selectedTrigger by remember(editingButtonRule) {
        mutableStateOf(editingButtonRule?.trigger ?: TriggerType.SHORT)
    }

    // Window source state
    var windowPackage by remember(editingWindowRule) {
        mutableStateOf(editingWindowRule?.sourcePackage ?: "")
    }
    var windowFullClass by remember(editingWindowRule) {
        mutableStateOf(editingWindowRule?.sourceClassPattern ?: "")
    }
    var windowClassPattern by remember(editingWindowRule) {
        mutableStateOf(editingWindowRule?.sourceClassPattern ?: "")
    }
    var manualWindowEntry by remember(editingWindowRule) { mutableStateOf(false) }

    // Action & Target state
    var selectedAction by remember(editingButtonRule, editingWindowRule) {
        mutableStateOf<HelperActionType?>(
            editingButtonRule?.action ?: editingWindowRule?.action
        )
    }
    val initialPkg = editingButtonRule?.targetPackage ?: editingWindowRule?.targetPackage
    val initialInputId = editingButtonRule?.targetInputId ?: editingWindowRule?.targetInputId
    var selectedApp by remember(editingButtonRule, editingWindowRule, launchableApps) {
        mutableStateOf(
            if (isEditing && initialPkg != null) {
                launchableApps.firstOrNull { it.packageName == initialPkg }
            } else {
                null
            }
        )
    }
    var selectedInputMode by remember(editingButtonRule, editingWindowRule, tvInputs) {
        val editingAction = editingButtonRule?.action ?: editingWindowRule?.action
        mutableStateOf(
            when {
                !isEditing -> null
                editingAction == HelperActionType.INPUTS -> TvInputTargetMode.BEZELTV_LIST
                initialInputId != null -> TvInputTargetMode.PHYSICAL_PORT
                editingAction == HelperActionType.LAUNCH_TV_INPUT -> TvInputTargetMode.SYSTEM_LIST
                else -> null
            }
        )
    }
    var selectedInput by remember(editingButtonRule, editingWindowRule, tvInputs) {
        mutableStateOf(
            if (isEditing && initialInputId != null) {
                tvInputs.firstOrNull { it.id == initialInputId }
            } else {
                null
            }
        )
    }

    // Only accept captures triggered during this wizard session.
    var captureStartedAtMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lastCapturedKey) {
        if (captureStartedAtMs > 0L &&
            lastCapturedKey != null &&
            lastCapturedKey.timestampMs >= captureStartedAtMs
        ) {
            sourceKind = RuleSourceKind.BUTTON
            selectedKeyCode = lastCapturedKey.keyCode
            selectedScanCode = lastCapturedKey.scanCode
            selectedKeyName = lastCapturedKey.keyName
            captureStartedAtMs = 0L
            manualWindowEntry = false
            step = WizardStep.STEP_2_TRIGGER
        }
    }

    LaunchedEffect(lastCapturedWindow) {
        if (captureStartedAtMs > 0L &&
            lastCapturedWindow != null &&
            lastCapturedWindow.timestampMs >= captureStartedAtMs
        ) {
            sourceKind = RuleSourceKind.WINDOW
            windowPackage = lastCapturedWindow.packageName
            val shortCls = lastCapturedWindow.className.substringAfterLast('.')
            windowFullClass = shortCls
            windowClassPattern = shortCls
            captureStartedAtMs = 0L
            manualWindowEntry = false
            step = WizardStep.STEP_2_TRIGGER
        }
    }

    val stepFocus = remember { FocusRequester() }
    val captureWaitAnchor = remember { FocusRequester() }

    LaunchedEffect(step, manualWindowEntry) {
        if (!capturing) {
            withFrameNanos { }
            runCatching { stepFocus.requestFocus() }
        }
    }
    LaunchedEffect(capturing) {
        if (capturing) {
            withFrameNanos { }
            runCatching { captureWaitAnchor.requestFocus() }
        } else {
            withFrameNanos { }
            runCatching { stepFocus.requestFocus() }
        }
    }

    fun handleBackAction() {
        when {
            capturing -> {
                captureStartedAtMs = 0L
                onCancelCapture()
            }
            manualWindowEntry && step == WizardStep.STEP_1_SOURCE -> manualWindowEntry = false
            step == WizardStep.STEP_5_SUMMARY -> {
                step = if (selectedAction == HelperActionType.LAUNCH_APP ||
                    selectedAction == HelperActionType.LAUNCH_TV_INPUT ||
                    selectedAction == HelperActionType.INPUTS
                ) {
                    WizardStep.STEP_4_TARGET
                } else {
                    WizardStep.STEP_3_ACTION
                }
            }
            step == WizardStep.STEP_4_TARGET -> step = WizardStep.STEP_3_ACTION
            step == WizardStep.STEP_3_ACTION -> step = WizardStep.STEP_2_TRIGGER
            step == WizardStep.STEP_2_TRIGGER && !isEditing -> step = WizardStep.STEP_1_SOURCE
            else -> onDismiss()
        }
    }

    BackHandler(onBack = ::handleBackAction)

    val needsTargetStep = selectedAction == HelperActionType.LAUNCH_APP ||
        selectedAction == HelperActionType.LAUNCH_TV_INPUT ||
        selectedAction == HelperActionType.INPUTS
    val totalSteps = if (needsTargetStep) 5 else 4
    val currentStepNumber = when (step) {
        WizardStep.STEP_1_SOURCE -> 1
        WizardStep.STEP_2_TRIGGER -> 2
        WizardStep.STEP_3_ACTION -> 3
        WizardStep.STEP_4_TARGET -> 4
        WizardStep.STEP_5_SUMMARY -> if (needsTargetStep) 5 else 4
    }

    fun saveRule(triggerLabel: String, actionLabel: String, systemInputsLabel: String) {
        val finalAction = selectedAction ?: return
        val targetPkg = if (finalAction == HelperActionType.LAUNCH_APP) selectedApp?.packageName else null
        val targetAct = if (finalAction == HelperActionType.LAUNCH_APP) selectedApp?.activityName else null
        val targetInput = if (finalAction == HelperActionType.LAUNCH_TV_INPUT &&
            selectedInputMode == TvInputTargetMode.PHYSICAL_PORT
        ) {
            selectedInput?.id
        } else {
            null
        }

        if (sourceKind == RuleSourceKind.BUTTON) {
            val targetSuffix = when (finalAction) {
                HelperActionType.LAUNCH_APP -> selectedApp?.label ?: actionLabel
                HelperActionType.LAUNCH_TV_INPUT -> selectedInput?.label ?: systemInputsLabel
                else -> actionLabel
            }
            val label = "${selectedKeyName.removePrefix("KEYCODE_")} • $triggerLabel → $targetSuffix"
            onSaveButtonRule(
                ButtonRule(
                    id = editingButtonRule?.id ?: UUID.randomUUID().toString(),
                    label = label,
                    keyCode = selectedKeyCode,
                    scanCode = selectedScanCode,
                    trigger = selectedTrigger,
                    action = finalAction,
                    targetPackage = targetPkg,
                    targetActivity = targetAct,
                    targetInputId = targetInput,
                    enabled = editingButtonRule?.enabled ?: true
                )
            )
        } else {
            onSaveWindowRule(
                WindowRedirectRule(
                    id = editingWindowRule?.id ?: UUID.randomUUID().toString(),
                    sourcePackage = windowPackage.trim(),
                    sourceClassPattern = windowClassPattern.trim(),
                    action = finalAction,
                    targetPackage = targetPkg,
                    targetActivity = targetAct,
                    targetInputId = targetInput,
                    enabled = editingWindowRule?.enabled ?: true
                )
            )
        }
    }

    val presets = remember {
        listOf(
            PlatformWindowPreset(
                id = "preset-fireos-appsgrid",
                title = "Fire OS · Apps Grid (com.amazon.tv.launcher)",
                sourcePackage = "com.amazon.tv.launcher",
                sourceClassPattern = "AppsGrid",
                fireOsOnly = true,
                androidTvOnly = false,
                defaultAction = HelperActionType.LIBRARY
            ),
            PlatformWindowPreset(
                id = "preset-googletv-home",
                title = "Google TV · Home (launcherx)",
                sourcePackage = "com.google.android.apps.tv.launcherx",
                sourceClassPattern = "",
                fireOsOnly = false,
                androidTvOnly = true,
                defaultAction = HelperActionType.HOME
            ),
            PlatformWindowPreset(
                id = "preset-googletv-apps",
                title = "Google TV · Apps Tab (launcherx)",
                sourcePackage = "com.google.android.apps.tv.launcherx",
                sourceClassPattern = "AppsTab",
                fireOsOnly = false,
                androidTvOnly = true,
                defaultAction = HelperActionType.LIBRARY
            ),
            PlatformWindowPreset(
                id = "preset-androidtv-home",
                title = "Android TV · Home (tvlauncher)",
                sourcePackage = "com.google.android.tvlauncher",
                sourceClassPattern = "",
                fireOsOnly = false,
                androidTvOnly = true,
                defaultAction = HelperActionType.HOME
            ),
            PlatformWindowPreset(
                id = "preset-leanback-home",
                title = "Android TV (Legacy) · Home (leanbacklauncher)",
                sourcePackage = "com.google.android.leanbacklauncher",
                sourceClassPattern = "",
                fireOsOnly = false,
                androidTvOnly = true,
                defaultAction = HelperActionType.HOME
            ),
            PlatformWindowPreset(
                id = "preset-xiaomi-home",
                title = "Xiaomi · Home (com.mitv.tvhome)",
                sourcePackage = "com.mitv.tvhome",
                sourceClassPattern = "",
                fireOsOnly = false,
                androidTvOnly = true,
                defaultAction = HelperActionType.HOME
            ),
            PlatformWindowPreset(
                id = "preset-xiaomi-allapps",
                title = "Xiaomi · All Apps (com.mitv.tvhome)",
                sourcePackage = "com.mitv.tvhome",
                sourceClassPattern = "AllApps",
                fireOsOnly = false,
                androidTvOnly = true,
                defaultAction = HelperActionType.LIBRARY
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusTrap()
            .background(HelperColors.BgOled.copy(alpha = 0.86f))
            .touchBackdropDismiss {
                if (!capturing) {
                    onDismiss()
                }
            }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = HelperColors.SurfaceContainer,
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .consumeTouchTap()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Silent focus anchor while waiting for remote or window capture so no widget stays highlighted
                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .focusRequester(captureWaitAnchor)
                        .focusable(enabled = capturing)
                )

                Column(
                    modifier = Modifier
                        .padding(28.dp)
                        .verticalScroll(rememberScrollState())
                        .focusBlockedWhen(capturing)
                        .focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                if (isEditing) R.string.wizard_title_edit else R.string.wizard_title_new
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = HelperColors.TextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = HelperColors.UiAccentContainer
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.wizard_step_badge,
                                    currentStepNumber,
                                    totalSteps
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = HelperColors.UiOnAccentContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    when (step) {
                        WizardStep.STEP_1_SOURCE -> {
                            Text(
                                text = stringResource(R.string.wizard_step1_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = HelperColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.wizard_step1_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HelperColors.TextSecondary
                            )

                            if (!manualWindowEntry) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (capturing) HelperColors.HeroActiveContainer else HelperColors.SurfaceContainerHigh,
                                    border = if (capturing) BorderStroke(1.5.dp, HelperColors.UiAccent) else null
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (capturing) {
                                            Text(
                                                text = stringResource(R.string.wizard_capture_waiting_unified),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = HelperColors.UiAccentFocusRing
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                captureStartedAtMs = System.currentTimeMillis()
                                                onStartUnifiedCapture()
                                            },
                                            enabled = serviceReady && !capturing,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = HelperColors.UiAccent,
                                                contentColor = HelperColors.UiOnAccent
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(stepFocus)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.wizard_capture_cta),
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.wizard_quick_presets_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HelperColors.TextPrimary
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WizardOptionRow(
                                        title = stringResource(R.string.wizard_preset_input_key),
                                        subtitle = "KEYCODE_TV_INPUT",
                                        selected = false,
                                        enabled = true,
                                        onClick = {
                                            sourceKind = RuleSourceKind.BUTTON
                                            selectedKeyCode = KeyEvent.KEYCODE_TV_INPUT
                                            selectedScanCode = 0
                                            selectedKeyName = KeyEvent.keyCodeToString(KeyEvent.KEYCODE_TV_INPUT)
                                            if (!isEditing) {
                                                selectedAction = null
                                            }
                                            step = WizardStep.STEP_2_TRIGGER
                                        }
                                    )
                                    WizardOptionRow(
                                        title = stringResource(R.string.wizard_preset_apps_key),
                                        subtitle = "KEYCODE_ALL_APPS",
                                        selected = false,
                                        enabled = true,
                                        onClick = {
                                            sourceKind = RuleSourceKind.BUTTON
                                            selectedKeyCode = KeyEvent.KEYCODE_ALL_APPS
                                            selectedScanCode = 0
                                            selectedKeyName = KeyEvent.keyCodeToString(KeyEvent.KEYCODE_ALL_APPS)
                                            if (!isEditing) {
                                                selectedAction = null
                                            }
                                            step = WizardStep.STEP_2_TRIGGER
                                        }
                                    )
                                    val visiblePresets = remember(presets, fireOsDetected) {
                                        presets.filter { preset ->
                                            when {
                                                preset.fireOsOnly -> fireOsDetected
                                                preset.androidTvOnly -> !fireOsDetected
                                                else -> true
                                            }
                                        }
                                    }
                                    visiblePresets.forEach { preset ->
                                        val presetSubtitle = if (preset.sourceClassPattern.isBlank()) {
                                            preset.sourcePackage
                                        } else {
                                            "${preset.sourcePackage} (${preset.sourceClassPattern})"
                                        }
                                        WizardOptionRow(
                                            title = preset.title,
                                            subtitle = presetSubtitle,
                                            selected = false,
                                            enabled = true,
                                            onClick = {
                                                sourceKind = RuleSourceKind.WINDOW
                                                windowPackage = preset.sourcePackage
                                                windowFullClass = preset.sourceClassPattern
                                                windowClassPattern = preset.sourceClassPattern
                                                if (!isEditing) {
                                                    selectedAction = null
                                                }
                                                step = WizardStep.STEP_2_TRIGGER
                                            }
                                        )
                                    }
                                    WizardOptionRow(
                                        title = stringResource(R.string.wizard_preset_manual_window),
                                        subtitle = stringResource(R.string.window_custom_package_hint),
                                        selected = false,
                                        enabled = true,
                                        onClick = { manualWindowEntry = true }
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = windowPackage,
                                    onValueChange = { windowPackage = it },
                                    label = { Text(stringResource(R.string.window_custom_package_hint)) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = HelperColors.UiAccentFocusRing,
                                        unfocusedBorderColor = HelperColors.UiBorderSubtle,
                                        focusedTextColor = HelperColors.UiTextPrimary,
                                        unfocusedTextColor = HelperColors.UiTextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(stepFocus)
                                )
                                OutlinedTextField(
                                    value = windowClassPattern,
                                    onValueChange = { windowClassPattern = it },
                                    label = { Text(stringResource(R.string.window_custom_class_hint)) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = HelperColors.UiAccentFocusRing,
                                        unfocusedBorderColor = HelperColors.UiBorderSubtle,
                                        focusedTextColor = HelperColors.UiTextPrimary,
                                        unfocusedTextColor = HelperColors.UiTextPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = ::handleBackAction,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (manualWindowEntry) R.string.action_previous_step else R.string.action_cancel
                                        ),
                                        color = HelperColors.TextPrimary
                                    )
                                }
                                if (manualWindowEntry) {
                                    Spacer(Modifier.width(12.dp))
                                    Button(
                                        onClick = {
                                            sourceKind = RuleSourceKind.WINDOW
                                            windowFullClass = windowClassPattern.trim()
                                            manualWindowEntry = false
                                            step = WizardStep.STEP_2_TRIGGER
                                        },
                                        enabled = windowPackage.isNotBlank(),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HelperColors.UiAccent,
                                            contentColor = HelperColors.UiOnAccent
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_next),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        WizardStep.STEP_2_TRIGGER -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = HelperColors.UiAccentContainer
                            ) {
                                Text(
                                    text = if (sourceKind == RuleSourceKind.BUTTON) {
                                        stringResource(
                                            R.string.wizard_captured_button_summary,
                                            selectedKeyName.removePrefix("KEYCODE_"),
                                            selectedKeyCode,
                                            selectedScanCode
                                        )
                                    } else {
                                        stringResource(
                                            R.string.wizard_captured_window_summary,
                                            if (windowClassPattern.isBlank()) windowPackage
                                            else "$windowPackage ($windowClassPattern)"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HelperColors.UiOnAccentContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }

                            if (sourceKind == RuleSourceKind.BUTTON) {
                                Text(
                                    text = stringResource(R.string.wizard_step2_button_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HelperColors.TextPrimary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WizardOptionRow(
                                        title = stringResource(R.string.trigger_short),
                                        subtitle = stringResource(R.string.wizard_trigger_short_desc),
                                        selected = selectedTrigger == TriggerType.SHORT,
                                        enabled = true,
                                        modifier = Modifier.focusRequester(stepFocus),
                                        onClick = {
                                            selectedTrigger = TriggerType.SHORT
                                            step = WizardStep.STEP_3_ACTION
                                        }
                                    )
                                    WizardOptionRow(
                                        title = stringResource(R.string.trigger_long),
                                        subtitle = stringResource(R.string.wizard_trigger_long_desc),
                                        selected = selectedTrigger == TriggerType.LONG,
                                        enabled = true,
                                        onClick = {
                                            selectedTrigger = TriggerType.LONG
                                            step = WizardStep.STEP_3_ACTION
                                        }
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.wizard_step2_window_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HelperColors.TextPrimary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (windowFullClass.isNotBlank()) {
                                        WizardOptionRow(
                                            title = stringResource(R.string.wizard_window_scope_exact),
                                            subtitle = stringResource(
                                                R.string.wizard_window_scope_exact_desc,
                                                windowFullClass,
                                                windowPackage
                                            ),
                                            selected = windowClassPattern == windowFullClass,
                                            enabled = true,
                                            modifier = Modifier.focusRequester(stepFocus),
                                            onClick = {
                                                windowClassPattern = windowFullClass
                                                step = WizardStep.STEP_3_ACTION
                                            }
                                        )
                                    }
                                    WizardOptionRow(
                                        title = stringResource(R.string.wizard_window_scope_any, windowPackage),
                                        subtitle = stringResource(R.string.wizard_window_scope_any_desc),
                                        selected = windowClassPattern.isBlank(),
                                        enabled = true,
                                        modifier = if (windowFullClass.isBlank()) Modifier.focusRequester(stepFocus) else Modifier,
                                        onClick = {
                                            windowClassPattern = ""
                                            step = WizardStep.STEP_3_ACTION
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = { step = WizardStep.STEP_1_SOURCE },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(R.string.wizard_change_source),
                                        color = HelperColors.TextPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = stringResource(R.string.action_cancel),
                                            color = HelperColors.TextPrimary
                                        )
                                    }
                                    Button(
                                        onClick = { step = WizardStep.STEP_3_ACTION },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HelperColors.UiAccent,
                                            contentColor = HelperColors.UiOnAccent
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_next),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        WizardStep.STEP_3_ACTION -> {
                            Text(
                                text = stringResource(R.string.wizard_step3_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = HelperColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.wizard_step3_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HelperColors.TextSecondary
                            )

                            val actions = buildList {
                                if (launchableApps.isNotEmpty()) add(HelperActionType.LAUNCH_APP)
                                if (supportsTvInputMenu) add(HelperActionType.LAUNCH_TV_INPUT)
                                if (supportsHomeAction) add(HelperActionType.HOME)
                                if (bezelTvVerified) add(HelperActionType.LIBRARY)
                                if (supportsSystemSettings) add(HelperActionType.SETTINGS)
                                if (supportsWifiSettings) add(HelperActionType.WIFI)
                                add(HelperActionType.BACK)
                                if (supportsRecents) add(HelperActionType.RECENTS)
                                add(HelperActionType.MUTE)
                                add(HelperActionType.IGNORE)
                            }
                            var highlightedAction by remember(step, selectedAction) {
                                mutableStateOf(
                                    when (val current = selectedAction) {
                                        HelperActionType.INPUTS -> HelperActionType.LAUNCH_TV_INPUT
                                        null -> actions.firstOrNull() ?: HelperActionType.LAUNCH_APP
                                        else -> current
                                    }
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                actions.forEachIndexed { idx, action ->
                                    val isSelectedPill = selectedAction == action ||
                                        (action == HelperActionType.LAUNCH_TV_INPUT &&
                                            selectedAction == HelperActionType.INPUTS)
                                    ChoicePill(
                                        label = stringResource(helperActionLabelRes(action)),
                                        selected = isSelectedPill,
                                        modifier = if (idx == 0) Modifier.focusRequester(stepFocus) else Modifier,
                                        onFocused = { highlightedAction = action },
                                        onClick = {
                                            if (action == HelperActionType.LAUNCH_TV_INPUT) {
                                                if (selectedAction != HelperActionType.INPUTS) {
                                                    selectedAction = HelperActionType.LAUNCH_TV_INPUT
                                                }
                                                step = WizardStep.STEP_4_TARGET
                                            } else {
                                                selectedAction = action
                                                step = if (action == HelperActionType.LAUNCH_APP) {
                                                    WizardStep.STEP_4_TARGET
                                                } else {
                                                    WizardStep.STEP_5_SUMMARY
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = HelperColors.SurfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(helperActionDescriptionRes(highlightedAction)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HelperColors.UiTextSecondary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = { step = WizardStep.STEP_2_TRIGGER },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_previous_step),
                                        color = HelperColors.TextPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = stringResource(R.string.action_cancel),
                                            color = HelperColors.TextPrimary
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            step = if (needsTargetStep) {
                                                WizardStep.STEP_4_TARGET
                                            } else {
                                                WizardStep.STEP_5_SUMMARY
                                            }
                                        },
                                        enabled = selectedAction != null,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HelperColors.UiAccent,
                                            contentColor = HelperColors.UiOnAccent
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_next),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        WizardStep.STEP_4_TARGET -> {
                            val isAppTarget = selectedAction == HelperActionType.LAUNCH_APP
                            Text(
                                text = stringResource(
                                    if (isAppTarget) R.string.wizard_step4_app_title
                                    else R.string.wizard_step4_input_title
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = HelperColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.wizard_step4_tap_to_next),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HelperColors.TextSecondary
                            )

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 250.dp)
                                    .focusRequester(stepFocus),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isAppTarget) {
                                    items(launchableApps, key = { it.packageName }) { app ->
                                        TargetPickRow(
                                            title = app.label,
                                            subtitle = app.packageName,
                                            selected = selectedApp?.packageName == app.packageName,
                                            onClick = {
                                                selectedApp = app
                                                step = WizardStep.STEP_5_SUMMARY
                                            }
                                        )
                                    }
                                } else {
                                    items(tvInputs, key = { it.id }) { input ->
                                        TargetPickRow(
                                            title = input.label,
                                            subtitle = input.id,
                                            selected = selectedInputMode == TvInputTargetMode.PHYSICAL_PORT &&
                                                selectedInput?.id == input.id,
                                            onClick = {
                                                selectedAction = HelperActionType.LAUNCH_TV_INPUT
                                                selectedInputMode = TvInputTargetMode.PHYSICAL_PORT
                                                selectedInput = input
                                                step = WizardStep.STEP_5_SUMMARY
                                            }
                                        )
                                    }
                                    if (bezelTvVerified) {
                                        item(key = "bezeltv-inputs-list") {
                                            TargetPickRow(
                                                title = stringResource(R.string.rule_input_bezeltv_list),
                                                subtitle = stringResource(R.string.rule_input_bezeltv_desc),
                                                selected = selectedInputMode == TvInputTargetMode.BEZELTV_LIST,
                                                onClick = {
                                                    selectedAction = HelperActionType.INPUTS
                                                    selectedInputMode = TvInputTargetMode.BEZELTV_LIST
                                                    selectedInput = null
                                                    step = WizardStep.STEP_5_SUMMARY
                                                }
                                            )
                                        }
                                    }
                                    if (hasSystemInputSwitcher) {
                                        item(key = "system-inputs-list") {
                                            TargetPickRow(
                                                title = stringResource(R.string.rule_input_system_switcher),
                                                subtitle = stringResource(R.string.rule_input_system_desc),
                                                selected = selectedInputMode == TvInputTargetMode.SYSTEM_LIST,
                                                onClick = {
                                                    selectedAction = HelperActionType.LAUNCH_TV_INPUT
                                                    selectedInputMode = TvInputTargetMode.SYSTEM_LIST
                                                    selectedInput = null
                                                    step = WizardStep.STEP_5_SUMMARY
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = { step = WizardStep.STEP_3_ACTION },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_previous_step),
                                        color = HelperColors.TextPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = stringResource(R.string.action_cancel),
                                            color = HelperColors.TextPrimary
                                        )
                                    }
                                    Button(
                                        onClick = { step = WizardStep.STEP_5_SUMMARY },
                                        enabled = when (selectedAction) {
                                            HelperActionType.LAUNCH_APP -> selectedApp != null
                                            HelperActionType.INPUTS,
                                            HelperActionType.LAUNCH_TV_INPUT -> {
                                                selectedInputMode != null &&
                                                    (selectedInputMode != TvInputTargetMode.PHYSICAL_PORT ||
                                                        selectedInput != null)
                                            }
                                            else -> selectedAction != null
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HelperColors.UiAccent,
                                            contentColor = HelperColors.UiOnAccent
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_next),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        WizardStep.STEP_5_SUMMARY -> {
                            val currentAction = selectedAction ?: HelperActionType.IGNORE
                            val summaryActionLabelRes = if (currentAction == HelperActionType.INPUTS) {
                                R.string.action_type_launch_input
                            } else {
                                helperActionLabelRes(currentAction)
                            }
                            val localizedTrigger = stringResource(
                                if (selectedTrigger == TriggerType.LONG) R.string.trigger_long
                                else R.string.trigger_short
                            )
                            val localizedAction = stringResource(helperActionLabelRes(currentAction))
                            val localizedSystemInputs = stringResource(R.string.rule_input_system_switcher)
                            Text(
                                text = stringResource(R.string.wizard_step5_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = HelperColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.wizard_step5_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HelperColors.TextSecondary
                            )

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = HelperColors.SurfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SummaryDetailRow(
                                        label = stringResource(R.string.wizard_summary_source_label),
                                        value = if (sourceKind == RuleSourceKind.BUTTON) {
                                            val triggerLabel = stringResource(
                                                if (selectedTrigger == TriggerType.LONG) {
                                                    R.string.trigger_long
                                                } else {
                                                    R.string.trigger_short
                                                }
                                            )
                                            "${selectedKeyName.removePrefix("KEYCODE_")} (keyCode=$selectedKeyCode) · $triggerLabel"
                                        } else {
                                            val scopeText = if (windowClassPattern.isBlank()) {
                                                stringResource(R.string.wizard_window_scope_any, windowPackage)
                                            } else {
                                                "$windowPackage (${windowClassPattern.trim()})"
                                            }
                                            scopeText
                                        }
                                    )
                                    SummaryDetailRow(
                                        label = stringResource(R.string.wizard_summary_action_label),
                                        value = stringResource(summaryActionLabelRes)
                                    )
                                    if (needsTargetStep) {
                                        val destinationValue = when (selectedAction) {
                                            HelperActionType.LAUNCH_APP -> {
                                                selectedApp?.let { "${it.label} (${it.packageName})" } ?: "-"
                                            }
                                            HelperActionType.INPUTS -> stringResource(R.string.rule_input_bezeltv_list)
                                            else -> {
                                                selectedInput?.let { "${it.label} (${it.id})" }
                                                    ?: stringResource(R.string.rule_input_system_switcher)
                                            }
                                        }
                                        SummaryDetailRow(
                                            label = stringResource(R.string.wizard_summary_target_label),
                                            value = destinationValue
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        step = if (needsTargetStep) {
                                            WizardStep.STEP_4_TARGET
                                        } else {
                                            WizardStep.STEP_3_ACTION
                                        }
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_previous_step),
                                        color = HelperColors.TextPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = stringResource(R.string.action_cancel),
                                            color = HelperColors.TextPrimary
                                        )
                                    }
                                    Button(
                                        onClick = { saveRule(localizedTrigger, localizedAction, localizedSystemInputs) },
                                        enabled = selectedAction != HelperActionType.LAUNCH_APP || selectedApp != null,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HelperColors.UiAccent,
                                            contentColor = HelperColors.UiOnAccent
                                        ),
                                        modifier = Modifier.focusRequester(stepFocus)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_save_rule),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryDetailRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = HelperColors.UiAccent
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = HelperColors.TextPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Shared right-side drawer shell matching BezelTV's Settings drawers in Helper's Ice Slate palette.
 */
@Composable
private fun HelperRightDrawer(
    title: String,
    subtitle: String? = null,
    closeFocusRequester: FocusRequester = remember { FocusRequester() },
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusTrap()
            .background(HelperColors.BgOled.copy(alpha = 0.78f))
            .touchBackdropDismiss(onDismiss)
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = HelperColors.SurfaceContainer,
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .consumeTouchTap()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = HelperColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = HelperColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    var closeFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (closeFocused) HelperColors.TextPrimary else HelperColors.SurfaceContainerHigh,
                            contentColor = if (closeFocused) HelperColors.SurfaceTheme else HelperColors.TextPrimary
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .focusRequester(closeFocusRequester)
                            .onFocusChanged { closeFocused = it.isFocused }
                    ) {
                        Text(text = stringResource(R.string.action_close))
                    }
                }

                content()
            }
        }
    }
}

/**
 * Right-side drawer picker for choosing the Helper language in place without restarting.
 */
@Composable
fun HelperLanguagePickerDrawer(
    currentLocaleTag: String,
    supportedTags: List<String>,
    onSelectLocale: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialFocus = remember { FocusRequester() }
    val selectedIndex = remember(currentLocaleTag, supportedTags) {
        supportedTags.indexOf(currentLocaleTag).takeIf { it >= 0 } ?: 0
    }

    LaunchedEffect(selectedIndex) {
        withFrameNanos { }
        runCatching { initialFocus.requestFocus() }
    }

    HelperRightDrawer(
        title = stringResource(R.string.section_language_title),
        onDismiss = onDismiss
    ) {
        LazyColumn(
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = supportedTags,
                key = { _, tag -> tag.ifEmpty { "system" } }
            ) { index, tag ->
                val selected = tag == currentLocaleTag
                val label = if (tag.isEmpty()) {
                    stringResource(R.string.language_system)
                } else {
                    HelperLocaleManager.formatLocaleDisplayName(tag).ifEmpty { tag }
                }
                HelperLanguageChoiceRow(
                    label = label,
                    selected = selected,
                    onClick = {
                        onSelectLocale(tag)
                        onDismiss()
                    },
                    modifier = if (index == selectedIndex) {
                        Modifier.focusRequester(initialFocus)
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}

@Composable
private fun HelperLanguageChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (focused) HelperColors.SurfaceContainerHighest else HelperColors.SurfaceContainerHigh,
        border = when {
            focused -> BorderStroke(2.dp, HelperColors.UiAccentFocusRing)
            selected -> BorderStroke(1.5.dp, HelperColors.UiAccentMuted)
            else -> null
        },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
                color = HelperColors.UiTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .border(
                        width = 1.5.dp,
                        color = when {
                            selected -> HelperColors.UiAccent
                            focused -> HelperColors.UiTextPrimary
                            else -> HelperColors.UiBorderSubtle
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(HelperColors.UiAccent)
                    )
                }
            }
        }
    }
}

/**
 * Shared offline QR canvas box used by website and update guide drawers.
 */
@Composable
private fun OfflineQrBox(url: String) {
    val qrMatrix = remember(url) { QrMatrixGenerator.encode(url) }
    Box(
        modifier = Modifier
            .size(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = qrMatrix.size
            val cell = size.minDimension / count
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (qrMatrix[r][c]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell + 0.5f, cell + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Right-side drawer presenting the offline QR code for https://bezeltv.app/,
 * matching BezelTV's WebsiteQrDialog layout in Helper's Ice Slate palette.
 */
@Composable
fun HelperWebsiteQrDrawer(
    url: String,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    HelperRightDrawer(
        title = stringResource(R.string.settings_website_label),
        subtitle = stringResource(R.string.settings_website_qr_hint),
        closeFocusRequester = closeFocus,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OfflineQrBox(url = url)

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = url,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                color = HelperColors.UiTextPrimary,
                textAlign = TextAlign.Center
            )
        }

        var browserFocused by remember { mutableStateOf(false) }
        Button(
            onClick = onOpenInBrowser,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (browserFocused) HelperColors.TextPrimary else HelperColors.SurfaceContainerHigh,
                contentColor = if (browserFocused) HelperColors.SurfaceTheme else HelperColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { browserFocused = it.isFocused }
        ) {
            Text(text = stringResource(R.string.settings_website_open_browser))
        }
    }
}

/**
 * Right-side drawer showing how to update BezelTV Helper (offline QR to https://bezeltv.app/helper
 * plus supported distribution channels and reassurance that rules/settings are preserved).
 */
@Composable
fun HelperUpdateGuideDrawer(
    url: String,
    installedVersionName: String,
    availableVersionName: String,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { closeFocus.requestFocus() }
    }

    HelperRightDrawer(
        title = stringResource(R.string.update_drawer_title),
        subtitle = stringResource(
            R.string.update_drawer_subtitle,
            installedVersionName,
            availableVersionName
        ),
        closeFocusRequester = closeFocus,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OfflineQrBox(url = url)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = url,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                color = HelperColors.UiTextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.update_drawer_channels),
                style = MaterialTheme.typography.bodySmall,
                color = HelperColors.UiTextSecondary,
                textAlign = TextAlign.Center
            )
        }

        var browserFocused by remember { mutableStateOf(false) }
        Button(
            onClick = onOpenInBrowser,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (browserFocused) HelperColors.TextPrimary else HelperColors.SurfaceContainerHigh,
                contentColor = if (browserFocused) HelperColors.SurfaceTheme else HelperColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { browserFocused = it.isFocused }
        ) {
            Text(text = stringResource(R.string.settings_website_open_browser))
        }
    }
}

@Composable
private fun WizardOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = when {
            !enabled -> HelperColors.SurfaceContainerLow
            focused -> HelperColors.SurfaceContainerHighest
            selected -> HelperColors.UiAccentContainer
            else -> HelperColors.UiSurfaceElevated
        },
        border = when {
            focused && enabled -> BorderStroke(2.dp, HelperColors.UiAccentFocusRing)
            selected && enabled -> BorderStroke(1.5.dp, HelperColors.UiAccentMuted)
            else -> null
        },
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.42f)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected && enabled && !focused) HelperColors.UiOnAccentContainer else HelperColors.UiTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HelperColors.UiTextSecondary
            )
        }
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (selected) 50 else 30)
    Surface(
        onClick = onClick,
        shape = shape,
        color = when {
            selected -> HelperColors.UiAccentContainer
            focused -> HelperColors.SurfaceContainerHighest
            else -> HelperColors.UiSurfaceElevated
        },
        border = BorderStroke(
            width = if (focused || selected) 1.8.dp else 1.dp,
            color = when {
                focused -> HelperColors.UiAccentFocusRing
                selected -> HelperColors.UiAccentMuted
                else -> HelperColors.UiBorderSubtle
            }
        ),
        modifier = modifier.onFocusChanged {
            focused = it.isFocused
            if (it.isFocused) onFocused()
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            softWrap = false,
            color = when {
                focused -> HelperColors.UiAccentFocusRing
                selected -> HelperColors.UiOnAccentContainer
                else -> HelperColors.UiTextPrimary
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun TargetPickRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = when {
            focused -> HelperColors.SurfaceContainerHighest
            selected -> HelperColors.UiAccentContainer
            else -> HelperColors.UiSurfaceElevated
        },
        border = if (focused) BorderStroke(2.dp, HelperColors.UiAccentFocusRing) else null,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected && !focused) HelperColors.UiOnAccentContainer else HelperColors.UiTextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = HelperColors.UiTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun helperActionDescriptionRes(action: HelperActionType): Int = when (action) {
    HelperActionType.LAUNCH_APP -> R.string.action_desc_launch_app
    HelperActionType.LAUNCH_TV_INPUT -> R.string.action_desc_launch_input
    HelperActionType.HOME -> R.string.action_desc_home
    HelperActionType.LIBRARY -> R.string.action_desc_library
    HelperActionType.INPUTS -> R.string.action_desc_inputs
    HelperActionType.SETTINGS -> R.string.action_desc_settings
    HelperActionType.WIFI -> R.string.action_desc_wifi
    HelperActionType.BACK -> R.string.action_desc_back
    HelperActionType.RECENTS -> R.string.action_desc_recents
    HelperActionType.MUTE -> R.string.action_desc_mute
    HelperActionType.IGNORE -> R.string.action_desc_ignore
}
