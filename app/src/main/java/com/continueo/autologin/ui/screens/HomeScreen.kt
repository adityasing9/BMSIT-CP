package com.continueo.autologin.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.continueo.autologin.R
import com.continueo.autologin.automation.ContineoSelectors
import com.continueo.autologin.models.AccountProfile
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.models.ScheduleDay
import com.continueo.autologin.models.SectionSchedule
import com.continueo.autologin.notifications.AttendanceNotificationManager
import com.continueo.autologin.notifications.NotificationPreferences
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.security.ScheduleStore
import com.continueo.autologin.security.StudentPhotoStore
import java.util.Calendar
import com.continueo.autologin.ui.components.AquamorphicB2HeroSection
import com.continueo.autologin.ui.components.AquamorphicUpdateDialog
import com.continueo.autologin.ui.components.AttendanceDashboardVisualCard
import com.continueo.autologin.ui.components.FeatureBannerCarousel
import com.continueo.autologin.ui.components.FeedbackDialog
import com.continueo.autologin.ui.components.bentoCardContainerColor
import com.continueo.autologin.ui.components.bentoTileSurfaceColor
import com.continueo.autologin.ui.theme.AppThemeMode
import com.continueo.autologin.ui.theme.ThemeManager
import com.continueo.autologin.utils.RemoteAnnouncement
import com.continueo.autologin.utils.ShareUtils
import com.continueo.autologin.utils.UpdateInfo
import com.continueo.autologin.utils.UpdateManager
import com.continueo.autologin.widget.AttendanceWidgetProvider
import com.continueo.autologin.widget.LiveIconWidgetProvider
import com.continueo.autologin.widget.ScheduleWidgetProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToIaMarks: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAddAccount: () -> Unit,
    themeManager: ThemeManager
) {
    val context = LocalContext.current
    val credentialManager = remember { CredentialManager(context) }
    val notificationPrefs = remember { NotificationPreferences(context) }
    val scheduleStore = remember { ScheduleStore(context) }
    val snapshotStore = remember { AttendanceSnapshotStore(context) }
    val photoStore = remember { StudentPhotoStore(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    var accounts by remember { mutableStateOf(credentialManager.getAllAccounts()) }
    var activeAccount by remember { mutableStateOf(credentialManager.getActiveAccount()) }
    var schedule by remember {
        mutableStateOf(activeAccount?.let { scheduleStore.getSchedule(it.id) } ?: SectionSchedule())
    }
    var snapshot by remember {
        mutableStateOf(activeAccount?.let { snapshotStore.getSnapshot(it.id) })
    }
    var activePhotoVersion by remember {
        mutableStateOf(activeAccount?.let { photoStore.getPhotoVersion(it.id) } ?: 0L)
    }
    var nowCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    // Auto-update & announcement states
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var isUpdateDismissed by remember { mutableStateOf(false) }
    var showUpdatePopup by remember { mutableStateOf(false) }
    var remoteAnnouncement by remember { mutableStateOf<RemoteAnnouncement?>(null) }

    // Check for remote announcements and updates on screen launch
    LaunchedEffect(Unit) {
        val currentVersionCode = UpdateManager.getCurrentVersionCode(context)
        val remoteConfigResult = UpdateManager.fetchVersionJsonSnapshot(context)
        var resolvedUpdate: UpdateInfo? = null
        remoteConfigResult.onSuccess { remoteSnapshot ->
            val ann = remoteSnapshot.announcement
            if (notificationPrefs.remoteAnnouncementsEnabled &&
                ann != null &&
                ann.shouldDeliver(currentVersionCode, notificationPrefs.lastSeenAnnouncementId)
            ) {
                remoteAnnouncement = ann
                if (notificationPrefs.isEnabled) {
                    AttendanceNotificationManager.notifyAnnouncement(context, ann)
                }
                notificationPrefs.lastSeenAnnouncementId = ann.id
            }
            if (remoteSnapshot.updateInfo?.isUpdateAvailable == true) {
                resolvedUpdate = remoteSnapshot.updateInfo
            }
        }
        if (resolvedUpdate != null) {
            updateInfo = resolvedUpdate
            showUpdatePopup = true
        } else if (remoteConfigResult.isFailure) {
            // Only hit fallback GitHub redirect/API when version.json CDN check fails
            UpdateManager.checkForUpdates(context).onSuccess { info ->
                if (info.isUpdateAvailable) {
                    updateInfo = info
                    showUpdatePopup = true
                }
            }
        }
    }

    // Refresh accounts and timetable when returning to screen
    fun refreshAccounts() {
        val loaded = credentialManager.getAllAccounts()
        val current = credentialManager.getActiveAccount()
        val nextSchedule = current?.let { scheduleStore.getSchedule(it.id) } ?: SectionSchedule()
        val nextSnapshot = current?.let { snapshotStore.getSnapshot(it.id) }
        val nextPhotoVersion = current?.let { photoStore.getPhotoVersion(it.id) } ?: 0L
        if (accounts != loaded) accounts = loaded
        if (activeAccount != current) activeAccount = current
        if (schedule != nextSchedule) schedule = nextSchedule
        if (snapshot != nextSnapshot) snapshot = nextSnapshot
        if (activePhotoVersion != nextPhotoVersion) activePhotoVersion = nextPhotoVersion
        nowCalendar = Calendar.getInstance()
    }

    LaunchedEffect(activeAccount?.id, snapshot?.updatedAtMillis, notificationPrefs.thresholdPercent) {
        AttendanceWidgetProvider.refreshAllWidgets(context)
        ScheduleWidgetProvider.refreshAllWidgets(context)
        LiveIconWidgetProvider.refreshAllWidgets(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshAccounts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        refreshAccounts()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            notificationPrefs.isEnabled &&
            !notificationPrefs.hasPromptedPermission &&
            !AttendanceNotificationManager.hasPermission(context)
        ) {
            notificationPrefs.hasPromptedPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val themeSettings by themeManager.themeSettings.collectAsState()

    val rawUsn = activeAccount?.credentials?.usn?.trim().orEmpty()
    val maskedUsnTag = when {
        rawUsn.length > 4 -> "${rawUsn.take(2)}***${rawUsn.takeLast(2)}"
        rawUsn.isNotEmpty() -> "***"
        else -> ""
    }
    val heroAccountTitle = activeAccount?.getDisplayName()?.ifBlank { maskedUsnTag } ?: "Set Up Account"
    val heroAccountSummary = if (heroAccountTitle.equals(rawUsn, ignoreCase = true) && maskedUsnTag.isNotBlank()) {
        "Vault Ready"
    } else {
        maskedUsnTag
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportMinHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportMinHeight),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Design B2 Aquamorphic Aurora Hero
                    val activePhotoBitmap = remember(activeAccount?.id, activePhotoVersion) {
                        activeAccount?.let { photoStore.getPhotoBitmap(it.id) }
                    }
                    AquamorphicB2HeroSection(
                        accountTitle = if (heroAccountTitle.equals(rawUsn, ignoreCase = true) && maskedUsnTag.isNotBlank()) {
                            maskedUsnTag
                        } else {
                            heroAccountTitle
                        },
                        accountCount = accounts.size,
                        accountSummary = heroAccountSummary,
                        snapshot = snapshot,
                        thresholdPercent = notificationPrefs.thresholdPercent,
                        themeMode = themeSettings.themeMode,
                        photoBitmap = activePhotoBitmap,
                        onAccountClick = { showAccountSwitcher = true },
                        onFeedbackClick = { showFeedbackDialog = true },
                        onToggleTheme = {
                            val nextMode = when (themeSettings.themeMode) {
                                AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                                AppThemeMode.LIGHT -> AppThemeMode.DARK
                                AppThemeMode.DARK -> AppThemeMode.SYSTEM
                            }
                            themeManager.setThemeMode(nextMode)
                            Toast.makeText(context, "Theme: ${nextMode.title}", Toast.LENGTH_SHORT).show()
                        },
                        onSettingsClick = onNavigateToSettings,
                        onLoginClick = onNavigateToLogin,
                        onPortalClick = {
                            UpdateManager.openInBrowser(context, ContineoSelectors.PORTAL_URL)
                        }
                    )

                    // Overlapping Floating Bento Cards Container
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(1f)
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints)
                                val overlapPx = 22.dp.roundToPx()
                                layout(placeable.width, (placeable.height - overlapPx).coerceAtLeast(0)) {
                                    placeable.placeRelative(0, -overlapPx)
                                }
                            }
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
            // Remote Announcement Card (delivered via version.json without updating app)
            AnimatedVisibility(
                visible = remoteAnnouncement != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                remoteAnnouncement?.let { ann ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        colors = CardDefaults.cardColors(
                            containerColor = bentoCardContainerColor(),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "NOTICE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = ann.title.ifBlank { "Announcement" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { remoteAnnouncement = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss notice",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (ann.message.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ann.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val safeUrl = ann.sanitizedActionUrl()
                            if (safeUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    FilledTonalButton(
                                        onClick = { UpdateManager.openInBrowser(context, safeUrl) }
                                    ) {
                                        Text(ann.actionLabel)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Update Notification Card (if update available and not dismissed)
            AnimatedVisibility(
                visible = updateInfo != null && !isUpdateDismissed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                updateInfo?.let { update ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        colors = CardDefaults.cardColors(
                            containerColor = bentoCardContainerColor(),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "UPDATE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "v${update.latestVersionName} Available",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { isUpdateDismissed = true },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (update.releaseNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = update.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bentoTileSurfaceColor(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val targetUrl = update.htmlUrl.ifBlank { UpdateManager.RELEASES_PAGE_URL }
                                        UpdateManager.openInBrowser(context, targetUrl)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_open_in_browser),
                                        contentDescription = "GitHub Release",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "GitHub Release & Changelog",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Open ↗",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { isUpdateDismissed = true }) {
                                    Text("Dismiss")
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        val targetUrl = update.htmlUrl.ifBlank { UpdateManager.RELEASES_PAGE_URL }
                                        UpdateManager.openInBrowser(context, targetUrl)
                                    }
                                ) {
                                    Text("Releases")
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        UpdateManager.openBrowserDownload(context, update.downloadUrl)
                                    }
                                ) {
                                    Text("Update Now")
                                }
                            }
                        }
                    }
                }
            }

            // Sliding Feature Banner Carousel (Class Schedule + IA Marks Converter)
            val today = ScheduleDay.fromCalendarDay(nowCalendar.get(Calendar.DAY_OF_WEEK))
            val nowMins = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
            FeatureBannerCarousel(
                schedule = schedule,
                snapshot = snapshot,
                nowMinutes = nowMins,
                today = today,
                onScheduleClick = onNavigateToSchedule,
                onIaMarksClick = onNavigateToIaMarks
            )

            // 3x2 Circular Subject Mini-Donuts Card (Short Subject Names)
            AttendanceDashboardVisualCard(
                snapshot = snapshot,
                thresholdPercent = notificationPrefs.thresholdPercent,
                onSyncClick = onNavigateToLogin
            )
                    }
                }

                // Bottom Quick-Action Trio Dock + Vault Badge (anchored toward bottom edge)
                val dockBg = bentoCardContainerColor()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { ShareUtils.openWebsite(context) },
                            shape = RoundedCornerShape(16.dp),
                            color = dockBg,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_globe),
                                    contentDescription = "Website",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Website",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = { ShareUtils.shareViaWhatsApp(context) },
                            shape = RoundedCornerShape(16.dp),
                            color = dockBg,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_whatsapp),
                                    contentDescription = "Share App",
                                    tint = Color(0xFF25D366),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Share",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = onNavigateToSchedule,
                            shape = RoundedCornerShape(16.dp),
                            color = dockBg,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = "Timetable",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Timetable",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Encrypted",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "AES-256 On-Device Vault • Auto Attendance & Timetable",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Account Switcher Dialog
    if (showAccountSwitcher) {
        AlertDialog(
            onDismissRequest = { showAccountSwitcher = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Account")
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Choose which account to log in with:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    accounts.forEach { account ->
                        val isSelected = account.id == activeAccount?.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    credentialManager.setActiveAccountId(account.id)
                                    refreshAccounts()
                                    showAccountSwitcher = false
                                },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            tonalElevation = if (isSelected) 4.dp else 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val rowPhoto = remember(account.id, activePhotoVersion) {
                                    photoStore.getPhotoBitmap(account.id)
                                }
                                if (rowPhoto != null && !rowPhoto.isRecycled) {
                                    Image(
                                        bitmap = rowPhoto.asImageBitmap(),
                                        contentDescription = account.getDisplayName(),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.bms25_emblem),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = account.getDisplayName(),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = account.credentials.maskedSummary(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            showAccountSwitcher = false
                            onNavigateToAddAccount()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Another Account")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountSwitcher = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Main Screen Auto-Update Popup Modal Dialog
    if (showUpdatePopup && updateInfo != null) {
        val update = updateInfo!!
        AquamorphicUpdateDialog(
            update = update,
            onDismiss = { showUpdatePopup = false },
            onDownload = {
                showUpdatePopup = false
                UpdateManager.openBrowserDownload(context, update.downloadUrl)
            },
            onOpenReleases = {
                val targetUrl = update.htmlUrl.ifBlank { UpdateManager.RELEASES_PAGE_URL }
                UpdateManager.openInBrowser(context, targetUrl)
            }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(onDismiss = { showFeedbackDialog = false })
    }
}
