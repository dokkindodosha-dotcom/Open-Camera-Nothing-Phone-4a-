package com.example.camera.viewmodel

import android.app.Application
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.camera.engine.OpenCameraEngine
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.ColorProfile
import com.example.camera.model.FlashMode
import com.example.camera.model.FocusMode
import com.example.camera.model.FocusTapIndicator
import com.example.camera.model.GridOverlay
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
import com.example.camera.model.WhiteBalancePreset
import com.example.camera.sensor.HorizonSensorMonitor
import com.example.data.SettingsRepository
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private var recordingTickerJob: Job? = null
    private var bannerJob: Job? = null
    private var focusClearJob: Job? = null

    init {
        viewModelScope.launch {
            horizonMonitor.observeHorizon().collect { reading ->
                _uiState.update {
                    it.copy(
                        rollAngleDegrees = reading.rollDegrees,
                        pitchAngleDegrees = reading.pitchDegrees,
                        isLevelAligned = reading.isLevel,
                    )
                }
            }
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
                    _uiState.update { it.copy(zoomRatio = zoom) }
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

    fun setCaptureMode(mode: CaptureMode) {
        if (_uiState.value.isRecording) return
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                captureMode = mode,
                countdownRemainingSeconds = 0,
                isProPanelExpanded = mode == CaptureMode.PRO || it.isProPanelExpanded,
            )
        }
        val banner = when (mode) {
            CaptureMode.HIRES_50MP -> "50MP High-Resolution Sensor Mode"
            CaptureMode.PRO -> "Pro Manual Camera2 Mode"
            CaptureMode.VIDEO -> settingsState.value.videoResolution.label
            CaptureMode.PHOTO -> null
        }
        if (banner != null) showStatusBanner(banner)
    }

    fun switchCamera() {
        if (_uiState.value.isRecording) return
        timerJob?.cancel()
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
                aeLocked = false,
                flashMode = nextFlash,
                countdownRemainingSeconds = 0,
            )
        }
    }

    fun setZoomRatio(zoomRatio: Float) {
        val caps = _uiState.value.capabilities
        val clamped = zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
        _uiState.update { it.copy(zoomRatio = clamped) }
        engine.setZoomRatio(clamped)
    }

    fun cycleFlashMode() {
        val hasFlash = _uiState.value.capabilities.hasFlash
        val next = if (!hasFlash) {
            FlashMode.OFF
        } else {
            when (_uiState.value.flashMode) {
                FlashMode.OFF -> FlashMode.AUTO
                FlashMode.AUTO -> FlashMode.ON
                FlashMode.ON -> FlashMode.TORCH
                FlashMode.TORCH -> FlashMode.OFF
            }
        }
        _uiState.update { it.copy(flashMode = next) }
        engine.setFlashMode(next)
        val label = if (!hasFlash) "No hardware flash (use Glyph Fill)" else "Flash: ${next.label}"
        showStatusBanner(label)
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
        if (lockAeAf) showStatusBanner("AE / AF Locked")
        focusClearJob?.cancel()
        focusClearJob = viewModelScope.launch {
            delay(if (lockAeAf) 4_000L else 1_800L)
            _uiState.update { it.copy(focusTapIndicator = null) }
        }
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

        if (ui.isCapturing) return
        if (ui.countdownRemainingSeconds > 0) {
            timerJob?.cancel()
            _uiState.update { it.copy(countdownRemainingSeconds = 0) }
            showStatusBanner("Timer cancelled")
            return
        }

        val timerSecs = settings.timerOption.seconds
        if (timerSecs > 0) {
            timerJob = viewModelScope.launch {
                for (sec in timerSecs downTo 1) {
                    _uiState.update { it.copy(countdownRemainingSeconds = sec) }
                    delay(1_000L)
                }
                _uiState.update { it.copy(countdownRemainingSeconds = 0) }
                executePhotoCapture(settings)
            }
        } else {
            executePhotoCapture(settings)
        }
    }

    private fun executePhotoCapture(settings: CameraSettingsState) {
        val ui = _uiState.value
        _uiState.update { it.copy(isCapturing = true) }
        val isoText = ui.proState.iso?.let { "ISO $it" } ?: "ISO Auto"
        val zoomText = String.format(java.util.Locale.US, "%.1fx", ui.zoomRatio)
        val summary = "${ui.captureMode.label} · $zoomText · $isoText"

        engine.capturePhoto(
            settings = settings,
            metadataSummary = summary,
            onCaptured = { item ->
                _uiState.update { current ->
                    current.copy(
                        isCapturing = false,
                        lastCapturedItem = item,
                        recentItems = (listOf(item) + current.recentItems).take(30),
                    )
                }
                showStatusBanner("Saved ${item.displayName}")
            },
            onError = { err ->
                _uiState.update { it.copy(isCapturing = false, errorMessage = err) }
            },
        )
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
                showStatusBanner("Video saved: ${item.displayName}")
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
                    _uiState.update { it.copy(recordingDurationSeconds = it.recordingDurationSeconds + 1L) }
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
        showStatusBanner("Pro settings reset to Auto")
    }

    // Settings updates persisted in DataStore
    fun setGridOverlay(grid: GridOverlay) {
        updateSettings { it.copy(gridOverlay = grid) }
        showStatusBanner("Grid: ${grid.label}")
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
        showStatusBanner("Timer: ${timer.label}")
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
        showStatusBanner(if (next) "HDR Optimization On" else "HDR Off")
    }

    fun toggleDro() {
        val next = !settingsState.value.droEnabled
        updateSettings { it.copy(droEnabled = next) }
        showStatusBanner(if (next) "DRO Dynamic Range On" else "DRO Off")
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
        showStatusBanner(if (next) "Nothing 4a Profile Enabled" else "Generic Open Camera Profile")
    }

    fun toggleGlyphFill() {
        val next = !settingsState.value.glyphFillEnabled
        updateSettings { it.copy(glyphFillEnabled = next) }
        showStatusBanner(if (next) "Glyph Fill Light Active" else "Glyph Fill Off")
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

    override fun onCleared() {
        super.onCleared()
        engine.release()
    }
}
