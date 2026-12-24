package com.continueo.autologin.ui.viewmodels

import androidx.lifecycle.viewModelScope
import com.continueo.autologin.automation.AttendanceExtractor
import com.continueo.autologin.automation.StudentPhotoExtractor
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.notifications.AttendanceNotificationManager
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.StudentPhotoStore
import com.continueo.autologin.widget.AttendanceWidgetProvider
import com.continueo.autologin.widget.LiveIconWidgetProvider
import com.continueo.autologin.widget.ScheduleWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import android.app.Application
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import com.continueo.autologin.automation.AutomationEngine
import com.continueo.autologin.automation.AutomationState
import com.continueo.autologin.automation.ContineoAdapter
import com.continueo.autologin.automation.StatusMessage
import com.continueo.autologin.automation.WebViewManager
import com.continueo.autologin.security.CredentialManager
import kotlinx.coroutines.flow.StateFlow

/**
 * Coordinates attendance sync & notification posting per WebView login session
 * so clicking links or sub-pages inside Contineo never re-fires notifications.
 */
internal class LoginNotificationCoordinator {
    var currentSessionId: Long = 0L
        private set
    private var completedSessionId: Long = -1L
    private var notifiedSessionId: Long = -1L
    private var toastSessionId: Long = -1L

    fun beginNewLoginSession(): Long {
        currentSessionId += 1L
        return currentSessionId
    }

    fun markCompletedLoginFormReturn(): Boolean {
        if (currentSessionId > 0L && completedSessionId == currentSessionId) {
            currentSessionId += 1L
            return true
        }
        return false
    }

    fun shouldSyncForSession(sessionId: Long = currentSessionId): Boolean {
        return sessionId > 0L && completedSessionId != sessionId
    }

    fun consumeToastPermit(sessionId: Long = currentSessionId): Boolean {
        if (sessionId <= 0L || toastSessionId == sessionId) return false
        toastSessionId = sessionId
        return true
    }

    fun consumeNotificationPermit(sessionId: Long = currentSessionId): Boolean {
        if (sessionId <= 0L || notifiedSessionId == sessionId) return false
        notifiedSessionId = sessionId
        completedSessionId = sessionId
        return true
    }
}

/**
 * ViewModel for the Login/WebView screen.
 * Manages the automation engine lifecycle and exposes state to the UI.
 */
