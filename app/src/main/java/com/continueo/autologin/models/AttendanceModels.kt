package com.continueo.autologin.models

enum class AttendanceStatus {
    SAFE,
    WARNING,
    DANGER
}

data class SubjectAttendance(
    val name: String,
    val percentage: Int,
    val detail: String = ""
) {
    val clampedPercentage: Int
        get() = percentage.coerceIn(0, 100)

    val status: AttendanceStatus
        get() = when {
            clampedPercentage >= 85 -> AttendanceStatus.SAFE
            clampedPercentage >= 75 -> AttendanceStatus.WARNING
            else -> AttendanceStatus.DANGER
        }
}

data class AttendanceSnapshot(
    val accountId: String,
    val accountName: String,
    val overallPercentage: Int?,
    val subjects: List<SubjectAttendance>,
    val updatedAtMillis: Long
) {
    /**
     * Subjects with recorded attendance (> 0%). Subjects at 0% are excluded when
     * computing the average and low-attendance alert counts.
     */
    val activeSubjects: List<SubjectAttendance>
        get() = subjects.filter { it.clampedPercentage > 0 }

    val displayOverallPercentage: Int?
        get() = overallPercentage?.coerceIn(0, 100)?.takeIf { it > 0 || activeSubjects.isEmpty() }
            ?: when {
                activeSubjects.isNotEmpty() ->
                    activeSubjects.map { it.clampedPercentage }.average().toInt().coerceIn(0, 100)
                subjects.isNotEmpty() -> 0
                else -> null
            }

    val hasData: Boolean
        get() = subjects.isNotEmpty() || displayOverallPercentage != null
}
