package com.continueo.autologin.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import java.lang.reflect.Method
import java.util.WeakHashMap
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
    val modeHz: Int,
    val maxSupportedHz: Int,
    val supportedHz: List<Int>
)

enum class RefreshRateMismatchKind {
    NONE,
    LOCKED_HIGHER,
    CAPPED_LOWER
}

private data class AppliedWindowState(
    val preferredModeId: Int,
    val preferredRefreshRate: Float,
    val targetHz: Int?,
    val appliedWhileAttached: Boolean
)

private data class RateOption(
    val modeId: Int,
    val rate: Float,
    val isDirectMode: Boolean
)

object DisplayRefreshRateHelper {

    private const val HZ_TOLERANCE = 3.5f
    private const val API_VANILLA_ICE_CREAM = 35
    private val windowStates = WeakHashMap<Window, AppliedWindowState>()

    private val boostOnTouchMethod: Method? by lazy {
        try {
            Window::class.java.getMethod("setFrameRateBoostOnTouchEnabled", Boolean::class.javaPrimitiveType)
        } catch (_: Throwable) {
            null
        }
    }

    private val powerSavingsBalancedMethod: Method? by lazy {
        try {
            Window::class.java.getMethod("setFrameRatePowerSavingsBalanced", Boolean::class.javaPrimitiveType)
        } catch (_: Throwable) {
            null
        }
    }

    private val setRequestedFrameRateMethod: Method? by lazy {
        try {
            View::class.java.getMethod("setRequestedFrameRate", Float::class.javaPrimitiveType)
        } catch (_: Throwable) {
            null
        }
    }

    private val requestedFrameRateCategoryHigh: Float? by lazy {
        try {
            View::class.java.getField("REQUESTED_FRAME_RATE_CATEGORY_HIGH").getFloat(null)
        } catch (_: Throwable) {
            null
        }
    }

    fun unwrapActivity(context: Context): Activity? {
        var current: Context? = context
        repeat(8) {
            when (current) {
                is Activity -> return current as Activity
                is ContextWrapper -> current = (current as ContextWrapper).baseContext
                else -> return null
            }
        }
        return null
    }

