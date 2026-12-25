package com.example.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.camera.model.CameraCapabilities
import com.example.camera.model.FocusMode
import com.example.camera.model.LensStop
import com.example.camera.model.ProManualState
import com.example.camera.model.WhiteBalancePreset
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun Nothing4aLensSelectorBar(
    lensStops: List<LensStop>,
    currentZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier,
    minZoom: Float = lensStops.minOfOrNull { it.zoomRatio } ?: 0.6f,
    onOpenDial: (() -> Unit)? = null,
    onDragDial: ((Float) -> Unit)? = null,
    onRulerActiveChanged: ((Boolean) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    iconRotationDeg: Float = 0f,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val pixelsPerDoubling = with(density) { 128.dp.toPx() }

    val latestOnOpenDial by rememberUpdatedState(onOpenDial)
    val latestOnDragDial by rememberUpdatedState(onDragDial)
    val latestOnRulerActiveChanged by rememberUpdatedState(onRulerActiveChanged)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    var isDragging by remember { mutableStateOf(false) }
    var isRulerVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isRulerVisible) {
        latestOnRulerActiveChanged?.invoke(isRulerVisible)
    }

    LaunchedEffect(isRulerVisible, isDragging, currentZoom) {
        if (isRulerVisible && !isDragging) {
            delay(1_450L)
            isRulerVisible = false
        }
    }

    val rulerAlpha by animateFloatAsState(
        targetValue = if (isRulerVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "inline_ruler_alpha",
    )

    // Keep the gesture host permanently mounted so dragging turns presets into the straight
    // sliding ruler in ONE uninterrupted touch without ever needing to lift your finger.
    Surface(
        modifier = modifier
            .height(50.dp)
            .widthIn(min = 240.dp, max = 380.dp)
            .then(
                if (onOpenDial != null || onDragDial != null) {
                    Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                                isRulerVisible = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnOpenDial?.invoke()
                            },
                            onDragEnd = {
                                isDragging = false
                                latestOnDragEnd?.invoke()
                            },
                            onDragCancel = {
                                isDragging = false
                                latestOnDragEnd?.invoke()
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                latestOnDragDial?.invoke(dragAmount)
                            },
                        )
                    }
                } else {
                    Modifier
                }
            ),
        color = Color.Black.copy(alpha = 0.50f),
        shape = RoundedCornerShape(28.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isRulerVisible) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)
            } else {
                Color.White.copy(alpha = 0.14f)
            },
        ),
        tonalElevation = 2.dp,
    ) {
        Box(
            contentAlignment = Alignment.Center,
        ) {
            // Preset stops row (stays mounted, gently fades out while scrubbing)
            Row(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .graphicsLayer { alpha = 1f - rulerAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val ultraSelected = maxZoom >= 20f && currentZoom >= 15f
                lensStops.forEach { stop ->
                    val isSelected = !ultraSelected && (
                        abs(currentZoom - stop.zoomRatio) < 0.25f ||
                            (stop == lensStops.last() && currentZoom > stop.zoomRatio)
                        )

                    val displayText = if (isSelected && abs(currentZoom - stop.zoomRatio) > 0.15f) {
                        String.format(Locale.US, "%.1fx", currentZoom)
                    } else {
                        stop.displayLabel
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                            )
                            .clickable(enabled = !isRulerVisible) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectZoom(stop.zoomRatio)
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                            .testTag("lens_stop_${stop.displayLabel}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg },
                        )
                    }
                }

                if (maxZoom >= 20f) {
                    val ultraTarget = if (maxZoom >= 60f) minOf(70f, maxZoom) else minOf(30f, maxZoom)
                    val ultraLabel = "${ultraTarget.toInt()}x"
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (ultraSelected) MaterialTheme.colorScheme.tertiary else Color.Transparent
                            )
                            .clickable(enabled = !isRulerVisible) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectZoom(ultraTarget)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("lens_stop_ultra"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (ultraSelected) "${currentZoom.toInt()}x" else ultraLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                            modifier = Modifier.graphicsLayer { rotationZ = iconRotationDeg },
                        )
                    }
                }
            }

            // Straight sliding zoom ruler tape (crossfades in place across the exact same capsule)
            if (rulerAlpha > 0.01f) {
                LinearZoomRulerTape(
                    currentZoom = currentZoom,
                    minZoom = minZoom,
                    maxZoom = maxZoom,
                    lensStops = lensStops,
                    pixelsPerDoubling = pixelsPerDoubling,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = rulerAlpha },
                )
            }
        }
    }
}

private enum class ProControlTab(@StringRes val labelRes: Int, val tag: String) {
    EV(R.string.pro_tab_ev, "ev"),
    ISO(R.string.pro_tab_iso, "iso"),
    SHUTTER(R.string.pro_tab_shutter, "shutter"),
    FOCUS(R.string.pro_tab_focus, "focus"),
    WB(R.string.pro_tab_wb, "wb"),
}

