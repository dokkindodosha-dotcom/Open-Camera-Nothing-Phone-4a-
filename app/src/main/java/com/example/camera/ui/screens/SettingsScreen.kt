package com.example.camera.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.camera.model.AspectRatioOption
import com.example.camera.model.CameraCapabilities
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.ColorProfile
import com.example.camera.model.GridOverlay
import com.example.camera.model.TimerOption
import com.example.camera.model.VideoResolution
import com.example.camera.viewmodel.OpenCameraViewModel
import com.example.ui.theme.AppThemeStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: CameraSettingsState,
    capabilities: CameraCapabilities,
    viewModel: OpenCameraViewModel,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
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
                            text = "Calibrated for 50MP GN9 OIS (1x), 50MP JN5 3.5x Periscope, 8MP IMX355 120° Ultra-Wide, and 32MP Front (${capabilities.deviceDisplayName}).",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingSwitchRow(
                            title = "Nothing Phone (4a) Lens & Tone Profile",
                            subtitle = "Enable calibrated 0.6x / 1x / 2x / 3.5x / 7x optical stops",
                            checked = settings.nothing4aProfileEnabled,
                            onCheckedChange = { viewModel.toggleNothing4aProfile() },
                            testTag = "setting_nothing4a_switch",
                        )
                        SettingSwitchRow(
                            title = "Glyph Fill Light Assist",
                            subtitle = "Warm/cool screen ring fill for macro & front portraits",
                            checked = settings.glyphFillEnabled,
                            onCheckedChange = { viewModel.toggleGlyphFill() },
                            testTag = "setting_glyph_switch",
                        )
                        if (settings.glyphFillEnabled) {
                            Text(
                                text = "Glyph Color Temperature",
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
                SettingsSectionCard(
                    title = "Material You Appearance",
                    icon = Icons.Outlined.ColorLens,
                ) {
                    Text(
                        text = "Theme Engine",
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
                            label = { Text("Material You Dynamic") },
                            modifier = Modifier.testTag("theme_material_you"),
                        )
                        FilterChip(
                            selected = settings.themeStyle == AppThemeStyle.NOTHING_OBSIDIAN,
                            onClick = { viewModel.setThemeStyle(AppThemeStyle.NOTHING_OBSIDIAN) },
                            label = { Text("Nothing Obsidian") },
                            modifier = Modifier.testTag("theme_nothing_obsidian"),
                        )
                    }
                }
            }

            item {
                SettingsSectionCard(
                    title = "Photo & Processing",
                    icon = Icons.Outlined.CameraAlt,
                ) {
                    Text(
                        text = "Aspect Ratio",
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
                        text = "Color Profile",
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
                                label = { Text(profile.label) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = "HDR Auto Optimization",
                        subtitle = "Multi-frame highlight & shadow balancing",
                        checked = settings.hdrEnabled,
                        onCheckedChange = { viewModel.toggleHdr() },
                    )
                    SettingSwitchRow(
                        title = "DRO (Dynamic Range Optimization)",
                        subtitle = "Preserve shadow detail in high-contrast scenes",
                        checked = settings.droEnabled,
                        onCheckedChange = { viewModel.toggleDro() },
                    )
                    SettingSwitchRow(
                        title = "RAW / DNG Preference",
                        subtitle = if (capabilities.supportsRawDng) "Hardware RAW sensor supported" else "Saved as high-bitrate JPEG on this sensor",
                        checked = settings.rawDngEnabled,
                        onCheckedChange = { viewModel.toggleRawDng() },
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = "Video & Stabilization",
                    icon = Icons.Outlined.Videocam,
                ) {
                    Text(
                        text = "Video Quality",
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
                                label = { Text(res.label) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = "OIS + EIS Video Stabilization",
                        subtitle = "Keep handheld 4K and 1080p footage steady",
                        checked = settings.stabilizationEnabled,
                        onCheckedChange = { viewModel.toggleStabilization() },
                    )
                    SettingSwitchRow(
                        title = "Record Audio",
                        subtitle = "Capture stereo microphone audio with video",
                        checked = settings.recordAudio,
                        onCheckedChange = { viewModel.toggleRecordAudio() },
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = "Open Camera Viewfinder HUD",
                    icon = Icons.Outlined.GridOn,
                ) {
                    Text(
                        text = "Composition Grid",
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
                                label = { Text(grid.label) },
                                modifier = Modifier.testTag("setting_grid_${grid.name.lowercase()}"),
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = "Horizon Level Indicator",
                        subtitle = "Real-time gyroscope roll spirit level",
                        checked = settings.showHorizonLevel,
                        onCheckedChange = { viewModel.toggleHorizonLevel() },
                    )
                    SettingSwitchRow(
                        title = "Live Luma Histogram",
                        subtitle = "Real-time brightness distribution graph",
                        checked = settings.showHistogram,
                        onCheckedChange = { viewModel.toggleHistogram() },
                    )
                    SettingSwitchRow(
                        title = "Sensor Telemetry Strip",
                        subtitle = "Show lens specs, ISO, EV, and active profile",
                        checked = settings.showTelemetryHud,
                        onCheckedChange = { viewModel.toggleTelemetryHud() },
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = "Shutter & Controls",
                    icon = Icons.Outlined.Tune,
                ) {
                    Text(
                        text = "Self-Timer",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerOption.entries.forEach { timer ->
                            FilterChip(
                                selected = settings.timerOption == timer,
                                onClick = { viewModel.setTimerOption(timer) },
                                label = { Text(timer.label) },
                                modifier = Modifier.testTag("setting_timer_${timer.name.lowercase()}"),
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    SettingSwitchRow(
                        title = "Volume Keys Shutter",
                        subtitle = "Press Volume Up/Down to take photo or toggle video",
                        checked = settings.volumeKeysShutter,
                        onCheckedChange = { viewModel.toggleVolumeKeysShutter() },
                    )
                    SettingSwitchRow(
                        title = "Shutter Sound",
                        subtitle = "Play audible camera shutter feedback",
                        checked = settings.shutterSoundEnabled,
                        onCheckedChange = { viewModel.toggleShutterSound() },
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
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
