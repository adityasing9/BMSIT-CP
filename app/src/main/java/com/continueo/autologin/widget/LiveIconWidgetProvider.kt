package com.continueo.autologin.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import com.continueo.autologin.MainActivity
import com.continueo.autologin.R
import com.continueo.autologin.models.AttendanceStatus
import com.continueo.autologin.notifications.NotificationPreferences
import com.continueo.autologin.notifications.NotificationScheduler
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.utils.AttendanceUiHelper

/**
 * 1x1 home-screen C1 app-icon widget rendering the active account's live
 * attendance percentage inside a color-coded Aurora progress ring.
 */
class LiveIconWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refreshAllWidgets(context)
        try {
            val activeAccount = CredentialManager(context).getActiveAccount()
            if (activeAccount != null) {
                val snapshot = AttendanceSnapshotStore(context).getSnapshot(activeAccount.id)
                val isStale = snapshot == null ||
                    (System.currentTimeMillis() - snapshot.updatedAtMillis) > 30 * 60_000L
                if (isStale) {
                    NotificationScheduler.enqueueImmediateAttendanceSync(context, userRequested = false)
                }
            }
        } catch (_: Exception) {
            // Non-critical background check
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_PINNED) {
            refreshAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_PINNED = "com.continueo.autologin.widget.ACTION_LIVE_ICON_PINNED"
        private const val REQUEST_OPEN_APP = 6001
        private const val REQUEST_WIDGET_PINNED = 6002
        private const val ICON_BITMAP_SIZE_PX = 256

        fun refreshAllWidgets(context: Context) {
            try {
                val appContext = context.applicationContext
                val appWidgetManager = AppWidgetManager.getInstance(appContext)
                val componentName = ComponentName(appContext, LiveIconWidgetProvider::class.java)
                val ids = appWidgetManager.getAppWidgetIds(componentName)
                if (ids.isNotEmpty()) {
                    updateWidgets(appContext, appWidgetManager, ids)
                }
            } catch (_: Exception) {
                // Non-critical if launcher hasn't hosted widgets
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return try {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
                val provider = ComponentName(context, LiveIconWidgetProvider::class.java)
                val previewExtras = Bundle().apply {
                    putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, buildRemoteViews(context))
                }
                val pinnedIntent = Intent(context, LiveIconWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_PINNED
                }
                val pinnedCallback = PendingIntent.getBroadcast(
                    context,
                    REQUEST_WIDGET_PINNED,
                    pinnedIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                appWidgetManager.requestPinAppWidget(provider, previewExtras, pinnedCallback) ||
                    appWidgetManager.requestPinAppWidget(provider, null, pinnedCallback)
            } catch (_: Exception) {
                try {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val provider = ComponentName(context, LiveIconWidgetProvider::class.java)
                    appWidgetManager.requestPinAppWidget(provider, null, null)
                } catch (_: Exception) {
                    false
                }
            }
        }

        internal fun resolveStatus(
            overallPercentage: Int?,
            thresholdPercent: Int
        ): AttendanceStatus {
            if (overallPercentage == null) return AttendanceStatus.SAFE
            val threshold = thresholdPercent.coerceIn(50, 95)
            val pct = overallPercentage.coerceIn(0, 100)
            return when {
                pct >= threshold -> AttendanceStatus.SAFE
                pct >= 75 -> AttendanceStatus.WARNING
                else -> AttendanceStatus.DANGER
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val views = buildRemoteViews(context)
            for (appWidgetId in appWidgetIds) {
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_live_icon)

            val activeAccount = try {
                CredentialManager(context).getActiveAccount()
            } catch (_: Exception) {
                null
            }
            val thresholdPercent = try {
                NotificationPreferences(context).thresholdPercent
            } catch (_: Exception) {
                NotificationPreferences.DEFAULT_THRESHOLD
            }
            val snapshot = activeAccount?.let {
                try {
                    AttendanceSnapshotStore(context).getSnapshot(it.id)
                } catch (_: Exception) {
                    null
                }
            }
            val overallPct = snapshot?.takeIf { it.hasData }?.let {
                AttendanceUiHelper.buildAlertSummary(it, thresholdPercent).overallPercentage
            }

            val iconBitmap = drawLiveIconBitmap(
                overallPercentage = overallPct,
                thresholdPercent = thresholdPercent,
                sizePx = ICON_BITMAP_SIZE_PX
            )
            views.setImageViewBitmap(R.id.widget_live_icon_image, iconBitmap)

            val contentDesc = if (overallPct != null) {
                "BMSIT CP: $overallPct% average attendance"
            } else {
                context.getString(R.string.widget_live_icon_cd)
            }
            views.setContentDescription(R.id.widget_live_icon_image, contentDesc)

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_OPEN_APP,
                openAppIntent,
                pendingFlags
            )
            views.setOnClickPendingIntent(R.id.widget_live_icon_root, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_live_icon_image, openAppPendingIntent)

            return views
        }

        private fun drawLiveIconBitmap(
            overallPercentage: Int?,
            thresholdPercent: Int,
            sizePx: Int = ICON_BITMAP_SIZE_PX
        ): Bitmap {
            val size = sizePx.coerceAtLeast(128).toFloat()
            val bitmap = Bitmap.createBitmap(size.toInt(), size.toInt(), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val pad = size * 0.02f
            val innerW = size - pad * 2f
            val rect = RectF(pad, pad, size - pad, size - pad)
            val cornerRadius = innerW * 0.245f

            drawSquircleBackdrop(canvas, rect, cornerRadius, size, pad, innerW)

            val (topColor, bottomColor) = statusGradientColors(overallPercentage, thresholdPercent)
            val ringInset = pad + innerW * 0.140f
            val ringRect = RectF(ringInset, ringInset, size - ringInset, size - ringInset)
            val ringStroke = innerW * 0.070f

            drawAttendanceRing(canvas, ringRect, ringStroke, overallPercentage, topColor, bottomColor)

            if (overallPercentage != null) {
                drawSyncedCenterText(canvas, overallPercentage.coerceIn(0, 100), size, innerW)
            } else {
                drawUnsyncedPortalMark(canvas, pad, innerW, ringRect.top, ringRect.bottom, topColor, bottomColor)
            }

            drawCornerSpark(canvas, pad, innerW, showHalo = overallPercentage == null || overallPercentage >= 10)
            return bitmap
        }

        private fun drawSquircleBackdrop(
            canvas: Canvas,
            rect: RectF,
            cornerRadius: Float,
            size: Float,
            pad: Float,
            innerW: Float
        ) {
            val squirclePath = Path().apply {
                addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(squirclePath)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left,
                    rect.top,
                    rect.right,
                    rect.bottom,
                    intArrayOf(
                        Color.parseColor("#090F1E"),
                        Color.parseColor("#14213D"),
                        Color.parseColor("#6D28D9")
                    ),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, bgPaint)

            val ribbonPath = Path().apply {
                moveTo(pad + innerW * 0.11f, pad + innerW * 0.35f)
                cubicTo(
                    pad + innerW * 0.33f, pad + innerW * 0.18f,
                    pad + innerW * 0.67f, pad + innerW * 0.67f,
                    pad + innerW * 0.91f, pad + innerW * 0.31f
                )
            }
            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = innerW * 0.092f
                color = Color.argb(26, 255, 255, 255)
            }
            canvas.drawPath(ribbonPath, ribbonPaint)
            canvas.restore()

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = size * 0.008f
                color = Color.argb(42, 255, 255, 255)
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, rimPaint)
        }

        private fun statusGradientColors(
            overallPercentage: Int?,
            thresholdPercent: Int
        ): Pair<Int, Int> {
            return when (resolveStatus(overallPercentage, thresholdPercent)) {
                AttendanceStatus.SAFE -> Color.parseColor("#38EF7D") to Color.parseColor("#10B981")
                AttendanceStatus.WARNING -> Color.parseColor("#FBBF24") to Color.parseColor("#D97706")
                AttendanceStatus.DANGER -> Color.parseColor("#F87171") to Color.parseColor("#DC2626")
            }
        }

        private fun drawAttendanceRing(
            canvas: Canvas,
            ringRect: RectF,
            strokeWidth: Float,
            overallPercentage: Int?,
            topColor: Int,
            bottomColor: Int
        ) {
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                this.strokeWidth = strokeWidth
                color = Color.argb(46, 255, 255, 255)
            }
            canvas.drawArc(ringRect, 0f, 360f, false, trackPaint)

            val sweepAngle = if (overallPercentage != null) {
                (overallPercentage.coerceIn(0, 100) * 360f) / 100f
            } else {
                300f
            }
            if (sweepAngle <= 0f) return

            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                this.strokeWidth = strokeWidth
                shader = LinearGradient(
                    0f,
                    ringRect.top,
                    0f,
                    ringRect.bottom,
                    topColor,
                    bottomColor,
                    Shader.TileMode.CLAMP
                )
            }
            val startAngle = if (overallPercentage != null) -90f else -15f
            canvas.drawArc(ringRect, startAngle, sweepAngle, false, arcPaint)
        }

        private fun drawSyncedCenterText(
            canvas: Canvas,
            percentage: Int,
            size: Float,
            innerW: Float
        ) {
            val label = "$percentage%"
            val boldFace = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

            val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = boldFace
                textSize = if (label.length >= 4) innerW * 0.215f else innerW * 0.255f
                setShadowLayer(size * 0.016f, 0f, size * 0.008f, Color.argb(115, 0, 0, 0))
            }
            val avgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 226, 232, 240)
                textAlign = Paint.Align.CENTER
                typeface = boldFace
                textSize = innerW * 0.088f
                letterSpacing = 0.08f
            }

            val pctCapHeight = -pctPaint.fontMetrics.ascent * 0.72f
            val avgCapHeight = -avgPaint.fontMetrics.ascent * 0.72f
            val gap = innerW * 0.036f
            val totalHeight = pctCapHeight + gap + avgCapHeight
            val centerY = size * 0.515f
            val pctBaseline = centerY - totalHeight / 2f + pctCapHeight
            val avgBaseline = pctBaseline + gap + avgCapHeight

            canvas.drawText(label, size / 2f, pctBaseline, pctPaint)
            canvas.drawText("AVG", size / 2f, avgBaseline, avgPaint)
        }

        private fun drawUnsyncedPortalMark(
            canvas: Canvas,
            pad: Float,
            innerW: Float,
            ringTop: Float,
            ringBottom: Float,
            topColor: Int,
            bottomColor: Int
        ) {
            val ox = { f: Float -> pad + innerW * f }
            val oy = { f: Float -> pad + innerW * f }

            val archPath = Path().apply {
                moveTo(ox(0.326f), oy(0.681f))
                lineTo(ox(0.326f), oy(0.424f))
                cubicTo(
                    ox(0.326f), oy(0.292f),
                    ox(0.674f), oy(0.292f),
                    ox(0.674f), oy(0.424f)
                )
                lineTo(ox(0.674f), oy(0.681f))
            }
            val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = innerW * 0.072f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = Color.argb(245, 255, 255, 255)
            }
            canvas.drawPath(archPath, archPaint)

            val keyholePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f,
                    ringTop,
                    0f,
                    ringBottom,
                    topColor,
                    bottomColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(ox(0.50f), oy(0.486f), innerW * 0.076f, keyholePaint)

            val stemPath = Path().apply {
                moveTo(ox(0.458f), oy(0.535f))
                lineTo(ox(0.542f), oy(0.535f))
                lineTo(ox(0.561f), oy(0.674f))
                lineTo(ox(0.439f), oy(0.674f))
                close()
            }
            canvas.drawPath(stemPath, keyholePaint)
        }

        private fun drawCornerSpark(
            canvas: Canvas,
            pad: Float,
            innerW: Float,
            showHalo: Boolean
        ) {
            val ox = { f: Float -> pad + innerW * f }
            val oy = { f: Float -> pad + innerW * f }

            if (showHalo) {
                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.parseColor("#0E162B")
                }
                canvas.drawCircle(ox(0.772f), oy(0.238f), innerW * 0.125f, haloPaint)
            }

            val boltPath = Path().apply {
                moveTo(ox(0.785f), oy(0.125f))
                lineTo(ox(0.692f), oy(0.253f))
                lineTo(ox(0.757f), oy(0.253f))
                lineTo(ox(0.729f), oy(0.358f))
                lineTo(ox(0.844f), oy(0.217f))
                lineTo(ox(0.775f), oy(0.217f))
                close()
            }
            val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            canvas.drawPath(boltPath, boltPaint)
        }
    }
}