@Composable
fun ProManualControlPanel(
    visible: Boolean,
    proState: ProManualState,
    capabilities: CameraCapabilities,
    glyphFillEnabled: Boolean,
    glyphWarmth: Float,
    onUpdateEv: (Int) -> Unit,
    onUpdateIso: (Int?) -> Unit,
    onUpdateShutter: (Long?) -> Unit,
    onUpdateFocusMode: (FocusMode, Float?) -> Unit,
    onUpdateWhiteBalance: (WhiteBalancePreset) -> Unit,
    onSetGlyphWarmth: (Float) -> Unit,
    onResetPro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(ProControlTab.EV) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ProControlTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("pro_tab_${tab.tag}"),
                            )
                        }
                    }

                    IconButton(
                        onClick = onResetPro,
                        modifier = Modifier.testTag("pro_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_reset_pro),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (selectedTab) {
                    ProControlTab.EV -> {
                        val lower = capabilities.exposureRange.lower
                        val upper = capabilities.exposureRange.upper.coerceAtLeast(lower)
                        val clampedEv = proState.evIndex.coerceIn(lower, upper)
                        val evValue = clampedEv * capabilities.exposureStep
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = String.format(Locale.US, "%+.1f EV", evValue),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.width(68.dp),
                            )
                            Slider(
                                value = clampedEv.toFloat(),
                                enabled = upper > lower,
                                onValueChange = { onUpdateEv(kotlin.math.round(it).toInt().coerceIn(lower, upper)) },
                                valueRange = if (upper > lower) lower.toFloat()..upper.toFloat() else 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pro_ev_slider"),
                            )
                        }
                    }

                    ProControlTab.ISO -> {
                        val rawLower = capabilities.isoRange.lower.coerceAtLeast(50)
                        val rawUpper = capabilities.isoRange.upper.coerceAtLeast(rawLower)
                        val minIso = rawLower
                        val maxIso = rawUpper.coerceAtMost(6400).coerceAtLeast(minIso)
                        val currentIso = (proState.iso ?: minIso).coerceIn(minIso, maxIso)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val autoLabel = stringResource(R.string.label_auto)
                            AutoToggleChip(
                                isAuto = proState.iso == null,
                                label = proState.iso?.let { "ISO $it" } ?: autoLabel,
                                onClick = {
                                    if (proState.iso == null) onUpdateIso(200.coerceIn(minIso, maxIso))
                                    else onUpdateIso(null)
                                },
                                modifier = Modifier.testTag("pro_iso_auto_chip"),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = currentIso.toFloat(),
                                enabled = maxIso > minIso,
                                onValueChange = {
                                    val snapped = (kotlin.math.round(it / 50f).toInt() * 50)
                                        .coerceIn(minIso, maxIso)
                                    onUpdateIso(snapped)
                                },
                                valueRange = if (maxIso > minIso) minIso.toFloat()..maxIso.toFloat() else minIso.toFloat()..(minIso + 1).toFloat(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pro_iso_slider"),
                            )
                        }
                    }

                    ProControlTab.SHUTTER -> {
                        val shutterStopsNs = listOf(
                            null,
                            1_000_000_000L / 2000L,
                            1_000_000_000L / 1000L,
                            1_000_000_000L / 500L,
                            1_000_000_000L / 250L,
                            1_000_000_000L / 125L,
                            1_000_000_000L / 60L,
                            1_000_000_000L / 30L,
                            1_000_000_000L / 15L,
                            1_000_000_000L / 4L,
                            1_000_000_000L,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val autoLabel = stringResource(R.string.label_auto)
                            shutterStopsNs.forEach { ns ->
                                val label = formatShutterLabel(ns, autoLabel)
                                val selected = proState.shutterSpeedNs == ns
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateShutter(ns) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }

                    ProControlTab.FOCUS -> {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FocusMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = proState.focusMode == mode,
                                        onClick = { onUpdateFocusMode(mode, proState.focusDistance) },
                                        label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            if (proState.focusMode == FocusMode.MANUAL) {
                                val maxDist = capabilities.minFocusDistance.coerceAtLeast(1f)
                                val currentDist = (proState.focusDistance ?: 2f).coerceIn(0f, maxDist)
                                Slider(
                                    value = currentDist,
                                    onValueChange = { onUpdateFocusMode(FocusMode.MANUAL, it.coerceIn(0f, maxDist)) },
                                    valueRange = 0f..maxDist,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    ProControlTab.WB -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            WhiteBalancePreset.entries.forEach { wb ->
                                FilterChip(
                                    selected = proState.whiteBalance == wb,
                                    onClick = { onUpdateWhiteBalance(wb) },
                                    label = { Text(wb.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                }

                if (glyphFillEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WbSunny,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_glyph_tone),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = glyphWarmth,
                            onValueChange = onSetGlyphWarmth,
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoToggleChip(
    isAuto: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isAuto) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isAuto) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

private fun formatShutterLabel(ns: Long?, autoLabel: String): String {
    if (ns == null) return autoLabel
    if (ns >= 1_000_000_000L) return "${ns / 1_000_000_000L}s"
    val denom = (1_000_000_000L / ns).coerceAtLeast(1L)
    return "1/${denom}s"
}
