package com.continueo.autologin

import android.app.Application
import com.continueo.autologin.notifications.AttendanceNotificationManager
import com.continueo.autologin.notifications.NotificationScheduler
import com.continueo.autologin.security.CredentialManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ContineoApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AttendanceNotificationManager.ensureChannels(this)
        // Warm Keystore/EncryptedSharedPreferences cache and sync WorkManager off the main thread
        appScope.launch {
            CredentialManager.warmup(applicationContext)
            NotificationScheduler.syncAllSchedules(applicationContext)
        }
    }
}
