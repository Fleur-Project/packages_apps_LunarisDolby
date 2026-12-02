@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.screens.debug

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lunaris.dolby.R
import org.lunaris.dolby.ui.theme.log_level_debug
import org.lunaris.dolby.ui.theme.log_level_error
import org.lunaris.dolby.ui.theme.log_level_info
import org.lunaris.dolby.ui.theme.log_level_unspecified
import org.lunaris.dolby.ui.theme.log_level_warn
import org.lunaris.dolby.ui.theme.log_source_app
import org.lunaris.dolby.ui.theme.log_source_driver
import org.lunaris.dolby.viper.ui.components.ConfirmDialog
import org.lunaris.dolby.viper.ui.components.DialogCard
import org.lunaris.dolby.viper.ui.components.ExpressiveViperDialog
import org.lunaris.dolby.viper.ui.components.IconActionItem
import org.lunaris.dolby.viper.ui.components.UiDimens
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SourceFilter { ALL, APP, DRIVER }

private enum class LevelFilter { ALL, INFO, DEBUG, WARN, ERROR }

@Composable
fun DebugLogDialog(
    onDisableDebug: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state = remember { DebugLogState() }
    val listState = rememberLazyListState()
    var sourceFilter by remember { mutableStateOf(SourceFilter.ALL) }
    var levelFilter by remember { mutableStateOf(LevelFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showExportConfirm by remember { mutableStateOf(false) }

    DisposableEffect(state) {
        state.start(includeFileHistory = true)
        onDispose { state.shutdown() }
    }

    val filteredEntries by remember(state) {
        derivedStateOf {
            val query = searchQuery
            state.visibleEntries.filter { entry ->
                matchesSource(entry, sourceFilter) &&
                    matchesLevel(entry, levelFilter) &&
                    (query.isEmpty() || entry.raw.contains(query, ignoreCase = true))
            }
        }
    }

    LaunchedEffect(filteredEntries.size) {
        if (filteredEntries.isNotEmpty()) {
            listState.animateScrollToItem(filteredEntries.size - 1)
        }
    }

    if (showExportConfirm) {
        val ts = remember { SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) }
        ConfirmDialog(
            title = stringResource(R.string.debug_export_title),
            body = stringResource(R.string.debug_export_confirm, "$ts.app.log", "$ts.driver.log"),
            confirmLabel = stringResource(R.string.debug_export_action),
            onConfirm = {
                exportLogs(context, state, ts)
                showExportConfirm = false
            },
            onDismiss = { showExportConfirm = false },
        )
    }

    ExpressiveViperDialog(
        title = stringResource(R.string.debug_log_title),
        subtitle = "${filteredEntries.size} / ${state.totalCount}",
        icon = Icons.Rounded.BugReport,
        footer = {
            Row(modifier = Modifier.fillMaxWidth()) {
                IconActionItem(
                    icon = Icons.Rounded.ClearAll,
                    label = stringResource(R.string.action_clear),
                    onClick = { state.clear() },
                    modifier = Modifier.weight(1f),
                )
                IconActionItem(
                    icon = Icons.Rounded.Download,
                    label = stringResource(R.string.debug_export_action),
                    onClick = { showExportConfirm = true },
                    modifier = Modifier.weight(1f),
                )
                IconActionItem(
                    icon = Icons.Rounded.DoNotDisturb,
                    label = stringResource(R.string.debug_disable_debug),
                    onClick = onDisableDebug,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        },
        onDismiss = onDismiss,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val listHeight = (maxHeight * 0.55f).coerceAtLeast(200.dp).coerceAtMost(360.dp)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(searchQuery) { searchQuery = it }
                SourceFilterRow(sourceFilter) { sourceFilter = it }
                LevelFilterRow(levelFilter) { levelFilter = it }

                StreamErrorBanner(state.appStreamError, state.driverStreamError)

                DialogCard {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(listHeight)
                            .padding(UiDimens.Large),
                    ) {
                        items(filteredEntries) { entry ->
                            Text(
                                text = entry.raw,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = colorForEntry(entry),
                                modifier = Modifier.padding(vertical = UiDimens.Hairline),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onChange: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        TextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = stringResource(R.string.debug_search_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(UiDimens.IconSmall),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onChange("") }) {
                        Icon(
                            Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
private fun SourceFilterRow(
    selected: SourceFilter,
    onSelect: (SourceFilter) -> Unit,
) {
    FilterRow {
        SourceFilter.entries.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                shape = CircleShape,
                label = { Text(sourceLabel(option), style = MaterialTheme.typography.labelSmall) },
                colors =
                    FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorForSource(option).copy(alpha = 0.2f),
                        selectedLabelColor = colorForSource(option),
                    ),
                modifier = Modifier.height(UiDimens.ChipHeight),
            )
        }
    }
}

@Composable
private fun LevelFilterRow(
    selected: LevelFilter,
    onSelect: (LevelFilter) -> Unit,
) {
    FilterRow {
        LevelFilter.entries.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                shape = CircleShape,
                label = { Text(levelLabel(option), style = MaterialTheme.typography.labelSmall) },
                colors =
                    FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorForLevel(option).copy(alpha = 0.2f),
                        selectedLabelColor = colorForLevel(option),
                    ),
                modifier = Modifier.height(UiDimens.ChipHeight),
            )
        }
    }
}

@Composable
private fun FilterRow(content: @Composable () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.XSmall),
    ) { content() }
}

@Composable
private fun StreamErrorBanner(
    appError: String?,
    driverError: String?,
) {
    if (appError == null && driverError == null) return
    Column(modifier = Modifier.padding(bottom = UiDimens.XSmall)) {
        appError?.let {
            Text(
                text = "App log: $it",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        driverError?.let {
            Text(
                text = "Driver log: $it",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun sourceLabel(option: SourceFilter): String =
    when (option) {
        SourceFilter.ALL -> stringResource(R.string.debug_filter_all)
        SourceFilter.APP -> stringResource(R.string.debug_filter_app)
        SourceFilter.DRIVER -> stringResource(R.string.debug_filter_driver)
    }

@Composable
private fun levelLabel(option: LevelFilter): String =
    when (option) {
        LevelFilter.ALL -> stringResource(R.string.debug_filter_all)
        LevelFilter.INFO -> stringResource(R.string.debug_filter_info)
        LevelFilter.DEBUG -> stringResource(R.string.debug_filter_debug)
        LevelFilter.WARN -> stringResource(R.string.debug_filter_warn)
        LevelFilter.ERROR -> stringResource(R.string.debug_filter_error)
    }

private fun matchesSource(
    entry: LogEntry,
    filter: SourceFilter,
): Boolean =
    when (filter) {
        SourceFilter.ALL -> true
        SourceFilter.APP -> entry.source == LogSource.APP
        SourceFilter.DRIVER -> entry.source == LogSource.DRIVER
    }

private fun matchesLevel(
    entry: LogEntry,
    filter: LevelFilter,
): Boolean =
    when (filter) {
        LevelFilter.ALL -> true
        LevelFilter.INFO -> entry.level == LogLevel.INFO
        LevelFilter.DEBUG -> entry.level == LogLevel.DEBUG
        LevelFilter.WARN -> entry.level == LogLevel.WARN
        LevelFilter.ERROR -> entry.level == LogLevel.ERROR
    }

private fun colorForSource(source: SourceFilter): Color =
    when (source) {
        SourceFilter.ALL -> log_level_unspecified
        SourceFilter.APP -> log_source_app
        SourceFilter.DRIVER -> log_source_driver
    }

private fun colorForLevel(level: LevelFilter): Color =
    when (level) {
        LevelFilter.ALL -> log_level_unspecified
        LevelFilter.INFO -> log_level_info
        LevelFilter.DEBUG -> log_level_debug
        LevelFilter.WARN -> log_level_warn
        LevelFilter.ERROR -> log_level_error
    }

private fun colorForEntry(entry: LogEntry): Color =
    when (entry.level) {
        LogLevel.ERROR -> log_level_error
        LogLevel.WARN -> log_level_warn
        LogLevel.INFO -> log_level_info
        LogLevel.DEBUG -> log_level_debug
        LogLevel.UNKNOWN -> log_level_unspecified
    }

private fun exportLogs(
    context: Context,
    state: DebugLogState,
    timestamp: String,
) {
    val dir = File(context.getExternalFilesDir(null), "logs")
    dir.mkdirs()
    try {
        File(dir, "$timestamp.app.log").writeText(
            state.visibleEntries.filter { it.source == LogSource.APP }.joinToString("\n") { it.raw },
        )
        File(dir, "$timestamp.driver.log").writeText(
            state.visibleEntries.filter { it.source == LogSource.DRIVER }.joinToString("\n") { it.raw },
        )
        Toast.makeText(context, context.getString(R.string.debug_export_done, dir.absolutePath), Toast.LENGTH_LONG).show()
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.debug_export_failed), Toast.LENGTH_SHORT).show()
    }
}
