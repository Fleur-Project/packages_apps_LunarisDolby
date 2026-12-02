@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.lunaris.dolby.R
import org.lunaris.dolby.viper.data.repository.ViperRepository
import org.lunaris.dolby.viper.ui.components.ActionRow
import org.lunaris.dolby.viper.ui.components.DialogCard
import org.lunaris.dolby.viper.ui.components.DialogSectionLabel
import org.lunaris.dolby.viper.ui.components.ExpressiveViperDialog
import org.lunaris.dolby.viper.ui.components.IndicatorInfoRow
import org.lunaris.dolby.viper.ui.components.InfoRow
import org.lunaris.dolby.viper.ui.components.NavRow
import org.lunaris.dolby.viper.ui.components.RowDivider
import org.lunaris.dolby.viper.ui.components.ToggleRow
import org.lunaris.dolby.viper.ui.screens.main.DriverStatus

@Composable
fun SettingsDialog(
    autoStartEnabled: Boolean,
    globalModeEnabled: Boolean,
    appFilterMode: String,
    excludedAppsCount: Int,
    includedAppsCount: Int,
    aidlModeActive: Boolean,
    debugModeEnabled: Boolean,
    driverStatus: DriverStatus,
    appVersionName: String,
    onAutoStartChanged: (Boolean) -> Unit,
    onGlobalModeChanged: (Boolean) -> Unit,
    onOpenAppFilter: () -> Unit,
    onImportPreset: () -> Unit,
    onImportKernel: () -> Unit,
    onDebugUnlocked: () -> Unit,
    onImportVdc: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tapCount = remember { mutableIntStateOf(0) }
    val debugModeEnabledStr = stringResource(R.string.debug_mode_enabled)
    val debugAlreadyEnabledStr = stringResource(R.string.debug_already_enabled)

    ExpressiveViperDialog(
        title = stringResource(R.string.menu_settings),
        icon = Icons.Rounded.Settings,
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            DialogSectionLabel(label = stringResource(R.string.settings_general_section))
            DialogCard {
                ToggleRow(
                    label = stringResource(R.string.settings_auto_start),
                    subtitle = stringResource(R.string.settings_auto_start_desc),
                    checked = autoStartEnabled,
                    onCheckedChange = onAutoStartChanged,
                )
                RowDivider()
                ToggleRow(
                    label = stringResource(R.string.settings_global_mode),
                    subtitle = stringResource(R.string.settings_global_mode_desc),
                    checked = globalModeEnabled,
                    onCheckedChange = onGlobalModeChanged,
                )
                if (!globalModeEnabled) {
                    RowDivider()
                    val isIncludeMode = appFilterMode == ViperRepository.FILTER_MODE_INCLUDE
                    NavRow(
                        label = stringResource(R.string.settings_per_app_filter),
                        subtitle =
                            if (isIncludeMode) {
                                stringResource(R.string.settings_app_filter_include_summary, includedAppsCount)
                            } else {
                                stringResource(R.string.settings_app_filter_exclude_summary, excludedAppsCount)
                            },
                        leadingIcon = Icons.Rounded.Apps,
                        onClick = onOpenAppFilter,
                    )
                }
            }

            DialogSectionLabel(label = stringResource(R.string.settings_files_section))
            DialogCard {
                ActionRow(
                    label = stringResource(R.string.settings_import_preset),
                    subtitle = stringResource(R.string.settings_import_preset_desc),
                    icon = Icons.Rounded.LibraryMusic,
                    onClick = onImportPreset,
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.settings_import_kernel),
                    subtitle = stringResource(R.string.settings_import_kernel_desc),
                    icon = Icons.Rounded.Waves,
                    onClick = onImportKernel,
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.settings_import_vdc),
                    subtitle = stringResource(R.string.settings_import_vdc_desc),
                    icon = Icons.Rounded.SettingsInputComponent,
                    onClick = onImportVdc,
                )
            }

            DialogSectionLabel(label = stringResource(R.string.settings_about_section))
            DialogCard {
                InfoRow(
                    label = stringResource(R.string.settings_driver_version),
                    value = if (driverStatus.installed) driverStatus.versionName else "—",
                    onClick = {
                        if (debugModeEnabled) {
                            Toast.makeText(context, debugAlreadyEnabledStr, Toast.LENGTH_SHORT).show()
                        } else {
                            tapCount.intValue++
                            if (tapCount.intValue >= 7) {
                                tapCount.intValue = 0
                                onDebugUnlocked()
                                Toast.makeText(context, debugModeEnabledStr, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.settings_driver_arch),
                    value = if (driverStatus.installed) driverStatus.architecture else "—",
                )
                if (aidlModeActive) {
                    RowDivider()
                    IndicatorInfoRow(
                        label = stringResource(R.string.settings_aidl_mode),
                        indicatorColor = MaterialTheme.colorScheme.primary,
                    )
                }
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.settings_app_version),
                    value = appVersionName,
                )
            }
        }
    }
}
