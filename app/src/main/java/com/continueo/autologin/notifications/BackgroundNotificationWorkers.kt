package com.continueo.autologin.notifications

import android.content.Context
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.continueo.autologin.automation.AttendanceExtractor
import com.continueo.autologin.automation.AutomationEngine
import com.continueo.autologin.automation.AutomationState
import com.continueo.autologin.automation.ContineoAdapter
import com.continueo.autologin.automation.WebViewManager
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.utils.AttendanceUiHelper
import com.continueo.autologin.utils.NetworkUtils
import com.continueo.autologin.utils.UpdateManager
import com.continueo.autologin.widget.AttendanceWidgetProvider
import com.continueo.autologin.widget.LiveIconWidgetProvider
import com.continueo.autologin.widget.ScheduleWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

class RemoteSyncCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = NotificationPreferences(applicationContext)
        if (!prefs.isEnabled || !AttendanceNotificationManager.hasPermission(applicationContext)) {
            return Result.success()
        }
        if (!prefs.remoteAnnouncementsEnabled && !prefs.backgroundUpdateAlertsEnabled) {
            return Result.success()
        }

        val configResult = UpdateManager.fetchVersionJsonSnapshot(applicationContext)
        configResult.onSuccess { snapshot ->
            val currentVersionCode = UpdateManager.getCurrentVersionCode(applicationContext)
            val announcement = snapshot.announcement
            if (prefs.remoteAnnouncementsEnabled &&
                announcement != null &&
                announcement.shouldDeliver(currentVersionCode, prefs.lastSeenAnnouncementId)
            ) {
                val posted = AttendanceNotificationManager.notifyAnnouncement(applicationContext, announcement)
                if (posted) {
                    prefs.lastSeenAnnouncementId = announcement.id
                }
            }

            val updateInfo = snapshot.updateInfo
            if (prefs.backgroundUpdateAlertsEnabled &&
                updateInfo != null &&
                updateInfo.isUpdateAvailable &&
                updateInfo.latestVersionName != prefs.lastNotifiedUpdateVersion
            ) {
                val posted = AttendanceNotificationManager.notifyUpdateAvailable(applicationContext, updateInfo)
                if (posted) {
                    prefs.lastNotifiedUpdateVersion = updateInfo.latestVersionName
                }
            }
        }
        return Result.success()
    }
}

class DailySyncReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = NotificationPreferences(applicationContext)
        if (!prefs.isEnabled || !prefs.dailyReminderEnabled) {
            return Result.success()
        }
        if (!AttendanceNotificationManager.hasPermission(applicationContext)) {
            return Result.success()
        }

        try {
            val credentialManager = CredentialManager(applicationContext)
            val accounts = credentialManager.getAllAccounts()
            val activeAccount = credentialManager.getActiveAccount()
            val latestSnapshot = activeAccount?.let {
                AttendanceSnapshotStore(applicationContext).getSnapshot(it.id)
            }
            val nowMillis = System.currentTimeMillis()
            val shouldNotify = AttendanceUiHelper.shouldSendDailySyncReminder(
                hasAccount = accounts.isNotEmpty(),
                snapshotUpdatedAtMillis = latestSnapshot?.updatedAtMillis ?: 0L,
                nowMillis = nowMillis,
                lastReminderDayKey = prefs.lastReminderDayKey
            )
            if (shouldNotify) {
                val posted = AttendanceNotificationManager.notifyDailySyncReminder(
                    context = applicationContext,
                    activeAccount = activeAccount,
                    accounts = accounts
                )
                if (posted) {
                    prefs.lastReminderDayKey = AttendanceUiHelper.toLocalDayKey(nowMillis)
                }
            }
        } catch (_: Exception) {
            // Keep background worker resilient even if keystore is temporarily locked
        }

        return Result.success()
    }
}

/**
 * Headlessly logs into Contineo off-screen on behalf of the active account and extracts
 * fresh attendance snapshots so home-screen widgets (1x1 Live % Icon, Attendance, Schedule)
 * and active notifications stay synced without opening the app UI.
 */
class BackgroundAttendanceSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val userRequested = inputData.getBoolean(KEY_USER_REQUESTED, false)
        val credentialManager = try {
            CredentialManager(applicationContext)
        } catch (_: Exception) {
            return Result.success()
        }

        val accounts = credentialManager.getAllAccounts()
        val activeAccount = credentialManager.getActiveAccount() ?: return Result.success()
        if (!activeAccount.credentials.isValid()) return Result.success()

        val prefs = NotificationPreferences(applicationContext)
        if (!userRequested && !prefs.backgroundSyncEnabled) {
            return Result.success()
        }

        if (!NetworkUtils.isNetworkAvailable(applicationContext)) {
            if (userRequested) {
                AttendanceWidgetProvider.refreshAllWidgets(applicationContext)
            }
            return if (userRequested) Result.success() else Result.retry()
        }

        val snapshotStore = AttendanceSnapshotStore(applicationContext)
        val extractedSnapshot = runHeadlessPortalSync(
            accountId = activeAccount.id,
            accountName = activeAccount.getDisplayName(),
            credentials = activeAccount.credentials,
            isDesktopMode = credentialManager.isDesktopMode(),
            prefs = prefs
        )

        if (extractedSnapshot != null && extractedSnapshot.hasData) {
            val previous = snapshotStore.getSnapshot(activeAccount.id)
            snapshotStore.saveSnapshot(extractedSnapshot)

            LiveIconWidgetProvider.refreshAllWidgets(applicationContext)
            AttendanceWidgetProvider.refreshAllWidgets(applicationContext)
            ScheduleWidgetProvider.refreshAllWidgets(applicationContext)

            val changed = AttendanceUiHelper.hasAttendanceChanged(previous, extractedSnapshot)
            if (changed || userRequested) {
                AttendanceNotificationManager.notifyFromSync(
                    context = applicationContext,
                    snapshot = extractedSnapshot,
                    activeAccount = activeAccount,
                    accounts = accounts,
                    forceShow = userRequested,
                    silentUpdate = true
                )
            } else {
                AttendanceNotificationManager.refreshActiveNotificationIfShowing(applicationContext)
            }
        } else if (userRequested) {
            AttendanceWidgetProvider.refreshAllWidgets(applicationContext)
        }

        return Result.success()
    }

    private suspend fun runHeadlessPortalSync(
        accountId: String,
        accountName: String,
        credentials: com.continueo.autologin.models.Credentials,
        isDesktopMode: Boolean,
        prefs: NotificationPreferences
    ): AttendanceSnapshot? {
        var webView: WebView? = null
        var engine: AutomationEngine? = null

        return try {
            val webViewManager = WebViewManager()
            val adapter = ContineoAdapter()
            engine = AutomationEngine(webViewManager, adapter)

            withContext(Dispatchers.Main) {
                if (prefs.lastWebViewAccountId.isNotBlank() && prefs.lastWebViewAccountId != accountId) {
                    try {
                        CookieManager.getInstance().removeAllCookies(null)
                        CookieManager.getInstance().flush()
                    } catch (_: Exception) {}
                }
                prefs.lastWebViewAccountId = accountId

                val headlessWebView = WebView(applicationContext).apply {
                    measure(
                        View.MeasureSpec.makeMeasureSpec(WebViewManager.DESKTOP_VIEWPORT_WIDTH, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY)
                    )
                    layout(0, 0, WebViewManager.DESKTOP_VIEWPORT_WIDTH, 900)
                }
                webView = headlessWebView
                webViewManager.setDesktopMode(headlessWebView, isDesktopMode, reload = false)
                engine.attachWebView(headlessWebView, useSoftwareLayer = true)
                engine.startAutomation(credentials)
            }

            val terminalState = withTimeoutOrNull(45_000L) {
                engine.automationState.first {
                    it == AutomationState.SUCCESS ||
                        it == AutomationState.ERROR ||
                        it == AutomationState.MANUAL_INTERVENTION_REQUIRED
                }
            }

            if (terminalState != AutomationState.SUCCESS) {
                return null
            }

            val activeWebView = webView ?: return null
            var bestSnapshot: AttendanceSnapshot? = null
            for (waitMs in longArrayOf(0L, 1200L, 2800L)) {
                if (waitMs > 0L) delay(waitMs)
                val rawResult = withTimeoutOrNull(6_000L) {
                    webViewManager.evaluateJavascript(activeWebView, AttendanceExtractor.EXTRACT_SCRIPT)
                }
                if (!rawResult.isNullOrBlank() && rawResult != "null") {
                    val parsed = withContext(Dispatchers.IO) {
                        AttendanceExtractor.parseExtractedJson(
                            rawJsResult = rawResult,
                            accountId = accountId,
                            accountName = accountName
                        )
                    }
                    if (parsed != null && parsed.hasData) {
                        bestSnapshot = parsed
                        if (parsed.subjects.isNotEmpty()) {
                            break
                        }
                    }
                }
            }
            bestSnapshot
        } catch (_: Exception) {
            null
        } finally {
            withContext(NonCancellable + Dispatchers.Main) {
                try {
                    engine?.destroy()
                } catch (_: Exception) {}
                try {
                    webView?.stopLoading()
                    webView?.destroy()
                } catch (_: Exception) {}
            }
        }
    }

    companion object {
        const val KEY_USER_REQUESTED = "user_requested"
    }
}

