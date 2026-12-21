package com.continueo.autologin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.continueo.autologin.R
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.models.AttendanceStatus
import com.continueo.autologin.models.DayScheduleTimeline
import com.continueo.autologin.models.ScheduleDay
import com.continueo.autologin.models.ScheduleEntry
import com.continueo.autologin.models.ScheduleTimelineHelper
import com.continueo.autologin.models.SubjectAttendance
import com.continueo.autologin.ui.theme.AppThemeMode
import com.continueo.autologin.utils.AttendanceAlertSummary
import com.continueo.autologin.utils.AttendanceUiHelper
import com.continueo.autologin.utils.UpdateInfo
import com.continueo.autologin.utils.UpdateManager

private val SafeGreen = Color(0xFF16A34A)
private val WarnAmber = Color(0xFFD97706)
private val DangerRed = Color(0xFFDC2626)

internal fun thresholdAccentColor(percentage: Int?, thresholdPercent: Int): Color {
    if (percentage == null) return Color(0xFF60A5FA)
    return when {
        percentage >= thresholdPercent -> SafeGreen
        percentage >= 75 -> WarnAmber
        else -> DangerRed
    }
}

private fun statusAccentColor(status: AttendanceStatus): Color {
    return when (status) {
        AttendanceStatus.SAFE -> SafeGreen
        AttendanceStatus.WARNING -> WarnAmber
        AttendanceStatus.DANGER -> DangerRed
    }
}

/**
 * Shared Bento card container surface matching Design B2 across all screens
 * (AMOLED #11141D, Dark #1C2130, Light #EFEDF4 via ColorScheme.surfaceVariant).
 */
@Composable
internal fun bentoCardContainerColor(): Color = MaterialTheme.colorScheme.surfaceVariant

@Composable
internal fun bentoTileSurfaceColor(): Color {
    val bg = MaterialTheme.colorScheme.background
    return when {
        bg == Color.Black -> Color(0xFF191D29)
        bg.luminance() < 0.35f -> Color(0xFF252B3D)
        else -> Color.White.copy(alpha = 0.92f)
    }
}

@Composable
internal fun auroraHeroBrush(): Brush {
    val isDarkScheme = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val richAccent = if (isDarkScheme) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    return Brush.linearGradient(
        colors = listOf(Color(0xFF0A1120), Color(0xFF14213D), richAccent),
        start = Offset.Zero,
        end = Offset(950f, 820f)
    )
}

