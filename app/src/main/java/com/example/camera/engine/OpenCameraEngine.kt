package com.example.camera.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.display.DisplayManager
import android.media.MediaActionSound
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Range
import android.view.Display
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileDescriptorOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.CameraCapabilities
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CaptureMode
import com.example.camera.model.CapturedMediaItem
import com.example.camera.model.ColorProfile
import com.example.camera.model.FlashMode
import com.example.camera.model.FocusMode
import com.example.camera.model.LensStop
import com.example.camera.model.Nothing4aHardwareProfile
import com.example.camera.model.ProManualState
import com.example.camera.model.SceneMode
import com.example.camera.model.VideoResolution
import com.example.camera.model.WhiteBalancePreset
import com.example.data.StorageHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class OpenCameraEngine(private val context: Context) {

    private val appContext = context.applicationContext
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val mediaActionSound = MediaActionSound()

    private var cameraProvider: ProcessCameraProvider? = null
    private var activeCamera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var imageAnalysis: ImageAnalysis? = null
    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var activeRecording: Recording? = null
    private var activeVideoPfd: ParcelFileDescriptor? = null
    private var lastHistogramTimestamp = 0L
    private var currentTargetRotation: Int = Surface.ROTATION_0

    private fun resolveDisplayRotation(): Int {
        val dm = appContext.getSystemService(DisplayManager::class.java)
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    fun updateTargetRotation(rotation: Int) {
        currentTargetRotation = rotation
        imageCapture?.targetRotation = rotation
        videoCapture?.targetRotation = rotation
        imageAnalysis?.targetRotation = rotation
    }

    @SuppressLint("RestrictedApi")
    @OptIn(ExperimentalCamera2Interop::class)
    suspend fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lensFacing: Int,
        captureMode: CaptureMode,
        settings: CameraSettingsState,
        proState: ProManualState,
        flashMode: FlashMode,
        onHistogramUpdated: (List<Float>) -> Unit,
        onZoomUpdated: (Float) -> Unit,
        onCapabilitiesDetected: (CameraCapabilities, List<LensStop>) -> Unit,
        onError: (String) -> Unit,
    ) {
        val provider = getCameraProvider() ?: run {
            onError("Camera provider unavailable on this device.")
            return
        }

        val selector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        if (!provider.hasCamera(selector)) {
            onError("Selected camera lens is not available.")
            return
        }

        val aspectStrategy = when (settings.aspectRatio) {
            AspectRatioOption.RATIO_4_3 -> AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
            AspectRatioOption.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        }

        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectStrategy)
            .apply {
                if (captureMode == CaptureMode.HIRES_50MP) {
                    setResolutionStrategy(
                        androidx.camera.core.resolutionselector.ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY
                    )
                }
            }
            .build()

        currentTargetRotation = resolveDisplayRotation()

        val previewBuilder = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .setTargetRotation(currentTargetRotation)

        val previewExtender = Camera2Interop.Extender(previewBuilder)
        if (settings.stabilizationEnabled && lensFacing == CameraSelector.LENS_FACING_BACK) {
            previewExtender.setCaptureRequestOption(
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON,
            )
        }

        val preview = previewBuilder.build().apply {
            surfaceProvider = previewView.surfaceProvider
        }

        provider.unbindAll()

        try {
            val camera: Camera = if (captureMode == CaptureMode.VIDEO) {
                val qualitySelector = buildVideoQualitySelector(settings.videoResolution, lensFacing)
                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()
                val videoBuilder = VideoCapture.Builder(recorder)
                    .setTargetRotation(currentTargetRotation)
                val targetFps = if (settings.videoResolution == VideoResolution.FHD_1080_60) {
                    Range(60, 60)
                } else {
                    Range(30, 30)
                }
                videoBuilder.setTargetFrameRate(targetFps)

                val videoExtender = Camera2Interop.Extender(videoBuilder)
                if (settings.stabilizationEnabled) {
                    videoExtender.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON,
                    )
                }
                val vc = videoBuilder.build()
                videoCapture = vc
                imageCapture = null
                imageAnalysis = null
                provider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
            } else {
                val captureQuality = if (
                    captureMode == CaptureMode.HIRES_50MP ||
                    captureMode == CaptureMode.PRO ||
                    settings.hdrEnabled
                ) {
                    ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                } else {
                    ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                }

                val resolvedQuality = when (captureMode) {
                    CaptureMode.HIRES_50MP, CaptureMode.PRO -> maxOf(settings.jpegQuality, 95)
                    else -> settings.jpegQuality
                }.coerceIn(60, 100)

                val icBuilder = ImageCapture.Builder()
                    .setCaptureMode(captureQuality)
                    .setResolutionSelector(resolutionSelector)
                    .setTargetRotation(currentTargetRotation)
                    .setJpegQuality(resolvedQuality)

                val ic = icBuilder.build()
                applyFlashMode(ic, flashMode)

                val analysis = ImageAnalysis.Builder()
                    .setTargetRotation(currentTargetRotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build().apply {
                        setAnalyzer(analysisExecutor) { proxy ->
                            analyzeHistogram(proxy, settings.showHistogram, onHistogramUpdated)
                        }
                    }

                imageCapture = ic
                imageAnalysis = analysis
                videoCapture = null
                provider.bindToLifecycle(lifecycleOwner, selector, preview, ic, analysis)
            }

            activeCamera = camera
            if (camera.cameraInfo.hasFlashUnit()) {
                camera.cameraControl.enableTorch(flashMode == FlashMode.TORCH)
            }

            val capabilities = inspectCapabilities(camera, lensFacing, settings.nothing4aProfileEnabled)
            val lensStops = buildLensStops(lensFacing, capabilities, settings.nothing4aProfileEnabled)
            onCapabilitiesDetected(capabilities, lensStops)

            val currentZoom = camera.cameraInfo.zoomState.value?.zoomRatio ?: 1.0f
            onZoomUpdated(currentZoom)

            applyProParameters(proState, settings)
        } catch (t: Throwable) {
            activeCamera = null
            imageCapture = null
            videoCapture = null
            imageAnalysis = null
            onError("Failed to start camera: ${t.localizedMessage ?: "Unknown error"}")
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun inspectCapabilities(
        camera: Camera,
        lensFacing: Int,
        nothing4aProfileEnabled: Boolean,
    ): CameraCapabilities {
        val zoomState = camera.cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1.0f
        val maxZoom = zoomState?.maxZoomRatio ?: 10.0f
        val evState = camera.cameraInfo.exposureState

        var isoRange = Range(50, 3200)
        var exposureRangeNs = Range(125_000L, 1_000_000_000L)
        var minFocusDist = 10.0f
        var supportsManual = false
        var supportsOis = false
        var supportsRaw = false
        var physicalCount = 1

        try {
            val c2Info = Camera2CameraInfo.from(camera.cameraInfo)
            c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)?.let {
                isoRange = it
            }
            c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)?.let {
                exposureRangeNs = it
            }
            c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)?.let {
                if (it > 0f) minFocusDist = it
            }
            val caps = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            if (caps != null) {
                supportsManual = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)
                supportsRaw = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
            }
            val oisModes = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
            supportsOis = oisModes?.contains(CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON) == true

            val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            if (cameraManager != null) {
                val targetFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                    CameraCharacteristics.LENS_FACING_FRONT
                } else {
                    CameraCharacteristics.LENS_FACING_BACK
                }
                val matchingIds = cameraManager.cameraIdList.count { id ->
                    cameraManager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING) == targetFacing
                }
                if (matchingIds > 0) physicalCount = matchingIds
            }
        } catch (_: Throwable) {
            // Fallback gracefully on devices/emulators with restricted Camera2 characteristics
        }

        val isNothing = Nothing4aHardwareProfile.isNothing4aDevice(Build.MANUFACTURER, Build.MODEL)
        val deviceName = when {
            isNothing -> "${Build.MANUFACTURER} ${Build.MODEL}"
            nothing4aProfileEnabled -> "Nothing Phone (4a) Tuned"
            else -> "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        }

        return CameraCapabilities(
            minZoom = minZoom,
            maxZoom = maxZoom,
            exposureRange = evState.exposureCompensationRange,
            exposureStep = evState.exposureCompensationStep.toFloat().takeIf { it > 0f } ?: 0.333f,
            isoRange = isoRange,
            exposureTimeRangeNs = exposureRangeNs,
            minFocusDistance = minFocusDist,
            hasFlash = camera.cameraInfo.hasFlashUnit(),
            supportsManualSensor = supportsManual,
            supportsOis = supportsOis,
            supportsRawDng = supportsRaw,
            physicalLensCount = physicalCount,
            isNothingDevice = isNothing,
            deviceDisplayName = deviceName,
        )
    }

    private fun buildLensStops(
        lensFacing: Int,
        capabilities: CameraCapabilities,
        nothing4aProfileEnabled: Boolean,
    ): List<LensStop> {
        val baseStops = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
            Nothing4aHardwareProfile.frontLensStops
        } else if (nothing4aProfileEnabled) {
            Nothing4aHardwareProfile.rearLensStops
        } else {
            listOf(
                LensStop(0.6f, "0.6x", "Ultra-Wide"),
                LensStop(1.0f, "1x", "Main"),
                LensStop(2.0f, "2x", "Crop"),
                LensStop(3.5f, "3.5x", "Telephoto"),
            )
        }

        val filtered = baseStops.filter { stop ->
            stop.zoomRatio >= capabilities.minZoom - 0.05f && stop.zoomRatio <= capabilities.maxZoom + 0.05f
        }
        return if (filtered.isNotEmpty()) filtered else listOf(LensStop(1.0f, "1x", "Main"))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applyProParameters(
        proState: ProManualState,
        settings: CameraSettingsState,
    ) {
        val camera = activeCamera ?: return
        val evRange = camera.cameraInfo.exposureState.exposureCompensationRange
        val clampedEv = proState.evIndex.coerceIn(evRange.lower, evRange.upper)
        camera.cameraControl.setExposureCompensationIndex(clampedEv)

        try {
            val c2Control = Camera2CameraControl.from(camera.cameraControl)
            val optionsBuilder = CaptureRequestOptions.Builder()

            val c2Info = Camera2CameraInfo.from(camera.cameraInfo)
            val isoRange = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                ?: Range(50, 3200)
            val expRangeNs = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                ?: Range(125_000L, 1_000_000_000L)
            val minFocusDist = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
                ?.takeIf { it > 0f } ?: 10.0f

            val manualExposureActive = proState.iso != null || proState.shutterSpeedNs != null
            if (manualExposureActive) {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_OFF,
                )
                val targetIso = (proState.iso ?: 100).coerceIn(isoRange.lower, isoRange.upper)
                val targetExpNs = (proState.shutterSpeedNs ?: (1_000_000_000L / 60L))
                    .coerceIn(expRangeNs.lower, expRangeNs.upper)
                optionsBuilder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, targetIso)
                optionsBuilder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, targetExpNs)
            } else {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON,
                )
            }

            when (proState.focusMode) {
                FocusMode.MANUAL -> {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_OFF,
                    )
                    val clampedDist = (proState.focusDistance ?: 2.0f).coerceIn(0.0f, minFocusDist)
                    optionsBuilder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, clampedDist)
                }
                FocusMode.INFINITY -> {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_OFF,
                    )
                    optionsBuilder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, 0.0f)
                }
                FocusMode.MACRO -> {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_MACRO,
                    )
                }
                FocusMode.AUTO -> {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_AUTO,
                    )
                }
                FocusMode.CONTINUOUS -> {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                    )
                }
            }

            val awbMode = when (proState.whiteBalance) {
                WhiteBalancePreset.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
                WhiteBalancePreset.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
                WhiteBalancePreset.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
                WhiteBalancePreset.INCANDESCENT -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
                WhiteBalancePreset.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
            }
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode)

            val effectMode = when (settings.colorProfile) {
                ColorProfile.MONOCHROME -> CaptureRequest.CONTROL_EFFECT_MODE_MONO
                else -> CaptureRequest.CONTROL_EFFECT_MODE_OFF
            }
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_EFFECT_MODE, effectMode)

            if (settings.sceneMode != SceneMode.AUTO && !manualExposureActive) {
                val scene = when (settings.sceneMode) {
                    SceneMode.NIGHT -> CaptureRequest.CONTROL_SCENE_MODE_NIGHT
                    SceneMode.ACTION -> CaptureRequest.CONTROL_SCENE_MODE_ACTION
                    SceneMode.PORTRAIT -> CaptureRequest.CONTROL_SCENE_MODE_PORTRAIT
                    SceneMode.LANDSCAPE -> CaptureRequest.CONTROL_SCENE_MODE_LANDSCAPE
                    SceneMode.SUNSET -> CaptureRequest.CONTROL_SCENE_MODE_SUNSET
                    SceneMode.PARTY -> CaptureRequest.CONTROL_SCENE_MODE_PARTY
                    SceneMode.AUTO -> CaptureRequest.CONTROL_SCENE_MODE_DISABLED
                }
                optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_SCENE_MODE, scene)
            } else if (settings.hdrEnabled && !manualExposureActive && proState.whiteBalance == WhiteBalancePreset.AUTO) {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_SCENE_MODE,
                    CaptureRequest.CONTROL_SCENE_MODE_HDR,
                )
            } else {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_SCENE_MODE,
                    CaptureRequest.CONTROL_SCENE_MODE_DISABLED,
                )
            }

            // Nothing Phone (4a) ISP tuning: cleaner high-frequency detail for "Nothing True" / Vivid profiles
            if (settings.nothing4aProfileEnabled) {
                val edgeMode = when (settings.colorProfile) {
                    ColorProfile.NOTHING_TRUE -> CaptureRequest.EDGE_MODE_HIGH_QUALITY
                    ColorProfile.VIVID -> CaptureRequest.EDGE_MODE_HIGH_QUALITY
                    ColorProfile.MONOCHROME -> CaptureRequest.EDGE_MODE_HIGH_QUALITY
                    ColorProfile.STANDARD -> CaptureRequest.EDGE_MODE_FAST
                }
                val nrMode = if (settings.colorProfile == ColorProfile.NOTHING_TRUE) {
                    CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
                } else {
                    CaptureRequest.NOISE_REDUCTION_MODE_FAST
                }
                optionsBuilder.setCaptureRequestOption(CaptureRequest.EDGE_MODE, edgeMode)
                optionsBuilder.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, nrMode)
            }

            c2Control.setCaptureRequestOptions(optionsBuilder.build())
        } catch (_: Throwable) {
            // Safe fallback when specific Camera2 request keys are unsupported
        }
    }

    fun setZoomRatio(zoomRatio: Float) {
        val camera = activeCamera ?: return
        val zoomState = camera.cameraInfo.zoomState.value ?: return
        val clamped = zoomRatio.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        camera.cameraControl.setZoomRatio(clamped)
    }

    fun setFlashMode(flashMode: FlashMode) {
        imageCapture?.let { applyFlashMode(it, flashMode) }
        val camera = activeCamera ?: return
        if (camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(flashMode == FlashMode.TORCH)
        }
    }

    private fun applyFlashMode(ic: ImageCapture, flashMode: FlashMode) {
        ic.flashMode = when (flashMode) {
            FlashMode.OFF, FlashMode.TORCH -> ImageCapture.FLASH_MODE_OFF
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
        }
    }

    fun tapToFocus(previewView: PreviewView, x: Float, y: Float, lockAeAf: Boolean) {
        val camera = activeCamera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val actionBuilder = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB,
        )
        if (lockAeAf) {
            actionBuilder.disableAutoCancel()
        } else {
            actionBuilder.setAutoCancelDuration(4, TimeUnit.SECONDS)
        }
        camera.cameraControl.startFocusAndMetering(actionBuilder.build())
    }

    fun capturePhoto(
        settings: CameraSettingsState,
        metadataSummary: String,
        rollDegrees: Float = 0f,
        isFrontCamera: Boolean = false,
        onCaptured: (CapturedMediaItem) -> Unit,
        onError: (String) -> Unit,
    ) {
        val ic = imageCapture ?: run {
            onError("Camera not ready for photo capture.")
            return
        }

        if (settings.shutterSoundEnabled) {
            runCatching { mediaActionSound.play(MediaActionSound.SHUTTER_CLICK) }
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val prefix = StorageHelper.sanitizeFilePrefix(settings.filenamePrefix)
        val displayName = "IMG_${prefix}_$timestamp"
        val fileName = "$displayName.jpg"

        val safUri = settings.saveFolderUri?.let { tree ->
            StorageHelper.createSafDocument(appContext, tree, "image/jpeg", fileName)
        }
        val safStream = safUri?.let { uri ->
            runCatching { appContext.contentResolver.openOutputStream(uri) }.getOrNull()
        }
        if (safUri != null && safStream == null) {
            StorageHelper.deleteSafDocumentIfExists(appContext, safUri)
        }

        val outputOptions = if (safUri != null && safStream != null) {
            ImageCapture.OutputFileOptions.Builder(safStream).build()
        } else {
            val subfolder = StorageHelper.sanitizeFolderName(settings.saveSubfolder)
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/$subfolder")
                }
            }
            ImageCapture.OutputFileOptions.Builder(
                appContext.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues,
            ).build()
        }

        ic.takePicture(
            outputOptions,
            mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    runCatching { safStream?.close() }
                    val savedUri = safUri ?: outputFileResults.savedUri ?: Uri.EMPTY
                    ioExecutor.execute {
                        if (savedUri != Uri.EMPTY) {
                            StorageHelper.processPhotoPostCapture(
                                context = appContext,
                                uri = savedUri,
                                settings = settings,
                                rollDegrees = rollDegrees,
                                isFrontCamera = isFrontCamera,
                            )
                        }
                        mainExecutor.execute {
                            onCaptured(
                                CapturedMediaItem(
                                    uri = savedUri,
                                    isVideo = false,
                                    displayName = fileName,
                                    timestampMillis = System.currentTimeMillis(),
                                    metadataSummary = metadataSummary,
                                )
                            )
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runCatching { safStream?.close() }
                    if (safStream != null) {
                        StorageHelper.deleteSafDocumentIfExists(appContext, safUri)
                    }
                    onError("Capture failed: ${exception.localizedMessage ?: "Unknown error"}")
                }
            },
        )
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        settings: CameraSettingsState,
        onStarted: () -> Unit,
        onFinalized: (CapturedMediaItem) -> Unit,
        onError: (String) -> Unit,
    ) {
        val vc = videoCapture ?: run {
            onError("Video mode is not initialized.")
            return
        }

        if (settings.shutterSoundEnabled) {
            runCatching { mediaActionSound.play(MediaActionSound.START_VIDEO_RECORDING) }
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val prefix = StorageHelper.sanitizeFilePrefix(settings.filenamePrefix)
        val displayName = "VID_${prefix}_$timestamp"
        val fileName = "$displayName.mp4"

        val safUri = settings.saveFolderUri?.let { tree ->
            StorageHelper.createSafDocument(appContext, tree, "video/mp4", fileName)
        }
        val pfd = safUri?.let { uri ->
            runCatching { appContext.contentResolver.openFileDescriptor(uri, "rw") }.getOrNull()
        }
        if (safUri != null && pfd == null) {
            StorageHelper.deleteSafDocumentIfExists(appContext, safUri)
        }

        var pendingRecording = if (safUri != null && pfd != null) {
            activeVideoPfd = pfd
            val fdOutput = FileDescriptorOutputOptions.Builder(pfd).build()
            vc.output.prepareRecording(appContext, fdOutput)
        } else {
            val subfolder = StorageHelper.sanitizeFolderName(settings.saveSubfolder)
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/$subfolder")
                }
            }
            val mediaStoreOutput = MediaStoreOutputOptions.Builder(
                appContext.contentResolver,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            )
                .setContentValues(contentValues)
                .build()
            vc.output.prepareRecording(appContext, mediaStoreOutput)
        }

        val hasAudioPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (settings.recordAudio && hasAudioPermission) {
            pendingRecording = pendingRecording.withAudioEnabled()
        }

        val recordedUriOverride = if (pfd != null) safUri else null
        activeRecording = pendingRecording.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onStarted()
                is VideoRecordEvent.Finalize -> {
                    if (settings.shutterSoundEnabled) {
                        runCatching { mediaActionSound.play(MediaActionSound.STOP_VIDEO_RECORDING) }
                    }
                    runCatching { activeVideoPfd?.close() }
                    activeVideoPfd = null
                    activeRecording = null
                    if (event.hasError()) {
                        StorageHelper.deleteSafDocumentIfExists(appContext, recordedUriOverride)
                        onError("Video error (${event.error}): ${event.cause?.localizedMessage ?: "Recording failed"}")
                    } else {
                        val finalUri = recordedUriOverride ?: event.outputResults.outputUri
                        onFinalized(
                            CapturedMediaItem(
                                uri = finalUri,
                                isVideo = true,
                                displayName = fileName,
                                timestampMillis = System.currentTimeMillis(),
                                metadataSummary = settings.videoResolution.shortLabel,
                            )
                        )
                    }
                }
            }
        }
    }

    fun pauseOrResumeRecording(pause: Boolean) {
        if (pause) activeRecording?.pause() else activeRecording?.resume()
    }

    fun stopVideoRecording(): Boolean {
        val rec = activeRecording ?: return false
        rec.stop()
        activeRecording = null
        return true
    }

    private fun buildVideoQualitySelector(res: VideoResolution, lensFacing: Int): QualitySelector {
        val preferred = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
            // Nothing Phone (4a) 32MP front sensor supports up to 1080p 60fps
            listOf(Quality.FHD, Quality.HD, Quality.SD)
        } else {
            when (res) {
                VideoResolution.UHD_4K_30 -> listOf(Quality.UHD, Quality.FHD, Quality.HD)
                VideoResolution.FHD_1080_60, VideoResolution.FHD_1080_30 -> listOf(Quality.FHD, Quality.HD, Quality.SD)
                VideoResolution.HD_720_30 -> listOf(Quality.HD, Quality.SD)
            }
        }
        return QualitySelector.fromOrderedList(
            preferred,
            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD),
        )
    }

    private fun analyzeHistogram(
        proxy: ImageProxy,
        enabled: Boolean,
        onHistogramUpdated: (List<Float>) -> Unit,
    ) {
        try {
            if (!enabled) return
            val now = System.currentTimeMillis()
            if (now - lastHistogramTimestamp < 150L) return
            lastHistogramTimestamp = now

            val yPlane = proxy.planes.firstOrNull() ?: return
            val buffer = yPlane.buffer
            val bins = IntArray(24)
            val startPos = buffer.position()
            val total = buffer.remaining()
            if (total <= 0) return

            val step = (total / 900).coerceAtLeast(1)
            var idx = 0
            while (idx < total) {
                val luma = buffer.get(startPos + idx).toInt() and 0xFF
                val bin = (luma * 24 / 256).coerceIn(0, 23)
                bins[bin]++
                idx += step
            }
            val maxVal = bins.maxOrNull()?.coerceAtLeast(1) ?: 1
            val normalized = bins.map { (it.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f) }
            onHistogramUpdated(normalized)
        } finally {
            proxy.close()
        }
    }

    private suspend fun getCameraProvider(): ProcessCameraProvider? =
        withContext(Dispatchers.Main) {
            cameraProvider?.let { return@withContext it }
            suspendCancellableCoroutine<ProcessCameraProvider?> { cont ->
                val future = ProcessCameraProvider.getInstance(appContext)
                future.addListener(
                    {
                        val provider = runCatching { future.get() }.getOrNull()
                        cameraProvider = provider
                        if (cont.isActive) cont.resume(provider)
                    },
                    mainExecutor,
                )
            }
        }

    fun release() {
        runCatching { activeRecording?.stop() }
        runCatching { activeVideoPfd?.close() }
        activeVideoPfd = null
        runCatching { mediaActionSound.release() }
        runCatching { analysisExecutor.shutdown() }
        runCatching { ioExecutor.shutdown() }
    }
}
