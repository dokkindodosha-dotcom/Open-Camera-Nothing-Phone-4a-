package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.ColorProfile
import com.example.camera.model.GridOverlay
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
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
        val TIMER_OPTION = stringPreferencesKey("timer_option")
        val HDR_ENABLED = booleanPreferencesKey("hdr_enabled")
        val DRO_ENABLED = booleanPreferencesKey("dro_enabled")
        val RAW_DNG_ENABLED = booleanPreferencesKey("raw_dng_enabled")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val VIDEO_RESOLUTION = stringPreferencesKey("video_resolution")
        val STABILIZATION_ENABLED = booleanPreferencesKey("stabilization_enabled")
        val RECORD_AUDIO = booleanPreferencesKey("record_audio")
        val VOLUME_KEYS_SHUTTER = booleanPreferencesKey("volume_keys_shutter")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val COLOR_PROFILE = stringPreferencesKey("color_profile")
        val GLYPH_FILL_ENABLED = booleanPreferencesKey("glyph_fill_enabled")
        val GLYPH_FILL_WARMTH = floatPreferencesKey("glyph_fill_warmth")
    }

    val settingsFlow: Flow<CameraSettingsState> = context.openCameraDataStore.data.map { prefs ->
        mapPrefsToSettings(prefs)
    }

    suspend fun updateSettings(transform: (CameraSettingsState) -> CameraSettingsState) {
        context.openCameraDataStore.edit { prefs ->
            val current = mapPrefsToSettings(prefs)
            val updated = transform(current)
            prefs[Keys.THEME_STYLE] = updated.themeStyle.name
            prefs[Keys.NOTHING_4A_PROFILE] = updated.nothing4aProfileEnabled
            prefs[Keys.GRID_OVERLAY] = updated.gridOverlay.name
            prefs[Keys.SHOW_HORIZON_LEVEL] = updated.showHorizonLevel
            prefs[Keys.SHOW_HISTOGRAM] = updated.showHistogram
            prefs[Keys.SHOW_TELEMETRY_HUD] = updated.showTelemetryHud
            prefs[Keys.TIMER_OPTION] = updated.timerOption.name
            prefs[Keys.HDR_ENABLED] = updated.hdrEnabled
            prefs[Keys.DRO_ENABLED] = updated.droEnabled
            prefs[Keys.RAW_DNG_ENABLED] = updated.rawDngEnabled
            prefs[Keys.ASPECT_RATIO] = updated.aspectRatio.name
            prefs[Keys.VIDEO_RESOLUTION] = updated.videoResolution.name
            prefs[Keys.STABILIZATION_ENABLED] = updated.stabilizationEnabled
            prefs[Keys.RECORD_AUDIO] = updated.recordAudio
            prefs[Keys.VOLUME_KEYS_SHUTTER] = updated.volumeKeysShutter
            prefs[Keys.SHUTTER_SOUND] = updated.shutterSoundEnabled
            prefs[Keys.COLOR_PROFILE] = updated.colorProfile.name
            prefs[Keys.GLYPH_FILL_ENABLED] = updated.glyphFillEnabled
            prefs[Keys.GLYPH_FILL_WARMTH] = updated.glyphFillWarmth
        }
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
            timerOption = prefs[Keys.TIMER_OPTION]?.let { safeEnum(it, TimerOption.OFF) }
                ?: TimerOption.OFF,
            hdrEnabled = prefs[Keys.HDR_ENABLED] ?: true,
            droEnabled = prefs[Keys.DRO_ENABLED] ?: false,
            rawDngEnabled = prefs[Keys.RAW_DNG_ENABLED] ?: false,
            aspectRatio = prefs[Keys.ASPECT_RATIO]?.let { safeEnum(it, AspectRatioOption.RATIO_4_3) }
                ?: AspectRatioOption.RATIO_4_3,
            videoResolution = prefs[Keys.VIDEO_RESOLUTION]?.let { safeEnum(it, VideoResolution.UHD_4K_30) }
                ?: VideoResolution.UHD_4K_30,
            stabilizationEnabled = prefs[Keys.STABILIZATION_ENABLED] ?: true,
            recordAudio = prefs[Keys.RECORD_AUDIO] ?: true,
            volumeKeysShutter = prefs[Keys.VOLUME_KEYS_SHUTTER] ?: true,
            shutterSoundEnabled = prefs[Keys.SHUTTER_SOUND] ?: false,
            colorProfile = prefs[Keys.COLOR_PROFILE]?.let { safeEnum(it, ColorProfile.NOTHING_TRUE) }
                ?: ColorProfile.NOTHING_TRUE,
            glyphFillEnabled = prefs[Keys.GLYPH_FILL_ENABLED] ?: false,
            glyphFillWarmth = prefs[Keys.GLYPH_FILL_WARMTH] ?: 0.5f,
        )

    private inline fun <reified T : Enum<T>> safeEnum(name: String, default: T): T {
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
