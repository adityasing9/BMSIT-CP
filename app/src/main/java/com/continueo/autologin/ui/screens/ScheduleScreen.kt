package com.continueo.autologin.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.continueo.autologin.models.AccountProfile
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.models.AttendanceStatus
import com.continueo.autologin.models.ScheduleDay
import com.continueo.autologin.models.ScheduleEntry
import com.continueo.autologin.models.ScheduleTimelineHelper
import com.continueo.autologin.models.SectionSchedule
import com.continueo.autologin.models.SubjectAttendance
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.security.ScheduleStore
import com.continueo.autologin.widget.ScheduleWidgetProvider
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID

private data class PeriodPreset(
    val label: String,
    val startMinutes: Int,
    val endMinutes: Int
)

private val BMSIT_PERIOD_PRESETS = listOf(
    PeriodPreset("9:00–9:55", 9 * 60, 9 * 60 + 55),
    PeriodPreset("9:55–10:50", 9 * 60 + 55, 10 * 60 + 50),
    PeriodPreset("11:05–12:00", 11 * 60 + 5, 12 * 60),
    PeriodPreset("12:00–12:55", 12 * 60, 12 * 60 + 55),
    PeriodPreset("1:45–2:40", 13 * 60 + 45, 14 * 60 + 40),
    PeriodPreset("2:40–3:35", 14 * 60 + 40, 15 * 60 + 35),
    PeriodPreset("Lab AM (11:05–12:55)", 11 * 60 + 5, 12 * 60 + 55),
    PeriodPreset("Lab PM (1:45–3:35)", 13 * 60 + 45, 15 * 60 + 35)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val credentialManager = remember { CredentialManager(context) }
    val scheduleStore = remember { ScheduleStore(context) }
    val snapshotStore = remember { AttendanceSnapshotStore(context) }

    var accounts by remember { mutableStateOf(credentialManager.getAllAccounts()) }
    var activeAccount by remember { mutableStateOf(credentialManager.getActiveAccount()) }
    val activeAccountId = activeAccount?.id.orEmpty()

    var schedule by remember(activeAccountId) {
        mutableStateOf(
            if (activeAccountId.isNotBlank()) scheduleStore.getSchedule(activeAccountId) else SectionSchedule()
        )
    }
    var snapshot by remember(activeAccountId) {
        mutableStateOf(
            if (activeAccountId.isNotBlank()) snapshotStore.getSnapshot(activeAccountId) else null
        )
    }

    var nowCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowCalendar = Calendar.getInstance()
        }
    }

    fun reloadAll() {
        val loadedAccounts = credentialManager.getAllAccounts()
        val currentActive = credentialManager.getActiveAccount()
        accounts = loadedAccounts
        activeAccount = currentActive
        val id = currentActive?.id.orEmpty()
        schedule = if (id.isNotBlank()) scheduleStore.getSchedule(id) else SectionSchedule()
        snapshot = if (id.isNotBlank()) snapshotStore.getSnapshot(id) else null
        nowCalendar = Calendar.getInstance()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reloadAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val realToday = ScheduleDay.fromCalendarDay(nowCalendar.get(Calendar.DAY_OF_WEEK))
    val nowMinutes = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
    val defaultSelectedDay = if (realToday == ScheduleDay.SUNDAY) ScheduleDay.MONDAY else realToday
    var selectedDay by remember { mutableStateOf(defaultSelectedDay) }

    val timeline = remember(schedule, realToday, nowMinutes) {
        ScheduleTimelineHelper.resolveTimeline(schedule, realToday, nowMinutes)
    }

    val selectedDayEntries = remember(schedule, selectedDay) {
        ScheduleTimelineHelper.sortEntries(schedule.entries.filter { it.day == selectedDay })
    }

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<ScheduleEntry?>(null) }
    var entryToDelete by remember { mutableStateOf<ScheduleEntry?>(null) }

    var showSectionDialog by remember { mutableStateOf(false) }
    var sectionDraft by remember { mutableStateOf("") }

    var showShareDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var importReplaceExisting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Class Schedule",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = buildString {
                            append(activeAccount?.getDisplayName() ?: "No Account")
                            if (schedule.sectionLabel.isNotBlank()) {
                                append(" • ")
                                append(schedule.sectionLabel)
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (activeAccountId.isNotBlank()) {
                        IconButton(
                            onClick = {
                                sectionDraft = schedule.sectionLabel
                                showSectionDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Section Name"
                            )
                        }
                        IconButton(
                            onClick = { showShareDialog = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Section Schedule"
                            )
                        }
                        IconButton(
                            onClick = {
                                importJsonInput = ""
                                importError = null
                                showImportDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Import Schedule JSON"
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val requested = ScheduleWidgetProvider.requestPinWidget(context)
                            if (!requested) {
                                Toast.makeText(
                                    context,
                                    "Long-press home screen > Widgets > BMSIT CP > Class Schedule",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = "Pin Schedule Widget"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            if (activeAccountId.isNotBlank()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingEntry = null
                        showEditorDialog = true
                    },
                    icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add Class") }
                )
            }
        }
    ) { paddingValues ->
        if (activeAccountId.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Set up a student account first before creating a class timetable.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Multi-account switcher bar
                if (accounts.size > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            accounts.forEach { acc ->
                                val isActive = acc.id == activeAccountId
                                FilterChip(
                                    selected = isActive,
                                    onClick = {
                                        if (!isActive) {
                                            credentialManager.setActiveAccountId(acc.id)
                                            reloadAll()
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = acc.getDisplayName(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = if (isActive) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }

                // Live Status / Onboarding Card
                item {
                    val heroEntry = timeline.currentClass ?: timeline.nextClass
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (schedule.hasClasses && timeline.currentClass != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (!schedule.hasClasses) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Build Your Section Timetable",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Add your Mon–Sat classes once (auto-suggests your synced portal course codes) or import a classmate's Section JSON. Shows live next-class countdowns & attendance % on your Home Screen widget.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            editingEntry = null
                                            showEditorDialog = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add First Class")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            importJsonInput = ""
                                            importError = null
                                            showImportDialog = true
                                        }
                                    ) {
                                        Text("Import JSON")
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = timeline.statusBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = timeline.statusDetail,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val heroAtt = heroEntry?.let {
                                        ScheduleTimelineHelper.attendanceForClass(it, snapshot)
                                    }
                                    if (heroAtt != null) {
                                        AttendancePercentBadge(subject = heroAtt)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                if (heroEntry != null) {
                                    Text(
                                        text = heroEntry.displayHeadline,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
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
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "All classes completed for ${timeline.displayDay.fullLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Section label + quick Share/Import bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = schedule.sectionLabel.ifBlank { "No Section Label Set" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${schedule.entries.size} total class slots saved across week",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    sectionDraft = schedule.sectionLabel
                                    showSectionDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(if (schedule.sectionLabel.isBlank()) "Set Section" else "Rename")
                            }
                            if (schedule.hasClasses) {
                                FilledTonalButton(
                                    onClick = { showShareDialog = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Share JSON")
                                }
                            }
                        }
                    }
                }

                // Weekday Selector Chips (Mon..Sat)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScheduleDay.WEEKDAYS.forEach { day ->
                            val count = schedule.entries.count { it.day == day }
                            val isToday = day == realToday
                            val label = buildString {
                                append(day.shortLabel)
                                if (count > 0) append(" ($count)")
                                if (isToday) append(" •")
                            }
                            FilterChip(
                                selected = selectedDay == day,
                                onClick = { selectedDay = day },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Classes for Selected Day
                if (selectedDayEntries.isEmpty()) {
                    item {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No classes on ${selectedDay.fullLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap below to add classes for ${selectedDay.fullLabel} or copy slots from another weekday.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                FilledTonalButton(
                                    onClick = {
                                        editingEntry = null
                                        showEditorDialog = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add ${selectedDay.shortLabel} Class")
                                }
                            }
                        }
                    }
                } else {
                    items(selectedDayEntries, key = { it.id }) { entry ->
                        val isLiveNow = selectedDay == realToday && timeline.currentClass?.id == entry.id
                        val isUpNext = selectedDay == timeline.displayDay &&
                            !isLiveNow &&
                            timeline.nextClass?.id == entry.id
                        val matchedAttendance = ScheduleTimelineHelper.attendanceForClass(entry, snapshot)

                        ScheduleClassCard(
                            entry = entry,
                            isLiveNow = isLiveNow,
                            isUpNext = isUpNext,
                            attendance = matchedAttendance,
                            onEdit = {
                                editingEntry = entry
                                showEditorDialog = true
                            },
                            onDelete = {
                                entryToDelete = entry
                            }
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Class Dialog
    if (showEditorDialog && activeAccountId.isNotBlank()) {
        ClassEntryEditorDialog(
            initialEntry = editingEntry,
            defaultDay = selectedDay,
            syncedSubjects = snapshot?.subjects.orEmpty(),
            onDismiss = {
                showEditorDialog = false
                editingEntry = null
            },
            onSave = { savedEntry, extraDays ->
                scheduleStore.addOrUpdateEntry(activeAccountId, savedEntry, extraDays)
                selectedDay = savedEntry.day
                schedule = scheduleStore.getSchedule(activeAccountId)
                showEditorDialog = false
                editingEntry = null
                Toast.makeText(
                    context,
                    if (extraDays.isNotEmpty()) {
                        "Saved to ${1 + extraDays.size} days"
                    } else {
                        "Class saved"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Delete Confirmation Dialog
    entryToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("Remove Class?") },
            text = {
                Text("Remove ${target.displayHeadline} (${target.day.fullLabel} ${target.formattedTimeRange})?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scheduleStore.deleteEntry(activeAccountId, target.id)
                        schedule = scheduleStore.getSchedule(activeAccountId)
                        entryToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Section Label Dialog
    if (showSectionDialog && activeAccountId.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showSectionDialog = false },
            title = { Text("Section Label") },
            text = {
                Column {
                    Text(
                        text = "Shown on your Schedule screen & Home Screen widget and shared with classmates in Section JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = sectionDraft,
                        onValueChange = { sectionDraft = it },
                        label = { Text("Section (e.g. AI&ML 5B)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scheduleStore.updateSectionLabel(activeAccountId, sectionDraft)
                        schedule = scheduleStore.getSchedule(activeAccountId)
                        showSectionDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSectionDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Share Section JSON Dialog
    if (showShareDialog && activeAccountId.isNotBlank()) {
        val shareJson = remember(schedule) { scheduleStore.exportShareJson(activeAccountId) }
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text("Share Section Schedule") },
            text = {
                Column {
                    Text(
                        text = if (schedule.hasClasses) {
                            "Share this JSON with classmates in the same section so they can import the full timetable in one paste."
                        } else {
                            "Add at least one class first before sharing your timetable."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (schedule.hasClasses) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = shareJson,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                if (schedule.hasClasses) {
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(shareJson))
                            Toast.makeText(context, "Schedule JSON copied!", Toast.LENGTH_SHORT).show()
                            showShareDialog = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy JSON")
                    }
                }
            },
            dismissButton = {
                Row {
                    if (schedule.hasClasses) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, shareJson)
                                        type = "text/plain"
                                    }
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, "Share BMSIT CP Section Schedule")
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Share")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    TextButton(onClick = { showShareDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }

    // Import / Copy Schedule Dialog
    if (showImportDialog && activeAccountId.isNotBlank()) {
        val otherAccountSchedules = remember(accounts, activeAccountId) {
            accounts.filter { it.id != activeAccountId }
                .mapNotNull { other ->
                    val otherSched = scheduleStore.getSchedule(other.id)
                    if (otherSched.hasClasses) Pair(other, otherSched) else null
                }
        }

        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                importError = null
            },
            title = { Text("Import Section Schedule") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (otherAccountSchedules.isNotEmpty()) {
                        Text(
                            text = "Copy from saved account:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            otherAccountSchedules.forEach { (otherAcc, otherSched) ->
                                AssistChip(
                                    onClick = {
                                        importJsonInput = ScheduleStore.serializePretty(otherSched)
                                        importError = null
                                    },
                                    label = {
                                        Text("${otherAcc.getDisplayName()} (${otherSched.entries.size})")
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Text(
                        text = "Paste a classmate's BMSIT CP schedule JSON below:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = importJsonInput,
                        onValueChange = {
                            importJsonInput = it
                            importError = null
                        },
                        placeholder = { Text("Paste schedule JSON here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                        textStyle = MaterialTheme.typography.bodySmall,
                        isError = importError != null
                    )
                    if (importError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = importError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                val clip = clipboardManager.getText()
                                if (clip != null && clip.text.isNotBlank()) {
                                    importJsonInput = clip.text
                                    importError = null
                                } else {
                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Paste Clipboard")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = importReplaceExisting,
                                onCheckedChange = { importReplaceExisting = it }
                            )
                            Text(
                                text = "Replace existing",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = importJsonInput.isNotBlank(),
                    onClick = {
                        val result = scheduleStore.importShareJson(
                            accountId = activeAccountId,
                            rawJson = importJsonInput,
                            replaceExisting = importReplaceExisting
                        )
                        result.onSuccess { count ->
                            schedule = scheduleStore.getSchedule(activeAccountId)
                            showImportDialog = false
                            importError = null
                            Toast.makeText(context, "Imported $count class slot(s)!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            importError = err.message ?: "Failed to parse schedule JSON"
                        }
                    }
                ) {
                    Text(if (importReplaceExisting) "Replace" else "Merge")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportDialog = false
                        importError = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ScheduleClassCard(
    entry: ScheduleEntry,
    isLiveNow: Boolean,
    isUpNext: Boolean,
    attendance: SubjectAttendance?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val border = when {
        isLiveNow -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isUpNext -> BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        else -> null
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = border ?: CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(74.dp)
            ) {
                Text(
                    text = ScheduleTimelineHelper.formatCompactTime12h(entry.startMinutes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isLiveNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = ScheduleTimelineHelper.formatCompactTime12h(entry.endMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isLiveNow || isUpNext) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isLiveNow) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = if (isLiveNow) "LIVE" else "NEXT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLiveNow) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.cleanCode.ifBlank { entry.subjectName.trim().ifBlank { "Class" } },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.cleanCode.isNotBlank() && entry.subjectName.isNotBlank()) {
                    Text(
                        text = entry.subjectName.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val metaParts = listOfNotNull(
                    entry.room.trim().takeIf { it.isNotBlank() },
                    entry.faculty.trim().takeIf { it.isNotBlank() },
                    "${entry.durationMinutes}m"
                )
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (attendance != null) {
                AttendancePercentBadge(subject = attendance)
                Spacer(modifier = Modifier.width(2.dp))
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Class",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove Class",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AttendancePercentBadge(subject: SubjectAttendance) {
    val pct = subject.clampedPercentage
    val (bg, fg) = when (subject.status) {
        AttendanceStatus.SAFE -> Color(0x2216A34A) to Color(0xFF16A34A)
        AttendanceStatus.WARNING -> Color(0x22D97706) to Color(0xFFD97706)
        AttendanceStatus.DANGER -> Color(0x22DC2626) to Color(0xFFDC2626)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ClassEntryEditorDialog(
    initialEntry: ScheduleEntry?,
    defaultDay: ScheduleDay,
    syncedSubjects: List<SubjectAttendance>,
    onDismiss: () -> Unit,
    onSave: (ScheduleEntry, List<ScheduleDay>) -> Unit
) {
    val context = LocalContext.current
    val isEditing = initialEntry != null

    var day by remember { mutableStateOf(initialEntry?.day ?: defaultDay) }
    var courseCode by remember { mutableStateOf(initialEntry?.courseCode ?: "") }
    var subjectName by remember { mutableStateOf(initialEntry?.subjectName ?: "") }
    var room by remember { mutableStateOf(initialEntry?.room ?: "") }
    var faculty by remember { mutableStateOf(initialEntry?.faculty ?: "") }
    var startMinutes by remember { mutableStateOf(initialEntry?.startMinutes ?: (9 * 60)) }
    var endMinutes by remember { mutableStateOf(initialEntry?.endMinutes ?: (9 * 60 + 55)) }
    var extraDays by remember { mutableStateOf(setOf<ScheduleDay>()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Class Slot" else "Add Class Slot") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Day selection
                Text(
                    text = "Day",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScheduleDay.WEEKDAYS.forEach { d ->
                        FilterChip(
                            selected = day == d,
                            onClick = {
                                day = d
                                extraDays = extraDays - d
                            },
                            label = { Text(d.shortLabel) }
                        )
                    }
                }

                // Synced Subject Quick-Pick Chips
                if (syncedSubjects.isNotEmpty()) {
                    Text(
                        text = "Synced Courses (Tap to auto-fill):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        syncedSubjects.forEach { subj ->
                            val chipTitle = if (subj.displayName != subj.name.trim()) {
                                "${subj.displayName} (${subj.name.trim()})"
                            } else {
                                subj.name.trim()
                            }
                            AssistChip(
                                onClick = {
                                    courseCode = subj.name.trim()
                                    if (subj.displayName != subj.name.trim()) {
                                        subjectName = subj.displayName
                                    }
                                    errorMsg = null
                                },
                                label = { Text("$chipTitle • ${subj.clampedPercentage}%") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = courseCode,
                    onValueChange = {
                        courseCode = it
                        errorMsg = null
                    },
                    label = { Text("Course Code (e.g. BCS501)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = {
                        subjectName = it
                        errorMsg = null
                    },
                    label = { Text("Subject Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Room / Lab") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = faculty,
                        onValueChange = { faculty = it },
                        label = { Text("Faculty (opt)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // BMSIT Period Quick Presets
                Text(
                    text = "Quick Period Slots",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BMSIT_PERIOD_PRESETS.forEach { preset ->
                        val isMatch = startMinutes == preset.startMinutes && endMinutes == preset.endMinutes
                        FilterChip(
                            selected = isMatch,
                            onClick = {
                                startMinutes = preset.startMinutes
                                endMinutes = preset.endMinutes
                                errorMsg = null
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }

                // Custom Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    val newStart = h * 60 + m
                                    startMinutes = newStart
                                    if (endMinutes <= newStart) {
                                        endMinutes = (newStart + 55).coerceAtMost(23 * 60 + 59)
                                    }
                                    errorMsg = null
                                },
                                startMinutes / 60,
                                startMinutes % 60,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Start: ${ScheduleTimelineHelper.formatCompactTime12h(startMinutes)}")
                    }

                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    endMinutes = h * 60 + m
                                    errorMsg = null
                                },
                                endMinutes / 60,
                                endMinutes % 60,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("End: ${ScheduleTimelineHelper.formatCompactTime12h(endMinutes)}")
                    }
                }

                // Multi-day duplication when adding a new class
                if (!isEditing) {
                    Text(
                        text = "Also repeat on other days (optional):",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScheduleDay.WEEKDAYS.filter { it != day }.forEach { otherDay ->
                            FilterChip(
                                selected = otherDay in extraDays,
                                onClick = {
                                    extraDays = if (otherDay in extraDays) {
                                        extraDays - otherDay
                                    } else {
                                        extraDays + otherDay
                                    }
                                },
                                label = { Text(otherDay.shortLabel) }
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (courseCode.isBlank() && subjectName.isBlank()) {
                        errorMsg = "Enter a course code or subject name"
                        return@Button
                    }
                    if (endMinutes <= startMinutes) {
                        errorMsg = "End time must be after start time"
                        return@Button
                    }
                    val entry = ScheduleEntry(
                        id = initialEntry?.id ?: UUID.randomUUID().toString(),
                        day = day,
                        courseCode = courseCode.trim().uppercase(),
                        subjectName = subjectName.trim(),
                        room = room.trim(),
                        startMinutes = startMinutes,
                        endMinutes = endMinutes,
                        faculty = faculty.trim()
                    )
                    onSave(entry, if (isEditing) emptyList() else extraDays.toList())
                }
            ) {
                Text(if (isEditing) "Update" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
