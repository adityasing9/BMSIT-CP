package com.continueo.autologin.models

import java.util.Calendar
import java.util.Locale

enum class ScheduleDay(
    val isoDayOfWeek: Int,
    val calendarDay: Int,
    val shortLabel: String,
    val fullLabel: String
) {
    MONDAY(1, Calendar.MONDAY, "MON", "Monday"),
    TUESDAY(2, Calendar.TUESDAY, "TUE", "Tuesday"),
    WEDNESDAY(3, Calendar.WEDNESDAY, "WED", "Wednesday"),
    THURSDAY(4, Calendar.THURSDAY, "THU", "Thursday"),
    FRIDAY(5, Calendar.FRIDAY, "FRI", "Friday"),
    SATURDAY(6, Calendar.SATURDAY, "SAT", "Saturday"),
    SUNDAY(7, Calendar.SUNDAY, "SUN", "Sunday");

    companion object {
        val WEEKDAYS = listOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY)

        fun fromCalendarDay(calendarDay: Int): ScheduleDay {
            return entries.find { it.calendarDay == calendarDay } ?: MONDAY
        }

        fun fromCode(raw: String): ScheduleDay? {
            val clean = raw.trim().uppercase(Locale.US)
            return entries.find {
                it.shortLabel == clean || it.name == clean || it.fullLabel.uppercase(Locale.US) == clean
            }
        }
    }
}

data class ScheduleEntry(
    val id: String,
    val day: ScheduleDay,
    val courseCode: String,
    val subjectName: String = "",
    val room: String = "",
    val startMinutes: Int,
    val endMinutes: Int,
    val faculty: String = ""
) {
    val cleanCode: String
        get() = courseCode.trim()

    val displayHeadline: String
        get() = when {
            cleanCode.isNotBlank() && subjectName.isNotBlank() -> "$cleanCode • ${subjectName.trim()}"
            cleanCode.isNotBlank() -> cleanCode
            else -> subjectName.trim().ifBlank { "Class" }
        }

    val compactLabel: String
        get() = cleanCode.ifBlank { subjectName.trim().ifBlank { "Class" } }

    val formattedTimeRange: String
        get() = "${ScheduleTimelineHelper.formatTime12h(startMinutes)} – ${ScheduleTimelineHelper.formatTime12h(endMinutes)}"

    val durationMinutes: Int
        get() = (endMinutes - startMinutes).coerceAtLeast(0)
}

data class SectionSchedule(
    val sectionLabel: String = "",
    val entries: List<ScheduleEntry> = emptyList(),
    val updatedAtMillis: Long = 0L
) {
    val hasClasses: Boolean
        get() = entries.isNotEmpty()
}

data class DayScheduleTimeline(
    val displayDay: ScheduleDay,
    val isPreviewNextDay: Boolean,
    val dayEntries: List<ScheduleEntry>,
    val currentClass: ScheduleEntry?,
    val nextClass: ScheduleEntry?,
    val statusBadge: String,
    val statusDetail: String
)

object ScheduleTimelineHelper {

    fun formatTime12h(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
    }

    fun formatCompactTime12h(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "a" else "p"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d%s", hour12, minute, amPm)
    }

    fun formatTime24h(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }

