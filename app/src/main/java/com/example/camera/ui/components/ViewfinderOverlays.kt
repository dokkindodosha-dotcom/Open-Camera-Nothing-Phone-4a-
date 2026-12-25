package com.example.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.camera.model.FocusTapIndicator
import com.example.camera.model.GridOverlay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CompositionGridOverlay(
    gridOverlay: GridOverlay,
    modifier: Modifier = Modifier,
) {
    if (gridOverlay == GridOverlay.NONE) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.36f)
        val stroke = 1.dp.toPx()

        when (gridOverlay) {
            GridOverlay.RULE_OF_THIRDS -> {
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                for (i in 1..2) {
                    drawLine(lineColor, Offset(thirdW * i, 0f), Offset(thirdW * i, size.height), stroke)
                    drawLine(lineColor, Offset(0f, thirdH * i), Offset(size.width, thirdH * i), stroke)
                }
            }
            GridOverlay.GOLDEN_RATIO -> {
                val phi1 = 0.382f
                val phi2 = 0.618f
                drawLine(lineColor, Offset(size.width * phi1, 0f), Offset(size.width * phi1, size.height), stroke)
                drawLine(lineColor, Offset(size.width * phi2, 0f), Offset(size.width * phi2, size.height), stroke)
                drawLine(lineColor, Offset(0f, size.height * phi1), Offset(size.width, size.height * phi1), stroke)
                drawLine(lineColor, Offset(0f, size.height * phi2), Offset(size.width, size.height * phi2), stroke)
            }
            GridOverlay.CROSSHAIR -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arm = 22.dp.toPx()
                drawLine(lineColor, Offset(cx - arm, cy), Offset(cx + arm, cy), 1.5.dp.toPx())
                drawLine(lineColor, Offset(cx, cy - arm), Offset(cx, cy + arm), 1.5.dp.toPx())
                drawCircle(lineColor, radius = 32.dp.toPx(), center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            }
            GridOverlay.NONE -> Unit
        }
    }
}

@Composable
fun HorizonLevelOverlay(
    rollDegrees: Float,
    isLevelAligned: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val clampedVisualRoll = rollDegrees.coerceIn(-45f, 45f)
    val animatedRoll by animateFloatAsState(
        targetValue = clampedVisualRoll,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "horizon_roll",
    )

    val alignedColor = MaterialTheme.colorScheme.secondary
    val offLevelColor = Color.White.copy(alpha = 0.78f)
    val activeColor = if (isLevelAligned) alignedColor else offLevelColor

    // Fixed-size pure Canvas with no conditional sibling nodes so the center line NEVER shifts near 0°.
    Canvas(modifier = modifier.size(width = 180.dp, height = 36.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val wing = 56.dp.toPx()
        val gap = 14.dp.toPx()

        // Fixed reference ticks on left and right
        drawLine(
            color = if (isLevelAligned) alignedColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.36f),
            start = Offset(cx - wing - 12.dp.toPx(), cy),
            end = Offset(cx - wing - 3.dp.toPx(), cy),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = if (isLevelAligned) alignedColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.36f),
            start = Offset(cx + wing + 3.dp.toPx(), cy),
            end = Offset(cx + wing + 12.dp.toPx(), cy),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Rotating horizon wings (+animatedRoll keeps the line parallel to the real-world horizon)
        rotate(degrees = animatedRoll, pivot = Offset(cx, cy)) {
            drawLine(
                color = activeColor,
                start = Offset(cx - wing, cy),
                end = Offset(cx - gap, cy),
                strokeWidth = if (isLevelAligned) 2.6.dp.toPx() else 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = activeColor,
                start = Offset(cx + gap, cy),
                end = Offset(cx + wing, cy),
                strokeWidth = if (isLevelAligned) 2.6.dp.toPx() else 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = activeColor,
                radius = if (isLevelAligned) 3.dp.toPx() else 2.4.dp.toPx(),
                center = Offset(cx, cy),
            )
        }
    }
}

