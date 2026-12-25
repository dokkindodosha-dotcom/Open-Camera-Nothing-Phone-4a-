package com.example.camera.model

import android.net.Uri
import android.util.Range
import androidx.camera.core.CameraSelector
import com.example.ui.theme.AppThemeStyle

enum class CaptureMode(val label: String) {
    PHOTO("PHOTO"),
    VIDEO("VIDEO"),
    PRO("PRO"),
    HIRES_50MP("50MP"),
}

enum class FlashMode(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
    TORCH("Glyph Fill"),
}

enum class GridOverlay(val label: String) {
    NONE("Off"),
    RULE_OF_THIRDS("3x3 Thirds"),
    GOLDEN_RATIO("Phi Golden"),
    CROSSHAIR("Crosshair"),
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE(3, "3s"),
    FIVE(5, "5s"),
    TEN(10, "10s"),
}

enum class WhiteBalancePreset(val label: String, val shortLabel: String) {
    AUTO("Auto", "AWB"),
    DAYLIGHT("Daylight 5500K", "5500K"),
    CLOUDY("Cloudy 6500K", "6500K"),
    INCANDESCENT("Tungsten 3200K", "3200K"),
    FLUORESCENT("Fluorescent 4200K", "4200K"),
}

enum class FocusMode(val label: String, val shortLabel: String) {
    CONTINUOUS("Continuous AF", "AF-C"),
    AUTO("Single AF", "AF-S"),
    MACRO("Macro", "MAC"),
    INFINITY("Infinity", "INF"),
    MANUAL("Manual MF", "MF"),
}

enum class AspectRatioOption(val label: String, val ratioValue: Float) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_16_9("16:9", 16f / 9f),
}

enum class VideoResolution(val label: String, val shortLabel: String) {
    UHD_4K_30("4K UHD · 30 fps (OIS)", "4K·30"),
    FHD_1080_60("1080p · 60 fps", "1080·60"),
    FHD_1080_30("1080p · 30 fps", "1080·30"),
    HD_720_30("720p · 30 fps", "720·30"),
}

enum class ColorProfile(val label: String, val shortLabel: String) {
    STANDARD("Standard", "STD"),
    NOTHING_TRUE("Nothing True", "TRUE"),
    VIVID("Vivid", "VIV"),
    MONOCHROME("B&W Mono", "MONO"),
}

enum class SceneMode(val label: String) {
    AUTO("Auto"),
    NIGHT("Night"),
    ACTION("Action"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    SUNSET("Sunset"),
    PARTY("Party"),
}

enum class BurstCount(val count: Int, val label: String) {
    OFF(1, "Off"),
    TWO(2, "2x"),
    THREE(3, "3x"),
    FIVE(5, "5x"),
    TEN(10, "10x"),
    TWENTY(20, "20x"),
}

enum class BurstInterval(val delayMs: Long, val label: String) {
    INSTANT(0L, "0s"),
    ONE_SEC(1_000L, "1s"),
    TWO_SEC(2_000L, "2s"),
    FIVE_SEC(5_000L, "5s"),
    TEN_SEC(10_000L, "10s"),
}

enum class MaxVideoDuration(val seconds: Long, val label: String) {
    UNLIMITED(0L, "Unlimited"),
    SEC_15(15L, "15s"),
    SEC_30(30L, "30s"),
    MIN_1(60L, "1m"),
    MIN_5(300L, "5m"),
    MIN_10(600L, "10m"),
}

enum class VolumeKeyAction(val label: String) {
    SHUTTER("Take Photo / Video"),
    ZOOM("Zoom In / Out"),
    FOCUS("Trigger Focus"),
    EXPOSURE("Adjust EV"),
}

data class LensStop(
    val zoomRatio: Float,
    val displayLabel: String,
    val sensorSpec: String,
)

object Nothing4aHardwareProfile {
    val rearLensStops = listOf(
        LensStop(0.6f, "0.6x", "8MP IMX355 · 120° UW"),
        LensStop(1.0f, "1x", "50MP GN9 · f/1.88 OIS"),
        LensStop(2.0f, "2x", "50MP In-Sensor Crop"),
        LensStop(3.5f, "3.5x", "50MP JN5 · Periscope"),
        LensStop(7.0f, "7x", "Periscope Hybrid"),
    )

    val frontLensStops = listOf(
        LensStop(0.8f, "0.8x", "32MP Wide Group"),
        LensStop(1.0f, "1x", "32MP f/2.2 Selfie"),
    )

