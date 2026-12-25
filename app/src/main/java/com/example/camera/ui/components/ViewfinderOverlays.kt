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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

    val animatedRoll by animateFloatAsState(
        targetValue = rollDegrees,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "horizon_roll",
    )

    val alignedColor = MaterialTheme.colorScheme.secondary
    val offLevelColor = Color.White.copy(alpha = 0.72f)
    val activeColor = if (isLevelAligned) alignedColor else offLevelColor

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(164.dp, 36.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val wing = 52.dp.toPx()
            val gap = 14.dp.toPx()

            // Fixed reference ticks on left and right
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx - wing - 10.dp.toPx(), cy),
                end = Offset(cx - wing - 2.dp.toPx(), cy),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx + wing + 2.dp.toPx(), cy),
                end = Offset(cx + wing + 10.dp.toPx(), cy),
                strokeWidth = 1.5.dp.toPx(),
            )

            // Rotating horizon wings
            rotate(degrees = -animatedRoll, pivot = Offset(cx, cy)) {
                drawLine(
                    color = activeColor,
                    start = Offset(cx - wing, cy),
                    end = Offset(cx - gap, cy),
                    strokeWidth = if (isLevelAligned) 2.5.dp.toPx() else 1.8.dp.toPx(),
                )
                drawLine(
                    color = activeColor,
                    start = Offset(cx + gap, cy),
                    end = Offset(cx + wing, cy),
                    strokeWidth = if (isLevelAligned) 2.5.dp.toPx() else 1.8.dp.toPx(),
                )
                drawCircle(
                    color = activeColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }

        if (abs(animatedRoll) >= 0.4f) {
            Text(
                text = String.format(Locale.US, "%+.1f°", animatedRoll),
                style = MaterialTheme.typography.labelSmall,
                color = activeColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 14.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
fun LiveHistogramCard(
    bins: List<Float>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.56f),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = stringResource(R.string.label_luma),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Canvas(modifier = Modifier.size(width = 88.dp, height = 28.dp)) {
                val count = bins.size.coerceAtLeast(1)
                val barW = size.width / count
                bins.forEachIndexed { index, value ->
                    val h = (value * size.height).coerceAtLeast(2f)
                    val color = if (index >= count - 3 && value > 0.85f) {
                        accentColor
                    } else {
                        barColor.copy(alpha = 0.85f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(index * barW + 0.8f, size.height - h),
                        size = Size((barW - 1.6f).coerceAtLeast(1f), h),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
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
) {
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.52f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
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
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier,
    ) {
        val label = if (zoomRatio >= 10f) {
            String.format(Locale.US, "%.0fx", zoomRatio)
        } else {
            String.format(Locale.US, "%.1fx", zoomRatio)
        }
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 4.dp,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}
