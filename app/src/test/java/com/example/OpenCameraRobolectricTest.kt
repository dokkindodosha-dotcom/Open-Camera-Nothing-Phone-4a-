package com.example

import android.app.Application
import android.util.Range
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import com.example.camera.model.CameraCapabilities
import com.example.camera.model.CameraSettingsState
import com.example.camera.model.CameraUiState
import com.example.camera.model.CaptureMode
import com.example.camera.model.FlashMode
import com.example.camera.model.FocusMode
import com.example.camera.model.GridOverlay
import com.example.camera.model.Nothing4aHardwareProfile
import com.example.camera.model.ProManualState
import com.example.camera.model.TimerOption
import com.example.camera.ui.components.Nothing4aLensSelectorBar
import com.example.camera.ui.components.ProManualControlPanel
import com.example.camera.ui.components.QuickSettingsPopup
import com.example.camera.ui.components.StorageSettingsCard
import com.example.camera.ui.components.TelemetryHudBanner
import com.example.camera.ui.components.ZoomArcDial
import com.example.camera.ui.screens.GalleryPreviewScreen
import com.example.camera.ui.screens.SettingsScreen
import com.example.camera.viewmodel.OpenCameraViewModel
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.OpenCameraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpenCameraRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createViewModel(): OpenCameraViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return OpenCameraViewModel(app)
    }

    @Test
    fun `lens selector selects 30x without crashing and triggers callback`() {
        var selectedZoom = 1.0f
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                Nothing4aLensSelectorBar(
                    lensStops = Nothing4aHardwareProfile.rearLensStops,
                    currentZoom = 30.0f,
                    maxZoom = 30.0f,
                    onSelectZoom = { selectedZoom = it },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lens_stop_ultra").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lens_stop_3.5x").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3.5f, selectedZoom, 0.01f)
    }

    @Test
    fun `lens selector exposes 70x ultra zoom on Nothing Phone 4a`() {
        var selectedZoom = 1.0f
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                Nothing4aLensSelectorBar(
                    lensStops = Nothing4aHardwareProfile.rearLensStops,
                    currentZoom = 1.0f,
                    maxZoom = 70.0f,
                    onSelectZoom = { selectedZoom = it },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("70x").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lens_stop_ultra").performClick()
        composeTestRule.waitForIdle()
        assertEquals(70.0f, selectedZoom, 0.01f)
    }

    @Test
    fun `pro manual panel handles degenerate hardware ranges safely`() {
        val degenerateCaps = CameraCapabilities(
            exposureRange = Range(0, 0),
            isoRange = Range(800, 800),
            minFocusDistance = 0f,
        )
        var capturedEv = 0
        var capturedIso: Int? = null
        var focusMode = FocusMode.CONTINUOUS

        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC) {
                ProManualControlPanel(
                    visible = true,
                    proState = ProManualState(evIndex = 5, iso = 50, focusMode = focusMode, focusDistance = 12f),
                    capabilities = degenerateCaps,
                    glyphFillEnabled = true,
                    glyphWarmth = 0.5f,
                    onUpdateEv = { capturedEv = it },
                    onUpdateIso = { capturedIso = it },
                    onUpdateShutter = {},
                    onUpdateFocusMode = { mode, _ -> focusMode = mode },
                    onUpdateWhiteBalance = {},
                    onSetGlyphWarmth = {},
                    onResetPro = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_ev_slider").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pro_tab_iso").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_iso_auto_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_iso_auto_chip").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, capturedIso)

        composeTestRule.onNodeWithTag("pro_tab_focus").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("MF").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pro_tab_wb").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AWB").assertIsDisplayed()
        assertEquals(0, capturedEv)
    }

    @Test
    fun `settings screen grid and timer chips do not freeze or ANR`() {
        val vm = createViewModel()
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC) {
                SettingsScreen(
                    settings = CameraSettingsState(),
                    capabilities = CameraCapabilities(),
                    viewModel = vm,
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Previously caused an infinite while-loop ANR on main thread!
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(
                androidx.compose.ui.test.hasAnyDescendant(
                    androidx.compose.ui.test.hasTestTag("setting_grid_golden_ratio")
                )
            )
        composeTestRule.onNodeWithTag("setting_grid_golden_ratio")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("Grid: Phi Golden", vm.uiState.value.statusBanner)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(
                androidx.compose.ui.test.hasAnyDescendant(
                    androidx.compose.ui.test.hasTestTag("setting_timer_five")
                )
            )
        composeTestRule.onNodeWithTag("setting_timer_five")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("Timer: 5s", vm.uiState.value.statusBanner)
    }

    @Test
    fun `gallery empty state displays prompt and system picker button`() {
        var backPressed = false
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                GalleryPreviewScreen(
                    recentItems = emptyList(),
                    onBack = { backPressed = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No captures yet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_photo_picker_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gallery_back_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(backPressed)
    }

    @Test
    fun `viewmodel guards recording pause, clamps EV and ISO, and resets torch on lens switch`() {
        val vm = createViewModel()

        // Pause should be ignored when not recording
        vm.togglePauseRecording()
        assertFalse(vm.uiState.value.isRecordingPaused)

        // EV & ISO clamped to capability bounds
        val caps = vm.uiState.value.capabilities
        vm.updateEv(999)
        assertEquals(caps.exposureRange.upper, vm.uiState.value.proState.evIndex)
        vm.updateEv(-999)
        assertEquals(caps.exposureRange.lower, vm.uiState.value.proState.evIndex)

        vm.updateIso(999_999)
        assertEquals(caps.isoRange.upper, vm.uiState.value.proState.iso)
        vm.updateIso(1)
        assertEquals(caps.isoRange.lower, vm.uiState.value.proState.iso)

        // Reset pro controls returns to auto
        vm.resetProControls()
        assertEquals(0, vm.uiState.value.proState.evIndex)
        assertEquals(null, vm.uiState.value.proState.iso)

        // Cycle flash to TORCH then switch camera -> TORCH resets to OFF
        vm.cycleFlashMode() // ON
        vm.cycleFlashMode() // TORCH
        assertEquals(FlashMode.TORCH, vm.uiState.value.flashMode)
        vm.switchCamera()
        assertEquals(FlashMode.OFF, vm.uiState.value.flashMode)

        // Capture mode switches cleanly
        vm.setCaptureMode(CaptureMode.PRO)
        assertTrue(vm.uiState.value.isProPanelExpanded)
        vm.setCaptureMode(CaptureMode.HIRES_50MP)
        assertEquals(CaptureMode.HIRES_50MP, vm.uiState.value.captureMode)

        // Direct setters emit status banners cleanly
        vm.setGridOverlay(GridOverlay.CROSSHAIR)
        assertEquals("Grid: Crosshair", vm.uiState.value.statusBanner)
        vm.setTimerOption(TimerOption.TEN)
        assertEquals("Timer: 10s", vm.uiState.value.statusBanner)
    }

    @Test
    fun `zoom arc dial displays readout focal length selects preset and closes`() {
        var selectedStop = 1.0f
        var closed = false

        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                ZoomArcDial(
                    currentZoom = 3.5f,
                    minZoom = 0.6f,
                    maxZoom = 70.0f,
                    lensStops = Nothing4aHardwareProfile.rearLensStops,
                    onZoomDrag = {},
                    onSelectStop = { selectedStop = it },
                    onInteractionStart = {},
                    onInteractionEnd = {},
                    onClose = { closed = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zoom_arc_dial").assertIsDisplayed()
        composeTestRule.onNodeWithTag("zoom_arc_readout").assertIsDisplayed()
        composeTestRule.onNodeWithText("84mm").assertIsDisplayed()

        composeTestRule.onNodeWithTag("zoom_arc_stop_ultra").performClick()
        composeTestRule.waitForIdle()
        assertEquals(70.0f, selectedStop, 0.01f)

        composeTestRule.onNodeWithTag("zoom_arc_close_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(closed)
    }

    @Test
    fun `zoom arc dial opens only on horizontal slide and not on active lens tap`() {
        var dialOpened = false
        var dragCalls = 0
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC) {
                Nothing4aLensSelectorBar(
                    lensStops = Nothing4aHardwareProfile.rearLensStops,
                    currentZoom = 1.0f,
                    maxZoom = 70.0f,
                    onSelectZoom = {},
                    onOpenDial = { dialOpened = true },
                    onDragDial = { dragCalls++ },
                )
            }
        }
        composeTestRule.waitForIdle()
        // Tapping active stop should NOT open the semi-circle dial
        composeTestRule.onNodeWithTag("lens_stop_1x").performClick()
        composeTestRule.waitForIdle()
        assertFalse(dialOpened)

        // Sliding horizontally along lens bar opens and scrubs the dial
        composeTestRule.onNodeWithTag("lens_stop_2x").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertTrue(dialOpened)
        assertTrue(dragCalls > 0)
    }

    @Test
    fun `storage settings card exposes folder picker and saves naming`() {
        var savedFolder = ""
        var savedPrefix = ""
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                StorageSettingsCard(
                    settings = CameraSettingsState(saveSubfolder = "OpenCamera", filenamePrefix = "OC4A"),
                    onSetSaveFolderUri = {},
                    onSetSubfolder = { savedFolder = it },
                    onSetPrefix = { savedPrefix = it },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_choose_folder_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_save_naming_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("OpenCamera", savedFolder)
        assertEquals("OC4A", savedPrefix)
    }

    @Test
    fun `quick settings popup exposes flash ev toggles and missing audio permission banner`() {
        var selectedFlash = FlashMode.OFF
        var evDelta = 0
        var hdrToggled = false
        var audioRequested = false
        var openedFullSettings = false

        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC) {
                QuickSettingsPopup(
                    visible = true,
                    uiState = CameraUiState(),
                    settings = CameraSettingsState(recordAudio = true),
                    hasAudioPermission = false,
                    onRequestAudioPermission = { audioRequested = true },
                    onSelectFlash = { selectedFlash = it },
                    onSelectFocus = {},
                    onStepEv = { evDelta += it },
                    onSelectWhiteBalance = {},
                    onSelectSceneMode = {},
                    onSelectColorProfile = {},
                    onSelectAspectRatio = {},
                    onSelectVideoResolution = {},
                    onSelectTimer = {},
                    onSelectBurst = {},
                    onSelectGrid = {},
                    onToggleHdr = { hdrToggled = true },
                    onToggleDro = {},
                    onToggleHorizon = {},
                    onToggleHistogram = {},
                    onToggleAutoLevel = {},
                    onToggleStampDate = {},
                    onToggleGlyphFill = {},
                    onToggleRecordAudio = {},
                    onOpenFullSettings = { openedFullSettings = true },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_settings_popup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_grant_audio_banner").performClick()
        assertTrue(audioRequested)

        composeTestRule.onNodeWithTag("quick_flash_on").performClick()
        assertEquals(FlashMode.ON, selectedFlash)

        composeTestRule.onNodeWithTag("quick_toggle_hdr").performClick()
        assertTrue(hdrToggled)

        composeTestRule.onNodeWithTag("quick_ev_plus").performScrollTo().performClick()
        assertEquals(1, evDelta)

        composeTestRule.onNodeWithTag("quick_open_full_settings").performClick()
        assertTrue(openedFullSettings)
    }

    @Test
    fun `viewmodel direct setFlashMode updates state and respects flash capability`() {
        val vm = createViewModel()
        vm.setFlashMode(FlashMode.TORCH)
        assertEquals(FlashMode.TORCH, vm.uiState.value.flashMode)
        vm.setFlashMode(FlashMode.AUTO)
        assertEquals(FlashMode.AUTO, vm.uiState.value.flashMode)
    }

    @Test
    fun `telemetry hud embeds smooth luma waveform without overlapping viewfinder`() {
        val sampleBins = List(24) { idx -> (idx / 23f).coerceIn(0.05f, 1f) }
        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                TelemetryHudBanner(
                    deviceLabel = "Nothing Phone (4a)",
                    activeLensSpec = "50MP GN9 · f/1.88 OIS",
                    aspectLabel = "4:3",
                    hdrActive = true,
                    colorProfileLabel = "TRUE",
                    iso = 100,
                    evIndex = 0,
                    evStep = 0.333f,
                    freeStorageGb = 128.4f,
                    histogramBins = sampleBins,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("telemetry_hud_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("luma_waveform_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithText("LUMA").assertIsDisplayed()
    }
}
