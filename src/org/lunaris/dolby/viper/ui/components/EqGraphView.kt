@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.ui.components.expressivePress
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback
import org.lunaris.dolby.viper.data.model.EqPreset
import org.lunaris.dolby.viper.effect.BuiltinPresets
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val DB_MIN = -12f
private const val DB_MAX = 12f
private val DB_GRID_LINES = listOf(-12f, -6f, 0f, 6f, 12f)

@Composable
fun EqCurveGraph(
    bands: List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bandCount: Int = 10,
    interactive: Boolean = true,
) {
    val freqLabels = BuiltinPresets.eqGraphLabelsForCount(bandCount)
    val primary = MaterialTheme.colorScheme.primary
    val surfaceDark = MaterialTheme.colorScheme.surfaceContainerHighest
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    val graphModifier =
        if (modifier == Modifier) {
            Modifier
                .fillMaxWidth()
                .height(UiDimens.EqGraphHeight)
        } else {
            modifier.fillMaxWidth()
        }

    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = graphModifier
            .then(
                if (interactive) {
                    Modifier
                        .expressivePress(interactionSource, scaleDown = 0.985f)
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            onClick = onClick,
                        )
                } else {
                    Modifier.clip(shape)
                },
            ),
        color = surfaceDark,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth()) {
            val paddingLeft = UiDimens.ChipHeight.toPx()
            val paddingRight = UiDimens.Standard.toPx()
            val paddingTop = UiDimens.IconLarge.toPx()
            val paddingBottom = UiDimens.ChipHeight.toPx()

            val graphWidth = size.width - paddingLeft - paddingRight
            val graphHeight = size.height - paddingTop - paddingBottom

            val gridPaint =
                Paint().apply {
                    color = onSurfaceVariant.copy(alpha = 0.16f).toArgb()
                    strokeWidth = 1f
                    style = Paint.Style.STROKE
                }

            val freqTextPaint =
                Paint().apply {
                    color = onSurfaceVariant.toArgb()
                    textSize =
                        with(density) {
                            (if (bandCount > 15) UiDimens.GraphLabelSmall else UiDimens.GraphLabel).toPx()
                        }
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    typeface = Typeface.DEFAULT
                }

            val dbLabelPaint =
                Paint().apply {
                    color = onSurfaceVariant.copy(alpha = 0.65f).toArgb()
                    textSize = with(density) { UiDimens.Medium.toPx() }
                    textAlign = Paint.Align.RIGHT
                    isAntiAlias = true
                    typeface = Typeface.DEFAULT
                }

            val valuePaint =
                Paint().apply {
                    color = primary.toArgb()
                    textSize = with(density) { UiDimens.Medium.toPx() }
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    typeface = Typeface.DEFAULT_BOLD
                }

            for (db in DB_GRID_LINES) {
                val y = paddingTop + graphHeight * (1f - (db - DB_MIN) / (DB_MAX - DB_MIN))
                drawContext.canvas.nativeCanvas.drawLine(
                    paddingLeft,
                    y,
                    size.width - paddingRight,
                    y,
                    gridPaint,
                )
                val label =
                    when {
                        db > 0 -> "+${db.toInt()}"
                        db == 0f -> "0"
                        else -> "${db.toInt()}"
                    }
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    paddingLeft - UiDimens.XSmall.toPx(),
                    y + with(density) { UiDimens.Mini.toPx() },
                    dbLabelPaint,
                )
            }

            if (bands.size < bandCount) return@Canvas

            val points =
                bands.take(bandCount).mapIndexed { i, db ->
                    val x = paddingLeft + graphWidth * i / (bandCount - 1).toFloat()
                    val y =
                        paddingTop + graphHeight * (
                            1f - (
                                db.coerceIn(
                                    DB_MIN,
                                    DB_MAX,
                                ) - DB_MIN
                            ) / (DB_MAX - DB_MIN)
                        )
                    Offset(x, y)
                }

            val curvePath = buildSplinePath(points)

            val fillPath =
                Path().apply {
                    addPath(curvePath)
                    lineTo(points.last().x, paddingTop + graphHeight)
                    lineTo(points.first().x, paddingTop + graphHeight)
                    close()
                }

            drawPath(
                path = fillPath,
                brush =
                    Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = 0.35f), Color.Transparent),
                        startY = paddingTop,
                        endY = paddingTop + graphHeight,
                    ),
            )

            drawPath(
                path = curvePath,
                color = primary,
                style = Stroke(width = UiDimens.Tiny.toPx()),
            )

            val labelStep =
                when (bandCount) {
                    31 -> 5
                    25 -> 4
                    15 -> 2
                    else -> 1
                }
            val showValues = bandCount <= 15

            points.forEachIndexed { i, pt ->
                drawCircle(
                    color = primary,
                    radius = (if (bandCount > 15) UiDimens.Tiny else UiDimens.Mini).toPx(),
                    center = pt,
                )

                if (i % labelStep == 0) {
                    drawContext.canvas.nativeCanvas.drawText(
                        freqLabels.getOrElse(i) { "" },
                        pt.x,
                        paddingTop + graphHeight + with(density) { UiDimens.XLarge.toPx() },
                        freqTextPaint,
                    )
                }

                if (showValues) {
                    val valText = "%.1f".format(bands[i])
                    drawContext.canvas.nativeCanvas.drawText(
                        valText,
                        pt.x,
                        pt.y - with(density) { UiDimens.Compact.toPx() },
                        valuePaint,
                    )
                }
            }
        }
    }
}

