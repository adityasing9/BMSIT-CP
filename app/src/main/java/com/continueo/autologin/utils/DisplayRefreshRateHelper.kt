package com.continueo.autologin.utils

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.WindowManager

data class RefreshRateCandidate(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float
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
        return pool.maxByOrNull { it.refreshRate }?.modeId
    }

    @Suppress("DEPRECATION")
    fun applyMaxRefreshRate(activity: Activity) {
        try {
            val window = activity.window ?: return
            window.setFlags(
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            )

            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                activity.windowManager?.defaultDisplay
            }
            display ?: return

            val currentMode = display.mode ?: return
            val candidates = display.supportedModes.map { mode ->
                RefreshRateCandidate(
                    modeId = mode.modeId,
                    physicalWidth = mode.physicalWidth,
                    physicalHeight = mode.physicalHeight,
                    refreshRate = mode.refreshRate
                )
            }
            val bestModeId = pickHighestModeId(
                candidates = candidates,
                currentWidth = currentMode.physicalWidth,
                currentHeight = currentMode.physicalHeight
            ) ?: return
            val bestRate = candidates.firstOrNull { it.modeId == bestModeId }?.refreshRate ?: return

            val params = window.attributes
            if (params.preferredDisplayModeId != bestModeId || params.preferredRefreshRate != bestRate) {
                params.preferredDisplayModeId = bestModeId
                params.preferredRefreshRate = bestRate
                window.attributes = params
            }
        } catch (_: Exception) {
            // Keep resilient across OEM display implementations
        }
    }
}
