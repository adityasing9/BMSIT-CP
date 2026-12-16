package com.continueo.autologin.utils

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.roundToInt

data class RefreshRateCandidate(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float,
    val alternativeRefreshRates: List<Float> = emptyList()
) {
    val peakRefreshRate: Float
        get() = maxOf(refreshRate, alternativeRefreshRates.maxOrNull() ?: 0f)
}

data class RefreshRateSelection(
    val preferredModeId: Int,
    val preferredRefreshRate: Float
)

data class DisplayRefreshInfo(
    val activeHz: Int,
    val maxSupportedHz: Int,
    val supportedHz: List<Int>
)

object DisplayRefreshRateHelper {

    fun pickHighestModeId(
        candidates: List<RefreshRateCandidate>,
        currentWidth: Int,
        currentHeight: Int
    ): Int? {
        if (candidates.isEmpty()) return null
        val sameResolution = candidates.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }
        val pool = sameResolution.ifEmpty { candidates }
        return pool.maxByOrNull { it.peakRefreshRate }?.modeId
    }

    fun selectRefreshRate(
        candidates: List<RefreshRateCandidate>,
        currentWidth: Int,
        currentHeight: Int,
        capAt60Hz: Boolean = false
    ): RefreshRateSelection? {
        if (candidates.isEmpty()) return null
        val sameResolution = candidates.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }
        val pool = sameResolution.ifEmpty { candidates }

        if (capAt60Hz) {
            val mode60 = pool.filter { it.refreshRate <= 62f }
                .minByOrNull { abs(it.refreshRate - 60f) }
                ?: pool.minByOrNull { it.refreshRate }
                ?: return null
            return RefreshRateSelection(
                preferredModeId = mode60.modeId,
                preferredRefreshRate = mode60.refreshRate
            )
        }

        val bestMode = pool.maxByOrNull { it.peakRefreshRate } ?: return null
        val peakRate = bestMode.peakRefreshRate
        // If 144Hz/120Hz is only exposed inside alternativeRefreshRates (seamless VRR on API 31+),
        // let SurfaceFlinger select the higher alternative step via preferredRefreshRate.
        val useSeamlessRateOnly = peakRate > bestMode.refreshRate + 0.5f
        return RefreshRateSelection(
            preferredModeId = if (useSeamlessRateOnly) 0 else bestMode.modeId,
            preferredRefreshRate = peakRate
        )
    }

    fun collectSupportedHz(
        candidates: List<RefreshRateCandidate>,
        currentWidth: Int,
        currentHeight: Int
    ): List<Int> {
        if (candidates.isEmpty()) return emptyList()
        val sameResolution = candidates.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }
        val pool = sameResolution.ifEmpty { candidates }
        return pool.flatMap { candidate ->
            buildList {
                add(candidate.refreshRate)
                addAll(candidate.alternativeRefreshRates)
            }
        }
            .filter { it > 0f }
            .map { it.roundToInt() }
            .distinct()
            .sorted()
    }

    fun applyMaxRefreshRate(activity: Activity) {
        applyRefreshRate(activity, capAt60Hz = false)
    }

    @Suppress("DEPRECATION")
    fun applyRefreshRate(activity: Activity, capAt60Hz: Boolean = false) {
        try {
            val window = activity.window ?: return
            window.setFlags(
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            )

            val display = resolveDisplay(activity) ?: return
            val currentMode = display.mode ?: return
            val candidates = extractCandidates(display)
            val selection = selectRefreshRate(
                candidates = candidates,
                currentWidth = currentMode.physicalWidth,
                currentHeight = currentMode.physicalHeight,
                capAt60Hz = capAt60Hz
            ) ?: return

            val params = window.attributes
            if (params.preferredDisplayModeId != selection.preferredModeId ||
                params.preferredRefreshRate != selection.preferredRefreshRate
            ) {
                params.preferredDisplayModeId = selection.preferredModeId
                params.preferredRefreshRate = selection.preferredRefreshRate
                window.attributes = params
            }
        } catch (_: Exception) {
            // Keep resilient across OEM display implementations
        }
    }

    @Suppress("DEPRECATION")
    fun getRefreshRateInfo(activity: Activity): DisplayRefreshInfo? {
        return try {
            val display = resolveDisplay(activity) ?: return null
            val currentMode = display.mode ?: return null
            val candidates = extractCandidates(display)
            val supportedHz = collectSupportedHz(
                candidates = candidates,
                currentWidth = currentMode.physicalWidth,
                currentHeight = currentMode.physicalHeight
            )
            val activeHz = display.refreshRate.roundToInt().coerceAtLeast(currentMode.refreshRate.roundToInt())
            val maxSupported = (supportedHz.maxOrNull() ?: activeHz).coerceAtLeast(activeHz)
            DisplayRefreshInfo(
                activeHz = activeHz,
                maxSupportedHz = maxSupported,
                supportedHz = supportedHz.ifEmpty { listOf(activeHz) }
            )
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveDisplay(activity: Activity): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            activity.windowManager?.defaultDisplay
        }
    }

    private fun extractCandidates(display: Display): List<RefreshRateCandidate> {
        return display.supportedModes.map { mode ->
            val altRates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                mode.alternativeRefreshRates.toList()
            } else {
                emptyList()
            }
            RefreshRateCandidate(
                modeId = mode.modeId,
                physicalWidth = mode.physicalWidth,
                physicalHeight = mode.physicalHeight,
                refreshRate = mode.refreshRate,
                alternativeRefreshRates = altRates
            )
        }
    }
}
