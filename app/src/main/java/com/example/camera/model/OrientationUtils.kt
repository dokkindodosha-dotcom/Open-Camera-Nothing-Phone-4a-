package com.example.camera.model

import android.view.Surface
import kotlin.math.abs

/**
 * Pure orientation utilities for 4-way rotation (0°, 90°, 180°, 270°).
 * Keeps saved photos/videos upright and animates viewfinder icons with hysteresis
 * so holding the phone near a diagonal never causes jitter.
 */
object OrientationUtils {

    /**
     * Converts raw OrientationEventListener degrees (0..359, or -1 for unknown/flat)
     * into a Surface.ROTATION_* constant suitable for CameraX targetRotation.
     * Applies ±15° hysteresis around the 45°/135°/225°/315° thresholds.
     */
    fun degreesToSurfaceRotation(
        rawDegrees: Int,
        previousRotation: Int = Surface.ROTATION_0,
    ): Int {
        if (rawDegrees < 0) return previousRotation
        val deg = ((rawDegrees % 360) + 360) % 360
        return when {
            deg in 330..359 || deg in 0..30 -> Surface.ROTATION_0
            deg in 60..120 -> Surface.ROTATION_270
            deg in 150..210 -> Surface.ROTATION_180
            deg in 240..300 -> Surface.ROTATION_90
            else -> previousRotation
        }
    }

    /**
     * Returns the clockwise rotation in degrees corresponding to a Surface.ROTATION_* constant.
     */
    fun surfaceRotationToDegrees(rotation: Int): Int = when (rotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }

    /**
     * Computes the UI icon rotationZ angle so icons remain upright in the user's hand
     * without double-rotating when the Activity itself is already rotated by the OS.
     */
    fun relativeIconRotationDegrees(
        deviceRotation: Int,
        displayRotation: Int,
    ): Float {
        val deviceDeg = surfaceRotationToDegrees(deviceRotation)
        val displayDeg = surfaceRotationToDegrees(displayRotation)
        var delta = (deviceDeg - displayDeg) % 360
        if (delta > 180) delta -= 360
        if (delta <= -180) delta += 360
        return delta.toFloat()
    }

    /**
     * Normalizes a target rotation angle to take the shortest angular path from currentAngle,
     * preventing a 270° spin when crossing between 90° and 180° or 0° and 270°.
     */
    fun shortestRotationTarget(currentAngle: Float, desiredAngle: Float): Float {
        var delta = (desiredAngle - currentAngle) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return currentAngle + delta
    }

    /**
     * Wraps a gravity roll angle into (-45°, +45°] so the horizon level measures true tilt
     * relative to the nearest cardinal edge (portrait, landscape left, upside-down, landscape right).
     */
    fun normalizeQuadrantRoll(rawRollDegrees: Float): Float {
        var r = ((rawRollDegrees % 90f) + 90f) % 90f
        if (r > 45f) r -= 90f
        return r
    }

    /**
     * Returns true when the viewfinder aspect ratio should use landscape dimensions (W > H).
     */
    fun resolvePreviewAspectRatio(
        basePortraitRatio: Float,
        isLandscapeContainer: Boolean,
    ): Float {
        val safe = if (basePortraitRatio <= 0f) 3f / 4f else basePortraitRatio
        val isBasePortrait = safe < 1f
        return when {
            isLandscapeContainer && isBasePortrait -> 1f / safe
            !isLandscapeContainer && !isBasePortrait -> 1f / safe
            else -> safe
        }
    }

    /**
     * Wraps any angle in degrees into (-180°, +180°].
     */
    fun wrapSigned180(degrees: Float): Float {
        var r = ((degrees + 180f) % 360f + 360f) % 360f - 180f
        if (r <= -180f) r += 360f
        return r
    }

    /**
     * Computes horizon tilt in (-180°, +180°] relative to the current held device orientation.
     * Matches screen coordinates so rotating the horizon line by +tilt keeps it parallel to
     * the real-world horizon in portrait (0°), landscape left (90°), upside-down (180°),
     * and landscape right (270°).
     */
    fun relativeHorizonTilt(
        rawGravityDegrees: Float,
        deviceRotation: Int,
        displayRotation: Int,
    ): Float {
        val orientationOffset = relativeIconRotationDegrees(deviceRotation, displayRotation)
        return wrapSigned180(rawGravityDegrees - orientationOffset)
    }

    /**
     * Resolves the effective camera/UI rotation honoring the system auto-rotate lock
     * and an optional manual one-tap rotation override (Android floating Rotate button).
     */
    fun resolveEffectiveRotation(
        isAutoRotateEnabled: Boolean,
        sensorRotation: Int,
        displayRotation: Int,
        manualOverride: Int? = null,
    ): Int = when {
        isAutoRotateEnabled -> sensorRotation
        manualOverride != null -> manualOverride
        else -> displayRotation
    }

    /**
     * Returns true when the floating Rotation Suggestion button should appear:
     * system auto-rotate is locked, yet the user physically tilted the phone to a different orientation.
     */
    fun shouldShowRotationSuggestion(
        isAutoRotateEnabled: Boolean,
        sensorRotation: Int,
        effectiveRotation: Int,
    ): Boolean = !isAutoRotateEnabled && sensorRotation != effectiveRotation

    /**
     * Returns true when the given angle is within the level alignment tolerance.
     */
    fun isLevelWithin(rollDegrees: Float, toleranceDeg: Float = 1.2f): Boolean =
        abs(rollDegrees) < toleranceDeg
}
