@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.screens.settings

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.ui.components.ExpressiveLoadingState
import org.lunaris.dolby.ui.components.expressivePress
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback
import org.lunaris.dolby.viper.data.repository.ViperRepository.Companion.FILTER_MODE_EXCLUDE
import org.lunaris.dolby.viper.data.repository.ViperRepository.Companion.FILTER_MODE_INCLUDE
import org.lunaris.dolby.viper.ui.components.DialogCard
import org.lunaris.dolby.viper.ui.components.DialogList
import org.lunaris.dolby.viper.ui.components.DialogListItemRow
import org.lunaris.dolby.viper.ui.components.ExpressiveViperDialog
import org.lunaris.dolby.viper.ui.components.RowDivider
import org.lunaris.dolby.viper.ui.components.ToggleRow
import org.lunaris.dolby.viper.ui.components.UiDimens
import org.lunaris.dolby.viper.ui.screens.main.InstalledAppInfo

@Composable
fun AppFilterDialog(
    filterMode: String,
    onFilterModeChange: (String) -> Unit,
    excludedApps: Set<String>,
    includedApps: Set<String>,
    onToggleExcluded: (String, Boolean) -> Unit,
    onToggleIncluded: (String, Boolean) -> Unit,
    loadInstalledApps: ((List<InstalledAppInfo>) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>?>(null) }
    var query by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }

    val isIncludeMode = filterMode == FILTER_MODE_INCLUDE
    val activeSet = if (isIncludeMode) includedApps else excludedApps
    val onToggle = if (isIncludeMode) onToggleIncluded else onToggleExcluded

    LaunchedEffect(Unit) {
        loadInstalledApps { installedApps = it }
    }

    ExpressiveViperDialog(
        title = stringResource(R.string.per_app_filter_title),
        icon = Icons.Rounded.FilterList,
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterModePill(
                        label = stringResource(R.string.filter_mode_exclude),
                        selected = !isIncludeMode,
                        onClick = { onFilterModeChange(FILTER_MODE_EXCLUDE) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterModePill(
                        label = stringResource(R.string.filter_mode_include),
                        selected = isIncludeMode,
                        onClick = { onFilterModeChange(FILTER_MODE_INCLUDE) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                text =
                    stringResource(
                        if (isIncludeMode) {
                            R.string.filter_mode_include_desc
                        } else {
                            R.string.filter_mode_exclude_desc
                        },
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.excluded_apps_search),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val apps = installedApps
            if (apps == null) {
                ExpressiveLoadingState(message = stringResource(R.string.excluded_apps_loading))
            } else {
                val missing =
                    activeSet
                        .filter { pkg -> apps.none { it.packageName == pkg } }
                        .map { InstalledAppInfo(packageName = it, label = it, isSystemApp = false) }
                val all = (apps + missing).sortedBy { it.label.lowercase() }
                val filtered =
                    all.filter { app ->
                        (showSystemApps || !app.isSystemApp) &&
                            (
                                query.isBlank() ||
                                    app.label.contains(query, ignoreCase = true) ||
                                    app.packageName.contains(query, ignoreCase = true)
                            )
                    }
                DialogCard {
                    ToggleRow(
                        label = stringResource(R.string.excluded_apps_show_system),
                        checked = showSystemApps,
                        onCheckedChange = { showSystemApps = it },
                    )
                    RowDivider()
                    DialogList {
                        itemsIndexed(filtered, key = { _, app -> app.packageName }) { index, app ->
                            AppRow(
                                app = app,
                                checked = app.packageName in activeSet,
                                onToggle = { checked -> onToggle(app.packageName, checked) },
                            )
                            if (index != filtered.lastIndex) {
                                RowDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "app_filter_pill_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "app_filter_pill_fg",
    )

    Surface(
        selected = selected,
        onClick = {
            if (!selected) {
                scope.launch {
                    haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK)
                }
                onClick()
            }
        },
        interactionSource = interactionSource,
        modifier = modifier
            .height(42.dp)
            .expressivePress(interactionSource, scaleDown = 0.96f)
            .semantics { role = Role.Tab },
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = if (selected) {
                    MaterialTheme.typography.titleSmallEmphasized
                } else {
                    MaterialTheme.typography.titleSmall
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppRow(
    app: InstalledAppInfo,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val icon: Drawable? =
        remember(app.packageName) {
            try {
                context.packageManager.getApplicationIcon(app.packageName)
            } catch (_: Exception) {
                null
            }
        }

    DialogListItemRow(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Checkbox,
            onValueChange = onToggle,
        ),
    ) {
        if (icon != null) {
            Image(
                bitmap = icon.toBitmap().asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(UiDimens.AppIcon)
                    .clip(RoundedCornerShape(8.dp)),
            )
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Checkbox(checked = checked, onCheckedChange = null)
    }
}
