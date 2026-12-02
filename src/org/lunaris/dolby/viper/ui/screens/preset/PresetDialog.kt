@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.screens.preset

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.lunaris.dolby.R
import org.lunaris.dolby.viper.data.model.Preset
import org.lunaris.dolby.viper.ui.components.ConfirmDialog
import org.lunaris.dolby.viper.ui.components.DialogButtonRow
import org.lunaris.dolby.viper.ui.components.DialogCard
import org.lunaris.dolby.viper.ui.components.DialogEmptyState
import org.lunaris.dolby.viper.ui.components.DialogIconActionRow
import org.lunaris.dolby.viper.ui.components.DialogListCard
import org.lunaris.dolby.viper.ui.components.ExpressiveViperDialog
import org.lunaris.dolby.viper.ui.components.IconActionItem
import org.lunaris.dolby.viper.ui.components.InfoRow
import org.lunaris.dolby.viper.ui.components.InputDialog
import org.lunaris.dolby.viper.ui.components.NavRow
import org.lunaris.dolby.viper.ui.components.RowDivider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PresetDialog(
    presets: List<Preset>,
    onSave: (String) -> Unit,
    onLoad: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onRename: (Long, String) -> Unit,
    onUpdate: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showSaveInput by remember { mutableStateOf(false) }
    var renamingId by remember { mutableLongStateOf(-1L) }
    var renameInitialName by remember { mutableStateOf("") }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var updateTarget by remember { mutableStateOf<Preset?>(null) }
    var loadTarget by remember { mutableStateOf<Preset?>(null) }
    var deleteTarget by remember { mutableStateOf<Preset?>(null) }
    var selectedPresetId by remember { mutableLongStateOf(-1L) }

    val selectedPreset = presets.find { it.id == selectedPresetId }

    if (showSaveInput) {
        InputDialog(
            title = stringResource(R.string.preset_save_title),
            initialValue = "",
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { name ->
                onSave(name)
                showSaveInput = false
            },
            onDismiss = { showSaveInput = false },
            placeholder = stringResource(R.string.preset_name_hint),
        )
    }

    if (renamingId >= 0) {
        InputDialog(
            title = stringResource(R.string.preset_rename_title),
            initialValue = renameInitialName,
            confirmLabel = stringResource(R.string.action_rename),
            onConfirm = { name ->
                onRename(renamingId, name)
                renamingId = -1L
            },
            onDismiss = { renamingId = -1L },
        )
    }

    if (showClearAllConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.preset_clear_all_title),
            body = stringResource(R.string.preset_clear_all_confirm, presets.size),
            confirmLabel = stringResource(R.string.preset_clear_all),
            destructive = true,
            onConfirm = {
                onClearAll()
                showClearAllConfirm = false
            },
            onDismiss = { showClearAllConfirm = false },
        )
    }

    updateTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.preset_update_title),
            body = stringResource(R.string.preset_update_confirm, target.name),
            confirmLabel = stringResource(R.string.action_update),
            onConfirm = {
                onUpdate(target.id)
                updateTarget = null
            },
            onDismiss = { updateTarget = null },
        )
    }

    loadTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.preset_load_title),
            body = stringResource(R.string.preset_load_confirm, target.name),
            confirmLabel = stringResource(R.string.action_load),
            onConfirm = {
                onLoad(target.id)
                loadTarget = null
            },
            onDismiss = { loadTarget = null },
        )
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.preset_delete_title),
            body = stringResource(R.string.preset_delete_confirm, target.name),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onDelete(target.id)
                if (selectedPresetId == target.id) {
                    selectedPresetId = -1L
                }
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }

    ExpressiveViperDialog(
        title = selectedPreset?.name ?: stringResource(R.string.menu_presets),
        icon = Icons.Rounded.LibraryMusic,
        onBack = if (selectedPreset != null) ({ selectedPresetId = -1L }) else null,
        headerAction = if (selectedPreset != null) {
            {
                FilledTonalIconButton(
                    onClick = {
                        renameInitialName = selectedPreset.name
                        renamingId = selectedPreset.id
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
        footer = if (selectedPreset == null) {
            {
                DialogButtonRow {
                    OutlinedButton(
                        onClick = { showClearAllConfirm = true },
                        modifier = Modifier.weight(1f),
                        enabled = presets.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.preset_clear_all),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                    Button(
                        onClick = { showSaveInput = true },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = stringResource(R.string.preset_save_current),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        } else null,
        onDismiss = onDismiss,
    ) {
        if (selectedPreset != null) {
            PresetDetailView(
                preset = selectedPreset,
                onLoad = { loadTarget = selectedPreset },
                onUpdate = { updateTarget = selectedPreset },
                onDelete = { deleteTarget = selectedPreset },
            )
        } else {
            if (presets.isEmpty()) {
                DialogEmptyState(
                    text = stringResource(R.string.preset_empty),
                    icon = Icons.Rounded.LibraryMusic,
                )
            } else {
                DialogListCard {
                    items(presets, key = { it.id }) { preset ->
                        PresetRow(
                            preset = preset,
                            onSelect = { selectedPresetId = preset.id },
                        )
                        if (preset.id != presets.last().id) {
                            RowDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetRow(
    preset: Preset,
    onSelect: () -> Unit,
) {
    NavRow(
        label = preset.name,
        subtitle = stringResource(R.string.preset_tap_for_details),
        onClick = onSelect,
    )
}

@Composable
private fun PresetDetailView(
    preset: Preset,
    onLoad: () -> Unit,
    onUpdate: () -> Unit,
    onDelete: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    DialogCard {
        InfoRow(
            label = stringResource(R.string.preset_label_created),
            value = formatter.format(Date(preset.createdAt)),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.preset_label_updated),
            value = formatter.format(Date(preset.updatedAt)),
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
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}