@Composable
fun HorizonAngleBadge(
    rollDegrees: Float,
    isLevelAligned: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val alignedColor = MaterialTheme.colorScheme.secondary
    val activeColor = if (isLevelAligned) alignedColor else Color.White.copy(alpha = 0.92f)
    val clampedMiniTilt = rollDegrees.coerceIn(-45f, 45f)
    val animatedMiniTilt by animateFloatAsState(
        targetValue = clampedMiniTilt,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "horizon_badge_tilt",
    )

    val displayAngle = if (abs(rollDegrees) < 0.05f) 0f else rollDegrees
    val angleText = if (displayAngle == 0f) {
        "0.0°"
    } else {
        String.format(Locale.US, "%+.1f°", displayAngle)
    }

    Surface(
        color = Color.Black.copy(alpha = 0.40f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 0.8.dp,
            color = if (isLevelAligned) alignedColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.18f),
        ),
        modifier = modifier.testTag("horizon_angle_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Miniature live spirit-level indicator synced with the center horizon line
            Canvas(modifier = Modifier.size(width = 16.dp, height = 10.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val halfBar = 5.dp.toPx()
                val refDot = 1.dp.toPx()
                drawCircle(
                    color = if (isLevelAligned) alignedColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.36f),
                    radius = refDot,
                    center = Offset(1.dp.toPx(), cy),
                )
                drawCircle(
                    color = if (isLevelAligned) alignedColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.36f),
                    radius = refDot,
                    center = Offset(size.width - 1.dp.toPx(), cy),
                )
                rotate(degrees = animatedMiniTilt, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = activeColor,
                        start = Offset(cx - halfBar, cy),
                        end = Offset(cx + halfBar, cy),
                        strokeWidth = if (isLevelAligned) 2.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            Text(
                text = angleText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = activeColor,
                maxLines = 1,
                modifier = Modifier.width(38.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
    }
}

@Composable
fun LiveHistogramCard(
    bins: List<Float>,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
) {
    val curveStroke = MaterialTheme.colorScheme.secondary
    val fillTop = MaterialTheme.colorScheme.primary
    val clipWarn = MaterialTheme.colorScheme.tertiary
    val safeBins = if (bins.size >= 4) bins else List(24) { 0.08f }

    // Estimate normalized mean brightness (0..100%) weighted by bin index
    val totalWeight = safeBins.sum().coerceAtLeast(0.001f)
    val weightedMean = safeBins.indices.sumOf { idx ->
        ((idx + 0.5) / safeBins.size) * safeBins[idx].toDouble()
    }.toFloat() / totalWeight
    val avgPercent = (weightedMean * 100f).roundToInt().coerceIn(0, 100)
    val isClipped = safeBins.takeLast(2).any { it > 0.88f }
    val isUnderexposed = weightedMean < 0.20f

    val badgeColor = when {
        isClipped -> clipWarn
        isUnderexposed -> MaterialTheme.colorScheme.primary
        else -> curveStroke
    }

    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (embedded) 10.dp else 12.dp,
                    vertical = if (embedded) 5.dp else 7.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left compact label + live brightness % indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(badgeColor, CircleShape),
                )
                Text(
                    text = stringResource(R.string.label_luma),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = Color.White.copy(alpha = 0.68f),
                )
                Text(
                    text = "$avgPercent%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isClipped) clipWarn else Color.White.copy(alpha = 0.92f),
                )
            }

            // Smooth anti-aliased luminance waveform curve with gradient fill & zone guides
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .testTag("luma_waveform_canvas"),
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Subtle shadow / midtone / highlight zone reference ticks
                val guideColor = Color.White.copy(alpha = 0.14f)
                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))
                for (q in 1..3) {
                    val gx = w * (q / 4f)
                    drawLine(
                        color = guideColor,
                        start = Offset(gx, 2f),
                        end = Offset(gx, h - 1f),
                        strokeWidth = 1f,
                        pathEffect = dash,
                    )
                }

                // Baseline
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(0f, h - 0.5f),
                    end = Offset(w, h - 0.5f),
                    strokeWidth = 1f,
                )

                val stepX = w / (safeBins.size - 1).coerceAtLeast(1)
                val pts = safeBins.mapIndexed { idx, value ->
                    val clamped = value.coerceIn(0.03f, 1f)
                    Offset(idx * stepX, h - 2f - clamped * (h - 5f))
                }

                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            fillTop.copy(alpha = 0.44f),
                            curveStroke.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                    ),
                )

                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        colors = if (isClipped) {
                            listOf(
                                fillTop.copy(alpha = 0.8f),
                                curveStroke.copy(alpha = 0.95f),
                                clipWarn,
                            )
                        } else {
                            listOf(
                                fillTop.copy(alpha = 0.72f),
                                Color.White.copy(alpha = 0.9f),
                                curveStroke.copy(alpha = 0.95f),
                            )
                        },
                    ),
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }

    if (embedded) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .testTag("luma_histogram_strip"),
            color = Color.Black.copy(alpha = 0.56f),
            shape = RoundedCornerShape(14.dp),
        ) {
            content()
        }
    }
}

