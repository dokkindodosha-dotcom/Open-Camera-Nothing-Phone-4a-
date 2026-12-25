package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.BurstCount
import com.example.camera.model.BurstInterval
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.ColorProfile
import com.example.camera.model.GridOverlay
import com.example.camera.model.MaxVideoDuration
import com.example.camera.model.SceneMode
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
import com.example.camera.model.VolumeKeyAction
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.openCameraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "open_camera_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val NOTHING_4A_PROFILE = booleanPreferencesKey("nothing_4a_profile")
        val GRID_OVERLAY = stringPreferencesKey("grid_overlay")
        val SHOW_HORIZON_LEVEL = booleanPreferencesKey("show_horizon_level")
        val SHOW_HISTOGRAM = booleanPreferencesKey("show_histogram")
        val SHOW_TELEMETRY_HUD = booleanPreferencesKey("show_telemetry_hud")
        val SHOW_FREE_SPACE = booleanPreferencesKey("show_free_space")
        val TIMER_OPTION = stringPreferencesKey("timer_option")
        val TIMER_BEEP = booleanPreferencesKey("timer_beep")
        val BURST_COUNT = stringPreferencesKey("burst_count")
        val BURST_INTERVAL = stringPreferencesKey("burst_interval")
        val HDR_ENABLED = booleanPreferencesKey("hdr_enabled")
        val DRO_ENABLED = booleanPreferencesKey("dro_enabled")
        val RAW_DNG_ENABLED = booleanPreferencesKey("raw_dng_enabled")
        val SCENE_MODE = stringPreferencesKey("scene_mode")
        val JPEG_QUALITY = intPreferencesKey("jpeg_quality")
        val AUTO_LEVEL_PHOTOS = booleanPreferencesKey("auto_level_photos")
        val MIRROR_FRONT_PHOTO = booleanPreferencesKey("mirror_front_photo")
        val STAMP_DATE_TIME = booleanPreferencesKey("stamp_date_time")
        val STAMP_CUSTOM_TEXT = stringPreferencesKey("stamp_custom_text")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val VIDEO_RESOLUTION = stringPreferencesKey("video_resolution")
        val MAX_VIDEO_DURATION = stringPreferencesKey("max_video_duration")
        val STABILIZATION_ENABLED = booleanPreferencesKey("stabilization_enabled")
        val RECORD_AUDIO = booleanPreferencesKey("record_audio")
        val VOLUME_KEYS_SHUTTER = booleanPreferencesKey("volume_keys_shutter")
        val VOLUME_KEY_ACTION = stringPreferencesKey("volume_key_action")
        val TOUCH_TO_CAPTURE = booleanPreferencesKey("touch_to_capture")
        val SCREEN_FLASH_FRONT = booleanPreferencesKey("screen_flash_front")
        val MAX_SCREEN_BRIGHTNESS = booleanPreferencesKey("max_screen_brightness")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val COLOR_PROFILE = stringPreferencesKey("color_profile")
        val GLYPH_FILL_ENABLED = booleanPreferencesKey("glyph_fill_enabled")
        val GLYPH_FILL_WARMTH = floatPreferencesKey("glyph_fill_warmth")
        val SAVE_FOLDER_URI = stringPreferencesKey("save_folder_uri")
        val SAVE_SUBFOLDER = stringPreferencesKey("save_subfolder")
        val FILENAME_PREFIX = stringPreferencesKey("filename_prefix")
    }

    val settingsFlow: Flow<CameraSettingsState> = context.openCameraDataStore.data.map { prefs ->
        mapPrefsToSettings(prefs)
    }

    suspend fun updateSettings(transform: (CameraSettingsState) -> CameraSettingsState) {
        context.openCameraDataStore.edit { prefs ->
            val current = mapPrefsToSettings(prefs)
            val updated = transform(current)
            writeSettings(prefs, updated)
        }
    }

    suspend fun resetAllSettings() {
        context.openCameraDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun writeSettings(prefs: androidx.datastore.preferences.core.MutablePreferences, updated: CameraSettingsState) {
        prefs[Keys.THEME_STYLE] = updated.themeStyle.name
        prefs[Keys.NOTHING_4A_PROFILE] = updated.nothing4aProfileEnabled
        prefs[Keys.GRID_OVERLAY] = updated.gridOverlay.name
        prefs[Keys.SHOW_HORIZON_LEVEL] = updated.showHorizonLevel
        prefs[Keys.SHOW_HISTOGRAM] = updated.showHistogram
        prefs[Keys.SHOW_TELEMETRY_HUD] = updated.showTelemetryHud
        prefs[Keys.SHOW_FREE_SPACE] = updated.showFreeSpace
        prefs[Keys.TIMER_OPTION] = updated.timerOption.name
        prefs[Keys.TIMER_BEEP] = updated.timerBeep
        prefs[Keys.BURST_COUNT] = updated.burstCount.name
        prefs[Keys.BURST_INTERVAL] = updated.burstInterval.name
        prefs[Keys.HDR_ENABLED] = updated.hdrEnabled
        prefs[Keys.DRO_ENABLED] = updated.droEnabled
        prefs[Keys.RAW_DNG_ENABLED] = updated.rawDngEnabled
        prefs[Keys.SCENE_MODE] = updated.sceneMode.name
        prefs[Keys.JPEG_QUALITY] = updated.jpegQuality.coerceIn(60, 100)
        prefs[Keys.AUTO_LEVEL_PHOTOS] = updated.autoLevelPhotos
        prefs[Keys.MIRROR_FRONT_PHOTO] = updated.mirrorFrontPhoto
        prefs[Keys.STAMP_DATE_TIME] = updated.stampDateTime
        prefs[Keys.STAMP_CUSTOM_TEXT] = updated.stampCustomText
        prefs[Keys.ASPECT_RATIO] = updated.aspectRatio.name
        prefs[Keys.VIDEO_RESOLUTION] = updated.videoResolution.name
        prefs[Keys.MAX_VIDEO_DURATION] = updated.maxVideoDuration.name
        prefs[Keys.STABILIZATION_ENABLED] = updated.stabilizationEnabled
        prefs[Keys.RECORD_AUDIO] = updated.recordAudio
        prefs[Keys.VOLUME_KEYS_SHUTTER] = updated.volumeKeysShutter
        prefs[Keys.VOLUME_KEY_ACTION] = updated.volumeKeyAction.name
        prefs[Keys.TOUCH_TO_CAPTURE] = updated.touchToCapture
        prefs[Keys.SCREEN_FLASH_FRONT] = updated.screenFlashFront
        prefs[Keys.MAX_SCREEN_BRIGHTNESS] = updated.maxScreenBrightness
        prefs[Keys.SHUTTER_SOUND] = updated.shutterSoundEnabled
        prefs[Keys.COLOR_PROFILE] = updated.colorProfile.name
        prefs[Keys.GLYPH_FILL_ENABLED] = updated.glyphFillEnabled
        prefs[Keys.GLYPH_FILL_WARMTH] = updated.glyphFillWarmth
        if (updated.saveFolderUri.isNullOrBlank()) {
            prefs.remove(Keys.SAVE_FOLDER_URI)
        } else {
            prefs[Keys.SAVE_FOLDER_URI] = updated.saveFolderUri
        }
        prefs[Keys.SAVE_SUBFOLDER] = StorageHelper.sanitizeFolderName(updated.saveSubfolder)
        prefs[Keys.FILENAME_PREFIX] = StorageHelper.sanitizeFilePrefix(updated.filenamePrefix)
    }

    private fun mapPrefsToSettings(prefs: Preferences): CameraSettingsState =
        CameraSettingsState(
            themeStyle = prefs[Keys.THEME_STYLE]?.let { safeEnum(it, AppThemeStyle.MATERIAL_YOU_DYNAMIC) }
                ?: AppThemeStyle.MATERIAL_YOU_DYNAMIC,
            nothing4aProfileEnabled = prefs[Keys.NOTHING_4A_PROFILE] ?: true,
            gridOverlay = prefs[Keys.GRID_OVERLAY]?.let { safeEnum(it, GridOverlay.RULE_OF_THIRDS) }
                ?: GridOverlay.RULE_OF_THIRDS,
            showHorizonLevel = prefs[Keys.SHOW_HORIZON_LEVEL] ?: true,
            showHistogram = prefs[Keys.SHOW_HISTOGRAM] ?: true,
            showTelemetryHud = prefs[Keys.SHOW_TELEMETRY_HUD] ?: true,
            showFreeSpace = prefs[Keys.SHOW_FREE_SPACE] ?: true,
            timerOption = prefs[Keys.TIMER_OPTION]?.let { safeEnum(it, TimerOption.OFF) }
                ?: TimerOption.OFF,
            timerBeep = prefs[Keys.TIMER_BEEP] ?: true,
            burstCount = prefs[Keys.BURST_COUNT]?.let { safeEnum(it, BurstCount.OFF) }
                ?: BurstCount.OFF,
            burstInterval = prefs[Keys.BURST_INTERVAL]?.let { safeEnum(it, BurstInterval.INSTANT) }
                ?: BurstInterval.INSTANT,
            hdrEnabled = prefs[Keys.HDR_ENABLED] ?: true,
            droEnabled = prefs[Keys.DRO_ENABLED] ?: false,
            rawDngEnabled = prefs[Keys.RAW_DNG_ENABLED] ?: false,
            sceneMode = prefs[Keys.SCENE_MODE]?.let { safeEnum(it, SceneMode.AUTO) }
                ?: SceneMode.AUTO,
            jpegQuality = (prefs[Keys.JPEG_QUALITY] ?: 95).coerceIn(60, 100),
            autoLevelPhotos = prefs[Keys.AUTO_LEVEL_PHOTOS] ?: false,
            mirrorFrontPhoto = prefs[Keys.MIRROR_FRONT_PHOTO] ?: true,
            stampDateTime = prefs[Keys.STAMP_DATE_TIME] ?: false,
            stampCustomText = prefs[Keys.STAMP_CUSTOM_TEXT] ?: "",
            aspectRatio = prefs[Keys.ASPECT_RATIO]?.let { safeEnum(it, AspectRatioOption.RATIO_4_3) }
                ?: AspectRatioOption.RATIO_4_3,
            videoResolution = prefs[Keys.VIDEO_RESOLUTION]?.let { safeEnum(it, VideoResolution.UHD_4K_30) }
                ?: VideoResolution.UHD_4K_30,
            maxVideoDuration = prefs[Keys.MAX_VIDEO_DURATION]?.let { safeEnum(it, MaxVideoDuration.UNLIMITED) }
                ?: MaxVideoDuration.UNLIMITED,
            stabilizationEnabled = prefs[Keys.STABILIZATION_ENABLED] ?: true,
            recordAudio = prefs[Keys.RECORD_AUDIO] ?: true,
            volumeKeysShutter = prefs[Keys.VOLUME_KEYS_SHUTTER] ?: true,
            volumeKeyAction = prefs[Keys.VOLUME_KEY_ACTION]?.let { safeEnum(it, VolumeKeyAction.SHUTTER) }
                ?: VolumeKeyAction.SHUTTER,
            touchToCapture = prefs[Keys.TOUCH_TO_CAPTURE] ?: false,
            screenFlashFront = prefs[Keys.SCREEN_FLASH_FRONT] ?: true,
            maxScreenBrightness = prefs[Keys.MAX_SCREEN_BRIGHTNESS] ?: false,
            shutterSoundEnabled = prefs[Keys.SHUTTER_SOUND] ?: false,
            colorProfile = prefs[Keys.COLOR_PROFILE]?.let { safeEnum(it, ColorProfile.NOTHING_TRUE) }
                ?: ColorProfile.NOTHING_TRUE,
            glyphFillEnabled = prefs[Keys.GLYPH_FILL_ENABLED] ?: false,
            glyphFillWarmth = prefs[Keys.GLYPH_FILL_WARMTH] ?: 0.5f,
            saveFolderUri = prefs[Keys.SAVE_FOLDER_URI],
            saveSubfolder = prefs[Keys.SAVE_SUBFOLDER] ?: "OpenCamera",
            filenamePrefix = prefs[Keys.FILENAME_PREFIX] ?: "OC4A",
        )

    private inline fun <reified T : Enum<T>> safeEnum(name: String, default: T): T {
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
