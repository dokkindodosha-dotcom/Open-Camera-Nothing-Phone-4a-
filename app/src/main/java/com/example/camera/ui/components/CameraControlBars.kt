package com.example.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.HdrOff
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.FlashMode
import com.example.camera.model.GridOverlay
import com.example.camera.model.TimerOption
import com.example.camera.model.labelRes
import java.util.Locale

@Composable
fun CameraQuickBarItems(
    flashMode: FlashMode,
    hdrEnabled: Boolean,
    timerOption: TimerOption,
    gridOverlay: GridOverlay,
    isQuickSettingsOpen: Boolean,
    iconRotationDeg: Float,
    onCycleFlash: () -> Unit,
    onToggleHdr: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleGrid: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val rotMod = Modifier.graphicsLayer { rotationZ = iconRotationDeg }

    IconButton(
        onClick = onCycleFlash,
        modifier = Modifier.testTag("flash_button"),
    ) {
        Icon(
            imageVector = when (flashMode) {
                FlashMode.OFF -> Icons.Filled.FlashOff
                FlashMode.AUTO -> Icons.Filled.FlashAuto
                FlashMode.ON -> Icons.Filled.FlashOn
                FlashMode.TORCH -> Icons.Filled.Highlight
            },
            contentDescription = stringResource(R.string.cd_flash),
            tint = if (flashMode == FlashMode.TORCH) MaterialTheme.colorScheme.tertiary else Color.White,
            modifier = rotMod,
        )
    }

    IconButton(
        onClick = onToggleHdr,
        modifier = Modifier.testTag("hdr_button"),
    ) {
        Icon(
            imageVector = if (hdrEnabled) Icons.Filled.HdrOn else Icons.Outlined.HdrOff,
            contentDescription = stringResource(R.string.cd_hdr),
            tint = if (hdrEnabled) MaterialTheme.colorScheme.secondary else Color.White,
            modifier = rotMod,
        )
    }

    IconButton(
        onClick = onCycleTimer,
        modifier = Modifier.testTag("timer_button"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = rotMod,
        ) {
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = stringResource(R.string.cd_timer),
                tint = if (timerOption != TimerOption.OFF) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.size(if (timerOption != TimerOption.OFF) 18.dp else 24.dp),
            )
            if (timerOption != TimerOption.OFF) {
                Text(
                    text = stringResource(timerOption.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    IconButton(
        onClick = onCycleGrid,
        modifier = Modifier.testTag("grid_button"),
    ) {
        Icon(
            imageVector = if (gridOverlay != GridOverlay.NONE) Icons.Filled.GridOn else Icons.Outlined.GridOff,
            contentDescription = stringResource(R.string.cd_grid),
            tint = if (gridOverlay != GridOverlay.NONE) MaterialTheme.colorScheme.primary else Color.White,
            modifier = rotMod,
        )
    }

    IconButton(
        onClick = onToggleQuickSettings,
        modifier = Modifier.testTag("quick_settings_button"),
    ) {
        Icon(
            imageVector = Icons.Filled.DashboardCustomize,
            contentDescription = stringResource(R.string.cd_quick_settings),
            tint = if (isQuickSettingsOpen) MaterialTheme.colorScheme.primary else Color.White,
            modifier = rotMod,
        )
    }

    IconButton(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("settings_button"),
    ) {
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.cd_settings),
            tint = Color.White,
            modifier = rotMod,
        )
    }
}

@Composable
fun CameraCaptureModeStrip(
    currentMode: CaptureMode,
    onSelectMode: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
    trailingControl: (@Composable () -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(28.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CaptureMode.entries.forEach { mode ->
                val selected = currentMode == mode
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMode(mode)
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mode_${mode.name.lowercase()}"),
                ) {
                    Text(
                        text = stringResource(mode.labelRes()),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            Color.White.copy(alpha = 0.78f)
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    )
                }
            }

            if (trailingControl != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp, end = 2.dp)
                        .size(width = 1.dp, height = 20.dp)
                        .background(Color.White.copy(alpha = 0.18f)),
                )
                trailingControl()
            }
        }
    }
}

@Composable
fun CameraGalleryButton(
    uiState: CameraUiState,
    iconRotationDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(1.25.dp, Color.White.copy(alpha = 0.34f)),
        modifier = modifier
            .size(54.dp)
            .testTag("gallery_button"),
    ) {
        val lastItem = uiState.lastCapturedItem
        if (lastItem != null) {
            AsyncImage(
                model = lastItem.uri,
                contentDescription = stringResource(R.string.cd_gallery),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .graphicsLayer { rotationZ = iconRotationDeg },
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = stringResource(R.string.cd_gallery),
                    tint = Color.White,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = iconRotationDeg },
                )
            }
        }
    }
}

