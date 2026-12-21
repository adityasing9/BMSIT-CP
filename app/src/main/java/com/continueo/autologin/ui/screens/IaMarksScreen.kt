package com.continueo.autologin.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.continueo.autologin.models.SubjectAttendance
import com.continueo.autologin.security.AttendanceSnapshotStore
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.security.IaMarksHelper
import com.continueo.autologin.security.IaMarksStore
import com.continueo.autologin.security.IaSubject
import com.continueo.autologin.security.IaSubjectCalculation
import com.continueo.autologin.security.IaSummary
import com.continueo.autologin.ui.components.AquamorphicTopHeader
import com.continueo.autologin.ui.components.HeroUtilityIconButton
import com.continueo.autologin.ui.components.bentoCardContainerColor
import com.continueo.autologin.ui.components.bentoTileSurfaceColor
import kotlin.math.abs
import kotlin.math.roundToInt

private val IaSafeGreen = Color(0xFF16A34A)
private val IaWarnAmber = Color(0xFFD97706)
private val IaDangerRed = Color(0xFFDC2626)

private data class SubjectConfigTarget(
    val existing: IaSubject? = null,
    val suggestedName: String = "",
    val courseCode: String = ""
)

private fun iaProgressColor(percentage: Double, hasAnyMark: Boolean, fallback: Color): Color {
    if (!hasAnyMark) return fallback
    return when {
        percentage >= 80.0 -> IaSafeGreen
        percentage >= 60.0 -> IaWarnAmber
        else -> IaDangerRed
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IaMarksScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val credentialManager = remember { CredentialManager(context) }
    val iaStore = remember { IaMarksStore(context) }
    val snapshotStore = remember { AttendanceSnapshotStore(context) }

    var accounts by remember { mutableStateOf(credentialManager.getAllAccounts()) }
    var activeAccount by remember { mutableStateOf(credentialManager.getActiveAccount()) }
    val activeAccountId = activeAccount?.id.orEmpty()

    var subjects by remember(activeAccountId) {
        mutableStateOf(iaStore.getSubjects(activeAccountId))
    }
    var syncedSubjects by remember(activeAccountId) {
        mutableStateOf(
            if (activeAccountId.isNotBlank()) {
                snapshotStore.getSnapshot(activeAccountId)?.subjects.orEmpty()
            } else {
                emptyList()
            }
        )
    }
    // Bumped on bulk actions (Sample / Clear / Config edit / Account switch) so inputs resync cleanly
    var bulkSyncVersion by remember { mutableIntStateOf(0) }

    fun reloadAll() {
        val loadedAccounts = credentialManager.getAllAccounts()
        val currentActive = credentialManager.getActiveAccount()
        val nextId = currentActive?.id.orEmpty()
        accounts = loadedAccounts
        activeAccount = currentActive
        subjects = iaStore.getSubjects(nextId)
        syncedSubjects = if (nextId.isNotBlank()) {
            snapshotStore.getSnapshot(nextId)?.subjects.orEmpty()
        } else {
            emptyList()
        }
        bulkSyncVersion++
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestAccounts = credentialManager.getAllAccounts()
                val latestActive = credentialManager.getActiveAccount()
                val latestId = latestActive?.id.orEmpty()
                val latestSynced = if (latestId.isNotBlank()) {
                    snapshotStore.getSnapshot(latestId)?.subjects.orEmpty()
                } else {
                    emptyList()
                }
                if (latestId != activeAccount?.id || latestAccounts != accounts || latestSynced != syncedSubjects) {
                    reloadAll()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val calculations = remember(subjects) { subjects.map { IaMarksHelper.calculate(it) } }
    val summary = remember(calculations) { IaMarksHelper.summarize(calculations) }

    var configTarget by remember { mutableStateOf<SubjectConfigTarget?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var subjectToDelete by remember { mutableStateOf<IaSubject?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val subtitle = buildString {
                append(activeAccount?.getDisplayName() ?: "Offline Mode")
                append(" • Best 2 of 3")
            }
            AquamorphicTopHeader(
                title = "IA Marks Converter",
                subtitle = subtitle,
                onNavigateBack = onNavigateBack,
                actions = {
                    HeroUtilityIconButton(
                        onClick = { configTarget = SubjectConfigTarget() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Custom Subject",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Multi-account switcher bar (isolated subjects, Contineo fetch & marks per profile)
            if (accounts.size > 1) {
                item(key = "account_switcher") {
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

            // Top Summary Card
            item(key = "summary_card") {
                IaSummaryCard(summary = summary)
            }

            // Per-User Contineo Subjects Picker
            item(key = "contineo_subjects_picker") {
                ContineoSubjectsPickerCard(
                    syncedSubjects = syncedSubjects,
                    configuredSubjects = subjects,
                    onSubjectClick = { remote, matched ->
                        configTarget = if (matched != null) {
                            SubjectConfigTarget(existing = matched)
                        } else {
                            SubjectConfigTarget(
                                suggestedName = remote.displayName.ifBlank { remote.name },
                                courseCode = remote.name.trim()
                            )
                        }
                    }
                )
            }

            // Quick Actions Row
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { configTarget = SubjectConfigTarget() },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Subject", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            if (subjects.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    "Tap a Contineo subject or Add Subject first",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                subjects = iaStore.loadSampleMarks(activeAccountId)
                                bulkSyncVersion++
                                Toast.makeText(context, "Sample marks loaded", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sample Marks", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            if (summary.hasAnyMark) {
                                showClearConfirm = true
                            } else {
                                Toast.makeText(context, "Marks are already empty", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ClearAll,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Marks", maxLines = 1)
                    }
                }
            }

            if (calculations.isNotEmpty()) {
                // Legend Pill
                item(key = "legend_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = IaSafeGreen,
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Best 2 selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lowest dropped",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                }

                items(
                    items = calculations,
                    key = { it.subject.id }
                ) { calc ->
                    IaSubjectCard(
                        calculation = calc,
                        syncKey = bulkSyncVersion,
                        onMarkChanged = { iaIndex, parsedValue ->
                            subjects = iaStore.updateMark(
                                accountId = activeAccountId,
                                subjectId = calc.subject.id,
                                iaIndex = iaIndex,
                                value = parsedValue
                            )
                        },
                        onEditConfigClick = {
                            configTarget = SubjectConfigTarget(existing = calc.subject)
                        },
                        onDeleteClick = { subjectToDelete = calc.subject }
                    )
                }
            } else {
                item(key = "empty_state") {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.outlinedCardColors(containerColor = bentoCardContainerColor())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No subjects configured yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (syncedSubjects.isNotEmpty()) {
                                    "Tap any subject in Your Contineo Subjects above to set its \"Reduce into\" marks and \"Max marks per IA\" (default 40)."
                                } else {
                                    "Log in once to sync your subjects from Contineo, or tap Add Subject to add one manually."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(onClick = { configTarget = SubjectConfigTarget() }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Subject Manually")
                            }
                        }
                    }
                }
            }
        }
    }

    // Configure / Add / Edit Subject Dialog
    configTarget?.let { target ->
        IaSubjectConfigDialog(
            target = target,
            onDismiss = { configTarget = null },
            onSave = { name, reducedMax, maxPerIa ->
                val existing = target.existing
                if (existing != null) {
                    subjects = iaStore.updateSubjectConfig(
                        accountId = activeAccountId,
                        subjectId = existing.id,
                        name = name,
                        reducedMax = reducedMax,
                        maxPerIa = maxPerIa
                    )
                    bulkSyncVersion++
                    Toast.makeText(context, "Updated $name", Toast.LENGTH_SHORT).show()
                } else {
                    subjects = iaStore.addSubject(
                        accountId = activeAccountId,
                        name = name,
                        reducedMax = reducedMax,
                        maxPerIa = maxPerIa,
                        courseCode = target.courseCode
                    )
                    Toast.makeText(context, "Added $name", Toast.LENGTH_SHORT).show()
                }
                configTarget = null
            },
            onRemove = target.existing?.let { existing ->
                {
                    configTarget = null
                    subjectToDelete = existing
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Marks?") },
            text = {
                Text("This clears IA1, IA2, and IA3 values for all subjects under this profile while keeping your subjects and settings.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        subjects = iaStore.clearAllMarks(activeAccountId)
                        bulkSyncVersion++
                        showClearConfirm = false
                        Toast.makeText(context, "All marks cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    subjectToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { subjectToDelete = null },
            title = { Text("Remove ${target.name}?") },
            text = {
                Text("Remove ${target.name} and its saved IA marks from this profile?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        subjects = iaStore.deleteSubject(activeAccountId, target.id)
                        subjectToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { subjectToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContineoSubjectsPickerCard(
    syncedSubjects: List<SubjectAttendance>,
    configuredSubjects: List<IaSubject>,
    onSubjectClick: (remote: SubjectAttendance, matched: IaSubject?) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = bentoCardContainerColor()),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Your Contineo Subjects",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (syncedSubjects.isNotEmpty()) {
                    Text(
                        text = "${syncedSubjects.size} synced",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (syncedSubjects.isEmpty()) {
                Text(
                    text = "No Contineo subjects synced for this profile yet. Log in once from Home to fetch your subjects automatically, or tap Add Subject below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Tap a subject to set \"Reduce into\" and \"Max per IA\" (default 40). Tap a checked subject to edit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    syncedSubjects.forEach { remote ->
                        val matched = configuredSubjects.firstOrNull { it.matchesContineo(remote) }
                        val shortLabel = remote.displayName.ifBlank { remote.name }
                        val chipText = if (matched != null) {
                            val red = IaMarksHelper.formatCompact(matched.reducedMax)
                            val max = IaMarksHelper.formatCompact(matched.maxPerIa)
                            if (abs(matched.maxPerIa - IaMarksHelper.DEFAULT_MAX_PER_IA) > 0.001) {
                                "$shortLabel ($max→$red)"
                            } else {
                                "$shortLabel (→$red)"
                            }
                        } else {
                            shortLabel
                        }

                        FilterChip(
                            selected = matched != null,
                            onClick = { onSubjectClick(remote, matched) },
                            label = {
                                Text(
                                    text = chipText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (matched != null) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IaSummaryCard(summary: IaSummary) {
    val accent = iaProgressColor(
        percentage = summary.overallPercentage,
        hasAnyMark = summary.hasAnyMark,
        fallback = MaterialTheme.colorScheme.primary
    )
    val animatedFraction by animateFloatAsState(
        targetValue = if (summary.hasAnyMark) (summary.overallPercentage / 100.0).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "iaSummaryRing"
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = bentoCardContainerColor()),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(82.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = 8.dp.toPx()
                    val inset = stroke / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (animatedFraction > 0.001f) {
                        drawArc(
                            color = accent.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = animatedFraction * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke + 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = animatedFraction * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (summary.hasAnyMark) IaMarksHelper.formatPercent(summary.overallPercentage) else "--",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = if (summary.hasAnyMark) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "OVERALL",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Total Reduced Marks",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = IaMarksHelper.formatDecimal2(summary.totalReducedExact),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "/ ${IaMarksHelper.formatCompact(summary.totalMaxReduced)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = bentoTileSurfaceColor()
                ) {
                    Text(
                        text = "Rounded total: ${summary.totalReducedRounded} / ${IaMarksHelper.formatCompact(summary.totalMaxReduced)} • ${summary.filledSubjectCount}/${summary.subjectCount} filled",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun IaSubjectCard(
    calculation: IaSubjectCalculation,
    syncKey: Int,
    onMarkChanged: (iaIndex: Int, value: Double?) -> Unit,
    onEditConfigClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val subject = calculation.subject
    val maxIaLabel = IaMarksHelper.formatCompact(subject.maxPerIa)
    val reducedMaxLabel = IaMarksHelper.formatCompact(subject.reducedMax)
    val progressColor = iaProgressColor(
        percentage = calculation.percentage,
        hasAnyMark = calculation.hasAnyMark,
        fallback = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    )
    val animatedProgress by animateFloatAsState(
        targetValue = if (calculation.hasAnyMark) (calculation.percentage / 100.0).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "iaSubjectBar"
    )

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = bentoCardContainerColor()),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Subject Name, editable Max -> Reduced badge, Edit & Delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subject.courseCode.isNotBlank() && !subject.courseCode.equals(subject.name, ignoreCase = true)) {
                        Text(
                            text = subject.courseCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEditConfigClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Max $maxIaLabel → $reducedMaxLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit marks scale",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete ${subject.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 3 Numeric IA Inputs (0..maxPerIa)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (index in 0..2) {
                    val isSelectedBest = calculation.hasAnyMark && index in calculation.bestTwoIndices
                    val isDropped = calculation.hasAnyMark && calculation.droppedIndex == index
                    IaScoreInputField(
                        label = "IA${index + 1}",
                        externalValue = subject.markAt(index),
                        maxPerIa = subject.maxPerIa,
                        syncKey = syncKey,
                        isSelectedBest = isSelectedBest,
                        isDropped = isDropped,
                        onValueChange = { parsed -> onMarkChanged(index, parsed) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Formula + Exact Decimal + Rounded Integer + Progress Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = bentoTileSurfaceColor(),
                border = if (calculation.hasAnyMark) {
                    BorderStroke(1.dp, progressColor.copy(alpha = 0.25f))
                } else {
                    null
                }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = calculation.formulaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (calculation.hasAnyMark) {
                                    "Exact: ${IaMarksHelper.formatDecimal2(calculation.exactReduced)} / $reducedMaxLabel"
                                } else {
                                    "Enter IA marks (0–$maxIaLabel) above"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (calculation.hasAnyMark) {
                                progressColor.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (calculation.hasAnyMark) {
                                        "${calculation.roundedReduced} / $reducedMaxLabel"
                                    } else {
                                        "-- / $reducedMaxLabel"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (calculation.hasAnyMark) {
                                        progressColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = if (calculation.hasAnyMark) {
                                        IaMarksHelper.formatPercent(calculation.percentage)
                                    } else {
                                        "ROUNDED"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = if (calculation.hasAnyMark) {
                                        progressColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = progressColor,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                    )
                }
            }
        }
    }
}

@Composable
private fun IaScoreInputField(
    label: String,
    externalValue: Double?,
    maxPerIa: Double,
    syncKey: Int,
    isSelectedBest: Boolean,
    isDropped: Boolean,
    onValueChange: (Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(syncKey) {
        mutableStateOf(externalValue?.let { IaMarksHelper.formatCompact(it) }.orEmpty())
    }

    LaunchedEffect(externalValue) {
        val currentParsed = text.toDoubleOrNull()
        val matches = (externalValue == null && text.isBlank()) ||
            (externalValue != null && currentParsed != null && abs(externalValue - currentParsed) < 0.0001)
        if (!matches) {
            text = externalValue?.let { IaMarksHelper.formatCompact(it) }.orEmpty()
        }
    }

    val borderColor = when {
        isSelectedBest -> IaSafeGreen
        isDropped -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outline
    }
    val containerColor = when {
        isSelectedBest -> IaSafeGreen.copy(alpha = 0.10f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelectedBest -> IaSafeGreen
        isDropped -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier.alpha(if (isDropped) 0.54f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { incoming ->
                val sanitized = IaMarksHelper.sanitizeMarkInput(incoming, maxPerIa)
                if (sanitized != null) {
                    text = sanitized
                    val parsed = if (sanitized.isBlank()) null else sanitized.toDoubleOrNull()
                    onValueChange(parsed)
                }
            },
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    textDecoration = if (isDropped) TextDecoration.LineThrough else TextDecoration.None
                )
            },
            placeholder = {
                Text(
                    text = "0–${IaMarksHelper.formatCompact(maxPerIa)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    maxLines = 1
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isSelectedBest) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center,
                textDecoration = if (isDropped) TextDecoration.LineThrough else TextDecoration.None
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = borderColor,
                unfocusedBorderColor = borderColor,
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,
                focusedLabelColor = if (isSelectedBest) IaSafeGreen else MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = if (isSelectedBest) IaSafeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = if (isSelectedBest) IaSafeGreen else MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        val tagText = when {
            isSelectedBest -> "BEST"
            isDropped -> "DROPPED"
            else -> ""
        }
        Text(
            text = tagText,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelectedBest) IaSafeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            textDecoration = if (isDropped) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1,
            modifier = Modifier.height(13.dp)
        )
    }
}

@Composable
private fun IaSubjectConfigDialog(
    target: SubjectConfigTarget,
    onDismiss: () -> Unit,
    onSave: (name: String, reducedMax: Double, maxPerIa: Double) -> Unit,
    onRemove: (() -> Unit)?
) {
    val existing = target.existing
    val isEditing = existing != null
    var nameDraft by remember(target) {
        mutableStateOf(existing?.name ?: target.suggestedName)
    }
    // User enters "Reduced into" manually; "Max marks per IA" defaults to 40 (editable).
    var reducedDraft by remember(target) {
        mutableStateOf(existing?.reducedMax?.let { IaMarksHelper.formatCompact(it) }.orEmpty())
    }
    var maxIaDraft by remember(target) {
        mutableStateOf(existing?.maxPerIa?.let { IaMarksHelper.formatCompact(it) } ?: "40")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickReduced = listOf(15, 20, 25, 30, 40, 50)
    val displayCode = existing?.courseCode?.ifBlank { "" } ?: target.courseCode

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = when {
                        isEditing -> "Edit ${existing!!.name}"
                        target.suggestedName.isNotBlank() -> "Configure ${target.suggestedName}"
                        else -> "Add Subject"
                    }
                )
                if (displayCode.isNotBlank()) {
                    Text(
                        text = "Course code: $displayCode",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        errorText = null
                    },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Reduce Best 2 of 3 into:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickReduced.forEach { preset ->
                        val selected = reducedDraft == preset.toString()
                        FilterChip(
                            selected = selected,
                            onClick = {
                                reducedDraft = preset.toString()
                                errorText = null
                            },
                            label = { Text("$preset") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reducedDraft,
                        onValueChange = { raw ->
                            if (raw.isEmpty() || Regex("""^\d{0,3}(\.\d{0,2})?$""").matches(raw)) {
                                reducedDraft = raw
                                errorText = null
                            }
                        },
                        label = { Text("Reduced into") },
                        placeholder = { Text("e.g. 30") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxIaDraft,
                        onValueChange = { raw ->
                            if (raw.isEmpty() || Regex("""^\d{0,3}(\.\d{0,2})?$""").matches(raw)) {
                                maxIaDraft = raw
                                errorText = null
                            }
                        },
                        label = { Text("Max per IA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Max marks per IA defaults to 40 — edit if your subject uses a different scale.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = nameDraft.trim()
                    val reducedVal = reducedDraft.toDoubleOrNull()
                    val maxVal = maxIaDraft.toDoubleOrNull()
                    when {
                        cleanName.isBlank() -> errorText = "Enter a subject name."
                        reducedVal == null || reducedVal <= 0.0 -> errorText = "Enter \"Reduced into\" marks (> 0)."
                        maxVal == null || maxVal <= 0.0 -> errorText = "Enter valid max marks per IA (> 0)."
                        else -> {
                            val cleanReduced = reducedVal.roundToInt().toDouble()
                                .takeIf { abs(reducedVal - it) < 0.0001 } ?: reducedVal
                            val cleanMax = maxVal.roundToInt().toDouble()
                                .takeIf { abs(maxVal - it) < 0.0001 } ?: maxVal
                            onSave(cleanName, cleanReduced, cleanMax)
                        }
                    }
                }
            ) {
                Text(if (isEditing) "Save" else "Add")
            }
        },
        dismissButton = {
            Row {
                if (onRemove != null) {
                    TextButton(onClick = onRemove) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
