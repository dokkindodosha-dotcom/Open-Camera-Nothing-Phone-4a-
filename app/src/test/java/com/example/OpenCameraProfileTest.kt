package com.example

import com.example.camera.model.Nothing4aHardwareProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