@Composable
fun CameraPauseButton(
    isPaused: Boolean,
    iconRotationDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isPaused) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
        },
        border = androidx.compose.foundation.BorderStroke(
            1.25.dp,
            if (isPaused) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.34f),
        ),
        modifier = modifier
            .size(54.dp)
            .testTag("pause_recording_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                contentDescription = stringResource(R.string.cd_pause_resume),
                tint = if (isPaused) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = iconRotationDeg },
            )
        }
    }
}

@Composable
fun CameraProTuneButton(
    expanded: Boolean,
    iconRotationDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (expanded) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("pro_tune_button"),
    ) {
        Box(
            modifier = Modifier.size(38.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = stringResource(R.string.cd_pro_controls),
                tint = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer { rotationZ = iconRotationDeg },
            )
        }
    }
}

@Composable
fun CameraSwitchButton(
    iconRotationDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(1.25.dp, Color.White.copy(alpha = 0.34f)),
        modifier = modifier
            .size(54.dp)
            .testTag("switch_camera_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Cameraswitch,
                contentDescription = stringResource(R.string.cd_switch_camera),
                tint = Color.White,
                modifier = Modifier
                    .size(23.dp)
                    .graphicsLayer { rotationZ = iconRotationDeg },
            )
        }
    }
}

@Composable
fun OpenCameraShutterButton(
    captureMode: CaptureMode,
    isRecording: Boolean,
    isCapturing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val innerColor by animateColorAsState(
        targetValue = when {
            isRecording -> MaterialTheme.colorScheme.tertiary
            captureMode == CaptureMode.VIDEO -> MaterialTheme.colorScheme.tertiary
            captureMode == CaptureMode.HIRES_50MP -> MaterialTheme.colorScheme.secondary
            isCapturing -> Color.White.copy(alpha = 0.55f)
            else -> Color.White
        },
        label = "shutter_color",
    )

    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 30.dp else 64.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.72f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
        ),
        label = "shutter_size",
    )

    val innerRadius by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 32.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.72f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
        ),
        label = "shutter_radius",
    )

    val contentDesc = when {
        captureMode == CaptureMode.VIDEO && isRecording -> stringResource(R.string.cd_record_stop)
        captureMode == CaptureMode.VIDEO -> stringResource(R.string.cd_record_start)
        else -> stringResource(R.string.cd_shutter)
    }

    Box(
        modifier = modifier
            .size(82.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .border(3.5.dp, Color.White.copy(alpha = 0.94f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("shutter_button"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(RoundedCornerShape(innerRadius))
                .background(innerColor),
            contentAlignment = Alignment.Center,
        ) {
            if (isRecording) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = contentDesc,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun CameraStatusBadge(
    uiState: CameraUiState,
    modifier: Modifier = Modifier,
    iconRotationDeg: Float = 0f,
) {
    AnimatedVisibility(
        visible = uiState.isRecording || uiState.burstProgressLabel != null || uiState.statusBanner != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.graphicsLayer { rotationZ = iconRotationDeg },
    ) {
        if (uiState.burstProgressLabel != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("burst_progress_badge"),
            ) {
                Text(
                    text = uiState.burstProgressLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        } else if (uiState.isRecording) {
            Surface(
                color = MaterialTheme.colorScheme.tertiary,
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FiberManualRecord,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = formatRecordingDuration(uiState.recordingDurationSeconds),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        } else if (uiState.statusBanner != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = uiState.statusBanner,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

fun formatRecordingDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun RotationSuggestionButton(
    targetAngleDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(
        label = "rotate_btn_pulse",
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.96f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 850),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "rotate_btn_glow",
    )
    val iconAngle by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetAngleDeg,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.65f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
        ),
        label = "rotate_btn_angle",
    )

    val accent = MaterialTheme.colorScheme.secondary
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.70f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.5.dp,
            color = accent.copy(alpha = glowAlpha),
        ),
        tonalElevation = 4.dp,
        modifier = modifier
            .size(48.dp)
            .testTag("rotation_suggestion_button"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(accent.copy(alpha = 0.14f)),
        ) {
            Icon(
                imageVector = Icons.Filled.ScreenRotation,
                contentDescription = stringResource(R.string.cd_rotate_screen),
                tint = accent,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer { rotationZ = iconAngle },
            )
        }
    }
}

