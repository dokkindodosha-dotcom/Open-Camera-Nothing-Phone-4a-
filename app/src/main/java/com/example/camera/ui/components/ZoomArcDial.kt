package com.example.camera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.camera.model.LensStop
import com.example.camera.model.ZoomSmoother
import java.util.Locale
import kotlin.math.abs

/**
 * iPhone-style semi-circular zoom wheel at the bottom of the viewfinder.
 * Dragging left rotates the wheel clockwise and zooms IN smoothly in logarithmic space.
 */
@Composable
fun ZoomArcDial(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    lensStops: List<LensStop>,
    onZoomDrag: (Float) -> Unit,
    onSelectStop: (Float) -> Unit,
    onInteractionStart: () -> Unit,
    onInteractionEnd: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    val latestZoom by rememberUpdatedState(currentZoom)
    val latestOnZoomDrag by rememberUpdatedState(onZoomDrag)
    val latestOnStart by rememberUpdatedState(onInteractionStart)
    val latestOnEnd by rememberUpdatedState(onInteractionEnd)

    val pixelsPerDoubling = with(density) { 128.dp.toPx() }
    val ticks = remember(minZoom, maxZoom, lensStops) {
        ZoomSmoother.buildDialTicks(minZoom, maxZoom, lensStops)
    }

    val accentColor = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val activeLabelColor = Color.White
    val dialGlass = Color.Black.copy(alpha = 0.78f)
    val rimColor = Color.White.copy(alpha = 0.16f)

    val measuredTickLabels = remember(ticks, labelStyle, activeLabelColor) {
        ticks.mapNotNull { tick ->
            val label = tick.label
            if (tick.isMajor && label != null) {
                tick.zoomRatio to textMeasurer.measure(
                    text = label,
                    style = labelStyle.copy(color = activeLabelColor),
                )
            } else null
        }.toMap()
    }

    val zoomText = if (currentZoom >= 10f) {
        String.format(Locale.US, "%.0f×", currentZoom)
    } else {
        String.format(Locale.US, "%.1f×", currentZoom)
    }
    val focalMm = ZoomSmoother.equivalentFocalLengthMm(currentZoom)

    val isNearOpticalStop = lensStops.any { abs(it.zoomRatio - currentZoom) < 0.08f }
    val readoutColor = if (isNearOpticalStop) accentColor else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .height(148.dp)
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
            .pointerInput(minZoom, maxZoom, pixelsPerDoubling) {
                detectHorizontalDragGestures(
                    onDragStart = { latestOnStart() },
                    onDragEnd = { latestOnEnd() },
                    onDragCancel = { latestOnEnd() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val next = ZoomSmoother.applyDialDrag(
                            currentZoom = latestZoom,
                            dragDeltaPx = dragAmount,
                            pixelsPerDoubling = pixelsPerDoubling,
                            minZoom = minZoom,
                            maxZoom = maxZoom,
                        )
                        latestOnZoomDrag(next)
                    },
                )
            }
            .testTag("zoom_arc_dial"),
    ) {
        // Curved semi-circle wheel canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = maxOf(size.width * 0.74f, 250.dp.toPx())
            val cx = size.width / 2f
            val crestY = 46.dp.toPx()
            val cy = crestY + radius
            val center = Offset(cx, cy)

            // Frosted obsidian dome fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dialGlass.copy(alpha = 0.65f), dialGlass.copy(alpha = 0.90f)),
                    center = Offset(cx, crestY + 52.dp.toPx()),
                    radius = radius * 0.95f,
                ),
                radius = radius,
                center = center,
            )

            // Subtle upper arc rim
            drawCircle(
                color = rimColor,
                radius = radius,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Rotating logarithmic tick scale
            val maxVisibleAngle = 42f
            val majorTickLen = 13.dp.toPx()
            val minorTickLen = 6.5.dp.toPx()
            val labelInset = 24.dp.toPx()

            ticks.forEach { tick ->
                val angleDeg = ZoomSmoother.dialAngleDegrees(
                    tickZoom = tick.zoomRatio,
                    centerZoom = currentZoom,
                    degreesPerLnUnit = 42f,
                )
                if (abs(angleDeg) > maxVisibleAngle) return@forEach

                val edgeFade = (1f - (abs(angleDeg) / maxVisibleAngle)).coerceIn(0f, 1f)
                val alpha = (edgeFade * edgeFade * 0.95f).coerceIn(0f, 1f)
                if (alpha <= 0.03f) return@forEach

                val isOptical = lensStops.any { abs(it.zoomRatio - tick.zoomRatio) < 0.04f }
                val tickColor = when {
                    isOptical -> accentColor.copy(alpha = alpha)
                    tick.isMajor -> Color.White.copy(alpha = alpha * 0.92f)
                    else -> Color.White.copy(alpha = alpha * 0.45f)
                }
                val tickLen = if (tick.isMajor) majorTickLen else minorTickLen
                val strokeW = if (tick.isMajor) 2.dp.toPx() else 1.1.dp.toPx()

                rotate(degrees = angleDeg, pivot = center) {
                    drawLine(
                        color = tickColor,
                        start = Offset(cx, crestY + 4.dp.toPx()),
                        end = Offset(cx, crestY + 4.dp.toPx() + tickLen),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )

                    if (tick.isMajor && abs(angleDeg) < 34f) {
                        measuredTickLabels[tick.zoomRatio]?.let { measured ->
                            drawText(
                                textLayoutResult = measured,
                                alpha = alpha,
                                topLeft = Offset(
                                    x = cx - measured.size.width / 2f,
                                    y = crestY + labelInset,
                                ),
                            )
                        }
                    }
                }
            }

            // Fixed center indicator needle + triangle pointer
            val needleColor = if (currentZoom >= 15f) tertiaryAccent else accentColor
            drawLine(
                color = needleColor,
                start = Offset(cx, crestY + 1.dp.toPx()),
                end = Offset(cx, crestY + 19.dp.toPx()),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val pointerSize = 5.dp.toPx()
            val pointerPath = Path().apply {
                moveTo(cx, crestY - 1.dp.toPx())
                lineTo(cx - pointerSize, crestY - pointerSize * 1.4f)
                lineTo(cx + pointerSize, crestY - pointerSize * 1.4f)
                close()
            }
            drawPath(path = pointerPath, color = needleColor)
        }

        // Top readout: zoom multiplier + equivalent focal length
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = zoomText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = readoutColor,
                    modifier = Modifier.testTag("zoom_arc_readout"),
                )
                Text(
                    text = "${focalMm}mm",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }

        // Close button in top-right (48dp touch target)
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 2.dp)
                .testTag("zoom_arc_close_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.cd_close_zoom_dial),
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }

        // Quick-tap lens preset chips along lower edge inside dome
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            lensStops.forEach { stop ->
                val selected = abs(currentZoom - stop.zoomRatio) < 0.2f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else Color.White.copy(alpha = 0.12f)
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectStop(stop.zoomRatio)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("zoom_arc_stop_${stop.displayLabel}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stop.displayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                    )
                }
            }
            if (maxZoom >= 20f) {
                val ultraTarget = if (maxZoom >= 60f) minOf(70f, maxZoom) else minOf(30f, maxZoom)
                val ultraSelected = currentZoom >= 15f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(
                            if (ultraSelected) tertiaryAccent else Color.White.copy(alpha = 0.12f)
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectStop(ultraTarget)
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("zoom_arc_stop_ultra"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${ultraTarget.toInt()}x",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * Straight horizontal logarithmic zoom ruler drawn inside the lens selector capsule.
 * Uses the exact same pixelsPerDoubling ratio as ZoomSmoother.applyDialDrag so ticks track
 * the user's finger 1:1 during a single uninterrupted horizontal drag.
 */
@Composable
fun LinearZoomRulerTape(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    lensStops: List<LensStop>,
    pixelsPerDoubling: Float,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val ticks = remember(minZoom, maxZoom, lensStops) {
        ZoomSmoother.buildDialTicks(minZoom, maxZoom, lensStops)
    }

    val accentColor = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
    )

    val measuredLabels = remember(ticks, labelStyle) {
        ticks.mapNotNull { tick ->
            val label = tick.label
            if (tick.isMajor && label != null) {
                tick.zoomRatio to textMeasurer.measure(
                    text = label,
                    style = labelStyle.copy(color = Color.White),
                )
            } else null
        }.toMap()
    }

    val safeZoom = currentZoom.coerceAtLeast(0.01f)
    val ln2 = kotlin.math.ln(2.0).toFloat()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("linear_zoom_ruler"),
    ) {
        val cx = size.width / 2f
        val topPad = 7.dp.toPx()
        val majorLen = 15.dp.toPx()
        val minorLen = 8.dp.toPx()
        val labelY = topPad + majorLen + 2.dp.toPx()
        val halfSpan = (size.width / 2f) - 6.dp.toPx()

        ticks.forEach { tick ->
            val offsetPx = (kotlin.math.ln(tick.zoomRatio / safeZoom) / ln2) * pixelsPerDoubling
            if (abs(offsetPx) > halfSpan) return@forEach

            val edgeRatio = (1f - (abs(offsetPx) / halfSpan)).coerceIn(0f, 1f)
            val alpha = (edgeRatio * edgeRatio * 0.96f).coerceIn(0f, 1f)
            if (alpha <= 0.03f) return@forEach

            val x = cx + offsetPx
            val isOptical = lensStops.any { abs(it.zoomRatio - tick.zoomRatio) < 0.04f }
            val tickColor = when {
                isOptical -> accentColor.copy(alpha = alpha)
                tick.isMajor -> Color.White.copy(alpha = alpha * 0.92f)
                else -> Color.White.copy(alpha = alpha * 0.42f)
            }
            val len = if (tick.isMajor) majorLen else minorLen
            val strokeW = if (tick.isMajor) 1.9.dp.toPx() else 1.1.dp.toPx()

            drawLine(
                color = tickColor,
                start = Offset(x, topPad),
                end = Offset(x, topPad + len),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )

            if (tick.isMajor && abs(offsetPx) < halfSpan * 0.86f) {
                measuredLabels[tick.zoomRatio]?.let { measured ->
                    drawText(
                        textLayoutResult = measured,
                        alpha = alpha,
                        topLeft = Offset(
                            x = x - measured.size.width / 2f,
                            y = labelY,
                        ),
                    )
                }
            }
        }

        // Fixed center indicator needle + subtle top pointer
        val needleColor = if (safeZoom >= 15f) tertiaryAccent else accentColor
        drawLine(
            color = needleColor,
            start = Offset(cx, 3.dp.toPx()),
            end = Offset(cx, topPad + majorLen + 1.dp.toPx()),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        val ptr = 4.dp.toPx()
        val pointer = Path().apply {
            moveTo(cx, 5.dp.toPx())
            lineTo(cx - ptr, 0.5.dp.toPx())
            lineTo(cx + ptr, 0.5.dp.toPx())
            close()
        }
        drawPath(path = pointer, color = needleColor)
    }
}

