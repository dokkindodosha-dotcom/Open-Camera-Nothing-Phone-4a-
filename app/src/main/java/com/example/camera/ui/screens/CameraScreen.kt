package com.example.camera.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.OrientationUtils
import com.example.camera.model.ZoomSmoother
import com.example.camera.ui.components.CameraCaptureModeStrip
import com.example.camera.ui.components.CameraGalleryButton
import com.example.camera.ui.components.CameraPauseButton
import com.example.camera.ui.components.CameraProTuneButton
import com.example.camera.ui.components.CameraQuickBarItems
import com.example.camera.ui.components.CameraStatusBadge
import com.example.camera.ui.components.CameraSwitchButton
import com.example.camera.ui.components.CompositionGridOverlay
import com.example.camera.ui.components.CountdownOverlay
import com.example.camera.ui.components.FocusReticleOverlay
import com.example.camera.ui.components.GlyphFillBorderOverlay
import com.example.camera.ui.components.HorizonAngleBadge
import com.example.camera.ui.components.HorizonLevelOverlay
import com.example.camera.ui.components.LiveHistogramCard
import com.example.camera.ui.components.Nothing4aLensSelectorBar
import com.example.camera.ui.components.OpenCameraShutterButton
import com.example.camera.ui.components.ProManualControlPanel
import com.example.camera.ui.components.QuickSettingsPopup
import com.example.camera.ui.components.TelemetryHudBanner
import com.example.camera.ui.components.ZoomIndicatorPill
import com.example.camera.viewmodel.OpenCameraViewModel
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
    val hostView = LocalView.current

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

    // iPhone Camera-style rotation that honors system auto-rotate lock and also offers an
    // Android-style floating Rotate suggestion pill whenever the phone turns while locked.
    val displayRotation = hostView.display?.rotation ?: Surface.ROTATION_0
    var isSystemAutoRotateEnabled by remember {
        mutableStateOf(isSystemAutoRotateOn(context))
    }
    var rawSensorRotation by remember {
        mutableIntStateOf(displayRotation)
    }
    var manualRotationOverride by remember {
        mutableStateOf<Int?>(null)
    }
    var targetIconAngle by remember { mutableStateOf(0f) }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                isSystemAutoRotateEnabled = isSystemAutoRotateOn(context)
            }
        }
        val uri = Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION)
        runCatching {
            context.contentResolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                val next = OrientationUtils.degreesToSurfaceRotation(orientation, rawSensorRotation)
                if (next != rawSensorRotation) {
                    rawSensorRotation = next
                }
            }
        }
        if (listener.canDetectOrientation()) {
            listener.enable()
        }
        onDispose { listener.disable() }
    }

    LaunchedEffect(isSystemAutoRotateEnabled, rawSensorRotation, displayRotation) {
        if (isSystemAutoRotateEnabled) {
            manualRotationOverride = null
        } else if (manualRotationOverride != null && rawSensorRotation == displayRotation) {
            // Turning the phone back upright automatically clears the temporary manual override.
            manualRotationOverride = null
        }
    }

    val effectiveRotation = OrientationUtils.resolveEffectiveRotation(
        isAutoRotateEnabled = isSystemAutoRotateEnabled,
        sensorRotation = rawSensorRotation,
        displayRotation = displayRotation,
        manualOverride = manualRotationOverride,
    )
    val showRotateSuggestion = OrientationUtils.shouldShowRotationSuggestion(
        isAutoRotateEnabled = isSystemAutoRotateEnabled,
        sensorRotation = rawSensorRotation,
        effectiveRotation = effectiveRotation,
    )
    LaunchedEffect(effectiveRotation, displayRotation) {
        viewModel.updateDeviceRotation(effectiveRotation)
        val desired = OrientationUtils.relativeIconRotationDegrees(effectiveRotation, displayRotation)
        targetIconAngle = OrientationUtils.shortestRotationTarget(targetIconAngle, desired)
    }

    val animatedIconAngle by animateFloatAsState(
        targetValue = targetIconAngle,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "camera_icon_rotation",
    )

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
                val autoRotate = isSystemAutoRotateOn(context)
                isSystemAutoRotateEnabled = autoRotate
                if (autoRotate) {
                    manualRotationOverride = null
                }
                val syncedRotation = OrientationUtils.resolveEffectiveRotation(
                    isAutoRotateEnabled = autoRotate,
                    sensorRotation = rawSensorRotation,
                    displayRotation = displayRotation,
                    manualOverride = manualRotationOverride,
                )
                viewModel.updateDeviceRotation(syncedRotation)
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
                    viewModel.updateDeviceRotation(effectiveRotation)
                }
            }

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

            var isInlineRulerActive by remember { mutableStateOf(false) }
            val latestZoom by rememberUpdatedState(uiState.zoomRatio)
            val lensBarPxPerDoubling = with(LocalDensity.current) { 128.dp.toPx() }

            LaunchedEffect(uiState.zoomDetentTick) {
                if (uiState.zoomDetentTick > 0) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            DisposableEffect(lifecycleOwner) {
                onDispose {
                    if (latestIsRecording) viewModel.stopRecording()
                }
            }

            // Keep viewfinder container fixed in portrait coordinates so rotating the phone
            // physically turns a 3:4 frame into 4:3 (and 9:16 into 16:9), matching iPhone Camera.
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

                // Live camera viewfinder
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
                                    if (isPinching) viewModel.onPinchEnded()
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

                    // Horizon level rotates with the user's hand to align with the real-world horizon
                    HorizonLevelOverlay(
                        rollDegrees = uiState.rollAngleDegrees,
                        isLevelAligned = uiState.isLevelAligned,
                        visible = settings.showHorizonLevel,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer { rotationZ = animatedIconAngle },
                    )

                    GlyphFillBorderOverlay(
                        enabled = settings.glyphFillEnabled,
                        warmth = settings.glyphFillWarmth,
                    )

                    CountdownOverlay(
                        secondsRemaining = uiState.countdownRemainingSeconds,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer { rotationZ = animatedIconAngle },
                    )
                }
            }

            // Fixed Top Quick Bar (buttons stay anchored while icons rotate upright in place)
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
                    CameraQuickBarItems(
                        flashMode = uiState.flashMode,
                        hdrEnabled = settings.hdrEnabled,
                        timerOption = settings.timerOption,
                        gridOverlay = settings.gridOverlay,
                        isQuickSettingsOpen = isQuickSettingsOpen,
                        iconRotationDeg = animatedIconAngle,
                        onCycleFlash = { viewModel.cycleFlashMode() },
                        onToggleHdr = { viewModel.toggleHdr() },
                        onCycleTimer = { viewModel.cycleTimerOption() },
                        onCycleGrid = { viewModel.cycleGridOverlay() },
                        onToggleQuickSettings = { isQuickSettingsOpen = !isQuickSettingsOpen },
                        onOpenSettings = {
                            isQuickSettingsOpen = false
                            onOpenSettings()
                        },
                    )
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

                val showLumaStrip = settings.showHistogram && uiState.captureMode != CaptureMode.VIDEO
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
                        histogramBins = if (showLumaStrip) uiState.histogramBins else null,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                } else if (showLumaStrip) {
                    LiveHistogramCard(
                        bins = uiState.histogramBins,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    CameraStatusBadge(
                        uiState = uiState,
                        iconRotationDeg = animatedIconAngle,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    HorizonAngleBadge(
                        rollDegrees = uiState.rollAngleDegrees,
                        isLevelAligned = uiState.isLevelAligned,
                        visible = settings.showHorizonLevel,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .graphicsLayer { rotationZ = animatedIconAngle },
                    )
                }
            }

            // Fixed Bottom Control Dock (chrome anchored, icons & lens labels rotate upright)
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    ZoomIndicatorPill(
                        zoomRatio = uiState.zoomRatio,
                        focalMm = ZoomSmoother.equivalentFocalLengthMm(uiState.zoomRatio),
                        visible = uiState.isZooming || isInlineRulerActive,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer { rotationZ = animatedIconAngle },
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showRotateSuggestion,
                        enter = fadeIn() + scaleIn(initialScale = 0.75f),
                        exit = fadeOut() + scaleOut(targetScale = 0.75f),
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        val suggestedAngle = OrientationUtils.relativeIconRotationDegrees(
                            deviceRotation = rawSensorRotation,
                            displayRotation = displayRotation,
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                manualRotationOverride = rawSensorRotation
                                viewModel.updateDeviceRotation(rawSensorRotation)
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.68f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.25.dp,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f),
                            ),
                            tonalElevation = 4.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rotation_suggestion_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ScreenRotation,
                                    contentDescription = stringResource(R.string.cd_rotate_screen),
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer { rotationZ = suggestedAngle },
                                )
                            }
                        }
                    }
                }

                Nothing4aLensSelectorBar(
                    lensStops = uiState.availableLensStops,
                    currentZoom = uiState.zoomRatio,
                    minZoom = uiState.capabilities.minZoom,
                    maxZoom = uiState.capabilities.maxZoom,
                    iconRotationDeg = animatedIconAngle,
                    onSelectZoom = { viewModel.setZoomRatio(it) },
                    onRulerActiveChanged = { isInlineRulerActive = it },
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
                    onDragEnd = { viewModel.onDialInteractionEnded() },
                )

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

                CameraCaptureModeStrip(
                    currentMode = uiState.captureMode,
                    onSelectMode = { viewModel.setCaptureMode(it) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    trailingControl = if (uiState.captureMode != CaptureMode.VIDEO) {
                        {
                            CameraProTuneButton(
                                expanded = uiState.isProPanelExpanded,
                                iconRotationDeg = animatedIconAngle,
                                onClick = { viewModel.toggleProPanel() },
                            )
                        }
                    } else {
                        null
                    },
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .height(84.dp)
                        .padding(horizontal = 32.dp),
                ) {
                    AnimatedContent(
                        targetState = uiState.isRecording,
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith
                                (fadeOut() + scaleOut(targetScale = 0.85f))
                        },
                        label = "left_slot_swap",
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) { recording ->
                        if (recording) {
                            CameraPauseButton(
                                isPaused = uiState.isRecordingPaused,
                                iconRotationDeg = animatedIconAngle,
                                onClick = { viewModel.togglePauseRecording() },
                            )
                        } else {
                            CameraGalleryButton(
                                uiState = uiState,
                                iconRotationDeg = animatedIconAngle,
                                onClick = onOpenGallery,
                            )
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
                        modifier = Modifier.align(Alignment.Center),
                    )

                    CameraSwitchButton(
                        iconRotationDeg = animatedIconAngle,
                        onClick = { viewModel.switchCamera() },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }

        if (uiState.screenFlashActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.94f)),
            )
        }

        uiState.errorMessage?.let { errorMsg ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .graphicsLayer { rotationZ = animatedIconAngle },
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
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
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
private fun isSystemAutoRotateOn(context: android.content.Context): Boolean =
    runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            1,
        ) == 1
    }.getOrDefault(true)