    fun parseTime24h(raw: String): Int? {
        val match = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(raw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatCountdown(deltaMinutes: Int): String {
        val safe = deltaMinutes.coerceAtLeast(0)
        val hrs = safe / 60
        val mins = safe % 60
        return when {
            safe <= 1 -> "in 1m"
            hrs == 0 -> "in ${mins}m"
            mins == 0 -> "in ${hrs}h"
            else -> "in ${hrs}h ${mins}m"
        }
    }

    fun sortEntries(entries: List<ScheduleEntry>): List<ScheduleEntry> {
        return entries.sortedWith(
            compareBy<ScheduleEntry> { it.day.isoDayOfWeek }
                .thenBy { it.startMinutes }
                .thenBy { it.endMinutes }
                .thenBy { it.courseCode }
        )
    }

    fun resolveTimeline(
        schedule: SectionSchedule,
        today: ScheduleDay,
        nowMinutes: Int
    ): DayScheduleTimeline {
        val sortedAll = sortEntries(schedule.entries)
        val todayEntries = sortedAll.filter { it.day == today }

        val currentClass = todayEntries.firstOrNull {
            nowMinutes >= it.startMinutes && nowMinutes < it.endMinutes
        }
        val upcomingToday = todayEntries.firstOrNull { it.startMinutes > nowMinutes }

        // If today has classes still running or upcoming, or has classes configured, show today.
        // On Sunday (or if today has 0 classes configured), preview the next day that has classes.
        if (todayEntries.isNotEmpty() && (currentClass != null || upcomingToday != null)) {
            val badge: String
            val detail: String
            if (currentClass != null) {
                val minsLeft = (currentClass.endMinutes - nowMinutes).coerceAtLeast(1)
                badge = "LIVE NOW"
                detail = "${minsLeft}m left • Ends ${formatTime12h(currentClass.endMinutes)}"
            } else {
                val minsToStart = (upcomingToday!!.startMinutes - nowMinutes).coerceAtLeast(1)
                badge = "UP NEXT"
                detail = "Starts ${formatCountdown(minsToStart)} • ${formatTime12h(upcomingToday.startMinutes)}"
            }
            return DayScheduleTimeline(
                displayDay = today,
                isPreviewNextDay = false,
                dayEntries = todayEntries,
                currentClass = currentClass,
                nextClass = upcomingToday,
                statusBadge = badge,
                statusDetail = detail
            )
        }

        // Today is finished (classes exist today, all ended) OR today has no classes configured.
        val nextScheduledDayEntry = findNextScheduledDay(sortedAll, today)
        if (todayEntries.isNotEmpty()) {
            val nextInfo = if (nextScheduledDayEntry != null) {
                "Next: ${nextScheduledDayEntry.first.shortLabel} ${formatTime12h(nextScheduledDayEntry.second.startMinutes)}"
            } else {
                "Classes finished for today"
            }
            return DayScheduleTimeline(
                displayDay = today,
                isPreviewNextDay = false,
                dayEntries = todayEntries,
                currentClass = null,
                nextClass = nextScheduledDayEntry?.second,
                statusBadge = "DONE TODAY",
                statusDetail = nextInfo
            )
        }

        if (nextScheduledDayEntry != null) {
            val (nextDay, firstEntry) = nextScheduledDayEntry
            val nextDayEntries = sortedAll.filter { it.day == nextDay }
            return DayScheduleTimeline(
                displayDay = nextDay,
                isPreviewNextDay = true,
                dayEntries = nextDayEntries,
                currentClass = null,
                nextClass = firstEntry,
                statusBadge = "NEXT • ${nextDay.shortLabel}",
                statusDetail = "First class ${formatTime12h(firstEntry.startMinutes)}"
            )
        }

        return DayScheduleTimeline(
            displayDay = today,
            isPreviewNextDay = false,
            dayEntries = emptyList(),
            currentClass = null,
            nextClass = null,
            statusBadge = "NO CLASSES",
            statusDetail = "Tap to add your timetable"
        )
    }

    private fun findNextScheduledDay(
        sortedAll: List<ScheduleEntry>,
        today: ScheduleDay
    ): Pair<ScheduleDay, ScheduleEntry>? {
        if (sortedAll.isEmpty()) return null
        for (offset in 1..7) {
            val targetIso = ((today.isoDayOfWeek - 1 + offset) % 7) + 1
            val day = ScheduleDay.entries.find { it.isoDayOfWeek == targetIso } ?: continue
            val firstForDay = sortedAll.firstOrNull { it.day == day }
            if (firstForDay != null) {
                return Pair(day, firstForDay)
            }
        }
        return null
    }

    fun attendanceForClass(
        entry: ScheduleEntry,
        snapshot: AttendanceSnapshot?
    ): SubjectAttendance? {
        if (snapshot == null || snapshot.subjects.isEmpty()) return null
        val code = entry.cleanCode.uppercase(Locale.US)
        val title = entry.subjectName.trim().uppercase(Locale.US)

        if (code.isNotBlank()) {
            snapshot.subjects.firstOrNull {
                it.name.trim().equals(code, ignoreCase = true)
            }?.let { return it }

            snapshot.subjects.firstOrNull {
                val n = it.name.trim().uppercase(Locale.US)
                n.startsWith(code) || code.startsWith(n) || n.contains(code)
            }?.let { return it }
        }

        if (title.length >= 3) {
            snapshot.subjects.firstOrNull {
                val n = it.name.trim().uppercase(Locale.US)
                n.contains(title) || title.contains(n)
            }?.let { return it }
        }
        return null
    }

    fun computeClassProgressFraction(
        startMinutes: Int,
        endMinutes: Int,
        nowMinutes: Int
    ): Float {
        val duration = endMinutes - startMinutes
        if (duration <= 0) return 0f
        return ((nowMinutes - startMinutes).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
}