object NotificationScheduler {

    private const val WORK_REMOTE_CHECK = "bmsit_cp_remote_sync_check"
    private const val WORK_DAILY_REMINDER = "bmsit_cp_daily_sync_reminder"
    private const val WORK_ATTENDANCE_SYNC = "bmsit_cp_attendance_bg_sync"
    private const val WORK_ATTENDANCE_SYNC_ONCE = "bmsit_cp_attendance_bg_sync_once"

    fun syncAllSchedules(context: Context, replaceReminderSchedule: Boolean = false) {
        val appContext = context.applicationContext
        val prefs = NotificationPreferences(appContext)
        val workManager = try {
            WorkManager.getInstance(appContext)
        } catch (_: Exception) {
            return
        }

        val shouldRunRemoteCheck = prefs.isEnabled &&
            (prefs.remoteAnnouncementsEnabled || prefs.backgroundUpdateAlertsEnabled)

        if (shouldRunRemoteCheck) {
            val remoteConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val remoteRequest = PeriodicWorkRequestBuilder<RemoteSyncCheckWorker>(
                6,
                TimeUnit.HOURS
            )
                .setConstraints(remoteConstraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_REMOTE_CHECK,
                ExistingPeriodicWorkPolicy.KEEP,
                remoteRequest
            )
        } else {
            workManager.cancelUniqueWork(WORK_REMOTE_CHECK)
        }

        val shouldRunDailyReminder = prefs.isEnabled && prefs.dailyReminderEnabled
        if (shouldRunDailyReminder) {
            val initialDelay = AttendanceUiHelper.computeInitialDelayMillis(
                nowMillis = System.currentTimeMillis(),
                targetHour = prefs.reminderHour,
                targetMinute = prefs.reminderMinute
            )
            val reminderRequest = PeriodicWorkRequestBuilder<DailySyncReminderWorker>(
                24,
                TimeUnit.HOURS
            )
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_DAILY_REMINDER,
                if (replaceReminderSchedule) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                reminderRequest
            )
        } else {
            workManager.cancelUniqueWork(WORK_DAILY_REMINDER)
        }

        val hasCredentials = try {
            CredentialManager(appContext).hasCredentials()
        } catch (_: Exception) {
            false
        }
        if (prefs.backgroundSyncEnabled && hasCredentials) {
            val syncConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val syncRequest = PeriodicWorkRequestBuilder<BackgroundAttendanceSyncWorker>(
                2,
                TimeUnit.HOURS
            )
                .setConstraints(syncConstraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                WORK_ATTENDANCE_SYNC,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
        } else {
            workManager.cancelUniqueWork(WORK_ATTENDANCE_SYNC)
        }
    }

    fun enqueueImmediateAttendanceSync(context: Context, userRequested: Boolean = false) {
        val appContext = context.applicationContext
        val workManager = try {
            WorkManager.getInstance(appContext)
        } catch (_: Exception) {
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<BackgroundAttendanceSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(BackgroundAttendanceSyncWorker.KEY_USER_REQUESTED to userRequested)
            )
            .build()
        workManager.enqueueUniqueWork(
            WORK_ATTENDANCE_SYNC_ONCE,
            if (userRequested) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }
}
