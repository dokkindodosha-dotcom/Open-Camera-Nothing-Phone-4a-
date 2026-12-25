package com.example.camera.viewmodel

import android.app.Application
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Display
import android.view.Surface
import androidx.annotation.StringRes
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.camera.engine.OpenCameraEngine
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.BurstCount
import com.example.camera.model.BurstInterval
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.ColorProfile
import com.example.camera.model.FlashMode
import com.example.camera.model.FocusMode
import com.example.camera.model.FocusTapIndicator
import com.example.camera.model.GridOverlay
import com.example.camera.model.MaxVideoDuration
import com.example.camera.model.OrientationUtils
import com.example.camera.model.SceneMode
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
import com.example.camera.model.VolumeKeyAction
import com.example.camera.model.WhiteBalancePreset
import com.example.camera.model.ZoomSmoother
import com.example.camera.model.labelRes
import com.example.camera.sensor.HorizonSensorMonitor
import com.example.data.SettingsRepository
import com.example.data.StorageHelper
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.math.abs
import kotlin.math.ln

class OpenCameraViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val engine = OpenCameraEngine(application)
    private val horizonMonitor = HorizonSensorMonitor(application)

    val settingsState: StateFlow<CameraSettingsState> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CameraSettingsState(),
    )

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var burstJob: Job? = null
    private var recordingTickerJob: Job? = null
    private var bannerJob: Job? = null
    private var focusClearJob: Job? = null
    private var targetZoomRatio: Float = 1.0f
    private var zoomJob: Job? = null
    private var zoomHideJob: Job? = null
    private var toneGenerator: ToneGenerator? = null
    private var lastRawGravityDeg: Float = 0f
    private var currentDeviceRotation: Int = Surface.ROTATION_0
    private val displayManager: DisplayManager? =
        application.getSystemService(DisplayManager::class.java)

    init {
        currentDeviceRotation = currentDisplayRotation()
        refreshFreeStorage()
        viewModelScope.launch {
            horizonMonitor.observeHorizon().collect { reading ->
                lastRawGravityDeg = reading.rollDegrees
                val relativeTilt = OrientationUtils.relativeHorizonTilt(
                    rawGravityDegrees = reading.rollDegrees,
                    deviceRotation = currentDeviceRotation,
                    displayRotation = currentDisplayRotation(),
                )
                val aligned = OrientationUtils.isLevelWithin(relativeTilt)
                _uiState.update { current ->
                    val rollDelta = abs(current.rollAngleDegrees - relativeTilt)
                    val pitchDelta = abs(current.pitchAngleDegrees - reading.pitchDegrees)
                    if (rollDelta < 0.15f && pitchDelta < 0.3f && current.isLevelAligned == aligned) {
                        current
                    } else {
                        current.copy(
                            rollAngleDegrees = relativeTilt,
                            pitchAngleDegrees = reading.pitchDegrees,
                            isLevelAligned = aligned,
                        )
                    }
                }
            }
        }
    }

    private fun currentDisplayRotation(): Int =
        displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

    fun refreshFreeStorage() {
        viewModelScope.launch {
            val freeGb = withContext(Dispatchers.IO) { StorageHelper.queryFreeStorageGb() }
            _uiState.update { it.copy(freeStorageGb = freeGb) }
        }
    }

    fun bindCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        val currentUi = _uiState.value
        val currentSettings = settingsState.value
        viewModelScope.launch {
            engine.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                lensFacing = currentUi.lensFacing,
                captureMode = currentUi.captureMode,
                settings = currentSettings,
                proState = currentUi.proState,
                flashMode = currentUi.flashMode,
                onHistogramUpdated = { bins ->
                    _uiState.update { it.copy(histogramBins = bins) }
                },
                onZoomUpdated = { zoom ->
                    if (!_uiState.value.isZooming) {
                        targetZoomRatio = zoom
                        _uiState.update { it.copy(zoomRatio = zoom) }
                    }
                },
                onCapabilitiesDetected = { caps, stops ->
                    _uiState.update {
                        it.copy(
                            isCameraReady = true,
                            capabilities = caps,
                            availableLensStops = stops,
                            errorMessage = null,
                        )
                    }
                },
                onError = { err ->
                    _uiState.update { it.copy(errorMessage = err, isCameraReady = false) }
                },
            )
        }
    }

    fun updateDeviceRotation(rotation: Int) {
        currentDeviceRotation = rotation
        engine.updateTargetRotation(rotation)
        val relativeTilt = OrientationUtils.relativeHorizonTilt(
            rawGravityDegrees = lastRawGravityDeg,
            deviceRotation = rotation,
            displayRotation = currentDisplayRotation(),
        )
        _uiState.update {
            it.copy(
                rollAngleDegrees = relativeTilt,
                isLevelAligned = OrientationUtils.isLevelWithin(relativeTilt),
            )
        }
    }

    fun setCaptureMode(mode: CaptureMode) {
        if (_uiState.value.isRecording) return
        timerJob?.cancel()
        cancelBurstInternal()
        _uiState.update {
            it.copy(
                captureMode = mode,
                countdownRemainingSeconds = 0,
                isProPanelExpanded = mode == CaptureMode.PRO || it.isProPanelExpanded,
            )
        }
        val banner = when (mode) {
            CaptureMode.HIRES_50MP -> appString(R.string.banner_50mp)
            CaptureMode.PRO -> appString(R.string.banner_pro)
            CaptureMode.VIDEO -> appString(settingsState.value.videoResolution.labelRes())
            CaptureMode.PHOTO -> null
        }
        if (banner != null) showStatusBanner(banner)
    }

    fun switchCamera() {
        if (_uiState.value.isRecording) return
        timerJob?.cancel()
        cancelBurstInternal()
        zoomJob?.cancel()
        zoomHideJob?.cancel()
        targetZoomRatio = 1.0f
        _uiState.update {
            val nextFacing = if (it.lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            val nextFlash = if (it.flashMode == FlashMode.TORCH) FlashMode.OFF else it.flashMode
            it.copy(
                lensFacing = nextFacing,
                zoomRatio = 1.0f,
                isZooming = false,
                aeLocked = false,
                flashMode = nextFlash,
                countdownRemainingSeconds = 0,
            )
        }
    }

    fun onPinchZoom(zoomFactor: Float) {
        if (!zoomFactor.isFinite() || zoomFactor <= 0f || abs(zoomFactor - 1f) < 0.001f) return
        val caps = _uiState.value.capabilities
        if (zoomJob?.isActive != true) {
            targetZoomRatio = _uiState.value.zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
        }
        targetZoomRatio = (targetZoomRatio * zoomFactor).coerceIn(caps.minZoom, caps.maxZoom)
        zoomHideJob?.cancel()
        if (!_uiState.value.isZooming) {
            _uiState.update { it.copy(isZooming = true) }
        }
        startSmoothZoomLoop(alpha = 0.28f, autoHideAfterSettle = false)
    }

    fun onPinchEnded() {
        scheduleZoomIndicatorHide()
    }

    fun onDialZoom(zoomRatio: Float) {
        if (!zoomRatio.isFinite()) return
        val state = _uiState.value
        val caps = state.capabilities
        val clamped = zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
        targetZoomRatio = clamped
        zoomHideJob?.cancel()

        val previous = state.zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
        val stopValues = state.availableLensStops.map { it.zoomRatio }
        val crossed = ZoomSmoother.crossedLensStop(previous, clamped, stopValues) != null

        _uiState.update {
            it.copy(
                zoomRatio = clamped,
                isZooming = true,
                zoomDetentTick = if (crossed) it.zoomDetentTick + 1 else it.zoomDetentTick,
            )
        }
        // Keep smoothing loop responsive if jumping across rapid drag increments
        if (zoomJob?.isActive != true) {
            engine.setZoomRatio(clamped)
        }
    }

    fun onDialInteractionEnded() {
        scheduleZoomIndicatorHide()
    }

    fun setZoomRatio(zoomRatio: Float) {
        val caps = _uiState.value.capabilities
        targetZoomRatio = zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
        zoomHideJob?.cancel()
        _uiState.update { it.copy(isZooming = true) }
        startSmoothZoomLoop(alpha = 0.22f, autoHideAfterSettle = true)
    }

    private fun startSmoothZoomLoop(alpha: Float, autoHideAfterSettle: Boolean) {
        if (zoomJob?.isActive == true) return
        zoomJob = viewModelScope.launch {
            while (true) {
                val state = _uiState.value
                val caps = state.capabilities
                val previous = state.zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
                val target = targetZoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
                val next = ZoomSmoother.stepLogZoom(
                    current = previous,
                    target = target,
                    alpha = alpha,
                    minZoom = caps.minZoom,
                    maxZoom = caps.maxZoom,
                )
                val stopValues = state.availableLensStops.map { it.zoomRatio }
                val crossed = ZoomSmoother.crossedLensStop(previous, next, stopValues) != null

                _uiState.update {
                    it.copy(
                        zoomRatio = next,
                        zoomDetentTick = if (crossed) it.zoomDetentTick + 1 else it.zoomDetentTick,
                    )
                }
                engine.setZoomRatio(next)

                val settled = abs(ln(next.coerceAtLeast(0.1f)) - ln(target.coerceAtLeast(0.1f))) < 0.002f
                if (settled) {
                    if (next != target) {
                        _uiState.update { it.copy(zoomRatio = target) }
                        engine.setZoomRatio(target)
                    }
                    break
                }
                delay(8L)
            }
            zoomJob = null
            if (autoHideAfterSettle) {
                scheduleZoomIndicatorHide()
            }
        }
    }

    private fun scheduleZoomIndicatorHide() {
        zoomHideJob?.cancel()
        zoomHideJob = viewModelScope.launch {
            delay(450L)
            _uiState.update { it.copy(isZooming = false) }
        }
    }

    fun setFlashMode(mode: FlashMode) {
        val hasFlash = _uiState.value.capabilities.hasFlash
        val resolved = if (!hasFlash) FlashMode.OFF else mode
        _uiState.update { it.copy(flashMode = resolved) }
        engine.setFlashMode(resolved)
        val label = if (!hasFlash) {
            appString(R.string.banner_no_flash)
        } else {
            appString(R.string.banner_flash_fmt, appString(resolved.labelRes()))
        }
        showStatusBanner(label)
    }

    fun cycleFlashMode() {
        val next = when (_uiState.value.flashMode) {
            FlashMode.OFF -> FlashMode.AUTO
            FlashMode.AUTO -> FlashMode.ON
            FlashMode.ON -> FlashMode.TORCH
            FlashMode.TORCH -> FlashMode.OFF
        }
        setFlashMode(next)
    }

    private fun cancelBurstInternal() {
        if (burstJob?.isActive == true) {
            burstJob?.cancel()
            burstJob = null
            _uiState.update {
                it.copy(isCapturing = false, burstProgressLabel = null, screenFlashActive = false)
            }
        }
    }

    fun toggleProPanel() {
        _uiState.update { it.copy(isProPanelExpanded = !it.isProPanelExpanded) }
    }

    fun tapToFocus(previewView: PreviewView, x: Float, y: Float, lockAeAf: Boolean = false) {
        engine.tapToFocus(previewView, x, y, lockAeAf)
        _uiState.update {
            it.copy(
                focusTapIndicator = FocusTapIndicator(x, y, lockAeAf),
                aeLocked = lockAeAf,
            )
        }
        if (lockAeAf) showStatusBanner(appString(R.string.banner_ae_af_locked))
        focusClearJob?.cancel()
        focusClearJob = viewModelScope.launch {
            delay(if (lockAeAf) 4_000L else 1_800L)
            _uiState.update { it.copy(focusTapIndicator = null) }
        }
    }

    fun handleVolumeKey(isVolumeUp: Boolean): Boolean {
        val settings = settingsState.value
        if (!settings.volumeKeysShutter) return false
        when (settings.volumeKeyAction) {
            VolumeKeyAction.SHUTTER -> onShutterPressed()
            VolumeKeyAction.ZOOM -> {
                val factor = if (isVolumeUp) 1.25f else 0.8f
                val caps = _uiState.value.capabilities
                val target = (_uiState.value.zoomRatio * factor).coerceIn(caps.minZoom, caps.maxZoom)
                setZoomRatio(target)
            }
            VolumeKeyAction.FOCUS -> {
                val next = if (_uiState.value.proState.focusMode == FocusMode.CONTINUOUS) {
                    FocusMode.AUTO
                } else {
                    FocusMode.CONTINUOUS
                }
                updateFocusMode(next)
                showStatusBanner(next.label)
            }
            VolumeKeyAction.EXPOSURE -> {
                val delta = if (isVolumeUp) 1 else -1
                updateEv(_uiState.value.proState.evIndex + delta)
            }
        }
        return true
    }

    fun onShutterPressed() {
        val ui = _uiState.value
        val settings = settingsState.value

        if (ui.captureMode == CaptureMode.VIDEO) {
            if (ui.isRecording) {
                stopRecording()
            } else {
                startRecording(settings)
            }
            return
        }

        if (burstJob?.isActive == true) {
            burstJob?.cancel()
            burstJob = null
            _uiState.update { it.copy(isCapturing = false, burstProgressLabel = null, screenFlashActive = false) }
            showStatusBanner(appString(R.string.banner_burst_cancelled))
            return
        }

        if (ui.isCapturing) return
        if (ui.countdownRemainingSeconds > 0) {
            timerJob?.cancel()
            _uiState.update { it.copy(countdownRemainingSeconds = 0) }
            showStatusBanner(appString(R.string.banner_timer_cancelled))
            return
        }

        val timerSecs = settings.timerOption.seconds
        if (timerSecs > 0) {
            timerJob = viewModelScope.launch {
                for (sec in timerSecs downTo 1) {
                    _uiState.update { it.copy(countdownRemainingSeconds = sec) }
                    if (settingsState.value.timerBeep && sec <= 3) {
                        playCountdownBeep(isFinal = sec == 1)
                    }
                    delay(1_000L)
                }
                _uiState.update { it.copy(countdownRemainingSeconds = 0) }
                executeCaptureOrBurst(settingsState.value)
            }
        } else {
            executeCaptureOrBurst(settings)
        }
    }

    private fun playCountdownBeep(isFinal: Boolean) {
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70).also {
                toneGenerator = it
            }
            tg.startTone(
                if (isFinal) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP,
                if (isFinal) 160 else 90,
            )
        }
    }

    private fun executeCaptureOrBurst(settings: CameraSettingsState) {
        val total = settings.burstCount.count.coerceAtLeast(1)
        if (total <= 1) {
            executeSinglePhotoCapture(settings)
            return
        }

        burstJob = viewModelScope.launch {
            for (idx in 1..total) {
                _uiState.update { it.copy(burstProgressLabel = "$idx / $total") }
                val ok = captureSinglePhotoSuspend(settings)
                if (!ok) break
                if (idx < total) {
                    val waitMs = settings.burstInterval.delayMs.coerceAtLeast(180L)
                    delay(waitMs)
                }
            }
            _uiState.update { it.copy(burstProgressLabel = null, isCapturing = false, screenFlashActive = false) }
            refreshFreeStorage()
            burstJob = null
        }
    }

    private suspend fun captureSinglePhotoSuspend(settings: CameraSettingsState): Boolean =
        suspendCancellableCoroutine { cont ->
            executeSinglePhotoCapture(settings) { success ->
                if (cont.isActive) cont.resume(success)
            }
        }

    private fun executeSinglePhotoCapture(
        settings: CameraSettingsState,
        onComplete: ((Boolean) -> Unit)? = null,
    ) {
        val ui = _uiState.value
        val isFront = ui.lensFacing == CameraSelector.LENS_FACING_FRONT
        val useScreenFlash = isFront && settings.screenFlashFront && ui.flashMode != FlashMode.OFF

        viewModelScope.launch {
            if (useScreenFlash) {
                _uiState.update { it.copy(screenFlashActive = true, isCapturing = true) }
                delay(180L)
            } else {
                _uiState.update { it.copy(isCapturing = true) }
            }

            val isoText = ui.proState.iso?.let { "ISO $it" } ?: "ISO Auto"
            val zoomText = String.format(java.util.Locale.US, "%.1fx", ui.zoomRatio)
            val summary = "${appString(ui.captureMode.labelRes())} · $zoomText · $isoText"

            engine.capturePhoto(
                settings = settings,
                metadataSummary = summary,
                rollDegrees = ui.rollAngleDegrees,
                isFrontCamera = isFront,
                onCaptured = { item ->
                    _uiState.update { current ->
                        current.copy(
                            isCapturing = false,
                            screenFlashActive = false,
                            lastCapturedItem = item,
                            recentItems = (listOf(item) + current.recentItems).take(60),
                        )
                    }
                    if (burstJob?.isActive != true) {
                        showStatusBanner(appString(R.string.banner_saved_fmt, item.displayName))
                        refreshFreeStorage()
                    }
                    onComplete?.invoke(true)
                },
                onError = { err ->
                    _uiState.update { it.copy(isCapturing = false, screenFlashActive = false, errorMessage = err) }
                    onComplete?.invoke(false)
                },
            )
        }
    }

    private fun startRecording(settings: CameraSettingsState) {
        engine.startVideoRecording(
            settings = settings,
            onStarted = {
                _uiState.update {
                    it.copy(isRecording = true, isRecordingPaused = false, recordingDurationSeconds = 0L)
                }
                startRecordingTicker()
            },
            onFinalized = { item ->
                recordingTickerJob?.cancel()
                _uiState.update { current ->
                    current.copy(
                        isRecording = false,
                        isRecordingPaused = false,
                        recordingDurationSeconds = 0L,
                        lastCapturedItem = item,
                        recentItems = (listOf(item) + current.recentItems).take(30),
                    )
                }
                showStatusBanner(appString(R.string.banner_video_saved_fmt, item.displayName))
                refreshFreeStorage()
            },
            onError = { err ->
                recordingTickerJob?.cancel()
                _uiState.update {
                    it.copy(isRecording = false, isRecordingPaused = false, errorMessage = err)
                }
            },
        )
    }

    fun togglePauseRecording() {
        if (!_uiState.value.isRecording) return
        val nextPaused = !_uiState.value.isRecordingPaused
        engine.pauseOrResumeRecording(nextPaused)
        _uiState.update { it.copy(isRecordingPaused = nextPaused) }
    }

    fun stopRecording() {
        val stopped = engine.stopVideoRecording()
        if (!stopped && _uiState.value.isRecording) {
            recordingTickerJob?.cancel()
            _uiState.update {
                it.copy(isRecording = false, isRecordingPaused = false, recordingDurationSeconds = 0L)
            }
        }
    }

    private fun startRecordingTicker() {
        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                if (!_uiState.value.isRecordingPaused) {
                    val nextSec = _uiState.value.recordingDurationSeconds + 1L
                    _uiState.update { it.copy(recordingDurationSeconds = nextSec) }
                    val limit = settingsState.value.maxVideoDuration.seconds
                    if (limit > 0L && nextSec >= limit) {
                        showStatusBanner(appString(R.string.banner_max_duration_reached))
                        stopRecording()
                        break
                    }
                }
            }
        }
    }

    // Pro manual controls
    fun updateEv(evIndex: Int) {
        val evRange = _uiState.value.capabilities.exposureRange
        val clamped = evIndex.coerceIn(evRange.lower, evRange.upper)
        _uiState.update { it.copy(proState = it.proState.copy(evIndex = clamped)) }
        engine.applyProParameters(_uiState.value.proState, settingsState.value)
    }

    fun updateIso(iso: Int?) {
        val isoRange = _uiState.value.capabilities.isoRange
        val clamped = iso?.coerceIn(isoRange.lower, isoRange.upper)
        _uiState.update { it.copy(proState = it.proState.copy(iso = clamped)) }
        engine.applyProParameters(_uiState.value.proState, settingsState.value)
    }

    fun updateShutterSpeed(shutterNs: Long?) {
        _uiState.update { it.copy(proState = it.proState.copy(shutterSpeedNs = shutterNs)) }
        engine.applyProParameters(_uiState.value.proState, settingsState.value)
    }

    fun updateFocusMode(focusMode: FocusMode, manualDistance: Float? = _uiState.value.proState.focusDistance) {
        _uiState.update {
            it.copy(
                proState = it.proState.copy(
                    focusMode = focusMode,
                    focusDistance = if (focusMode == FocusMode.MANUAL) (manualDistance ?: 2.0f) else null,
                )
            )
        }
        engine.applyProParameters(_uiState.value.proState, settingsState.value)
    }

    fun updateWhiteBalance(preset: WhiteBalancePreset) {
        _uiState.update { it.copy(proState = it.proState.copy(whiteBalance = preset)) }
        engine.applyProParameters(_uiState.value.proState, settingsState.value)
    }

    fun resetProControls() {
        _uiState.update {
            it.copy(
                proState = com.example.camera.model.ProManualState(),
                aeLocked = false,
            )
        }
        engine.applyProParameters(_uiState.value.proState, settingsState.value)
        showStatusBanner(appString(R.string.banner_pro_reset))
    }

    // Settings updates persisted in DataStore
    fun setGridOverlay(grid: GridOverlay) {
        updateSettings { it.copy(gridOverlay = grid) }
        showStatusBanner(appString(R.string.banner_grid_fmt, appString(grid.labelRes())))
    }

    fun cycleGridOverlay() {
        val next = when (settingsState.value.gridOverlay) {
            GridOverlay.NONE -> GridOverlay.RULE_OF_THIRDS
            GridOverlay.RULE_OF_THIRDS -> GridOverlay.GOLDEN_RATIO
            GridOverlay.GOLDEN_RATIO -> GridOverlay.CROSSHAIR
            GridOverlay.CROSSHAIR -> GridOverlay.NONE
        }
        setGridOverlay(next)
    }

    fun setTimerOption(timer: TimerOption) {
        updateSettings { it.copy(timerOption = timer) }
        showStatusBanner(appString(R.string.banner_timer_fmt, appString(timer.labelRes())))
    }

    fun cycleTimerOption() {
        val next = when (settingsState.value.timerOption) {
            TimerOption.OFF -> TimerOption.THREE
            TimerOption.THREE -> TimerOption.FIVE
            TimerOption.FIVE -> TimerOption.TEN
            TimerOption.TEN -> TimerOption.OFF
        }
        setTimerOption(next)
    }

    fun toggleHdr() {
        val next = !settingsState.value.hdrEnabled
        updateSettings { it.copy(hdrEnabled = next) }
        showStatusBanner(appString(if (next) R.string.banner_hdr_on else R.string.banner_hdr_off))
    }

    fun toggleDro() {
        val next = !settingsState.value.droEnabled
        updateSettings { it.copy(droEnabled = next) }
        showStatusBanner(appString(if (next) R.string.banner_dro_on else R.string.banner_dro_off))
    }

    fun toggleHorizonLevel() {
        updateSettings { it.copy(showHorizonLevel = !it.showHorizonLevel) }
    }

    fun toggleHistogram() {
        updateSettings { it.copy(showHistogram = !it.showHistogram) }
    }

    fun toggleTelemetryHud() {
        updateSettings { it.copy(showTelemetryHud = !it.showTelemetryHud) }
    }

    fun toggleNothing4aProfile() {
        val next = !settingsState.value.nothing4aProfileEnabled
        updateSettings { it.copy(nothing4aProfileEnabled = next) }
        showStatusBanner(appString(if (next) R.string.banner_nothing_on else R.string.banner_nothing_off))
    }

    fun toggleGlyphFill() {
        val next = !settingsState.value.glyphFillEnabled
        updateSettings { it.copy(glyphFillEnabled = next) }
        showStatusBanner(appString(if (next) R.string.banner_glyph_on else R.string.banner_glyph_off))
    }

    fun setGlyphWarmth(warmth: Float) {
        updateSettings { it.copy(glyphFillWarmth = warmth.coerceIn(0f, 1f)) }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        updateSettings { it.copy(themeStyle = style) }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        updateSettings { it.copy(aspectRatio = ratio) }
    }

    fun setVideoResolution(res: VideoResolution) {
        updateSettings { it.copy(videoResolution = res) }
    }

    fun setColorProfile(profile: ColorProfile) {
        updateSettings { it.copy(colorProfile = profile) }
    }

    fun toggleStabilization() {
        updateSettings { it.copy(stabilizationEnabled = !it.stabilizationEnabled) }
    }

    fun toggleRecordAudio() {
        updateSettings { it.copy(recordAudio = !it.recordAudio) }
    }

    fun toggleVolumeKeysShutter() {
        updateSettings { it.copy(volumeKeysShutter = !it.volumeKeysShutter) }
    }

    fun toggleShutterSound() {
        updateSettings { it.copy(shutterSoundEnabled = !it.shutterSoundEnabled) }
    }

    fun toggleRawDng() {
        updateSettings { it.copy(rawDngEnabled = !it.rawDngEnabled) }
    }

    fun setSaveFolderUri(uriString: String?) {
        updateSettings { it.copy(saveFolderUri = uriString) }
        val label = if (uriString.isNullOrBlank()) {
            "DCIM/${StorageHelper.sanitizeFolderName(settingsState.value.saveSubfolder)}"
        } else {
            StorageHelper.formatTreeUriLabel(uriString)
        }
        showStatusBanner(appString(R.string.banner_folder_fmt, label))
    }

    fun setSaveSubfolder(name: String) {
        updateSettings { it.copy(saveSubfolder = StorageHelper.sanitizeFolderName(name)) }
    }

    fun setFilenamePrefix(prefix: String) {
        updateSettings { it.copy(filenamePrefix = StorageHelper.sanitizeFilePrefix(prefix)) }
    }

    fun setJpegQuality(quality: Int) {
        updateSettings { it.copy(jpegQuality = quality.coerceIn(60, 100)) }
    }

    fun setSceneMode(mode: SceneMode) {
        updateSettings { it.copy(sceneMode = mode) }
        showStatusBanner(appString(mode.labelRes()))
    }

    fun setBurstCount(burst: BurstCount) {
        updateSettings { it.copy(burstCount = burst) }
    }

    fun setBurstInterval(interval: BurstInterval) {
        updateSettings { it.copy(burstInterval = interval) }
    }

    fun toggleAutoLevelPhotos() {
        updateSettings { it.copy(autoLevelPhotos = !it.autoLevelPhotos) }
    }

    fun toggleMirrorFrontPhoto() {
        updateSettings { it.copy(mirrorFrontPhoto = !it.mirrorFrontPhoto) }
    }

    fun toggleStampDateTime() {
        updateSettings { it.copy(stampDateTime = !it.stampDateTime) }
    }

    fun setStampCustomText(text: String) {
        updateSettings { it.copy(stampCustomText = text.take(48)) }
    }

    fun toggleScreenFlashFront() {
        updateSettings { it.copy(screenFlashFront = !it.screenFlashFront) }
    }

    fun toggleTimerBeep() {
        updateSettings { it.copy(timerBeep = !it.timerBeep) }
    }

    fun toggleTouchToCapture() {
        updateSettings { it.copy(touchToCapture = !it.touchToCapture) }
    }

    fun setVolumeKeyAction(action: VolumeKeyAction) {
        updateSettings { it.copy(volumeKeyAction = action) }
    }

    fun setMaxVideoDuration(duration: MaxVideoDuration) {
        updateSettings { it.copy(maxVideoDuration = duration) }
    }

    fun toggleShowFreeSpace() {
        updateSettings { it.copy(showFreeSpace = !it.showFreeSpace) }
    }

    fun toggleMaxScreenBrightness() {
        updateSettings { it.copy(maxScreenBrightness = !it.maxScreenBrightness) }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetAllSettings()
            _uiState.update { it.copy(proState = com.example.camera.model.ProManualState()) }
            showStatusBanner(appString(R.string.banner_settings_reset))
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun updateSettings(transform: (CameraSettingsState) -> CameraSettingsState) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
        }
    }

    private fun showStatusBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(1_800L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    private fun appString(@StringRes resId: Int, vararg args: Any): String =
        getApplication<Application>().getString(resId, *args)

    override fun onCleared() {
        super.onCleared()
        zoomJob?.cancel()
        zoomHideJob?.cancel()
        burstJob?.cancel()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        engine.release()
    }
}
