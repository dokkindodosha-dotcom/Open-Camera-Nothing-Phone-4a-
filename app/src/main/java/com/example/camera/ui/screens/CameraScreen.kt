package com.example.camera.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.HdrOff
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.FlashMode
import com.example.camera.model.GridOverlay
import com.example.camera.model.TimerOption
import com.example.camera.model.ZoomSmoother
import com.example.camera.model.labelRes
import com.example.camera.ui.components.CompositionGridOverlay
import com.example.camera.ui.components.CountdownOverlay
import com.example.camera.ui.components.FocusReticleOverlay
import com.example.camera.ui.components.GlyphFillBorderOverlay
import com.example.camera.ui.components.HorizonLevelOverlay
import com.example.camera.ui.components.LiveHistogramCard
import com.example.camera.ui.components.Nothing4aLensSelectorBar
import com.example.camera.ui.components.ProManualControlPanel
import com.example.camera.ui.components.QuickSettingsPopup
import com.example.camera.ui.components.TelemetryHudBanner
import com.example.camera.ui.components.ZoomArcDial
import com.example.camera.ui.components.ZoomIndicatorPill
import com.example.camera.viewmodel.OpenCameraViewModel
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

@Composable
fun CameraScreen(
    uiState: CameraUiState,
    settings: CameraSettingsState,
    viewModel: OpenCameraViewModel,
    onOpenSettings: () -> Unit,
    onOpenGallery: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasPromptedAudioInVideo by remember { mutableStateOf(false) }
    var isQuickSettingsOpen by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED || results[Manifest.permission.CAMERA] == true
        hasAudioPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED || results[Manifest.permission.RECORD_AUDIO] == true
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
    }

    // Re-check permissions when returning from Android App Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                hasAudioPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val missing = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    LaunchedEffect(uiState.captureMode, hasAudioPermission, settings.recordAudio) {
        if (uiState.captureMode == CaptureMode.VIDEO &&
            settings.recordAudio &&
            hasCameraPermission &&
            !hasAudioPermission &&
            !hasPromptedAudioInVideo
        ) {
            hasPromptedAudioInVideo = true
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(uiState.isRecording) {
        if (uiState.isRecording && isQuickSettingsOpen) {
            isQuickSettingsOpen = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (!hasCameraPermission) {
            CameraPermissionPrompt(
                onGrantClick = {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                    )
                },
                onOpenAppSettings = {
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(intent)
                    }
                },
            )
        } else {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            val latestIsRecording by rememberUpdatedState(uiState.isRecording)
            val latestTouchToCapture by rememberUpdatedState(settings.touchToCapture)

            // Rebind CameraX whenever lens facing, capture mode, aspect ratio, color profile, scene mode, quality, or device profile changes
            LaunchedEffect(
                uiState.lensFacing,
                uiState.captureMode,
                settings.aspectRatio,
                settings.videoResolution,
                settings.stabilizationEnabled,
                settings.hdrEnabled,
                settings.droEnabled,
                settings.colorProfile,
                settings.sceneMode,
                settings.jpegQuality,
                settings.nothing4aProfileEnabled,
                hasCameraPermission,
            ) {
                if (!latestIsRecording) {
                    viewModel.bindCamera(lifecycleOwner, previewView)
                }
            }

            // Optional maximum screen brightness during viewfinder (classic Open Camera feature)
            DisposableEffect(settings.maxScreenBrightness, uiState.screenFlashActive) {
                val window = (context as? android.app.Activity)?.window
                val original = window?.attributes?.screenBrightness
                if (window != null && (settings.maxScreenBrightness || uiState.screenFlashActive)) {
                    window.attributes = window.attributes.apply { screenBrightness = 1.0f }
                }
                onDispose {
                    if (window != null && original != null && (settings.maxScreenBrightness || uiState.screenFlashActive)) {
                        window.attributes = window.attributes.apply { screenBrightness = original }
                    }
                }
            }

            var isZoomDialExpanded by remember { mutableStateOf(false) }
            var isDialDragging by remember { mutableStateOf(false) }
            val latestZoom by rememberUpdatedState(uiState.zoomRatio)
            val lensBarPxPerDoubling = with(LocalDensity.current) { 128.dp.toPx() }

            LaunchedEffect(uiState.zoomDetentTick) {
                if (uiState.zoomDetentTick > 0) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            // Auto-collapse semi-circle zoom dial after inactivity when not actively dragging
            LaunchedEffect(isZoomDialExpanded, isDialDragging, uiState.zoomRatio) {
                if (isZoomDialExpanded && !isDialDragging) {
                    delay(3_200L)
                    isZoomDialExpanded = false
                }
            }

            DisposableEffect(lifecycleOwner) {
                onDispose {
                    if (latestIsRecording) viewModel.stopRecording()
                }
            }

            // Viewfinder container respecting aspect ratio and available bounds (safe in portrait, landscape & tablets)
            val previewAspect = when {
                uiState.captureMode == CaptureMode.VIDEO -> 9f / 16f
                settings.aspectRatio == AspectRatioOption.RATIO_16_9 -> 9f / 16f
                else -> 3f / 4f
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else previewAspect
                val previewSizeModifier = if (containerAspect > previewAspect) {
                    Modifier
                        .height(maxHeight)
                        .aspectRatio(previewAspect)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(previewAspect)
                }

                Box(
                    modifier = previewSizeModifier
                        .clip(RoundedCornerShape(20.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var isPinching = false
                                try {
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            isPinching = true
                                            val zoomChange = event.calculateZoom()
                                            if (abs(zoomChange - 1f) > 0.002f) {
                                                viewModel.onPinchZoom(zoomChange)
                                            }
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) change.consume()
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                } finally {
                                    if (isPinching) {
                                        viewModel.onPinchEnded()
                                    }
                                }
                            }
                        }
                        .pointerInput(previewView) {
                            detectTapGestures(
                                onTap = { offset ->
                                    viewModel.tapToFocus(previewView, offset.x, offset.y, lockAeAf = false)
                                    if (latestTouchToCapture) {
                                        viewModel.onShutterPressed()
                                    }
                                },
                                onLongPress = { offset ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.tapToFocus(previewView, offset.x, offset.y, lockAeAf = true)
                                },
                            )
                        },
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize(),
                    )

                    CompositionGridOverlay(gridOverlay = settings.gridOverlay)

                    FocusReticleOverlay(indicator = uiState.focusTapIndicator)

                    HorizonLevelOverlay(
                        rollDegrees = uiState.rollAngleDegrees,
                        isLevelAligned = uiState.isLevelAligned,
                        visible = settings.showHorizonLevel,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    GlyphFillBorderOverlay(
                        enabled = settings.glyphFillEnabled,
                        warmth = settings.glyphFillWarmth,
                    )

                    if (settings.showHistogram && uiState.captureMode != CaptureMode.VIDEO) {
                        LiveHistogramCard(
                            bins = uiState.histogramBins,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                        )
                    }

                    CountdownOverlay(
                        secondsRemaining = uiState.countdownRemainingSeconds,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            // Top gradient + Open Camera quick bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { viewModel.cycleFlashMode() },
                        modifier = Modifier.testTag("flash_button"),
                    ) {
                        Icon(
                            imageVector = when (uiState.flashMode) {
                                FlashMode.OFF -> Icons.Filled.FlashOff
                                FlashMode.AUTO -> Icons.Filled.FlashAuto
                                FlashMode.ON -> Icons.Filled.FlashOn
                                FlashMode.TORCH -> Icons.Filled.Highlight
                            },
                            contentDescription = stringResource(R.string.cd_flash),
                            tint = if (uiState.flashMode == FlashMode.TORCH) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                Color.White
                            },
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleHdr() },
                        modifier = Modifier.testTag("hdr_button"),
                    ) {
                        Icon(
                            imageVector = if (settings.hdrEnabled) Icons.Filled.HdrOn else Icons.Outlined.HdrOff,
                            contentDescription = stringResource(R.string.cd_hdr),
                            tint = if (settings.hdrEnabled) MaterialTheme.colorScheme.secondary else Color.White,
                        )
                    }

                    IconButton(
                        onClick = { viewModel.cycleTimerOption() },
                        modifier = Modifier.testTag("timer_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = stringResource(R.string.cd_timer),
                                tint = if (settings.timerOption != TimerOption.OFF) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(if (settings.timerOption != TimerOption.OFF) 18.dp else 24.dp),
                            )
                            if (settings.timerOption != TimerOption.OFF) {
                                Text(
                                    text = stringResource(settings.timerOption.labelRes()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.cycleGridOverlay() },
                        modifier = Modifier.testTag("grid_button"),
                    ) {
                        Icon(
                            imageVector = if (settings.gridOverlay != GridOverlay.NONE) {
                                Icons.Filled.GridOn
                            } else {
                                Icons.Outlined.GridOff
                            },
                            contentDescription = stringResource(R.string.cd_grid),
                            tint = if (settings.gridOverlay != GridOverlay.NONE) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White
                            },
                        )
                    }

                    IconButton(
                        onClick = { isQuickSettingsOpen = !isQuickSettingsOpen },
                        modifier = Modifier.testTag("quick_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DashboardCustomize,
                            contentDescription = stringResource(R.string.cd_quick_settings),
                            tint = if (isQuickSettingsOpen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White
                            },
                        )
                    }

                    IconButton(
                        onClick = {
                            isQuickSettingsOpen = false
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = Color.White,
                        )
                    }
                }

                QuickSettingsPopup(
                    visible = isQuickSettingsOpen,
                    uiState = uiState,
                    settings = settings,
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onSelectFlash = { viewModel.setFlashMode(it) },
                    onSelectFocus = { viewModel.updateFocusMode(it) },
                    onStepEv = { delta -> viewModel.updateEv(uiState.proState.evIndex + delta) },
                    onSelectWhiteBalance = { viewModel.updateWhiteBalance(it) },
                    onSelectSceneMode = { viewModel.setSceneMode(it) },
                    onSelectColorProfile = { viewModel.setColorProfile(it) },
                    onSelectAspectRatio = { viewModel.setAspectRatio(it) },
                    onSelectVideoResolution = { viewModel.setVideoResolution(it) },
                    onSelectTimer = { viewModel.setTimerOption(it) },
                    onSelectBurst = { viewModel.setBurstCount(it) },
                    onSelectGrid = { viewModel.setGridOverlay(it) },
                    onToggleHdr = { viewModel.toggleHdr() },
                    onToggleDro = { viewModel.toggleDro() },
                    onToggleHorizon = { viewModel.toggleHorizonLevel() },
                    onToggleHistogram = { viewModel.toggleHistogram() },
                    onToggleAutoLevel = { viewModel.toggleAutoLevelPhotos() },
                    onToggleStampDate = { viewModel.toggleStampDateTime() },
                    onToggleGlyphFill = { viewModel.toggleGlyphFill() },
                    onToggleRecordAudio = { viewModel.toggleRecordAudio() },
                    onOpenFullSettings = {
                        isQuickSettingsOpen = false
                        onOpenSettings()
                    },
                    onDismiss = { isQuickSettingsOpen = false },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                if (settings.showTelemetryHud) {
                    val activeStop = uiState.availableLensStops.minByOrNull {
                        abs(it.zoomRatio - uiState.zoomRatio)
                    }
                    TelemetryHudBanner(
                        deviceLabel = uiState.capabilities.deviceDisplayName,
                        activeLensSpec = activeStop?.sensorSpec ?: "50MP GN9 OIS",
                        aspectLabel = if (uiState.captureMode == CaptureMode.VIDEO) {
                            settings.videoResolution.shortLabel
                        } else {
                            settings.aspectRatio.label
                        },
                        hdrActive = settings.hdrEnabled,
                        colorProfileLabel = settings.colorProfile.shortLabel,
                        iso = uiState.proState.iso,
                        evIndex = uiState.proState.evIndex,
                        evStep = uiState.capabilities.exposureStep,
                        freeStorageGb = if (settings.showFreeSpace) uiState.freeStorageGb else null,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                // Recording duration badge, burst progress badge, or transient status banner
                AnimatedVisibility(
                    visible = uiState.isRecording || uiState.burstProgressLabel != null || uiState.statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp),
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
                                    text = formatDuration(uiState.recordingDurationSeconds),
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

            // Bottom control dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                        )
                    )
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ZoomIndicatorPill(
                    zoomRatio = uiState.zoomRatio,
                    visible = uiState.isZooming && !isZoomDialExpanded,
                    modifier = Modifier.padding(bottom = 6.dp),
                )

                AnimatedVisibility(
                    visible = isZoomDialExpanded,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
                ) {
                    ZoomArcDial(
                        currentZoom = uiState.zoomRatio,
                        minZoom = uiState.capabilities.minZoom,
                        maxZoom = uiState.capabilities.maxZoom,
                        lensStops = uiState.availableLensStops,
                        onZoomDrag = { nextZoom -> viewModel.onDialZoom(nextZoom) },
                        onSelectStop = { target -> viewModel.setZoomRatio(target) },
                        onInteractionStart = { isDialDragging = true },
                        onInteractionEnd = {
                            isDialDragging = false
                            viewModel.onDialInteractionEnded()
                        },
                        onClose = {
                            isDialDragging = false
                            isZoomDialExpanded = false
                        },
                    )
                }

                AnimatedVisibility(
                    visible = !isZoomDialExpanded,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Nothing4aLensSelectorBar(
                        lensStops = uiState.availableLensStops,
                        currentZoom = uiState.zoomRatio,
                        maxZoom = uiState.capabilities.maxZoom,
                        onSelectZoom = { viewModel.setZoomRatio(it) },
                        onOpenDial = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isZoomDialExpanded = true
                        },
                        onDragDial = { dragDelta ->
                            val next = ZoomSmoother.applyDialDrag(
                                currentZoom = latestZoom,
                                dragDeltaPx = dragDelta,
                                pixelsPerDoubling = lensBarPxPerDoubling,
                                minZoom = uiState.capabilities.minZoom,
                                maxZoom = uiState.capabilities.maxZoom,
                            )
                            viewModel.onDialZoom(next)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                ProManualControlPanel(
                    visible = uiState.isProPanelExpanded && uiState.captureMode != CaptureMode.VIDEO,
                    proState = uiState.proState,
                    capabilities = uiState.capabilities,
                    glyphFillEnabled = settings.glyphFillEnabled,
                    glyphWarmth = settings.glyphFillWarmth,
                    onUpdateEv = { viewModel.updateEv(it) },
                    onUpdateIso = { viewModel.updateIso(it) },
                    onUpdateShutter = { viewModel.updateShutterSpeed(it) },
                    onUpdateFocusMode = { mode, dist -> viewModel.updateFocusMode(mode, dist) },
                    onUpdateWhiteBalance = { viewModel.updateWhiteBalance(it) },
                    onSetGlyphWarmth = { viewModel.setGlyphWarmth(it) },
                    onResetPro = { viewModel.resetProControls() },
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Capture Mode Strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CaptureMode.entries.forEach { mode ->
                        val selected = uiState.captureMode == mode
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setCaptureMode(mode)
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mode_${mode.name.lowercase()}"),
                        ) {
                            Text(
                                text = stringResource(mode.labelRes()),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    Color.White.copy(alpha = 0.72f)
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Main Shutter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Recent Capture Thumbnail / Gallery Button
                    Surface(
                        onClick = onOpenGallery,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(54.dp)
                            .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .testTag("gallery_button"),
                    ) {
                        val lastItem = uiState.lastCapturedItem
                        if (lastItem != null) {
                            AsyncImage(
                                model = lastItem.uri,
                                contentDescription = stringResource(R.string.cd_gallery),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = stringResource(R.string.cd_gallery),
                                    tint = Color.White,
                                )
                            }
                        }
                    }

                    // Dual-Ring Tactile Shutter Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (uiState.isRecording) {
                            Surface(
                                onClick = { viewModel.togglePauseRecording() },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(50.dp)
                                    .testTag("pause_recording_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (uiState.isRecordingPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = stringResource(R.string.cd_pause_resume),
                                        tint = Color.White,
                                    )
                                }
                            }
                        }

                        OpenCameraShutterButton(
                            captureMode = uiState.captureMode,
                            isRecording = uiState.isRecording,
                            isCapturing = uiState.isCapturing,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onShutterPressed()
                            },
                        )
                    }

                    // Right Action Cluster: Pro Tune + Camera Switch
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (uiState.captureMode != CaptureMode.VIDEO) {
                            IconButton(
                                onClick = { viewModel.toggleProPanel() },
                                modifier = Modifier.testTag("pro_tune_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = stringResource(R.string.cd_pro_controls),
                                    tint = if (uiState.isProPanelExpanded) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White
                                    },
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.switchCamera()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("switch_camera_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = stringResource(R.string.cd_switch_camera),
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-screen soft white flash overlay for front camera selfies
        if (uiState.screenFlashActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.94f)),
            )
        }

        // Error dialog pill if hardware reports an issue
        uiState.errorMessage?.let { errorMsg ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.clearError() },
                        modifier = Modifier.testTag("error_dismiss_button"),
                    ) {
                        Text(stringResource(R.string.action_dismiss))
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenCameraShutterButton(
    captureMode: CaptureMode,
    isRecording: Boolean,
    isCapturing: Boolean,
    onClick: () -> Unit,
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
        targetValue = if (isRecording) 30.dp else 62.dp,
        label = "shutter_size",
    )

    val innerRadius by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 31.dp,
        label = "shutter_radius",
    )

    val contentDesc = when {
        captureMode == CaptureMode.VIDEO && isRecording -> stringResource(R.string.cd_record_stop)
        captureMode == CaptureMode.VIDEO -> stringResource(R.string.cd_record_start)
        else -> stringResource(R.string.cd_shutter)
    }

    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .border(3.5.dp, Color.White.copy(alpha = 0.92f), CircleShape)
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
private fun CameraPermissionPrompt(
    onGrantClick: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        ElevatedCard(
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.permission_camera_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.permission_camera_rationale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onGrantClick,
                    modifier = Modifier.testTag("grant_camera_permission_button"),
                ) {
                    Text(stringResource(R.string.permission_grant_action))
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onOpenAppSettings,
                    modifier = Modifier.testTag("open_app_settings_button"),
                ) {
                    Text(stringResource(R.string.permission_open_settings))
                }
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
