package com.continueo.autologin.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.continueo.autologin.MainActivity
import com.continueo.autologin.R
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.models.ScheduleDay
import com.continueo.autologin.models.ScheduleTimelineHelper
import com.continueo.autologin.models.SectionSchedule
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.security.ScheduleStore
import com.continueo.autologin.ui.theme.ThemeManager
import com.continueo.autologin.utils.AttendanceUiHelper
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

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
        when (intent.action) {
            ACTION_SWITCH_ACCOUNT -> cycleToNextAccount(context)
            ACTION_REFRESH_SCHEDULE -> refreshAllWidgets(context)
        }
    }

    private fun cycleToNextAccount(context: Context) {
        try {
            val credentialManager = CredentialManager(context)
            val accounts = credentialManager.getAllAccounts()
            if (accounts.size > 1) {
                val activeId = credentialManager.getActiveAccountId()
                val currentIdx = accounts.indexOfFirst { it.id == activeId }
                val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % accounts.size else 0
                credentialManager.setActiveAccountId(accounts[nextIdx].id)
            }
        } catch (_: Exception) {
            // Keep widget resilient even if keystore is temporarily locked
        }
        AttendanceWidgetProvider.refreshAllWidgets(context)
        LiveIconWidgetProvider.refreshAllWidgets(context)
        refreshAllWidgets(context)
    }

    companion object {
        const val ACTION_SWITCH_ACCOUNT = "com.continueo.autologin.widget.ACTION_SCHEDULE_SWITCH_ACCOUNT"
        const val ACTION_REFRESH_SCHEDULE = "com.continueo.autologin.widget.ACTION_SCHEDULE_REFRESH"
        const val ACTION_WIDGET_SCHEDULE = "com.continueo.autologin.widget.ACTION_WIDGET_SCHEDULE"

        private const val REQUEST_OPEN_SCHEDULE = 5001
        private const val REQUEST_SWITCH_ACCOUNT = 5002
        private const val REQUEST_REFRESH_SCHEDULE = 5003

        private val ROW_IDS = intArrayOf(
            R.id.widget_sched_row_0,
            R.id.widget_sched_row_1,
            R.id.widget_sched_row_2,
            R.id.widget_sched_row_3,
            R.id.widget_sched_row_4
        )
        private val ROW_TIME_IDS = intArrayOf(
            R.id.widget_sched_row_0_time,
            R.id.widget_sched_row_1_time,
            R.id.widget_sched_row_2_time,
            R.id.widget_sched_row_3_time,
            R.id.widget_sched_row_4_time
        )
        private val ROW_TITLE_IDS = intArrayOf(
            R.id.widget_sched_row_0_title,
            R.id.widget_sched_row_1_title,
            R.id.widget_sched_row_2_title,
            R.id.widget_sched_row_3_title,
            R.id.widget_sched_row_4_title
        )
        private val ROW_PCT_IDS = intArrayOf(
            R.id.widget_sched_row_0_pct,
            R.id.widget_sched_row_1_pct,
            R.id.widget_sched_row_2_pct,
            R.id.widget_sched_row_3_pct,
            R.id.widget_sched_row_4_pct
        )

        fun refreshAllWidgets(context: Context) {
            try {
                val appContext = context.applicationContext
                val appWidgetManager = AppWidgetManager.getInstance(appContext)
                val componentName = ComponentName(appContext, ScheduleWidgetProvider::class.java)
                val ids = appWidgetManager.getAppWidgetIds(componentName)
                if (ids.isNotEmpty()) {
                    updateWidgets(appContext, appWidgetManager, ids)
                }
            } catch (_: Exception) {
                // Non-critical if launcher hasn't hosted schedule widgets
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return try {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
                val provider = ComponentName(context, ScheduleWidgetProvider::class.java)
                appWidgetManager.requestPinAppWidget(provider, null, null)
            } catch (_: Exception) {
                false
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            for (appWidgetId in appWidgetIds) {
                val options = try {
                    appWidgetManager.getAppWidgetOptions(appWidgetId)
                } catch (_: Exception) {
                    null
                }
                val views = buildRemoteViews(context, options)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(context: Context, options: Bundle? = null): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)

            val accountState = try {
                val credentialManager = CredentialManager(context)
                Pair(credentialManager.getAllAccounts(), credentialManager.getActiveAccount())
            } catch (_: Exception) {
                Pair(emptyList(), null)
            }

            val accounts = accountState.first
            val activeAccount = accountState.second
            val schedule: SectionSchedule = activeAccount?.let {
                ScheduleStore(context).getSchedule(it.id)
            } ?: SectionSchedule()
            val snapshot: AttendanceSnapshot? = activeAccount?.let {
                AttendanceSnapshotStore(context).getSnapshot(it.id)
            }

            val now = Calendar.getInstance()
            val today = ScheduleDay.fromCalendarDay(now.get(Calendar.DAY_OF_WEEK))
            val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val timeline = ScheduleTimelineHelper.resolveTimeline(schedule, today, nowMinutes)

            val safeAccountName = AttendanceUiHelper.formatSafeAccountName(activeAccount, accounts)
            val accountSubtitle = if (schedule.sectionLabel.isNotBlank()) {
                "$safeAccountName • ${schedule.sectionLabel}"
            } else {
                safeAccountName
            }

            views.setTextViewText(
                R.id.widget_schedule_title,
                if (schedule.hasClasses) {
                    "${timeline.displayDay.fullLabel} Schedule"
                } else {
                    context.getString(R.string.schedule_widget_title)
                }
            )
            views.setTextViewText(R.id.widget_schedule_account, accountSubtitle)
            views.setViewVisibility(
                R.id.widget_schedule_btn_switch,
                if (accounts.size > 1) View.VISIBLE else View.GONE
            )

            if (!schedule.hasClasses) {
                views.setViewVisibility(R.id.widget_schedule_empty, View.VISIBLE)
                views.setViewVisibility(R.id.widget_schedule_content, View.GONE)
                views.setTextViewText(
                    R.id.widget_schedule_empty_text,
                    if (activeAccount == null) {
                        "Set up your account first, then add your weekly timetable or import your section JSON."
                    } else {
                        context.getString(R.string.schedule_widget_empty)
                    }
                )
            } else {
                views.setViewVisibility(R.id.widget_schedule_empty, View.GONE)
                views.setViewVisibility(R.id.widget_schedule_content, View.VISIBLE)

                val heroEntry = timeline.currentClass ?: timeline.nextClass
                views.setTextViewText(R.id.widget_schedule_hero_badge, timeline.statusBadge)
                views.setTextViewText(R.id.widget_schedule_hero_status, timeline.statusDetail)

                if (heroEntry != null) {
                    views.setTextViewText(R.id.widget_schedule_hero_class, heroEntry.displayHeadline)
                    val meta = buildString {
                        append(heroEntry.formattedTimeRange)
                        if (heroEntry.room.isNotBlank()) {
                            append(" • ")
                            append(heroEntry.room.trim())
                        }
                        if (heroEntry.faculty.isNotBlank()) {
                            append(" • ")
                            append(heroEntry.faculty.trim())
                        }
                    }
                    views.setTextViewText(R.id.widget_schedule_hero_meta, meta)
                    views.setViewVisibility(R.id.widget_schedule_hero_meta, View.VISIBLE)

                    val heroAtt = ScheduleTimelineHelper.attendanceForClass(heroEntry, snapshot)
                    if (heroAtt != null) {
                        views.setViewVisibility(R.id.widget_schedule_hero_pct, View.VISIBLE)
                        views.setTextViewText(R.id.widget_schedule_hero_pct, "${heroAtt.clampedPercentage}%")
                        views.setTextColor(
                            R.id.widget_schedule_hero_pct,
                            ContextCompat.getColor(context, AttendanceUiHelper.statusColorRes(heroAtt.status))
                        )
                    } else {
                        views.setViewVisibility(R.id.widget_schedule_hero_pct, View.GONE)
                    }
                } else {
                    views.setTextViewText(R.id.widget_schedule_hero_class, "All classes completed")
                    views.setTextViewText(R.id.widget_schedule_hero_meta, "Enjoy the rest of your day")
                    views.setViewVisibility(R.id.widget_schedule_hero_pct, View.GONE)
                }

                val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
                val maxRows = if (minHeightDp in 1..155) 3 else ROW_IDS.size

                val rowsToDisplay = if (!timeline.isPreviewNextDay && timeline.statusBadge != "DONE TODAY") {
                    val remaining = timeline.dayEntries.filter { it.endMinutes > nowMinutes }
                    remaining.ifEmpty { timeline.dayEntries }
                } else {
                    timeline.dayEntries
                }

                val visibleCount = rowsToDisplay.size.coerceAtMost(maxRows)
                for (i in ROW_IDS.indices) {
                    if (i >= visibleCount) {
                        views.setViewVisibility(ROW_IDS[i], View.GONE)
                        continue
                    }
                    val item = rowsToDisplay[i]
                    views.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                    views.setTextViewText(
                        ROW_TIME_IDS[i],
                        ScheduleTimelineHelper.formatCompactTime12h(item.startMinutes)
                    )
                    val title = if (item.room.isNotBlank()) {
                        "${item.compactLabel} • ${item.room.trim()}"
                    } else {
                        item.compactLabel
                    }
                    views.setTextViewText(ROW_TITLE_IDS[i], title)

                    val rowAtt = ScheduleTimelineHelper.attendanceForClass(item, snapshot)
                    if (rowAtt != null) {
                        views.setViewVisibility(ROW_PCT_IDS[i], View.VISIBLE)
                        views.setTextViewText(ROW_PCT_IDS[i], "${rowAtt.clampedPercentage}%")
                        views.setTextColor(
                            ROW_PCT_IDS[i],
                            ContextCompat.getColor(context, AttendanceUiHelper.statusColorRes(rowAtt.status))
                        )
                    } else {
                        views.setViewVisibility(ROW_PCT_IDS[i], View.GONE)
                    }
                }

                when {
                    rowsToDisplay.size > maxRows -> {
                        views.setViewVisibility(R.id.widget_schedule_footer, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_schedule_footer,
                            "+${rowsToDisplay.size - maxRows} more classes • Tap Edit to view all"
                        )
                    }
                    rowsToDisplay.size < timeline.dayEntries.size -> {
                        views.setViewVisibility(R.id.widget_schedule_footer, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_schedule_footer,
                            "Showing upcoming • ${timeline.dayEntries.size} classes today"
                        )
                    }
                    else -> {
                        views.setViewVisibility(R.id.widget_schedule_footer, View.GONE)
                    }
                }
            }

            bindClickActions(context, views)
            return views
        }

        private fun bindClickActions(context: Context, views: RemoteViews) {
            val visualAccent = ThemeManager.resolveVisualAccent(context)
            views.setInt(R.id.widget_schedule_btn_open, "setBackgroundResource", visualAccent.primaryButtonBgRes)
            views.setInt(R.id.widget_schedule_btn_setup, "setBackgroundResource", visualAccent.primaryButtonBgRes)
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openScheduleIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_WIDGET_SCHEDULE
                putExtra(AttendanceWidgetProvider.EXTRA_WIDGET_ACTION, ACTION_WIDGET_SCHEDULE)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openSchedulePendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_OPEN_SCHEDULE,
                openScheduleIntent,
                pendingFlags
            )
            views.setOnClickPendingIntent(R.id.widget_schedule_root, openSchedulePendingIntent)
            views.setOnClickPendingIntent(R.id.widget_schedule_btn_open, openSchedulePendingIntent)
            views.setOnClickPendingIntent(R.id.widget_schedule_btn_setup, openSchedulePendingIntent)
            views.setOnClickPendingIntent(R.id.widget_schedule_hero, openSchedulePendingIntent)

            val switchIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_SWITCH_ACCOUNT
            }
            val switchPendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_SWITCH_ACCOUNT,
                switchIntent,
                pendingFlags
            )
            views.setOnClickPendingIntent(R.id.widget_schedule_btn_switch, switchPendingIntent)

            val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_SCHEDULE
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_REFRESH_SCHEDULE,
                refreshIntent,
                pendingFlags
            )
            views.setOnClickPendingIntent(R.id.widget_schedule_btn_refresh, refreshPendingIntent)
        }
    }
}