private fun buildSplinePath(points: List<Offset>): Path {
    val path = Path()
    val n = points.size
    if (n == 0) return path
    path.moveTo(points[0].x, points[0].y)
    if (n == 1) return path
    if (n == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }

    val tension = 0.3f
    val damping = 0.15f

    for (i in 0 until n - 1) {
        val prev = points[max(0, i - 1)]
        val curr = points[i]
        val next = points[i + 1]
        val afterNext = points[min(n - 1, i + 2)]

        var t1 = tension
        val isLocalMax = curr.y <= prev.y && curr.y <= next.y
        val isLocalMin = curr.y >= prev.y && curr.y >= next.y
        if (isLocalMax || isLocalMin) t1 = damping

        var t2 = tension
        val isNextLocalMax = next.y <= curr.y && next.y <= afterNext.y
        val isNextLocalMin = next.y >= curr.y && next.y >= afterNext.y
        if (isNextLocalMax || isNextLocalMin) t2 = damping

        val cp1x = curr.x + (next.x - prev.x) * t1
        val cp1y = curr.y + (next.y - prev.y) * t1
        val cp2x = next.x - (afterNext.x - curr.x) * t2
        val cp2y = next.y - (afterNext.y - curr.y) * t2

        path.cubicTo(cp1x, cp1y, cp2x, cp2y, next.x, next.y)
    }
    return path
}