private fun DrawScope.drawAuroraWaves() {
    val w = size.width
    val h = size.height
    for (i in 0..2) {
        val wave = Path().apply {
            moveTo(-20f, h * (0.28f + i * 0.22f))
            cubicTo(
                w * 0.35f, h * (0.04f + i * 0.14f),
                w * 0.65f, h * (0.68f + i * 0.12f),
                w + 24f, h * (0.24f + i * 0.18f)
            )
        }
        drawPath(
            path = wave,
            color = Color.White.copy(alpha = 0.08f - i * 0.018f),
            style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Vector emblem matching the C1 adaptive launcher icon: Aurora backdrop, dynamic attendance
 * halo ring (reflecting actual synced % when present), white portal arch, keyhole, and bolt spark.
 */
@Composable
fun BrandPortalEmblem(
    modifier: Modifier = Modifier,
    percentage: Int? = null,
    thresholdPercent: Int = 85
) {
    val accent = if (MaterialTheme.colorScheme.background.luminance() < 0.35f) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val hasPct = percentage != null
    val targetFraction = ((percentage ?: 0).coerceIn(0, 100)) / 100f
    val animatedFraction by animateFloatAsState(
        targetValue = if (hasPct) targetFraction else 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "emblemAttendanceSweep"
    )
    val statusColors = when {
        percentage == null -> listOf(Color(0xFF38EF7D), Color(0xFF10B981))
        percentage >= thresholdPercent -> listOf(Color(0xFF38EF7D), Color(0xFF10B981))
        percentage >= 75 -> listOf(Color(0xFFFBBF24), Color(0xFFD97706))
        else -> listOf(Color(0xFFF87171), Color(0xFFDC2626))
    }

    Canvas(modifier = modifier.size(40.dp)) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF090F1E), Color(0xFF14213D), accent),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.24f, h * 0.24f)
        )

        val ringInset = w * 0.142f
        val ringSize = Size(w - ringInset * 2f, h - ringInset * 2f)
        val ringStroke = w * 0.062f
        val activeBrush = Brush.verticalGradient(statusColors)

        drawArc(
            color = Color.White.copy(alpha = 0.18f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(ringInset, ringInset),
            size = ringSize,
            style = Stroke(width = ringStroke, cap = StrokeCap.Round)
        )
        drawArc(
            brush = activeBrush,
            startAngle = if (hasPct) -90f else -15f,
            sweepAngle = if (hasPct) animatedFraction * 360f else 300f,
            useCenter = false,
            topLeft = Offset(ringInset, ringInset),
            size = ringSize,
            style = Stroke(width = ringStroke, cap = StrokeCap.Round)
        )

        val archPath = Path().apply {
            moveTo(w * 0.326f, h * 0.681f)
            lineTo(w * 0.326f, h * 0.424f)
            cubicTo(
                w * 0.326f, h * 0.292f,
                w * 0.674f, h * 0.292f,
                w * 0.674f, h * 0.424f
            )
            lineTo(w * 0.674f, h * 0.681f)
        }
        drawPath(
            path = archPath,
            color = Color.White.copy(alpha = 0.96f),
            style = Stroke(width = w * 0.072f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawCircle(
            brush = activeBrush,
            radius = w * 0.076f,
            center = Offset(w * 0.50f, h * 0.486f)
        )

        val stemPath = Path().apply {
            moveTo(w * 0.458f, h * 0.535f)
            lineTo(w * 0.542f, h * 0.535f)
            lineTo(w * 0.561f, h * 0.674f)
            lineTo(w * 0.439f, h * 0.674f)
            close()
        }
        drawPath(path = stemPath, brush = activeBrush)

        // Subtle casing keeps the corner spark separated once the live sweep reaches the upper-right arc
        if (hasPct && (percentage ?: 0) >= 10) {
            drawCircle(
                color = Color(0xFF0E162B),
                radius = w * 0.125f,
                center = Offset(w * 0.772f, h * 0.238f)
            )
        }
        val boltSpark = Path().apply {
            moveTo(w * 0.785f, h * 0.125f)
            lineTo(w * 0.692f, h * 0.253f)
            lineTo(w * 0.757f, h * 0.253f)
            lineTo(w * 0.729f, h * 0.358f)
            lineTo(w * 0.844f, h * 0.217f)
            lineTo(w * 0.775f, h * 0.217f)
            close()
        }
        drawPath(path = boltSpark, color = Color.White)
    }
}

private fun DrawScope.drawCircularAttendanceArc(
    percentage: Int?,
    animatedFraction: Float,
    accentColor: Color,
    trackColor: Color,
    strokePx: Float,
    drawHalo: Boolean
) {
    val inset = strokePx / 2f + if (drawHalo) 3.dp.toPx() else 1.5.dp.toPx()
    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
    val topLeft = Offset(inset, inset)

    if (percentage == null) {
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(
                width = strokePx * 0.75f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
        )
        return
    }

    drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
    if (drawHalo) {
        drawArc(
            color = accentColor.copy(alpha = 0.20f),
            startAngle = -90f,
            sweepAngle = animatedFraction * 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx + 5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    drawArc(
        color = accentColor,
        startAngle = -90f,
        sweepAngle = animatedFraction * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
}

/**
 * Animated radial attendance progress gauge rendered directly on Compose Canvas.
 */
@Composable
fun AttendanceRingGauge(
    percentage: Int?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false
) {
    val targetFraction = ((percentage ?: 0).coerceIn(0, 100)) / 100f
    val animatedFraction by animateFloatAsState(
        targetValue = if (percentage != null) targetFraction else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "attendanceRingSweep"
    )
    val trackColor = if (onDarkSurface) {
        Color.White.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val textColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (onDarkSurface) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.size(76.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircularAttendanceArc(
                percentage = percentage,
                animatedFraction = animatedFraction,
                accentColor = accentColor,
                trackColor = trackColor,
                strokePx = 8.dp.toPx(),
                drawHalo = true
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (percentage != null) "${percentage.coerceIn(0, 100)}%" else "--",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = if (percentage != null) textColor else subColor
            )
            Text(
                text = if (percentage != null) "AVG" else "SYNC",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = subColor
            )
        }
    }
}

@Composable
private fun BoltVectorIcon(tint: Color, sizeDp: Dp = 17.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.54f, h * 0.08f)
            lineTo(w * 0.14f, h * 0.58f)
            lineTo(w * 0.45f, h * 0.58f)
            lineTo(w * 0.40f, h * 0.92f)
            lineTo(w * 0.86f, h * 0.42f)
            lineTo(w * 0.55f, h * 0.42f)
            close()
        }
        drawPath(path = bolt, color = tint)
    }
}

@Composable
fun HeroUtilityIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
        contentColor = Color.White,
        modifier = modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/**
 * Shared Aquamorphic Aurora Top Header so every screen (Settings, Schedule, Login, Setup)
 * matches HomeScreen's exact Aurora gradient, wave accents, status bar treatment, and icon style.
 */
@Composable
fun AquamorphicTopHeader(
    title: String,
    subtitle: String = "",
    onNavigateBack: (() -> Unit)? = null,
    showEmblem: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(auroraHeroBrush())
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawAuroraWaves()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onNavigateBack != null) {
                HeroUtilityIconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            if (showEmblem) {
                BrandPortalEmblem(modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = actions
                )
            }
        }
    }
}

