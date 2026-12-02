/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lunaris.dolby.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.ui.components.AnimatedWaveformBanner
import org.lunaris.dolby.ui.components.DolbyPageHeading
import org.lunaris.dolby.ui.components.DolbyTopAppBar
import org.lunaris.dolby.ui.components.expressivePress
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback
import org.lunaris.dolby.viper.effect.EffectState
import org.lunaris.dolby.viper.ui.components.ConfirmDialog
import org.lunaris.dolby.viper.ui.screens.debug.DebugLogDialog
import org.lunaris.dolby.viper.ui.screens.device.DeviceDialog
import org.lunaris.dolby.viper.ui.screens.main.*
import org.lunaris.dolby.viper.ui.screens.preset.PresetDialog
import org.lunaris.dolby.viper.ui.screens.settings.AppFilterDialog
import org.lunaris.dolby.viper.ui.screens.settings.SettingsDialog
import org.lunaris.dolby.viper.ui.screens.status.DriverStatusDialog
import org.lunaris.dolby.viper.ui.viewmodel.ViperViewModel
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ModernV4AScreen(
    viewModel: ViperViewModel,
    navController: NavController,
    bottomPadding: Dp = 0.dp,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.saveSettingsOnBackground()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val presets by viewModel.presetList.collectAsStateWithLifecycle()
    val deviceSettings by viewModel.deviceSettingsList.collectAsStateWithLifecycle()
    val driverStatus by viewModel.driverStatus.collectAsStateWithLifecycle()
    val autoStart by viewModel.autoStartEnabled.collectAsStateWithLifecycle()
    val globalMode by viewModel.globalModeEnabled.collectAsStateWithLifecycle()
    val aidlMode by viewModel.aidlModeEnabled.collectAsStateWithLifecycle()
    val debugMode by viewModel.debugModeEnabled.collectAsStateWithLifecycle()
    val excludedApps by viewModel.excludedApps.collectAsStateWithLifecycle()
    val includedApps by viewModel.includedApps.collectAsStateWithLifecycle()
    val appFilterMode by viewModel.appFilterMode.collectAsStateWithLifecycle()

    var showPresetDialog by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember(state.activeDeviceId) { mutableStateOf(false) }
    var showDriverStatusDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showDebugLog by remember { mutableStateOf(false) }
    var showDeviceDialog by remember { mutableStateOf(false) }
    var showAppFilterDialog by remember { mutableStateOf(false) }
    var showActions by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val showTitle by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }

    val context = LocalContext.current
    val appVersionName =
        remember {
            try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
            } catch (_: Exception) {
                ""
            }
        }

    val clearAllProgressStr = stringResource(R.string.preset_clear_all_progress)
    val clearedStr = stringResource(R.string.preset_cleared)

    if (showAppFilterDialog) {
        AppFilterDialog(
            filterMode = appFilterMode,
            onFilterModeChange = viewModel::setAppFilterMode,
            excludedApps = excludedApps,
            includedApps = includedApps,
            onToggleExcluded = viewModel::setAppExcluded,
            onToggleIncluded = viewModel::setAppIncluded,
            loadInstalledApps = viewModel::loadInstalledApps,
            onDismiss = { showAppFilterDialog = false },
        )
    }

    if (showPresetDialog) {
        PresetDialog(
            presets = presets,
            onSave = viewModel::savePreset,
            onLoad = { id ->
                viewModel.loadPreset(id)
                showPresetDialog = false
            },
            onDelete = viewModel::deletePreset,
            onRename = viewModel::renamePreset,
            onUpdate = viewModel::updatePreset,
            onClearAll = {
                viewModel.clearAllPresets(
                    notificationTitle = clearAllProgressStr,
                    successStr = clearedStr,
                ) { count ->
                    Toast.makeText(context, "$clearedStr: $count", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showPresetDialog = false },
        )
    }

    if (showResetAllConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.reset_all_effects_title),
            body = stringResource(R.string.reset_all_effects_confirm, state.activeDeviceName),
            confirmLabel = stringResource(R.string.action_reset),
            destructive = true,
            onConfirm = {
                viewModel.resetAllEffects()
                showResetAllConfirm = false
            },
            onDismiss = { showResetAllConfirm = false },
        )
    }

    if (showDriverStatusDialog) {
        LaunchedEffect(Unit) {
            while (true) {
                viewModel.queryDriverStatus()
                delay(500.milliseconds)
            }
        }
        DriverStatusDialog(
            driverStatus = driverStatus,
            onDismiss = { showDriverStatusDialog = false },
        )
    }

    if (showDebugLog) {
        DebugLogDialog(
            onDisableDebug = {
                viewModel.disableDebugMode()
                showDebugLog = false
            },
            onDismiss = { showDebugLog = false },
        )
    }

    if (showDeviceDialog) {
        DeviceDialog(
            devices = deviceSettings,
            activeDeviceId = state.activeDeviceId,
            onRename = viewModel::renameDevice,
            onLoad = viewModel::loadDevicePreset,
            onUpdate = viewModel::saveDevicePreset,
            onDelete = viewModel::deleteDeviceSettings,
            onDismiss = { showDeviceDialog = false },
        )
    }

    val importSuccessStr = stringResource(R.string.import_success)
    val importFailedStr = stringResource(R.string.import_failed)
    val importPresetStr = stringResource(R.string.settings_import_preset)
    val importPresetLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importPresetFiles(uris, notificationTitle = importPresetStr, successStr = importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }

    val importKernelStr = stringResource(R.string.settings_import_kernel)
    val importKernelLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importKernels(uris, notificationTitle = importKernelStr, successStr = importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }

    val importVdcStr = stringResource(R.string.settings_import_vdc)
    val importVdcLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importVdcs(uris, notificationTitle = importVdcStr, successStr = importSuccessStr) { success ->
                    val msg = if (success) importSuccessStr else importFailedStr
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }

    if (showSettingsDialog) {
        LaunchedEffect(Unit) { viewModel.queryDriverStatus() }
        SettingsDialog(
            autoStartEnabled = autoStart,
            globalModeEnabled = globalMode,
            appFilterMode = appFilterMode,
            excludedAppsCount = excludedApps.size,
            includedAppsCount = includedApps.size,
            aidlModeActive = aidlMode,
            debugModeEnabled = debugMode,
            onGlobalModeChanged = viewModel::toggleGlobalMode,
            onOpenAppFilter = { showAppFilterDialog = true },
            driverStatus = driverStatus,
            appVersionName = appVersionName,
            onAutoStartChanged = viewModel::toggleAutoStart,
            onImportPreset = { importPresetLauncher.launch(arrayOf("application/json")) },
            onImportKernel = {
                importKernelLauncher.launch(
                    arrayOf(
                        "audio/*",
                        "application/octet-stream",
                        "*/*",
                    ),
                )
            },
            onDebugUnlocked = viewModel::enableDebugMode,
            onImportVdc = { importVdcLauncher.launch(arrayOf("*/*")) },
            onDismiss = { showSettingsDialog = false },
        )
    }

    val activeDevice = remember(deviceSettings, state.activeDeviceId) {
        deviceSettings.find { it.deviceId == state.activeDeviceId }
    }
    val isHeadphone = activeDevice?.isHeadphone ?: (state.activeDeviceId != "speaker")

    Scaffold(
        topBar = {
            DolbyTopAppBar(
                title = stringResource(R.string.v4a_title),
                showTitle = showTitle,
                scrolled = isScrolled,
                actions = {
                    FilledTonalIconButton(
                        onClick = { showDeviceDialog = true },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SpeakerGroup,
                            contentDescription = stringResource(R.string.menu_devices),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { showPresetDialog = true },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = stringResource(R.string.menu_presets),
                        )
                    }
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        FilledTonalIconButton(
                            onClick = { showActions = true },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.dolby_more_options),
                            )
                        }
                        DropdownMenu(
                            expanded = showActions,
                            onDismissRequest = { showActions = false },
                            shape = MaterialTheme.shapes.large,
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_driver_status)) },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                onClick = {
                                    showActions = false
                                    showDriverStatusDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_settings)) },
                                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                onClick = {
                                    showActions = false
                                    showSettingsDialog = true
                                },
                            )
                            if (debugMode) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.debug_log_title)) },
                                    leadingIcon = { Icon(Icons.Rounded.BugReport, contentDescription = null) },
                                    onClick = {
                                        showActions = false
                                        showDebugLog = true
                                    },
                                )
                            }
                            val canReset = state.activeDeviceId.isNotEmpty()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.action_reset_all_effects),
                                        color = if (canReset) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        tint = if (canReset) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        },
                                    )
                                },
                                enabled = canReset,
                                onClick = {
                                    showActions = false
                                    showResetAllConfirm = true
                                },
                            )
                        }
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { paddingValues ->
        val targetAlpha = if (state.masterEnable) 1f else 0.45f
        val alpha by animateFloatAsState(
            targetValue = targetAlpha,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "effectListAlpha",
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            state = listState,
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 8.dp,
                end = 20.dp,
                bottom = 16.dp + bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                DolbyPageHeading(
                    title = stringResource(R.string.v4a_title),
                    subtitle = stringResource(R.string.v4a_subtitle),
                )
            }

            item {
                V4AMainCard(
                    enabled = state.masterEnable,
                    activeDeviceName = state.activeDeviceName,
                    isHeadphone = isHeadphone,
                    driverStatus = driverStatus,
                    onEnabledChange = { viewModel.setMasterEnabled(it) },
                )
            }

            // Virtualized effect section items
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { MasterLimiterRows(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { PlaybackGainSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { LUFSTargetingSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { MultibandCompressorSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { FetCompressorSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { DdcSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { SpectrumExtensionSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { EqualizerSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { DynamicEqSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { ConvolverSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { FieldSurroundSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { DiffSurroundSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { StereoImagerSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { HeadphoneSurroundSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { ReverberationSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { DynamicSystemSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { TubeSimulatorSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { PsychoacousticBassSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { ViperBassSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { ViperBassMonoSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { ViperClaritySection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { AuditoryProtectionSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { AnalogXSection(state, viewModel) } }
            item { Box(Modifier.graphicsLayer { this.alpha = alpha }) { SpeakerOptSection(state, viewModel) } }
        }
    }
}

@Composable
fun V4AMainCard(
    enabled: Boolean,
    activeDeviceName: String,
    isHeadphone: Boolean,
    driverStatus: DriverStatus,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4a_master_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4a_master_content",
    )
    val logoContainerColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4a_logo_bg",
    )
    val logoTintColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4a_logo_tint",
    )
    val waveBarColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4a_wave_bar",
    )
    val waveAccentColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "v4a_wave_accent",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "v4a_logo_scale",
    )
    val logoRotation by animateFloatAsState(
        targetValue = if (enabled) 0f else -8f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "v4a_logo_rotation",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(interactionSource = interactionSource, scaleDown = 0.98f),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
        border = if (!enabled) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .toggleable(
                    value = enabled,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Switch,
                    onValueChange = {
                        scope.launch {
                            haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK)
                        }
                        onEnabledChange(it)
                    },
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Surface(
                    shape = if (enabled) {
                        MaterialShapes.Cookie9Sided.toShape()
                    } else {
                        RoundedCornerShape(24.dp)
                    },
                    color = logoContainerColor,
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            scaleX = logoScale
                            scaleY = logoScale
                            rotationZ = logoRotation
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_qs_master),
                            contentDescription = null,
                            tint = logoTintColor,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                AnimatedWaveformBanner(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    barColor = waveBarColor,
                    accentColor = waveAccentColor,
                    barCount = 28,
                    animated = enabled,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.master_enable),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    val statusMotionScheme = MaterialTheme.motionScheme
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedContent(
                            targetState = stringResource(if (enabled) R.string.dolby_on else R.string.dolby_off),
                            transitionSpec = {
                                fadeIn(statusMotionScheme.fastEffectsSpec()) togetherWith
                                    fadeOut(statusMotionScheme.fastEffectsSpec())
                            },
                            label = "v4a_status_text",
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = if (enabled) {
                                    contentColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        if (activeDeviceName.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = if (enabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (enabled) {
                                    contentColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isHeadphone) {
                                            Icons.Rounded.Headphones
                                        } else {
                                            Icons.Rounded.Speaker
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = activeDeviceName,
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        val driverDotColor = when {
                            !driverStatus.installed -> MaterialTheme.colorScheme.error
                            enabled -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = CircleShape,
                            color = when {
                                !driverStatus.installed -> MaterialTheme.colorScheme.errorContainer
                                enabled -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = when {
                                !driverStatus.installed -> MaterialTheme.colorScheme.onErrorContainer
                                enabled -> contentColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Canvas(modifier = Modifier.size(6.dp)) {
                                    drawCircle(driverDotColor)
                                }
                                Text(
                                    text = stringResource(
                                        if (driverStatus.installed) {
                                            R.string.v4a_driver_connected
                                        } else {
                                            R.string.v4a_driver_disconnected
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = null,
                    thumbContent = {
                        val thumbMotionScheme = MaterialTheme.motionScheme
                        AnimatedContent(
                            targetState = enabled,
                            transitionSpec = {
                                (scaleIn(thumbMotionScheme.fastSpatialSpec()) +
                                    fadeIn(thumbMotionScheme.fastEffectsSpec()))
                                    .togetherWith(
                                        scaleOut(thumbMotionScheme.fastSpatialSpec()) +
                                            fadeOut(thumbMotionScheme.fastEffectsSpec()),
                                    )
                            },
                            label = "v4a_hero_switch_icon",
                        ) { isChecked ->
                            Icon(
                                imageVector = if (isChecked) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize),
                            )
                        }
                    },
                )
            }
        }
    }
}