@Composable
fun EqEditDialog(
    bands: List<Float>,
    onBandsChange: (List<Double>) -> Unit,
    presetId: Long?,
    presets: List<EqPreset>,
    onPresetSelect: (Long) -> Unit,
    onPresetAdd: (String) -> Unit,
    onPresetDelete: (Long) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    bandCount: Int = 10,
) {
    val localBands =
        remember(bandCount) {
            mutableStateListOf<Float>().apply { addAll(bands.take(bandCount)) }
        }

    LaunchedEffect(bands) {
        val incoming = bands.take(bandCount)
        if (incoming != localBands.toList()) {
            localBands.clear()
            localBands.addAll(incoming)
        }
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var deletePresetId by remember { mutableStateOf<Long?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 680.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.section_equalizer),
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.label_eq_n_bands, bandCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onDismiss,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                        )
                    }
                }

                EqCurveGraph(
                    bands = localBands.toList(),
                    onClick = {},
                    modifier = Modifier.height(UiDimens.EqEditGraphHeight),
                    bandCount = bandCount,
                    interactive = false,
                )

                val presetNames = presets.map { resolvePresetName(it) }
                val selectedPresetName =
                    presets.find { it.id == presetId }?.let { resolvePresetName(it) }
                        ?: stringResource(R.string.label_custom)

                LabeledDropdown(
                    label = stringResource(R.string.label_preset),
                    selectedValue = selectedPresetName,
                    options = presetNames,
                    onOptionSelected = { index, _ -> onPresetSelect(presets[index].id) },
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { showSaveDialog = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                    OutlinedButton(
                        onClick = { deletePresetId = presetId },
                        enabled = presetId != null,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_delete),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                    TextButton(
                        onClick = {
                            for (i in localBands.indices) {
                                localBands[i] = 0f
                            }
                            onReset()
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_reset_eq_bands),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }

                val bandLabels = BuiltinPresets.eqBandLabelsForCount(bandCount)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = UiDimens.EqBandListMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        bandLabels.forEachIndexed { index, label ->
                            if (index < localBands.size) {
                                var showBandEdit by remember { mutableStateOf(false) }
                                val haptic = rememberHapticFeedback()
                                val scope = rememberCoroutineScope()
                                var lastHapticStep by remember {
                                    mutableIntStateOf((localBands[index] * 10f).roundToInt())
                                }

                                val applyBandChange = { newVal: Float ->
                                    localBands[index] = newVal.coerceIn(DB_MIN, DB_MAX)
                                    val list =
                                        localBands.map { String.format(Locale.US, "%.1f", it).toDouble() }
                                    onBandsChange(list)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(UiDimens.ListRowHeight),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(44.dp),
                                    )
                                    Slider(
                                        value = localBands[index],
                                        onValueChange = {
                                            val hapticStep = (it * 10f).roundToInt()
                                            if (hapticStep != lastHapticStep) {
                                                scope.launch {
                                                    haptic.performHaptic(
                                                        HapticFeedbackHelper.HapticIntensity.TEXTURE_TICK,
                                                    )
                                                }
                                                lastHapticStep = hapticStep
                                            }
                                            applyBandChange(it)
                                        },
                                        valueRange = DB_MIN..DB_MAX,
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            activeTickColor = Color.Transparent,
                                            inactiveTickColor = Color.Transparent,
                                        ),
                                    )
                                    Surface(
                                        onClick = { showBandEdit = true },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.semantics { role = Role.Button },
                                    ) {
                                        Text(
                                            text = "${"%.1f".format(localBands[index])}dB",
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (index < localBands.lastIndex && index < bandLabels.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    )
                                }

                                if (showBandEdit) {
                                    NumberInputDialog(
                                        label = label,
                                        edit =
                                            SliderEdit(
                                                displayValue = localBands[index].toDouble(),
                                                displayRange = DB_MIN.toDouble()..DB_MAX.toDouble(),
                                                decimals = 1,
                                                unit = "dB",
                                                onCommit = { applyBandChange(it.toFloat()) },
                                            ),
                                        onDismiss = { showBandEdit = false },
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = stringResource(android.R.string.ok),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        InputDialog(
            title = stringResource(R.string.preset_save_title),
            initialValue = "",
            confirmLabel = stringResource(android.R.string.ok),
            onConfirm = { name ->
                onPresetAdd(name)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false },
            placeholder = stringResource(R.string.preset_name_hint),
        )
    }

    deletePresetId?.let { targetId ->
        val targetName =
            presets.find { it.id == targetId }?.let { resolvePresetName(it) }
                ?: stringResource(R.string.label_custom)
        ConfirmDialog(
            title = stringResource(R.string.preset_delete_title),
            body = stringResource(R.string.preset_delete_confirm, targetName),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onPresetDelete(targetId)
                deletePresetId = null
            },
            onDismiss = { deletePresetId = null },
        )
    }
}
