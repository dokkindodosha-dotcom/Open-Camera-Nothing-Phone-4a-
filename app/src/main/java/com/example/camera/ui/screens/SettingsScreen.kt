package com.example.camera.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BurstMode
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.BurstCount
import com.example.camera.model.BurstInterval
import com.example.camera.model.CameraCapabilities
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.ColorProfile
import com.example.camera.model.GridOverlay
import com.example.camera.model.MaxVideoDuration
import com.example.camera.model.SceneMode
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
import com.example.camera.model.VolumeKeyAction
import com.example.camera.model.labelRes
import com.example.camera.ui.components.StorageSettingsCard
import com.example.camera.viewmodel.OpenCameraViewModel
import com.example.ui.theme.AppThemeStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: CameraSettingsState,
    capabilities: CameraCapabilities,
    viewModel: OpenCameraViewModel,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showResetDialog by remember { mutableStateOf(false) }
    var stampTextDraft by remember { mutableStateOf(settings.stampCustomText) }
    LaunchedEffect(settings.stampCustomText) {
        if (settings.stampCustomText.isEmpty() && stampTextDraft.isNotEmpty()) {
            stampTextDraft = ""
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 520.dp
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                val navIcon: @Composable () -> Unit = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
                if (isCompactHeight) {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                        },
                        navigationIcon = navIcon,
                    )
                } else {
                    LargeTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        },
                        navigationIcon = navIcon,
                        scrollBehavior = scrollBehavior,
                    )
                }
            },
        ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .testTag("settings_lazy_column"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                            )
                            Text(
                                text = stringResource(R.string.settings_nothing_badge),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_nothing_desc, capabilities.deviceDisplayName),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingSwitchRow(
                            title = stringResource(R.string.settings_nothing_profile_title),
                            subtitle = stringResource(R.string.settings_nothing_profile_sub),
                            checked = settings.nothing4aProfileEnabled,
                            onCheckedChange = { viewModel.toggleNothing4aProfile() },
                            testTag = "setting_nothing4a_switch",
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.settings_glyph_title),
                            subtitle = stringResource(R.string.settings_glyph_sub),
                            checked = settings.glyphFillEnabled,
                            onCheckedChange = { viewModel.toggleGlyphFill() },
                            testTag = "setting_glyph_switch",
                        )
                        if (settings.glyphFillEnabled) {
                            Text(
                                text = stringResource(R.string.settings_glyph_temp),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                            Slider(
                                value = settings.glyphFillWarmth,
                                onValueChange = { viewModel.setGlyphWarmth(it) },
                                valueRange = 0f..1f,
                            )
                        }
                    }
                }
            }

            item {
                StorageSettingsCard(
                    settings = settings,
                    onSetSaveFolderUri = { viewModel.setSaveFolderUri(it) },
                    onSetSubfolder = { viewModel.setSaveSubfolder(it) },
                    onSetPrefix = { viewModel.setFilenamePrefix(it) },
                )
            }

            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_appearance),
                    icon = Icons.Outlined.ColorLens,
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme_engine),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = settings.themeStyle == AppThemeStyle.MATERIAL_YOU_DYNAMIC,
                            onClick = { viewModel.setThemeStyle(AppThemeStyle.MATERIAL_YOU_DYNAMIC) },
                            label = { Text(stringResource(R.string.theme_material_you)) },
                            modifier = Modifier.testTag("theme_material_you"),
                        )
                        FilterChip(
                            selected = settings.themeStyle == AppThemeStyle.NOTHING_OBSIDIAN,
                            onClick = { viewModel.setThemeStyle(AppThemeStyle.NOTHING_OBSIDIAN) },
                            label = { Text(stringResource(R.string.theme_nothing_obsidian)) },
                            modifier = Modifier.testTag("theme_nothing_obsidian"),
                        )
                    }
                }
            }

            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_photo),
                    icon = Icons.Outlined.CameraAlt,
                ) {
                    Text(
                        text = stringResource(R.string.settings_aspect_ratio),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioOption.entries.forEach { ratio ->
                            FilterChip(
                                selected = settings.aspectRatio == ratio,
                                onClick = { viewModel.setAspectRatio(ratio) },
                                label = { Text(ratio.label) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.settings_scene_mode),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SceneMode.entries.forEach { scene ->
                            FilterChip(
                                selected = settings.sceneMode == scene,
                                onClick = { viewModel.setSceneMode(scene) },
                                label = { Text(stringResource(scene.labelRes())) },
                                modifier = Modifier.testTag("setting_scene_${scene.name.lowercase()}"),
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.settings_color_profile),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ColorProfile.entries.forEach { profile ->
                            FilterChip(
                                selected = settings.colorProfile == profile,
                                onClick = { viewModel.setColorProfile(profile) },
                                label = { Text(stringResource(profile.labelRes())) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.settings_jpeg_quality, settings.jpegQuality),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Slider(
                        value = settings.jpegQuality.toFloat(),
                        onValueChange = { viewModel.setJpegQuality(it.roundToInt()) },
                        valueRange = 60f..100f,
                        steps = 7,
                        modifier = Modifier.testTag("setting_jpeg_quality_slider"),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_auto_level_title),
                        subtitle = stringResource(R.string.settings_auto_level_sub),
                        checked = settings.autoLevelPhotos,
                        onCheckedChange = { viewModel.toggleAutoLevelPhotos() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_mirror_selfie_title),
                        subtitle = stringResource(R.string.settings_mirror_selfie_sub),
                        checked = settings.mirrorFrontPhoto,
                        onCheckedChange = { viewModel.toggleMirrorFrontPhoto() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_hdr_title),
                        subtitle = stringResource(R.string.settings_hdr_sub),
                        checked = settings.hdrEnabled,
                        onCheckedChange = { viewModel.toggleHdr() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_dro_title),
                        subtitle = stringResource(R.string.settings_dro_sub),
                        checked = settings.droEnabled,
                        onCheckedChange = { viewModel.toggleDro() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_raw_title),
                        subtitle = stringResource(
                            if (capabilities.supportsRawDng) R.string.settings_raw_supported else R.string.settings_raw_fallback
                        ),
                        checked = settings.rawDngEnabled,
                        onCheckedChange = { viewModel.toggleRawDng() },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_stamp_datetime_title),
                        subtitle = stringResource(R.string.settings_stamp_datetime_sub),
                        checked = settings.stampDateTime,
                        onCheckedChange = { viewModel.toggleStampDateTime() },
                    )
                    OutlinedTextField(
                        value = stampTextDraft,
                        onValueChange = {
                            stampTextDraft = it.take(48)
                            viewModel.setStampCustomText(stampTextDraft)
                        },
                        label = { Text(stringResource(R.string.settings_stamp_text_title)) },
                        placeholder = { Text(stringResource(R.string.settings_stamp_text_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("setting_stamp_text_input"),
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_video),
                    icon = Icons.Outlined.Videocam,
                ) {
                    Text(
                        text = stringResource(R.string.settings_video_quality),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VideoResolution.entries.forEach { res ->
                            FilterChip(
                                selected = settings.videoResolution == res,
                                onClick = { viewModel.setVideoResolution(res) },
                                label = { Text(stringResource(res.labelRes())) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.settings_max_duration),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MaxVideoDuration.entries.forEach { dur ->
                            FilterChip(
                                selected = settings.maxVideoDuration == dur,
                                onClick = { viewModel.setMaxVideoDuration(dur) },
                                label = { Text(stringResource(dur.labelRes())) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_stab_title),
                        subtitle = stringResource(R.string.settings_stab_sub),
                        checked = settings.stabilizationEnabled,
                        onCheckedChange = { viewModel.toggleStabilization() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_audio_title),
                        subtitle = stringResource(R.string.settings_audio_sub),
                        checked = settings.recordAudio,
                        onCheckedChange = { viewModel.toggleRecordAudio() },
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_burst),
                    icon = Icons.Outlined.BurstMode,
                ) {
                    Text(
                        text = stringResource(R.string.settings_timer_title),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerOption.entries.forEach { timer ->
                            FilterChip(
                                selected = settings.timerOption == timer,
                                onClick = { viewModel.setTimerOption(timer) },
                                label = { Text(stringResource(timer.labelRes())) },
                                modifier = Modifier.testTag("setting_timer_${timer.name.lowercase()}"),
                            )
                        }
                    }
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_timer_beep_title),
                        subtitle = stringResource(R.string.settings_timer_beep_sub),
                        checked = settings.timerBeep,
                        onCheckedChange = { viewModel.toggleTimerBeep() },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.settings_burst_count),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BurstCount.entries.forEach { burst ->
                            FilterChip(
                                selected = settings.burstCount == burst,
                                onClick = { viewModel.setBurstCount(burst) },
                                label = { Text(stringResource(burst.labelRes())) },
                                modifier = Modifier.testTag("setting_burst_${burst.name.lowercase()}"),
                            )
                        }
                    }
                    if (settings.burstCount != BurstCount.OFF) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_burst_interval),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BurstInterval.entries.forEach { interval ->
                                FilterChip(
                                    selected = settings.burstInterval == interval,
                                    onClick = { viewModel.setBurstInterval(interval) },
                                    label = { Text(interval.label) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_hud),
                    icon = Icons.Outlined.GridOn,
                ) {
                    Text(
                        text = stringResource(R.string.settings_grid_title),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GridOverlay.entries.forEach { grid ->
                            FilterChip(
                                selected = settings.gridOverlay == grid,
                                onClick = { viewModel.setGridOverlay(grid) },
                                label = { Text(stringResource(grid.labelRes())) },
                                modifier = Modifier.testTag("setting_grid_${grid.name.lowercase()}"),
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_horizon_title),
                        subtitle = stringResource(R.string.settings_horizon_sub),
                        checked = settings.showHorizonLevel,
                        onCheckedChange = { viewModel.toggleHorizonLevel() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_histogram_title),
                        subtitle = stringResource(R.string.settings_histogram_sub),
                        checked = settings.showHistogram,
                        onCheckedChange = { viewModel.toggleHistogram() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_telemetry_title),
                        subtitle = stringResource(R.string.settings_telemetry_sub),
                        checked = settings.showTelemetryHud,
                        onCheckedChange = { viewModel.toggleTelemetryHud() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_free_space_title),
                        subtitle = stringResource(R.string.settings_free_space_sub),
                        checked = settings.showFreeSpace,
                        onCheckedChange = { viewModel.toggleShowFreeSpace() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_max_brightness_title),
                        subtitle = stringResource(R.string.settings_max_brightness_sub),
                        checked = settings.maxScreenBrightness,
                        onCheckedChange = { viewModel.toggleMaxScreenBrightness() },
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_shutter),
                    icon = Icons.Outlined.Tune,
                ) {
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_touch_capture_title),
                        subtitle = stringResource(R.string.settings_touch_capture_sub),
                        checked = settings.touchToCapture,
                        onCheckedChange = { viewModel.toggleTouchToCapture() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_screen_flash_title),
                        subtitle = stringResource(R.string.settings_screen_flash_sub),
                        checked = settings.screenFlashFront,
                        onCheckedChange = { viewModel.toggleScreenFlashFront() },
                    )
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_volume_shutter_title),
                        subtitle = stringResource(R.string.settings_volume_shutter_sub),
                        checked = settings.volumeKeysShutter,
                        onCheckedChange = { viewModel.toggleVolumeKeysShutter() },
                    )
                    if (settings.volumeKeysShutter) {
                        Text(
                            text = stringResource(R.string.settings_volume_action),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VolumeKeyAction.entries.forEach { action ->
                                FilterChip(
                                    selected = settings.volumeKeyAction == action,
                                    onClick = { viewModel.setVolumeKeyAction(action) },
                                    label = { Text(stringResource(action.labelRes())) },
                                    modifier = Modifier.testTag("setting_vol_${action.name.lowercase()}"),
                                )
                            }
                        }
                    }
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_shutter_sound_title),
                        subtitle = stringResource(R.string.settings_shutter_sound_sub),
                        checked = settings.shutterSoundEnabled,
                        onCheckedChange = { viewModel.toggleShutterSound() },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_reset_all_button"),
                    ) {
                        Text(stringResource(R.string.settings_reset_all))
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_all_title)) },
            text = { Text(stringResource(R.string.settings_reset_all_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetAllSettings()
                        showResetDialog = false
                    },
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}