class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val credentialManager = CredentialManager(application)
    private val snapshotStore = AttendanceSnapshotStore(application)
    private val photoStore = StudentPhotoStore(application)
    private val webViewManager = WebViewManager()
    private val adapter = ContineoAdapter()
    private val automationEngine = AutomationEngine(webViewManager, adapter)
    private val syncCoordinator = LoginNotificationCoordinator()

    private var attendanceSyncJob: Job? = null
    private var photoSyncJob: Job? = null
    private var activeSyncSessionId: Long = -1L
    private var photoFetchedSessionId: Long = -1L
    private var lastPhotoCheckUrl: String = ""
    private val _widgetSyncNotice = MutableStateFlow<String?>(null)
    val widgetSyncNotice: StateFlow<String?> = _widgetSyncNotice.asStateFlow()

    init {
        webViewManager.onPageFinishedCallback = { view ->
            if (!automationEngine.automationState.value.isInProgress) {
                viewModelScope.launch {
                    if (!syncCoordinator.shouldSyncForSession()) {
                        // Only re-arm a fresh session if the portal actually returned to the login form (e.g. user clicked Logout)
                        val backOnLoginForm = try {
                            val raw = webViewManager.evaluateJavascript(view, adapter.detectLoginPage())
                            raw == "true" || raw == "\"true\""
                        } catch (_: Exception) {
                            false
                        }
                        if (backOnLoginForm) {
                            syncCoordinator.markCompletedLoginFormReturn()
                        } else {
                            // If photo hasn't been captured yet (e.g. it lives on a Profile sub-page), try once per URL
                            val account = credentialManager.getActiveAccount()
                            val pageUrl = view.url.orEmpty()
                            if (account != null &&
                                !photoStore.hasPhoto(account.id) &&
                                pageUrl.isNotBlank() &&
                                pageUrl != lastPhotoCheckUrl
                            ) {
                                lastPhotoCheckUrl = pageUrl
                                if (extractAndSaveStudentPhoto(view)) {
                                    AttendanceNotificationManager.refreshActiveNotificationIfShowing(getApplication())
                                }
                            }
                        }
                        return@launch
                    }
                    syncAttendanceFromPage(view)
                }
            }
        }
    }

    val automationState: StateFlow<AutomationState> = automationEngine.automationState
    val statusMessages: StateFlow<List<StatusMessage>> = automationEngine.statusMessages

    val activeAccount: com.continueo.autologin.models.AccountProfile?
        get() = credentialManager.getActiveAccount()

    /**
     * Attaches the WebView to the automation engine and starts the login flow.
     */
    private val _isDesktopMode = kotlinx.coroutines.flow.MutableStateFlow(credentialManager.isDesktopMode())
    val isDesktopMode: StateFlow<Boolean> = _isDesktopMode

    /**
     * Attaches the WebView to the automation engine and starts the login flow.
     */
    fun startLogin(webView: WebView) {
        syncCoordinator.beginNewLoginSession()
        attendanceSyncJob?.cancel()
        photoSyncJob?.cancel()
        photoFetchedSessionId = -1L
        lastPhotoCheckUrl = ""
        val desktopMode = _isDesktopMode.value
        webViewManager.setDesktopMode(webView, desktopMode, reload = false)
        automationEngine.attachWebView(webView)
        val credentials = credentialManager.loadCredentials()
        if (credentials != null && credentials.isValid()) {
            automationEngine.startAutomation(credentials)
        }
    }

    /**
     * Retries the automation from the beginning.
     */
    fun retry(webView: WebView) {
        syncCoordinator.beginNewLoginSession()
        attendanceSyncJob?.cancel()
        photoSyncJob?.cancel()
        photoFetchedSessionId = -1L
        lastPhotoCheckUrl = ""
        val desktopMode = _isDesktopMode.value
        webViewManager.setDesktopMode(webView, desktopMode, reload = false)
        automationEngine.attachWebView(webView)
        automationEngine.retryAutomation()
    }

    /**
     * Toggles between mobile and desktop mode for the WebView.
     * Persists the user preference and safely reloads the page.
     */
    fun toggleDesktopMode(webView: WebView) {
        val nextMode = !_isDesktopMode.value
        _isDesktopMode.value = nextMode
        credentialManager.setDesktopMode(nextMode)

        // Cancel automation if currently running to prevent conflicts with the reload
        if (automationEngine.automationState.value.isInProgress) {
            automationEngine.cancelAutomation()
        }

        webViewManager.setDesktopMode(webView, nextMode, reload = true)
    }

    /**
     * Refreshes the current WebView page safely.
     */
    fun refresh(webView: WebView) {
        if (automationEngine.automationState.value.isInProgress) {
            automationEngine.cancelAutomation()
        }
        webView.reload()
    }

    fun clearWidgetSyncNotice() {
        _widgetSyncNotice.value = null
    }

    fun syncAttendanceFromPage(webView: WebView) {
        val sessionId = if (syncCoordinator.currentSessionId > 0L) {
            syncCoordinator.currentSessionId
        } else {
            syncCoordinator.beginNewLoginSession()
        }
        if (!syncCoordinator.shouldSyncForSession(sessionId)) return
        if (attendanceSyncJob?.isActive == true && activeSyncSessionId == sessionId) return

        attendanceSyncJob?.cancel()
        activeSyncSessionId = sessionId
        attendanceSyncJob = viewModelScope.launch {
            var lastSavedSnapshot: AttendanceSnapshot? = null
            val delaysMs = longArrayOf(0L, 1200L, 3000L, 5500L)
            for (waitMs in delaysMs) {
                if (!syncCoordinator.shouldSyncForSession(sessionId)) return@launch
                if (waitMs > 0L) delay(waitMs)
                if (!syncCoordinator.shouldSyncForSession(sessionId)) return@launch
                val saved = extractAndSaveAttendance(webView)
                if (saved != null) {
                    lastSavedSnapshot = saved
                    if (photoFetchedSessionId != sessionId) {
                        val gotPhoto = extractAndSaveStudentPhoto(webView)
                        if (gotPhoto) {
                            photoFetchedSessionId = sessionId
                        }
                    }
                    if (syncCoordinator.consumeToastPermit(sessionId)) {
                        _widgetSyncNotice.value = if (saved.subjects.isNotEmpty()) {
                            "Widget synced (${saved.subjects.size} subjects)"
                        } else {
                            "Widget synced (${saved.displayOverallPercentage ?: 0}%)"
                        }
                    }
                    if (saved.subjects.isNotEmpty()) {
                        if (syncCoordinator.consumeNotificationPermit(sessionId)) {
                            postAttendanceNotification(saved)
                        }
                        // If photo was still loading lazily, run one quiet background retry without touching notifications
                        if (photoFetchedSessionId != sessionId) {
                            photoSyncJob?.cancel()
                            photoSyncJob = viewModelScope.launch {
                                delay(2200L)
                                if (extractAndSaveStudentPhoto(webView)) {
                                    photoFetchedSessionId = sessionId
                                    AttendanceNotificationManager.refreshActiveNotificationIfShowing(getApplication())
                                }
                            }
                        }
                        return@launch
                    }
                } else if (photoFetchedSessionId != sessionId) {
                    if (extractAndSaveStudentPhoto(webView)) {
                        photoFetchedSessionId = sessionId
                    }
                }
            }
            if (lastSavedSnapshot != null && syncCoordinator.consumeNotificationPermit(sessionId)) {
                postAttendanceNotification(lastSavedSnapshot)
            }
        }
    }

    private fun postAttendanceNotification(snapshot: AttendanceSnapshot) {
        val accounts = credentialManager.getAllAccounts()
        val activeAccount = accounts.find { it.id == snapshot.accountId } ?: credentialManager.getActiveAccount()
        AttendanceNotificationManager.notifyFromSync(
            context = getApplication(),
            snapshot = snapshot,
            activeAccount = activeAccount,
            accounts = accounts
        )
    }

    private suspend fun extractAndSaveAttendance(webView: WebView): com.continueo.autologin.models.AttendanceSnapshot? {
        val account = credentialManager.getActiveAccount() ?: return null
        return try {
            val rawResult = webViewManager.evaluateJavascript(webView, AttendanceExtractor.EXTRACT_SCRIPT)
            if (rawResult.isBlank() || rawResult == "null") return null
            withContext(Dispatchers.IO) {
                val snapshot = AttendanceExtractor.parseExtractedJson(
                    rawJsResult = rawResult,
                    accountId = account.id,
                    accountName = account.getDisplayName()
                )
                if (snapshot != null && snapshot.hasData) {
                    snapshotStore.saveSnapshot(snapshot)
                    AttendanceWidgetProvider.refreshAllWidgets(getApplication())
                    ScheduleWidgetProvider.refreshAllWidgets(getApplication())
                    LiveIconWidgetProvider.refreshAllWidgets(getApplication())
                    snapshot
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun extractAndSaveStudentPhoto(webView: WebView): Boolean {
        val account = credentialManager.getActiveAccount() ?: return false
        return try {
            val script = StudentPhotoExtractor.buildExtractScript(account.credentials.usn)
            val rawResult = webViewManager.evaluateJavascript(webView, script)
            val extracted = StudentPhotoExtractor.parseExtractedResult(rawResult)
            if (!extracted.found) return false

            if (extracted.dataUrl.isNotBlank()) {
                val savedInline = withContext(Dispatchers.IO) {
                    photoStore.saveFromDataUrl(account.id, extracted.dataUrl)
                }
                if (savedInline) return true
            }

            if (extracted.url.isNotBlank()) {
                val cookieHeader = try {
                    CookieManager.getInstance().getCookie(extracted.url)
                        ?: CookieManager.getInstance().getCookie(webView.url.orEmpty())
                } catch (_: Exception) {
                    null
                }
                return withContext(Dispatchers.IO) {
                    val bytes = StudentPhotoExtractor.downloadImageWithCookies(extracted.url, cookieHeader)
                        ?: return@withContext false
                    photoStore.saveFromBytes(account.id, bytes)
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Cancels the running automation.
     */
    fun cancel() {
        automationEngine.cancelAutomation()
    }

    override fun onCleared() {
        attendanceSyncJob?.cancel()
        photoSyncJob?.cancel()
        webViewManager.onPageFinishedCallback = null
        super.onCleared()
        automationEngine.destroy()
    }
}