    fun isNothing4aDevice(manufacturer: String, model: String): Boolean {
        val mfg = manufacturer.trim().lowercase()
        val mdl = model.trim().lowercase()
        return mfg.contains("nothing") ||
            mdl.contains("a059") ||
            mdl.contains("phone (4a)")
    }
}

data class CameraCapabilities(
    val minZoom: Float = 1.0f,
    val maxZoom: Float = 10.0f,
    val exposureRange: Range<Int> = Range(-12, 12),
    val exposureStep: Float = 0.333f,
    val isoRange: Range<Int> = Range(50, 3200),
    val exposureTimeRangeNs: Range<Long> = Range(125_000L, 1_000_000_000L),
    val minFocusDistance: Float = 10f,
    val hasFlash: Boolean = true,
    val supportsManualSensor: Boolean = true,
    val supportsOis: Boolean = true,
    val supportsRawDng: Boolean = false,
    val physicalLensCount: Int = 3,
    val isNothingDevice: Boolean = false,
    val deviceDisplayName: String = "Nothing Phone (4a) Profile",
)

data class ProManualState(
    val evIndex: Int = 0,
    val iso: Int? = null,
    val shutterSpeedNs: Long? = null,
    val focusDistance: Float? = null,
    val whiteBalance: WhiteBalancePreset = WhiteBalancePreset.AUTO,
    val focusMode: FocusMode = FocusMode.CONTINUOUS,
)

data class CameraSettingsState(
    val themeStyle: AppThemeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC,
    val nothing4aProfileEnabled: Boolean = true,
    val gridOverlay: GridOverlay = GridOverlay.RULE_OF_THIRDS,
    val showHorizonLevel: Boolean = true,
    val showHistogram: Boolean = true,
    val showTelemetryHud: Boolean = true,
    val showFreeSpace: Boolean = true,
    val timerOption: TimerOption = TimerOption.OFF,
    val timerBeep: Boolean = true,
    val burstCount: BurstCount = BurstCount.OFF,
    val burstInterval: BurstInterval = BurstInterval.INSTANT,
    val hdrEnabled: Boolean = true,
    val droEnabled: Boolean = false,
    val rawDngEnabled: Boolean = false,
    val sceneMode: SceneMode = SceneMode.AUTO,
    val jpegQuality: Int = 95,
    val autoLevelPhotos: Boolean = false,
    val mirrorFrontPhoto: Boolean = true,
    val stampDateTime: Boolean = false,
    val stampCustomText: String = "",
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val videoResolution: VideoResolution = VideoResolution.UHD_4K_30,
    val maxVideoDuration: MaxVideoDuration = MaxVideoDuration.UNLIMITED,
    val stabilizationEnabled: Boolean = true,
    val recordAudio: Boolean = true,
    val volumeKeysShutter: Boolean = true,
    val volumeKeyAction: VolumeKeyAction = VolumeKeyAction.SHUTTER,
    val touchToCapture: Boolean = false,
    val screenFlashFront: Boolean = true,
    val maxScreenBrightness: Boolean = false,
    val shutterSoundEnabled: Boolean = false,
    val colorProfile: ColorProfile = ColorProfile.NOTHING_TRUE,
    val glyphFillEnabled: Boolean = false,
    val glyphFillWarmth: Float = 0.5f,
    val saveFolderUri: String? = null,
    val saveSubfolder: String = "OpenCamera",
    val filenamePrefix: String = "OC4A",
)

data class CapturedMediaItem(
    val uri: Uri,
    val isVideo: Boolean,
    val displayName: String,
    val timestampMillis: Long,
    val metadataSummary: String,
)

data class FocusTapIndicator(
    val x: Float,
    val y: Float,
    val locked: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)

data class CameraUiState(
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val flashMode: FlashMode = FlashMode.AUTO,
    val zoomRatio: Float = 1.0f,
    val isZooming: Boolean = false,
    val zoomDetentTick: Int = 0,
    val isRecording: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val recordingDurationSeconds: Long = 0L,
    val countdownRemainingSeconds: Int = 0,
    val isCapturing: Boolean = false,
    val isCameraReady: Boolean = false,
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val proState: ProManualState = ProManualState(),
    val isProPanelExpanded: Boolean = false,
    val availableLensStops: List<LensStop> = Nothing4aHardwareProfile.rearLensStops,
    val histogramBins: List<Float> = List(24) { 0f },
    val rollAngleDegrees: Float = 0f,
    val pitchAngleDegrees: Float = 0f,
    val isLevelAligned: Boolean = true,
    val focusTapIndicator: FocusTapIndicator? = null,
    val aeLocked: Boolean = false,
    val lastCapturedItem: CapturedMediaItem? = null,
    val recentItems: List<CapturedMediaItem> = emptyList(),
    val burstProgressLabel: String? = null,
    val freeStorageGb: Float? = null,
    val screenFlashActive: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
)
