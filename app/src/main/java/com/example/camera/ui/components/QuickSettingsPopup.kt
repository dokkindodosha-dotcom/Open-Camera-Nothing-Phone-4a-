package com.example.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.BurstCount
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.ColorProfile
import com.example.camera.model.FlashMode
import com.example.camera.model.FocusMode
import com.example.camera.model.GridOverlay
import com.example.camera.model.SceneMode
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
import com.example.camera.model.WhiteBalancePreset
import com.example.camera.model.labelRes
import java.util.Locale

/**
 * Classic Open Camera-style Quick Settings popup panel rendered directly over the viewfinder.
 * Gives instant 1-tap access to Flash, Focus, EV, WB, Scene, Resolution/Aspect, Timer, Burst,
 * Grid, Color Profile, and HUD toggles without leaving the live preview.
 */
@Composable
fun QuickSettingsPopup(
    visible: Boolean,
    uiState: CameraUiState,
    settings: CameraSettingsState,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onSelectFlash: (FlashMode) -> Unit,
    onSelectFocus: (FocusMode) -> Unit,
    onStepEv: (Int) -> Unit,
    onSelectWhiteBalance: (WhiteBalancePreset) -> Unit,
    onSelectSceneMode: (SceneMode) -> Unit,
    onSelectColorProfile: (ColorProfile) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectVideoResolution: (VideoResolution) -> Unit,
    onSelectTimer: (TimerOption) -> Unit,
    onSelectBurst: (BurstCount) -> Unit,
    onSelectGrid: (GridOverlay) -> Unit,
    onToggleHdr: () -> Unit,
    onToggleDro: () -> Unit,
    onToggleHorizon: () -> Unit,
    onToggleHistogram: () -> Unit,
    onToggleAutoLevel: () -> Unit,
    onToggleStampDate: () -> Unit,
    onToggleGlyphFill: () -> Unit,
    onToggleRecordAudio: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxPopupHeight: Dp = 460.dp,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
        modifier = modifier,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("quick_settings_popup"),
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = maxPopupHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.quick_settings_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onOpenFullSettings,
                            modifier = Modifier.testTag("quick_open_full_settings"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.quick_all_settings))
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("quick_settings_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close),
                            )
                        }
                    }
                }

                // Missing microphone permission banner when audio recording is enabled
                if (!hasAudioPermission && settings.recordAudio) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable(onClick = onRequestAudioPermission)
                            .testTag("quick_grant_audio_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MicOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.permission_audio_rationale),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            Text(
                                text = stringResource(R.string.permission_grant_short),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }

                // Flash row
                QuickSectionLabel(stringResource(R.string.quick_label_flash))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FlashMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            FlashMode.OFF -> Icons.Filled.FlashOff
                            FlashMode.AUTO -> Icons.Filled.FlashAuto
                            FlashMode.ON -> Icons.Filled.FlashOn
                            FlashMode.TORCH -> Icons.Filled.Highlight
                        }
                        QuickChip(
                            label = stringResource(mode.labelRes()),
                            selected = uiState.flashMode == mode,
                            icon = icon,
                            onClick = { onSelectFlash(mode) },
                            testTag = "quick_flash_${mode.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Quick toggles grid (HDR, DRO, Level, Histogram, Auto-Level, Stamp, Glyph, Audio)
                QuickSectionLabel(stringResource(R.string.quick_label_toggles))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QuickChip(
                        label = stringResource(R.string.label_hdr),
                        selected = settings.hdrEnabled,
                        icon = Icons.Filled.HdrOn,
                        onClick = onToggleHdr,
                        testTag = "quick_toggle_hdr",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_dro),
                        selected = settings.droEnabled,
                        onClick = onToggleDro,
                        testTag = "quick_toggle_dro",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_level),
                        selected = settings.showHorizonLevel,
                        icon = Icons.Filled.Straighten,
                        onClick = onToggleHorizon,
                        testTag = "quick_toggle_level",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_hist),
                        selected = settings.showHistogram,
                        icon = Icons.Filled.BarChart,
                        onClick = onToggleHistogram,
                        testTag = "quick_toggle_histogram",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_autolevel),
                        selected = settings.autoLevelPhotos,
                        onClick = onToggleAutoLevel,
                        testTag = "quick_toggle_autolevel",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_stamp),
                        selected = settings.stampDateTime,
                        onClick = onToggleStampDate,
                        testTag = "quick_toggle_stamp",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_glyph),
                        selected = settings.glyphFillEnabled,
                        icon = Icons.Outlined.WbSunny,
                        onClick = onToggleGlyphFill,
                        testTag = "quick_toggle_glyph",
                    )
                    QuickChip(
                        label = stringResource(R.string.quick_toggle_audio),
                        selected = settings.recordAudio && hasAudioPermission,
                        icon = if (settings.recordAudio && hasAudioPermission) Icons.Filled.Mic else Icons.Filled.MicOff,
                        onClick = {
                            if (!hasAudioPermission) onRequestAudioPermission()
                            else onToggleRecordAudio()
                        },
                        testTag = "quick_toggle_audio",
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // EV quick stepper
                val evValue = uiState.proState.evIndex * uiState.capabilities.exposureStep
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuickSectionLabel(stringResource(R.string.quick_label_ev))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickStepButton(
                            label = "−",
                            onClick = { onStepEv(-1) },
                            testTag = "quick_ev_minus",
                        )
                        Text(
                            text = String.format(Locale.US, "%+.1f EV", evValue),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("quick_ev_value"),
                        )
                        QuickStepButton(
                            label = "+",
                            onClick = { onStepEv(1) },
                            testTag = "quick_ev_plus",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Focus mode
                QuickSectionLabel(stringResource(R.string.quick_label_focus))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FocusMode.entries.forEach { mode ->
                        QuickChip(
                            label = mode.shortLabel,
                            selected = uiState.proState.focusMode == mode,
                            onClick = { onSelectFocus(mode) },
                            testTag = "quick_focus_${mode.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // White balance
                QuickSectionLabel(stringResource(R.string.quick_label_wb))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WhiteBalancePreset.entries.forEach { wb ->
                        QuickChip(
                            label = wb.shortLabel,
                            selected = uiState.proState.whiteBalance == wb,
                            onClick = { onSelectWhiteBalance(wb) },
                            testTag = "quick_wb_${wb.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Resolution / Aspect Ratio depending on mode
                if (uiState.captureMode == CaptureMode.VIDEO) {
                    QuickSectionLabel(stringResource(R.string.settings_video_quality))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        VideoResolution.entries.forEach { res ->
                            QuickChip(
                                label = res.shortLabel,
                                selected = settings.videoResolution == res,
                                onClick = { onSelectVideoResolution(res) },
                                testTag = "quick_video_${res.name.lowercase()}",
                            )
                        }
                    }
                } else {
                    QuickSectionLabel(stringResource(R.string.settings_aspect_ratio))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AspectRatioOption.entries.forEach { ratio ->
                            QuickChip(
                                label = ratio.label,
                                selected = settings.aspectRatio == ratio,
                                onClick = { onSelectAspectRatio(ratio) },
                                testTag = "quick_aspect_${ratio.name.lowercase()}",
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Scene mode
                QuickSectionLabel(stringResource(R.string.settings_scene_mode))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SceneMode.entries.forEach { scene ->
                        QuickChip(
                            label = stringResource(scene.labelRes()),
                            selected = settings.sceneMode == scene,
                            onClick = { onSelectSceneMode(scene) },
                            testTag = "quick_scene_${scene.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Color profile
                QuickSectionLabel(stringResource(R.string.settings_color_profile))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ColorProfile.entries.forEach { profile ->
                        QuickChip(
                            label = profile.shortLabel,
                            selected = settings.colorProfile == profile,
                            onClick = { onSelectColorProfile(profile) },
                            testTag = "quick_color_${profile.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Timer
                QuickSectionLabel(stringResource(R.string.settings_timer_title))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TimerOption.entries.forEach { timer ->
                        QuickChip(
                            label = stringResource(timer.labelRes()),
                            selected = settings.timerOption == timer,
                            onClick = { onSelectTimer(timer) },
                            testTag = "quick_timer_${timer.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Burst
                QuickSectionLabel(stringResource(R.string.settings_burst_count))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BurstCount.entries.forEach { burst ->
                        QuickChip(
                            label = stringResource(burst.labelRes()),
                            selected = settings.burstCount == burst,
                            onClick = { onSelectBurst(burst) },
                            testTag = "quick_burst_${burst.name.lowercase()}",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Grid
                QuickSectionLabel(stringResource(R.string.settings_grid_title))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GridOverlay.entries.forEach { grid ->
                        QuickChip(
                            label = stringResource(grid.labelRes()),
                            selected = settings.gridOverlay == grid,
                            onClick = { onSelectGrid(grid) },
                            testTag = "quick_grid_${grid.name.lowercase()}",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
    )
}

@Composable
private fun QuickChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: ImageVector? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
            }
        } else null,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun QuickStepButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}