    fun evaluateMismatch(
        activeHz: Int,
        desiredEffectiveHz: Int,
        maxSupportedHz: Int,
        unsupportedMode: Boolean
    ): RefreshRateMismatchKind {
        if (unsupportedMode || desiredEffectiveHz <= 0) return RefreshRateMismatchKind.NONE
        if (activeHz > desiredEffectiveHz + 3) return RefreshRateMismatchKind.LOCKED_HIGHER
        if (maxSupportedHz >= desiredEffectiveHz - 3 && activeHz < desiredEffectiveHz - 3) {
            return RefreshRateMismatchKind.CAPPED_LOWER
        }
        return RefreshRateMismatchKind.NONE
    }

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
        targetHz: Int? = null,
        preferSeamlessOnly: Boolean = false
    ): RefreshRateSelection? {
        if (candidates.isEmpty()) return null
        val sameResolution = candidates.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }
        val pool = sameResolution.ifEmpty { candidates }

        if (targetHz == null) {
            val bestMode = pool.maxByOrNull { it.peakRefreshRate } ?: return null
            val peakRate = bestMode.peakRefreshRate
            val useSeamlessRateOnly = preferSeamlessOnly || peakRate > bestMode.refreshRate + 0.5f
            return RefreshRateSelection(
                preferredModeId = if (useSeamlessRateOnly) 0 else bestMode.modeId,
                preferredRefreshRate = peakRate
            )
        }

        val options = pool.flatMap { mode ->
            buildList {
                add(RateOption(modeId = mode.modeId, rate = mode.refreshRate, isDirectMode = true))
                mode.alternativeRefreshRates.forEach { alt ->
                    add(RateOption(modeId = mode.modeId, rate = alt, isDirectMode = false))
                }
            }
        }.filter { it.rate > 0f }

        if (options.isEmpty()) return null

        val targetFloat = targetHz.toFloat()
        val exactMatches = options.filter { abs(it.rate - targetFloat) <= HZ_TOLERANCE }
        val chosen = if (exactMatches.isNotEmpty()) {
            exactMatches
                .sortedWith(
                    compareByDescending<RateOption> { it.isDirectMode }
                        .thenBy { abs(it.rate - targetFloat) }
                )
                .first()
        } else {
            options.filter { it.rate <= targetFloat + HZ_TOLERANCE }
                .maxWithOrNull(compareBy<RateOption> { it.rate }.thenBy { it.isDirectMode })
                ?: options.minByOrNull { abs(it.rate - targetFloat) }!!
        }

        val modeId = if (!preferSeamlessOnly && chosen.isDirectMode) chosen.modeId else 0
        return RefreshRateSelection(
            preferredModeId = modeId,
            preferredRefreshRate = chosen.rate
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
        applyRefreshRate(activity, targetHz = null)
    }

    @Suppress("DEPRECATION")
    fun applyRefreshRate(
        activity: Activity,
        targetHz: Int? = null,
        preferSeamlessOnly: Boolean = false,
        forceReapply: Boolean = false
    ) {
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
                targetHz = targetHz,
                preferSeamlessOnly = preferSeamlessOnly
            ) ?: return

            val decor = window.decorView
            val isAttached = decor.isAttachedToWindow
            val desiredState = AppliedWindowState(
                preferredModeId = selection.preferredModeId,
                preferredRefreshRate = selection.preferredRefreshRate,
                targetHz = targetHz,
                appliedWhileAttached = isAttached
            )
            val previousState = synchronized(windowStates) { windowStates[window] }
            val params = window.attributes
            val paramsChanged = forceReapply ||
                params.preferredDisplayModeId != selection.preferredModeId ||
                abs(params.preferredRefreshRate - selection.preferredRefreshRate) > 0.1f ||
                (isAttached && previousState?.appliedWhileAttached != true) ||
                previousState != desiredState

            if (paramsChanged) {
                params.preferredDisplayModeId = selection.preferredModeId
                params.preferredRefreshRate = selection.preferredRefreshRate
                window.attributes = params

                if (isAttached) {
                    try {
                        activity.windowManager?.updateViewLayout(decor, params)
                    } catch (_: Exception) {
                        // Safe fallback if window token state changed concurrently
                    }
                    decor.postInvalidateOnAnimation()
                }
                synchronized(windowStates) {
                    windowStates[window] = desiredState
                }
            }

            applyAndroid15FrameRateHints(
                window = window,
                decor = decor,
                targetHz = targetHz,
                selectedRate = selection.preferredRefreshRate
            )
        } catch (_: Exception) {
            // Keep resilient across OEM display implementations
        }
    }

    private fun applyAndroid15FrameRateHints(
        window: Window,
        decor: View,
        targetHz: Int?,
        selectedRate: Float
    ) {
        if (Build.VERSION.SDK_INT < API_VANILLA_ICE_CREAM) return
        val allowHighRate = targetHz == null || targetHz >= 120
        try {
            // Disable touch-boost when explicitly locking <= 90 Hz so tapping doesn't spike back to 120 Hz
            boostOnTouchMethod?.invoke(window, allowHighRate)
        } catch (_: Throwable) {}
        try {
            powerSavingsBalancedMethod?.invoke(window, !allowHighRate)
        } catch (_: Throwable) {}

        val requestedViewRate = if (targetHz == null) {
            requestedFrameRateCategoryHigh ?: selectedRate
        } else {
            selectedRate
        }
        val contentRoot = decor.findViewById<View>(android.R.id.content)
        applyRequestedFrameRateRecursive(decor, requestedViewRate, maxDepth = 3)
        if (contentRoot != null && contentRoot !== decor) {
            applyRequestedFrameRateRecursive(contentRoot, requestedViewRate, maxDepth = 3)
        }
    }

    private fun applyRequestedFrameRateRecursive(view: View, frameRate: Float, maxDepth: Int) {
        val setter = setRequestedFrameRateMethod ?: return
        try {
            setter.invoke(view, frameRate)
        } catch (_: Throwable) {}
        if (maxDepth <= 0 || view !is ViewGroup) return
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i) ?: continue
            applyRequestedFrameRateRecursive(child, frameRate, maxDepth - 1)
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
            val modeHz = currentMode.refreshRate.roundToInt()
            val liveHz = if (display.refreshRate > 1f) {
                display.refreshRate.roundToInt()
            } else {
                modeHz
            }
            val maxSupported = (supportedHz.maxOrNull() ?: maxOf(liveHz, modeHz))
                .coerceAtLeast(maxOf(liveHz, modeHz))
            DisplayRefreshInfo(
                activeHz = liveHz,
                modeHz = modeHz,
                maxSupportedHz = maxSupported,
                supportedHz = supportedHz.ifEmpty { listOf(liveHz) }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun registerDisplayListener(context: Context, onChanged: () -> Unit): () -> Unit {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return {}
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {}
            override fun onDisplayRemoved(displayId: Int) {}
            override fun onDisplayChanged(displayId: Int) {
                onChanged()
            }
        }
        return try {
            dm.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
            val unregister: () -> Unit = {
                try {
                    dm.unregisterDisplayListener(listener)
                } catch (_: Exception) {}
            }
            unregister
        } catch (_: Exception) {
            {}
        }
    }

    fun openAndroidDisplaySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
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
