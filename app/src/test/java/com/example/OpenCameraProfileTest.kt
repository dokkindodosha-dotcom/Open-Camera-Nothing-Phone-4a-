package com.example

import com.example.camera.model.CameraSettingsState
import com.example.camera.model.Nothing4aHardwareProfile
import com.example.camera.model.ZoomSmoother
import com.example.data.StorageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenCameraProfileTest {

    @Test
    fun `nothing 4a rear lens stops include ultrawide main and periscope`() {
        val stops = Nothing4aHardwareProfile.rearLensStops
        assertEquals(listOf("0.6x", "1x", "2x", "3.5x", "7x"), stops.map { it.displayLabel })
        assertTrue(stops.any { it.sensorSpec.contains("GN9") })
        assertTrue(stops.any { it.sensorSpec.contains("JN5") })
        assertTrue(stops.any { it.sensorSpec.contains("IMX355") })
    }

    @Test
    fun `nothing 4a front lens stops include group wide and selfie`() {
        val stops = Nothing4aHardwareProfile.frontLensStops
        assertEquals(listOf("0.8x", "1x"), stops.map { it.displayLabel })
        assertTrue(stops.all { it.sensorSpec.contains("32MP") })
    }

    @Test
    fun `device detection identifies Nothing Phone 4a without false positives`() {
        assertTrue(Nothing4aHardwareProfile.isNothing4aDevice("Nothing", "A059"))
        assertTrue(Nothing4aHardwareProfile.isNothing4aDevice("NOTHING", "Phone (4a)"))
        assertTrue(Nothing4aHardwareProfile.isNothing4aDevice("nothing", "A069"))
        assertFalse(Nothing4aHardwareProfile.isNothing4aDevice("Google", "Pixel 4a"))
        assertFalse(Nothing4aHardwareProfile.isNothing4aDevice("Google", "Pixel 8"))
        assertFalse(Nothing4aHardwareProfile.isNothing4aDevice("Samsung", "SM-S928B"))
    }

    @Test
    fun `zoom smoother interpolates logarithmically clamps bounds and snaps near target`() {
        val halfway = ZoomSmoother.stepLogZoom(
            current = 1.0f,
            target = 4.0f,
            alpha = 0.5f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        // Geometric mean of 1.0 and 4.0 is 2.0 (constant perceptual speed)
        assertEquals(2.0f, halfway, 0.005f)

        val clampedHigh = ZoomSmoother.stepLogZoom(
            current = 60.0f,
            target = 120.0f,
            alpha = 1.0f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        assertEquals(70.0f, clampedHigh, 0.001f)

        val clampedLow = ZoomSmoother.stepLogZoom(
            current = 0.8f,
            target = 0.1f,
            alpha = 1.0f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        assertEquals(0.6f, clampedLow, 0.001f)

        val snapped = ZoomSmoother.stepLogZoom(
            current = 3.498f,
            target = 3.5f,
            alpha = 0.25f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        assertEquals(3.5f, snapped, 0.0001f)
    }

    @Test
    fun `zoom smoother detects optical lens stop crossings without jitter`() {
        val stops = Nothing4aHardwareProfile.rearLensStops.map { it.zoomRatio }
        assertEquals(3.5f, ZoomSmoother.crossedLensStop(3.3f, 3.6f, stops))
        assertEquals(1.0f, ZoomSmoother.crossedLensStop(0.9f, 1.15f, stops))
        assertNull(ZoomSmoother.crossedLensStop(1.2f, 1.4f, stops))
        assertNull(ZoomSmoother.crossedLensStop(3.5f, 3.5f, stops))
        assertNull(ZoomSmoother.crossedLensStop(3.49f, 3.5f, stops))
    }

    @Test
    fun `zoom dial drag zooms in when dragging left and clamps cleanly`() {
        val zoomedIn = ZoomSmoother.applyDialDrag(
            currentZoom = 1.0f,
            dragDeltaPx = -128f,
            pixelsPerDoubling = 128f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        assertEquals(2.0f, zoomedIn, 0.005f)

        val zoomedOut = ZoomSmoother.applyDialDrag(
            currentZoom = 2.0f,
            dragDeltaPx = 128f,
            pixelsPerDoubling = 128f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        assertEquals(1.0f, zoomedOut, 0.005f)

        val clampedMax = ZoomSmoother.applyDialDrag(
            currentZoom = 60.0f,
            dragDeltaPx = -2000f,
            pixelsPerDoubling = 128f,
            minZoom = 0.6f,
            maxZoom = 70.0f,
        )
        assertEquals(70.0f, clampedMax, 0.001f)
    }

    @Test
    fun `zoom dial angle focal length and tick scale match Nothing 4a optics`() {
        assertEquals(0f, ZoomSmoother.dialAngleDegrees(1.0f, 1.0f), 0.001f)
        assertTrue(ZoomSmoother.dialAngleDegrees(3.5f, 1.0f) > 0f)
        assertTrue(ZoomSmoother.dialAngleDegrees(0.6f, 1.0f) < 0f)

        assertEquals(24, ZoomSmoother.equivalentFocalLengthMm(1.0f))
        assertEquals(84, ZoomSmoother.equivalentFocalLengthMm(3.5f))
        assertEquals(168, ZoomSmoother.equivalentFocalLengthMm(7.0f))

        val ticks = ZoomSmoother.buildDialTicks(0.6f, 70.0f, Nothing4aHardwareProfile.rearLensStops)
        val majorLabels = ticks.filter { it.isMajor }.mapNotNull { it.label }
        assertTrue(majorLabels.contains("0.6x"))
        assertTrue(majorLabels.contains("1x"))
        assertTrue(majorLabels.contains("3.5x"))
        assertTrue(majorLabels.contains("70x"))
        assertTrue(ticks.any { !it.isMajor })
    }

    @Test
    fun `storage helper sanitizes folder names and file prefixes safely`() {
        assertEquals("MyTrip_2026", StorageHelper.sanitizeFolderName("  MyTrip_2026/../<>  "))
        assertEquals("OpenCamera", StorageHelper.sanitizeFolderName("///...  "))
        assertEquals("NOTHING_4A", StorageHelper.sanitizeFilePrefix("NOTHING_4A!@#"))
        assertEquals("OC4A", StorageHelper.sanitizeFilePrefix("   "))
    }

    @Test
    fun `storage helper detects when post-capture photo processing is needed`() {
        val defaults = CameraSettingsState(mirrorFrontPhoto = false)
        assertFalse(StorageHelper.needsPhotoPostProcessing(defaults, rollDegrees = 0.2f, isFrontCamera = false))
        assertTrue(StorageHelper.needsPhotoPostProcessing(defaults.copy(stampDateTime = true), 0f, false))
        assertTrue(StorageHelper.needsPhotoPostProcessing(defaults.copy(stampCustomText = "4a"), 0f, false))
        assertTrue(StorageHelper.needsPhotoPostProcessing(defaults.copy(autoLevelPhotos = true), rollDegrees = 3.5f, false))
        assertFalse(StorageHelper.needsPhotoPostProcessing(defaults.copy(autoLevelPhotos = true), rollDegrees = 0.3f, false))
        assertTrue(StorageHelper.needsPhotoPostProcessing(defaults.copy(mirrorFrontPhoto = true), 0f, isFrontCamera = true))
        assertTrue(StorageHelper.needsPhotoPostProcessing(defaults.copy(jpegQuality = 80), 0f, false))
    }
}
