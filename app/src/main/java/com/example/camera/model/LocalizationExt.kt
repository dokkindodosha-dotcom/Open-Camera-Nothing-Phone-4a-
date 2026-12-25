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