@Composable
fun FocusReticleOverlay(
    indicator: FocusTapIndicator?,
    modifier: Modifier = Modifier,
) {
    val visible = indicator != null
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + scaleIn(initialScale = 1.25f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            indicator?.let { tap ->
                val ringColor = if (tap.locked) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                }
                val halfSizePx = with(LocalDensity.current) { 34.dp.toPx() }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (tap.x - halfSizePx).roundToInt(),
                            y = (tap.y - halfSizePx).roundToInt(),
                        )
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .border(1.8.dp, ringColor, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(ringColor, CircleShape),
                        )
                    }
                    if (tap.locked) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = ringColor,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp),
                                )
                                Text(
                                    text = "AE/AF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlyphFillBorderOverlay(
    enabled: Boolean,
    warmth: Float,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = enabled,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        // Interpolate between Cool Daylight (0f) and Warm Tungsten (1f)
        val coolColor = Color(0xFFEAF4FF)
        val warmColor = Color(0xFFFFD8A8)
        val glowColor = Color(
            red = coolColor.red + (warmColor.red - coolColor.red) * warmth,
            green = coolColor.green + (warmColor.green - coolColor.green) * warmth,
            blue = coolColor.blue + (warmColor.blue - coolColor.blue) * warmth,
            alpha = 0.88f,
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val borderWidth = 18.dp.toPx()
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, glowColor.copy(alpha = 0.45f)),
                ),
                cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = borderWidth,
                    pathEffect = PathEffect.cornerPathEffect(28.dp.toPx()),
                ),
            )
        }
    }
}

@Composable
fun CountdownOverlay(
    secondsRemaining: Int,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = secondsRemaining > 0,
        enter = fadeIn() + scaleIn(initialScale = 1.4f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier.size(116.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = secondsRemaining.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun TelemetryHudBanner(
    deviceLabel: String,
    activeLensSpec: String,
    aspectLabel: String,
    hdrActive: Boolean,
    colorProfileLabel: String,
    iso: Int?,
    evIndex: Int,
    evStep: Float,
    modifier: Modifier = Modifier,
    freeStorageGb: Float? = null,
    histogramBins: List<Float>? = null,
) {
    Surface(
        modifier = modifier
            .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .testTag("telemetry_hud_banner"),
        color = Color.Black.copy(alpha = 0.54f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    )
                    Text(
                        text = activeLensSpec,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (freeStorageGb != null && freeStorageGb > 0f) {
                        HudPill(
                            text = String.format(Locale.US, "%.1f GB", freeStorageGb),
                            highlight = false,
                        )
                    }
                    if (hdrActive) {
                        HudPill(text = stringResource(R.string.label_hdr), highlight = true)
                    }
                    HudPill(text = colorProfileLabel, highlight = false)
                    HudPill(text = aspectLabel, highlight = false)
                    val evVal = evIndex * evStep
                    val evText = if (evIndex == 0) "EV 0" else String.format(Locale.US, "EV %+.1f", evVal)
                    val isoText = iso?.let { "ISO $it" } ?: evText
                    Text(
                        text = isoText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (histogramBins != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .height(0.6.dp)
                        .background(Color.White.copy(alpha = 0.12f)),
                )
                LiveHistogramCard(
                    bins = histogramBins,
                    embedded = true,
                )
            }
        }
    }
}

@Composable
private fun HudPill(text: String, highlight: Boolean) {
    Surface(
        color = if (highlight) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
        } else {
            Color.White.copy(alpha = 0.14f)
        },
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (highlight) MaterialTheme.colorScheme.onSecondaryContainer else Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

@Composable
fun ZoomIndicatorPill(
    zoomRatio: Float,
    visible: Boolean,
    modifier: Modifier = Modifier,
    focalMm: Int? = null,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier,
    ) {
        val label = if (zoomRatio >= 10f) {
            String.format(Locale.US, "%.0f×", zoomRatio)
        } else {
            String.format(Locale.US, "%.1f×", zoomRatio)
        }
        Surface(
            color = Color.Black.copy(alpha = 0.68f),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (focalMm != null) {
                    Text(
                        text = "${focalMm}mm",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}
