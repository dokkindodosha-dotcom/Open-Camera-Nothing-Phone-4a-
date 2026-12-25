package com.example.camera.model

import androidx.annotation.StringRes
import com.example.R

@StringRes
fun CaptureMode.labelRes(): Int = when (this) {
    CaptureMode.PHOTO -> R.string.mode_photo
    CaptureMode.VIDEO -> R.string.mode_video
    CaptureMode.PRO -> R.string.mode_pro
    CaptureMode.HIRES_50MP -> R.string.mode_portrait
}

@StringRes
fun FlashMode.labelRes(): Int = when (this) {
    FlashMode.OFF -> R.string.flash_off
    FlashMode.AUTO -> R.string.flash_auto
    FlashMode.ON -> R.string.flash_on
    FlashMode.TORCH -> R.string.flash_torch
}

@StringRes
fun GridOverlay.labelRes(): Int = when (this) {
    GridOverlay.NONE -> R.string.grid_none
    GridOverlay.RULE_OF_THIRDS -> R.string.grid_thirds
    GridOverlay.GOLDEN_RATIO -> R.string.grid_golden
    GridOverlay.CROSSHAIR -> R.string.grid_crosshair
}

@StringRes
fun TimerOption.labelRes(): Int = when (this) {
    TimerOption.OFF -> R.string.timer_off
    TimerOption.THREE -> R.string.timer_3s
    TimerOption.FIVE -> R.string.timer_5s
    TimerOption.TEN -> R.string.timer_10s
}

@StringRes
fun ColorProfile.labelRes(): Int = when (this) {
    ColorProfile.STANDARD -> R.string.color_standard
    ColorProfile.NOTHING_TRUE -> R.string.color_nothing_true
    ColorProfile.VIVID -> R.string.color_vivid
    ColorProfile.MONOCHROME -> R.string.color_mono
}

@StringRes
fun VideoResolution.labelRes(): Int = when (this) {
    VideoResolution.UHD_4K_30 -> R.string.video_uhd_4k_30
    VideoResolution.FHD_1080_60 -> R.string.video_fhd_1080_60
    VideoResolution.FHD_1080_30 -> R.string.video_fhd_1080_30
    VideoResolution.HD_720_30 -> R.string.video_hd_720_30
}

@StringRes
fun SceneMode.labelRes(): Int = when (this) {
    SceneMode.AUTO -> R.string.scene_auto
    SceneMode.NIGHT -> R.string.scene_night
    SceneMode.ACTION -> R.string.scene_action
    SceneMode.PORTRAIT -> R.string.scene_portrait
    SceneMode.LANDSCAPE -> R.string.scene_landscape
    SceneMode.SUNSET -> R.string.scene_sunset
    SceneMode.PARTY -> R.string.scene_party
}

@StringRes
fun BurstCount.labelRes(): Int = when (this) {
    BurstCount.OFF -> R.string.burst_off
    BurstCount.TWO -> R.string.burst_2x
    BurstCount.THREE -> R.string.burst_3x
    BurstCount.FIVE -> R.string.burst_5x
    BurstCount.TEN -> R.string.burst_10x
    BurstCount.TWENTY -> R.string.burst_20x
}

@StringRes
fun MaxVideoDuration.labelRes(): Int = when (this) {
    MaxVideoDuration.UNLIMITED -> R.string.max_dur_unlimited
    MaxVideoDuration.SEC_15 -> R.string.max_dur_15s
    MaxVideoDuration.SEC_30 -> R.string.max_dur_30s
    MaxVideoDuration.MIN_1 -> R.string.max_dur_1m
    MaxVideoDuration.MIN_5 -> R.string.max_dur_5m
    MaxVideoDuration.MIN_10 -> R.string.max_dur_10m
}

@StringRes
fun VolumeKeyAction.labelRes(): Int = when (this) {
    VolumeKeyAction.SHUTTER -> R.string.vol_action_shutter
    VolumeKeyAction.ZOOM -> R.string.vol_action_zoom
    VolumeKeyAction.FOCUS -> R.string.vol_action_focus
    VolumeKeyAction.EXPOSURE -> R.string.vol_action_ev
}