/**
 * Design B2 Aquamorphic Aurora Hero Header containing the BMSIT CP account lockup,
 * in-hero Attendance Ring Gauge, primary LOGIN NOW button, and Portal shortcut.
 */
@Composable
fun AquamorphicB2HeroSection(
    accountTitle: String,
    accountCount: Int,
    accountSummary: String,
    snapshot: AttendanceSnapshot?,
    thresholdPercent: Int,
    themeMode: AppThemeMode,
    onAccountClick: () -> Unit,
    onFeedbackClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onSettingsClick: () -> Unit,
    onLoginClick: () -> Unit,
    onPortalClick: () -> Unit
) {
    val summary: AttendanceAlertSummary? = remember(snapshot, thresholdPercent) {
        if (snapshot != null && snapshot.hasData) {
            AttendanceUiHelper.buildAlertSummary(snapshot, thresholdPercent)
        } else {
            null
        }
    }
    val gaugeColor = thresholdAccentColor(summary?.overallPercentage, thresholdPercent)
    val syncText = if (snapshot != null && snapshot.hasData) {
        AttendanceUiHelper.formatSyncTime(snapshot.updatedAtMillis)
    } else {
        "Not synced"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(auroraHeroBrush())
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawAuroraWaves()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 46.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand + Account Header Lockup (BMSIT CP + Aaditya Singh • ...)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAccountClick() }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandPortalEmblem(
                        modifier = Modifier.size(40.dp),
                        percentage = summary?.overallPercentage,
                        thresholdPercent = thresholdPercent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BMSIT CP",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val subtitle = buildString {
                                append(accountTitle)
                                if (accountCount > 1) {
                                    append(" • ")
                                    append(accountCount)
                                    append(" Accts")
                                } else if (accountSummary.isNotBlank()) {
                                    append(" • ")
                                    append(accountSummary)
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Switch account",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeroUtilityIconButton(onClick = onFeedbackClick) {
                        Icon(
                            imageVector = Icons.Default.Feedback,
                            contentDescription = "Send Feedback",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    HeroUtilityIconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = when (themeMode) {
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessMedium
                            },
                            contentDescription = "Toggle Theme",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    HeroUtilityIconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // In-Hero Frosted Attendance Summary Gauge
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLoginClick() },
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AttendanceRingGauge(
                        percentage = summary?.overallPercentage,
                        accentColor = gaugeColor,
                        modifier = Modifier.size(82.dp),
                        onDarkSurface = true
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = summary?.badgeText ?: "SYNC ONCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = syncText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }

                        Text(
                            text = summary?.headline ?: "Tap LOGIN NOW once",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val lowestSubline = if (summary?.lowestSubject != null) {
                            val low = summary.lowestSubject
                            "Lowest: ${low.displayName} (${low.clampedPercentage}%)"
                        } else {
                            "Login once to populate your subject rings."
                        }
                        Text(
                            text = lowestSubline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Primary Hero Actions: LOGIN NOW + Portal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLoginClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0F172A)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    BoltVectorIcon(tint = Color(0xFF0F172A), sizeDp = 16.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LOGIN NOW",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Surface(
                    onClick = onPortalClick,
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Portal",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_open_in_browser),
                            contentDescription = "Open Contineo Portal",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Overlapping B2 Live Class Schedule Card showing the active/next lecture with short subject names
 * and matched attendance percentage.
 */
@Composable
fun ScheduleDeckCard(
    schedule: com.continueo.autologin.models.SectionSchedule,
    snapshot: AttendanceSnapshot?,
    nowMinutes: Int,
    today: ScheduleDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val cardBg = bentoCardContainerColor()
    val isDark = cardBg.luminance() < 0.35f
    val washStart = accent.copy(alpha = if (isDark) 0.22f else 0.12f)
    val washEnd = if (isDark) Color(0xFF14213D).copy(alpha = 0.28f) else accent.copy(alpha = 0.03f)

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = cardBg),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(washStart, washEnd, Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(720f, 360f)
                    )
                )
        ) {
            // Subtle decorative arcs on the right edge for depth
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = accent.copy(alpha = if (isDark) 0.14f else 0.08f),
                    radius = h * 0.72f,
                    center = Offset(w * 0.94f, h * 0.18f)
                )
                drawCircle(
                    color = accent.copy(alpha = if (isDark) 0.09f else 0.05f),
                    radius = h * 0.45f,
                    center = Offset(w * 0.84f, h * 0.98f)
                )
            }

            if (!schedule.hasClasses) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "TIMETABLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Class Schedule",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Class Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Mon–Sat timetable, live countdowns & Up Next alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScheduleBannerClockGraphic(accent = accent, isDark = isDark)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Set Up →",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else {
                val timeline: DayScheduleTimeline = ScheduleTimelineHelper.resolveTimeline(schedule, today, nowMinutes)
                val heroEntry: ScheduleEntry? = timeline.currentClass ?: timeline.nextClass
                val heroAtt = heroEntry?.let { ScheduleTimelineHelper.attendanceForClass(it, snapshot) }
                val nextAtt = timeline.nextClass?.let { ScheduleTimelineHelper.attendanceForClass(it, snapshot) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center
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
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent
                            ) {
                                Text(
                                    text = timeline.statusBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = timeline.statusDetail,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (heroAtt != null) {
                            Text(
                                text = "${heroAtt.clampedPercentage}% Attd",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusAccentColor(heroAtt.status)
                            )
                        } else {
                            Text(
                                text = "View All ↗",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                    }

                    if (heroEntry != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val preferredTitle = buildScheduleHeadline(heroEntry, heroAtt)
                        Text(
                            text = preferredTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val meta = buildString {
                            if (heroEntry.room.isNotBlank()) {
                                append("Room ")
                                append(heroEntry.room.trim())
                            } else {
                                append(heroEntry.formattedTimeRange)
                            }
                            val nextDifferent = timeline.currentClass != null && timeline.nextClass != null
                            if (nextDifferent) {
                                val nextItem = timeline.nextClass!!
                                val nextLabel = nextAtt?.displayName ?: nextItem.cleanCode.ifBlank { nextItem.subjectName }
                                append(" • Up Next: ")
                                append(nextLabel)
                                append(" @ ")
                                append(ScheduleTimelineHelper.formatCompactTime12h(nextItem.startMinutes))
                            } else if (heroEntry.room.isNotBlank()) {
                                append(" • ")
                                append(heroEntry.formattedTimeRange)
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        timeline.currentClass?.let { running ->
                            val liveFraction = ScheduleTimelineHelper.computeClassProgressFraction(
                                startMinutes = running.startMinutes,
                                endMinutes = running.endMinutes,
                                nowMinutes = nowMinutes
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { liveFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accent,
                                trackColor = onSurface.copy(alpha = 0.12f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleBannerClockGraphic(accent: Color, isDark: Boolean) {
    val surface = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(surface),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = w * 0.42f
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 3.2.dp.toPx())
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Clock hands
            drawLine(
                color = accent,
                start = Offset(cx, cy),
                end = Offset(cx, cy - r * 0.56f),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = SafeGreen,
                start = Offset(cx, cy),
                end = Offset(cx + r * 0.46f, cy + r * 0.20f),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = if (isDark) Color.White else accent,
                radius = 2.4.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Slide 1 banner inside the Home Screen feature carousel linking to the offline IA Marks Converter.
 */
@Composable
fun IaMarksBannerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val cardBg = bentoCardContainerColor()
    val isDark = cardBg.luminance() < 0.35f
    val washStart = SafeGreen.copy(alpha = if (isDark) 0.20f else 0.12f)
    val washMid = accent.copy(alpha = if (isDark) 0.16f else 0.08f)

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = cardBg),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(washStart, washMid, Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(760f, 360f)
                    )
                )
        ) {
            // Soft decorative aurora ribbon + glow
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = SafeGreen.copy(alpha = if (isDark) 0.16f else 0.10f),
                    radius = h * 0.68f,
                    center = Offset(w * 0.90f, h * 0.85f)
                )
                val wave = Path().apply {
                    moveTo(-12f, h * 0.82f)
                    cubicTo(
                        w * 0.28f, h * 0.36f,
                        w * 0.60f, h * 1.05f,
                        w + 16f, h * 0.28f
                    )
                }
                drawPath(
                    path = wave,
                    color = (if (isDark) Color.White else SafeGreen).copy(alpha = if (isDark) 0.06f else 0.07f),
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SafeGreen.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "OFFLINE TOOL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SafeGreen,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "IA Marks Converter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Best 2 of 3 • Pick your Contineo subjects & custom scale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IaBannerBarsGraphic(isDark = isDark, muted = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SafeGreen.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "Open →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SafeGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IaBannerBarsGraphic(isDark: Boolean, muted: Color) {
    val surface = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
    Box(
        modifier = Modifier
            .size(width = 62.dp, height = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(surface),
        contentAlignment = Alignment.Center
    ) {
        // Mini 3-bar graphic representing Best 2 (green) + Dropped lowest (dimmed + strikethrough)
        Canvas(modifier = Modifier.size(width = 44.dp, height = 38.dp)) {
            val w = size.width
            val h = size.height
            val baseY = h - 3.dp.toPx()
            val barW = 9.dp.toPx()
            val gap = (w - barW * 3f) / 2f
            val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            // Bar 1 (Best): tall green
            val h1 = h * 0.72f
            drawRoundRect(
                color = SafeGreen.copy(alpha = 0.85f),
                topLeft = Offset(0f, baseY - h1),
                size = Size(barW, h1),
                cornerRadius = r
            )
            // Bar 2 (Dropped): short dimmed with slash
            val h2 = h * 0.36f
            val x2 = barW + gap
            drawRoundRect(
                color = muted.copy(alpha = 0.35f),
                topLeft = Offset(x2, baseY - h2),
                size = Size(barW, h2),
                cornerRadius = r
            )
            drawLine(
                color = DangerRed.copy(alpha = 0.80f),
                start = Offset(x2 - 1.dp.toPx(), baseY - 2.dp.toPx()),
                end = Offset(x2 + barW + 1.dp.toPx(), baseY - h2 - 1.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Bar 3 (Best): tallest bright emerald
            val h3 = h * 0.90f
            val x3 = (barW + gap) * 2f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF38EF7D), SafeGreen)),
                topLeft = Offset(x3, baseY - h3),
                size = Size(barW, h3),
                cornerRadius = r
            )
            // Baseline
            drawLine(
                color = muted.copy(alpha = 0.35f),
                start = Offset(0f, baseY + 2.dp.toPx()),
                end = Offset(w, baseY + 2.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Swipeable auto-sliding banner carousel on HomeScreen replacing the standalone Schedule card.
 * Slide 0: Live Class Schedule card. Slide 1: IA Marks Converter banner.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeatureBannerCarousel(
    schedule: com.continueo.autologin.models.SectionSchedule,
    snapshot: AttendanceSnapshot?,
    nowMinutes: Int,
    today: ScheduleDay,
    onScheduleClick: () -> Unit,
    onIaMarksClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageCount = 2
    val autoSlideMs = 3800L
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var manualTapToken by remember { mutableIntStateOf(0) }

    // Do NOT key this LaunchedEffect on pagerState.isScrollInProgress or pagerState.currentPage:
    // animateScrollToPage() flips both mid-transition and would cancel its own scroll!
    LaunchedEffect(pagerState, isDragged, manualTapToken) {
        if (isDragged) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        // Wait for any user fling or dot-tap scroll to settle before starting the countdown
        if (pagerState.isScrollInProgress) {
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
        }
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = autoSlideMs.toInt(), easing = LinearEasing)
            )
            val nextPage = (pagerState.currentPage + 1) % pageCount
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> ScheduleDeckCard(
                    schedule = schedule,
                    snapshot = snapshot,
                    nowMinutes = nowMinutes,
                    today = today,
                    onClick = onScheduleClick
                )
                else -> IaMarksBannerCard(
                    onClick = onIaMarksClick
                )
            }
        }

        // Animated progress pill + dot indicators below pager
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                val isSelected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 28.dp else 7.dp,
                    animationSpec = tween(durationMillis = 220),
                    label = "bannerDotWidth"
                )
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isSelected) 0.20f else 0.24f))
                        .clickable {
                            manualTapToken++
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = progress.value.coerceIn(0.08f, 1f))
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

private fun buildScheduleHeadline(entry: ScheduleEntry, matched: SubjectAttendance?): String {
    val short = matched?.displayName?.trim().orEmpty()
    val fullSubject = entry.subjectName.trim()
    val cleanCode = entry.cleanCode.trim()
    return when {
        short.isNotBlank() && fullSubject.isNotBlank() && !short.equals(fullSubject, ignoreCase = true) ->
            "$short • $fullSubject"
        short.isNotBlank() && cleanCode.isNotBlank() && !short.equals(cleanCode, ignoreCase = true) ->
            "$short ($cleanCode)"
        else -> entry.displayHeadline
    }
}

/**
 * Design B2 3-column circular Mini-Donuts grid displaying each subject's fetched short name
 * ("DCN", "ML Lab", "RM & IPR", "ML", "SEPM", "Blockchain") and attendance ring.
 */
@Composable
fun AttendanceDashboardVisualCard(
    snapshot: AttendanceSnapshot?,
    thresholdPercent: Int,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedAllSubjects by remember(snapshot?.accountId) { mutableStateOf(false) }
    val hasSnapshot = snapshot != null && snapshot.hasData

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onSyncClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = bentoCardContainerColor()),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            val summary = if (hasSnapshot && snapshot != null) {
                remember(snapshot, thresholdPercent) {
                    AttendanceUiHelper.buildAlertSummary(snapshot, thresholdPercent)
                }
            } else null

            val excludedZeroCount = if (snapshot != null) {
                (snapshot.subjects.size - snapshot.activeSubjects.size).coerceAtLeast(0)
            } else 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subject Mini-Donuts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sync ↻",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (summary == null || summary.sortedSubjects.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bentoTileSurfaceColor(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!hasSnapshot) {
                            "Tap LOGIN NOW above once to populate your subject mini-donuts."
                        } else {
                            "Overall attendance synced — individual subjects will appear after dashboard load."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
            } else {
                val visibleSubjects = if (expandedAllSubjects) {
                    summary.sortedSubjects
                } else {
                    summary.sortedSubjects.take(6)
                }
                val rows = visibleSubjects.chunked(3)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { triplet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (slot in 0..2) {
                                if (slot < triplet.size) {
                                    SubjectMiniDonutTile(
                                        subject = triplet[slot],
                                        thresholdPercent = thresholdPercent,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                val hasMore = summary.sortedSubjects.size > 6
                if (hasMore || excludedZeroCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (excludedZeroCount > 0) {
                            Text(
                                text = "$excludedZeroCount at 0% excluded from avg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        if (hasMore) {
                            TextButton(
                                onClick = { expandedAllSubjects = !expandedAllSubjects },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (expandedAllSubjects) "Show Less ▴" else "All ${summary.sortedSubjects.size} Subjects ▾",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectMiniDonutTile(
    subject: SubjectAttendance,
    thresholdPercent: Int,
    modifier: Modifier = Modifier
) {
    val pct = subject.clampedPercentage
    val ringColor = thresholdAccentColor(pct, thresholdPercent)
    val animatedFill by animateFloatAsState(
        targetValue = pct / 100f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "miniDonutSweep"
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.13f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bentoTileSurfaceColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(50.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircularAttendanceArc(
                        percentage = pct,
                        animatedFraction = animatedFill,
                        accentColor = ringColor,
                        trackColor = trackColor,
                        strokePx = 5.dp.toPx(),
                        drawHalo = false
                    )
                }
                Text(
                    text = "$pct",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = ringColor
                )
            }
            Text(
                text = subject.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Shared Design B2 Aquamorphic Aurora Dialog container used by Feedback and Update modals
 * so dialogs share the exact Aurora header gradient, Bento surface, and border style.
 */
@Composable
fun AquamorphicFeatureDialog(
    onDismissRequest: () -> Unit,
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = bentoCardContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(auroraHeroBrush())
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawAuroraWaves()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroUtilityIconButton(
                            onClick = {},
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.84f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    content = content
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }
    }
}

@Composable
fun AquamorphicUpdateDialog(
    update: UpdateInfo,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onOpenReleases: () -> Unit
) {
    val context = LocalContext.current
    AquamorphicFeatureDialog(
        onDismissRequest = onDismiss,
        icon = Icons.Default.Info,
        title = "Update Available",
        subtitle = "BMSIT CP v${update.latestVersionName}",
        content = {
            Text(
                text = "A new release of BMSIT CP is ready to install.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (update.releaseNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "What's New in v${update.latestVersionName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bentoTileSurfaceColor(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bentoTileSurfaceColor(),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val targetUrl = update.htmlUrl.ifBlank { UpdateManager.RELEASES_PAGE_URL }
                        UpdateManager.openInBrowser(context, targetUrl)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_open_in_browser),
                        contentDescription = "GitHub Releases",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GitHub Release & Changelog",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = update.htmlUrl.ifBlank { UpdateManager.RELEASES_PAGE_URL },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Later")
            }
            OutlinedButton(onClick = onOpenReleases) {
                Text("Releases ↗")
            }
            Button(onClick = onDownload) {
                Text("Update Now")
            }
        }
    )
}
