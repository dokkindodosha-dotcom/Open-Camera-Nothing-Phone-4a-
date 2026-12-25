package com.example.camera.model

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

data class ZoomDialTick(
    val zoomRatio: Float,
    val isMajor: Boolean,
    val label: String? = null,
)

object ZoomSmoother {
    private const val BASE_FOCAL_LENGTH_MM = 24f

    /**
     * Interpolates zoom logarithmically so perceptual speed stays constant
     * across ultra-wide (0.6x), main (1x), periscope (3.5x), and digital ultra zoom (70x).
     */
    fun stepLogZoom(
        current: Float,
        target: Float,
        alpha: Float,
        minZoom: Float,
        maxZoom: Float,
    ): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        val safeCurrent = current.coerceIn(safeMin, safeMax)
        val safeTarget = target.coerceIn(safeMin, safeMax)

        val lnCurrent = ln(safeCurrent)
        val lnTarget = ln(safeTarget)
        val diff = lnTarget - lnCurrent
        if (abs(diff) < 0.002f) {
            return safeTarget
        }

        val clampedAlpha = alpha.coerceIn(0.05f, 1.0f)
        val nextLn = lnCurrent + diff * clampedAlpha
        return exp(nextLn).coerceIn(safeMin, safeMax)
    }

    /**
     * Detects if a zoom step crossed one of the optical lens presets
     * so we can emit a crisp haptic detent.
     */
    fun crossedLensStop(
        previous: Float,
        current: Float,
        stops: List<Float>,
    ): Float? {
        if (abs(current - previous) < 0.001f) return null
        val low = minOf(previous, current)
        val high = maxOf(previous, current)
        return stops.firstOrNull { stop ->
            stop > low && stop <= high && abs(stop - previous) > 0.03f
        }
    }

    /**
     * Applies horizontal drag on the semi-circular zoom dial in logarithmic space.
     * Dragging left (negative deltaPx) rotates the wheel clockwise and zooms IN,
     * matching iPhone Camera ergonomics.
     */
    fun applyDialDrag(
        currentZoom: Float,
        dragDeltaPx: Float,
        pixelsPerDoubling: Float,
        minZoom: Float,
        maxZoom: Float,
    ): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        val safeCurrent = currentZoom.coerceIn(safeMin, safeMax)
        if (!dragDeltaPx.isFinite() || pixelsPerDoubling <= 0f) return safeCurrent

        val lnPerPx = ln(2f) / pixelsPerDoubling
        val nextLn = ln(safeCurrent) - (dragDeltaPx * lnPerPx)
        return exp(nextLn).coerceIn(safeMin, safeMax)
    }

    /**
     * Computes angular offset (in degrees) of [tickZoom] relative to [centerZoom].
     * Negative angles sit to the left (wider), positive angles sit to the right (telephoto).
     */
    fun dialAngleDegrees(
        tickZoom: Float,
        centerZoom: Float,
        degreesPerLnUnit: Float = 42f,
    ): Float {
        val safeTick = tickZoom.coerceAtLeast(0.1f)
        val safeCenter = centerZoom.coerceAtLeast(0.1f)
        return (ln(safeTick) - ln(safeCenter)) * degreesPerLnUnit
    }

    /**
     * Converts zoom multiplier to 35mm equivalent focal length based on a 24mm main sensor.
     */
    fun equivalentFocalLengthMm(zoomRatio: Float): Int =
        (zoomRatio.coerceAtLeast(0.1f) * BASE_FOCAL_LENGTH_MM).roundToInt()

    /**
     * Builds evenly spaced logarithmic tick marks with major labeled stops at optical lenses
     * and clean milestone magnifications.
     */
    fun buildDialTicks(
        minZoom: Float,
        maxZoom: Float,
        opticalStops: List<LensStop>,
    ): List<ZoomDialTick> {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        if (safeMax <= safeMin) {
            return listOf(ZoomDialTick(safeMin, isMajor = true, label = formatDialZoom(safeMin)))
        }

        val majorTargets = linkedSetOf<Float>()
        majorTargets.add(safeMin)
        opticalStops.forEach { stop ->
            if (stop.zoomRatio in safeMin..safeMax) majorTargets.add(stop.zoomRatio)
        }
        listOf(1f, 2f, 3.5f, 5f, 7f, 10f, 15f, 20f, 30f, 50f, 70f).forEach { milestone ->
            if (milestone in safeMin..safeMax) majorTargets.add(milestone)
        }
        majorTargets.add(safeMax)

        // Deduplicate stops that are virtually identical in log space
        val sortedMajors = majorTargets.sorted().fold(mutableListOf<Float>()) { acc, value ->
            val last = acc.lastOrNull()
            if (last == null || abs(ln(value) - ln(last)) >= 0.08f) {
                acc.add(value)
            }
            acc
        }

        val ticks = mutableListOf<ZoomDialTick>()
        for (i in sortedMajors.indices) {
            val current = sortedMajors[i]
            ticks.add(
                ZoomDialTick(
                    zoomRatio = current,
                    isMajor = true,
                    label = opticalStops.firstOrNull { abs(it.zoomRatio - current) < 0.04f }?.displayLabel
                        ?: formatDialZoom(current),
                )
            )
            if (i < sortedMajors.lastIndex) {
                val next = sortedMajors[i + 1]
                val logSpan = ln(next) - ln(current)
                val subdivisions = (logSpan / 0.14f).roundToInt().coerceIn(2, 6)
                for (step in 1 until subdivisions) {
                    val ratio = step.toFloat() / subdivisions.toFloat()
                    val minorZoom = exp(ln(current) + logSpan * ratio)
                    ticks.add(ZoomDialTick(zoomRatio = minorZoom, isMajor = false, label = null))
                }
            }
        }
        return ticks
    }

    fun formatDialZoom(zoomRatio: Float): String {
        val rounded = if (zoomRatio >= 10f) {
            zoomRatio.roundToInt().toString()
        } else if (abs(zoomRatio - zoomRatio.roundToInt()) < 0.05f) {
            zoomRatio.roundToInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", zoomRatio)
        }
        return "${rounded}x"
    }
}
