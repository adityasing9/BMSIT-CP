package com.continueo.autologin.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.widget.AttendanceWidgetProvider
import com.continueo.autologin.widget.LiveIconWidgetProvider
import com.continueo.autologin.widget.ScheduleWidgetProvider

class AttendanceNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_SWITCH_ACCOUNT -> handleSwitchAccount(context)
            ACTION_BACKGROUND_SYNC -> {
                NotificationScheduler.enqueueImmediateAttendanceSync(context, userRequested = true)
            }
        }
    }

    private fun handleSwitchAccount(context: Context) {
        try {
            val credentialManager = CredentialManager(context)
            val accounts = credentialManager.getAllAccounts()
            if (accounts.size > 1) {
                val activeId = credentialManager.getActiveAccountId()
                val currentIdx = accounts.indexOfFirst { it.id == activeId }
                val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % accounts.size else 0
                val nextAccount = accounts[nextIdx]
                credentialManager.setActiveAccountId(nextAccount.id)

                val snapshot = AttendanceSnapshotStore(context).getSnapshot(nextAccount.id)
                if (snapshot != null && snapshot.hasData) {
                    AttendanceNotificationManager.notifyFromSync(
                        context = context,
                        snapshot = snapshot,
                        activeAccount = nextAccount,
                        accounts = accounts,
                        forceShow = true,
                        silentUpdate = true
                    )
                } else {
                    AttendanceNotificationManager.notifyAccountSwitchedNoData(
                        context = context,
                        activeAccount = nextAccount,
                        accounts = accounts
                    )
                }
            }
            AttendanceWidgetProvider.refreshAllWidgets(context)
            ScheduleWidgetProvider.refreshAllWidgets(context)
            LiveIconWidgetProvider.refreshAllWidgets(context)
        } catch (_: Exception) {
            // Resilient if encrypted preferences are temporarily unavailable
        }
    }

    companion object {
        const val ACTION_SWITCH_ACCOUNT = "com.continueo.autologin.notifications.ACTION_SWITCH_ACCOUNT"
        const val ACTION_BACKGROUND_SYNC = "com.continueo.autologin.notifications.ACTION_BACKGROUND_SYNC"
    }
}
