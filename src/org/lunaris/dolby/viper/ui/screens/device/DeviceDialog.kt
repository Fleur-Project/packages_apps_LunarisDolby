@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.screens.device

import android.text.format.DateUtils
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import org.lunaris.dolby.R
import org.lunaris.dolby.viper.data.model.DeviceSettings
import org.lunaris.dolby.viper.ui.components.ConfirmDialog
import org.lunaris.dolby.viper.ui.components.DialogCard
import org.lunaris.dolby.viper.ui.components.DialogEmptyState
import org.lunaris.dolby.viper.ui.components.DialogIconActionRow
import org.lunaris.dolby.viper.ui.components.ExpressiveViperDialog
import org.lunaris.dolby.viper.ui.components.IconActionItem
import org.lunaris.dolby.viper.ui.components.InfoRow
import org.lunaris.dolby.viper.ui.components.InputDialog
import org.lunaris.dolby.viper.ui.components.NavRow
import org.lunaris.dolby.viper.ui.components.RowDivider
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun DeviceDialog(
    devices: List<DeviceSettings>,
    activeDeviceId: String,
    onRename: (String, String) -> Unit,
    onLoad: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedDeviceId by remember { mutableStateOf<String?>(null) }
    var renamingDeviceId by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var updateTargetDevice by remember { mutableStateOf<DeviceSettings?>(null) }
    var showLoadConfirm by remember { mutableStateOf(false) }
    var loadTargetDevice by remember { mutableStateOf<DeviceSettings?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteTargetDevice by remember { mutableStateOf<DeviceSettings?>(null) }

    val selectedDevice = selectedDeviceId?.let { id -> devices.find { it.deviceId == id } }

    if (renamingDeviceId != null) {
        InputDialog(
            title = stringResource(R.string.device_rename_title),
            initialValue = renameInput,
            confirmLabel = stringResource(R.string.action_rename),
            onConfirm = { name ->
                onRename(renamingDeviceId!!, name)
                renamingDeviceId = null
            },
            onDismiss = { renamingDeviceId = null },
        )
    }

    if (showUpdateConfirm && updateTargetDevice != null) {
        val target = updateTargetDevice!!
        ConfirmDialog(
            title = stringResource(R.string.device_update_title),
            body = stringResource(R.string.device_update_confirm, target.deviceName),
            confirmLabel = stringResource(R.string.action_update),
            onConfirm = {
                onUpdate(target.deviceId)
                showUpdateConfirm = false
            },
            onDismiss = { showUpdateConfirm = false },
        )
    }

    if (showLoadConfirm && loadTargetDevice != null) {
        val target = loadTargetDevice!!
        ConfirmDialog(
            title = stringResource(R.string.device_load_title),
            body = stringResource(R.string.device_load_confirm, target.deviceName),
            confirmLabel = stringResource(R.string.action_load),
            onConfirm = {
                onLoad(target.deviceId)
                showLoadConfirm = false
            },
            onDismiss = { showLoadConfirm = false },
        )
    }

    if (showDeleteConfirm && deleteTargetDevice != null) {
        val target = deleteTargetDevice!!
        ConfirmDialog(
            title = stringResource(R.string.device_delete_title),
            body = stringResource(R.string.device_delete_confirm, target.deviceName),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onDelete(target.deviceId)
                selectedDeviceId = null
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    ExpressiveViperDialog(
        title = selectedDevice?.deviceName ?: stringResource(R.string.device_dialog_title),
        subtitle = if (selectedDevice != null) {
            deviceTypeName(selectedDevice)
        } else {
            null
        },
        icon = Icons.Rounded.SpeakerGroup,
        onBack = if (selectedDevice != null) ({ selectedDeviceId = null }) else null,
        headerAction = if (selectedDevice != null) {
            {
                FilledTonalIconButton(
                    onClick = {
                        renameInput = selectedDevice.deviceName
                        renamingDeviceId = selectedDevice.deviceId
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_rename),
                    )
                }
            }
        } else null,
        onDismiss = onDismiss,
    ) {
        if (selectedDevice != null) {
            DeviceDetailView(
                device = selectedDevice,
                isActive = selectedDevice.deviceId == activeDeviceId,
                onLoad = {
                    loadTargetDevice = selectedDevice
                    showLoadConfirm = true
                },
                onUpdate = {
                    updateTargetDevice = selectedDevice
                    showUpdateConfirm = true
                },
                onDelete = {
                    deleteTargetDevice = selectedDevice
                    showDeleteConfirm = true
                },
            )
        } else {
            DeviceListView(
                devices = devices,
                activeDeviceId = activeDeviceId,
                onSelect = { selectedDeviceId = it.deviceId },
            )
        }
    }
}

@Composable
private fun DeviceListView(
    devices: List<DeviceSettings>,
    activeDeviceId: String,
    onSelect: (DeviceSettings) -> Unit,
) {
    if (devices.isEmpty()) {
        DialogEmptyState(
            text = stringResource(R.string.device_no_devices),
            icon = Icons.Rounded.SpeakerGroup,
        )
        return
    }

    val sorted =
        remember(devices, activeDeviceId) {
            devices.sortedWith(
                compareByDescending<DeviceSettings> { it.deviceId == activeDeviceId }
                    .thenByDescending { it.lastConnected },
            )
        }

    DialogCard {
        LazyColumn {
            itemsIndexed(sorted, key = { _, device -> device.deviceId }) { index, device ->
                DeviceNavRow(
                    device = device,
                    isActive = device.deviceId == activeDeviceId,
                    onSelect = { onSelect(device) },
                )
                if (index != sorted.lastIndex) {
                    RowDivider()
                }
            }
        }
    }
}

@Composable
private fun DeviceNavRow(
    device: DeviceSettings,
    isActive: Boolean,
    onSelect: () -> Unit,
) {
    NavRow(
        label = device.deviceName,
        subtitle =
            if (isActive) {
                stringResource(R.string.status_active)
            } else {
                DateUtils
                    .getRelativeTimeSpanString(
                        device.lastConnected,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString()
            },
        onClick = onSelect,
        leadingIcon = deviceIcon(device),
        statusColor = if (isActive) MaterialTheme.colorScheme.primary else null,
    )
}

private val BUILTIN_DEVICE_IDS = setOf("speaker", "wired_headphone")

@Composable
private fun DeviceDetailView(
    device: DeviceSettings,
    isActive: Boolean,
    onLoad: () -> Unit,
    onUpdate: () -> Unit,
    onDelete: () -> Unit,
) {
    val isBuiltIn = device.deviceId in BUILTIN_DEVICE_IDS
    val canDelete = !isActive && !isBuiltIn
    DialogCard {
        InfoRow(
            label = stringResource(R.string.device_label_type),
            value = deviceTypeName(device),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.device_label_address),
            value = if (device.deviceId == "speaker" || device.deviceId == "wired_headphone") "-" else device.deviceId,
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.label_mode),
            value =
                if (device.isHeadphone) {
                    stringResource(R.string.device_mode_headphone)
                } else {
                    stringResource(R.string.device_mode_speaker)
                },
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.device_label_last_conn),
            value =
                if (isActive) {
                    "-"
                } else {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", LocalLocale.current.platformLocale)
                        .format(Date(device.lastConnected))
                },
        )
        RowDivider()
        DialogIconActionRow {
            IconActionItem(
                icon = Icons.Rounded.SettingsBackupRestore,
                label = stringResource(R.string.action_load),
                onClick = onLoad,
            )
            IconActionItem(
                icon = Icons.Rounded.Sync,
                label = stringResource(R.string.action_update),
                onClick = onUpdate,
            )
            IconActionItem(
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.action_delete),
                onClick = onDelete,
                enabled = canDelete,
                tint =
                    if (!canDelete) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    } else {
                        MaterialTheme.colorScheme.error
                    },
            )
        }
    }
}

private fun deviceIcon(device: DeviceSettings) =
    when {
        device.isHeadphone -> Icons.Rounded.Headphones
        else -> Icons.Rounded.Speaker
    }

@Composable
private fun deviceTypeName(device: DeviceSettings): String =
    when {
        device.deviceId == "speaker" -> stringResource(R.string.device_type_speaker)
        device.deviceId == "wired_headphone" -> stringResource(R.string.device_type_wired)
        device.isHeadphone -> stringResource(R.string.device_type_bluetooth)
        else -> stringResource(R.string.device_type_speaker)
    }
