package com.continueo.autologin.security

import android.content.Context
import com.continueo.autologin.models.ScheduleDay
import com.continueo.autologin.models.ScheduleEntry
import com.continueo.autologin.models.ScheduleTimelineHelper
import com.continueo.autologin.models.SectionSchedule
import com.continueo.autologin.widget.ScheduleWidgetProvider
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ScheduleStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSchedule(accountId: String): SectionSchedule {
        if (accountId.isBlank()) return SectionSchedule()
        val raw = prefs.getString("$KEY_PREFIX$accountId", null) ?: return SectionSchedule()
        return deserialize(raw) ?: SectionSchedule()
    }

    fun saveSchedule(accountId: String, schedule: SectionSchedule) {
        if (accountId.isBlank()) return
        val normalized = schedule.copy(
            sectionLabel = schedule.sectionLabel.trim(),
            entries = ScheduleTimelineHelper.sortEntries(schedule.entries),
            updatedAtMillis = System.currentTimeMillis()
        )
        prefs.edit().putString("$KEY_PREFIX$accountId", serialize(normalized)).apply()
        ScheduleWidgetProvider.refreshAllWidgets(appContext)
    }

    fun addOrUpdateEntry(accountId: String, entry: ScheduleEntry, extraDays: List<ScheduleDay> = emptyList()) {
        val current = getSchedule(accountId)
        val mutable = current.entries.toMutableList()
        val existingIdx = mutable.indexOfFirst { it.id == entry.id }
        if (existingIdx >= 0) {
            mutable[existingIdx] = entry
        } else {
            mutable.add(entry)
        }
        for (day in extraDays) {
            if (day == entry.day) continue
            val alreadyExists = mutable.any {
                it.day == day &&
                    it.startMinutes == entry.startMinutes &&
                    it.courseCode.equals(entry.courseCode, ignoreCase = true)
            }
            if (!alreadyExists) {
                mutable.add(
                    entry.copy(
                        id = UUID.randomUUID().toString(),
                        day = day
                    )
                )
            }
        }
        saveSchedule(accountId, current.copy(entries = mutable))
    }

    fun deleteEntry(accountId: String, entryId: String) {
        val current = getSchedule(accountId)
        val updated = current.entries.filterNot { it.id == entryId }
        saveSchedule(accountId, current.copy(entries = updated))
    }

    fun updateSectionLabel(accountId: String, sectionLabel: String) {
        val current = getSchedule(accountId)
        saveSchedule(accountId, current.copy(sectionLabel = sectionLabel.trim()))
    }

    fun exportShareJson(accountId: String): String {
        val schedule = getSchedule(accountId)
        return serializePretty(schedule)
    }

    fun importShareJson(accountId: String, rawJson: String, replaceExisting: Boolean): Result<Int> {
        return try {
            val parsed = deserialize(rawJson)
                ?: return Result.failure(IllegalArgumentException("Invalid BMSIT CP schedule JSON"))
            if (parsed.entries.isEmpty()) {
                return Result.failure(IllegalArgumentException("No classes found in schedule JSON"))
            }

            val current = getSchedule(accountId)
            val finalEntries = if (replaceExisting) {
                parsed.entries.map { it.copy(id = UUID.randomUUID().toString()) }
            } else {
                val merged = current.entries.toMutableList()
                for (incoming in parsed.entries) {
                    val dup = merged.any {
                        it.day == incoming.day &&
                            it.startMinutes == incoming.startMinutes &&
                            it.courseCode.equals(incoming.courseCode, ignoreCase = true)
                    }
                    if (!dup) {
                        merged.add(incoming.copy(id = UUID.randomUUID().toString()))
                    }
                }
                merged
            }

            val nextSection = parsed.sectionLabel.ifBlank { current.sectionLabel }
            saveSchedule(
                accountId = accountId,
                schedule = SectionSchedule(
                    sectionLabel = nextSection,
                    entries = finalEntries,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(parsed.entries.size)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to parse schedule JSON"))
        }
    }

    fun deleteSchedule(accountId: String) {
        prefs.edit().remove("$KEY_PREFIX$accountId").apply()
        ScheduleWidgetProvider.refreshAllWidgets(appContext)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        ScheduleWidgetProvider.refreshAllWidgets(appContext)
    }

    companion object {
        private const val PREFS_NAME = "bmsit_cp_schedules"
        private const val KEY_PREFIX = "schedule_"
        private const val SHARE_FORMAT = "bmsit_cp_schedule_v1"

        fun serialize(schedule: SectionSchedule): String {
            return buildJsonObject(schedule).toString()
        }

        fun serializePretty(schedule: SectionSchedule): String {
            return buildJsonObject(schedule).toString(2)
        }

        private fun buildJsonObject(schedule: SectionSchedule): JSONObject {
            val arr = JSONArray()
            for (item in ScheduleTimelineHelper.sortEntries(schedule.entries)) {
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("day", item.day.shortLabel)
                        put("code", item.cleanCode)
                        if (item.subjectName.isNotBlank()) put("name", item.subjectName.trim())
                        if (item.room.isNotBlank()) put("room", item.room.trim())
                        if (item.faculty.isNotBlank()) put("faculty", item.faculty.trim())
                        put("start", ScheduleTimelineHelper.formatTime24h(item.startMinutes))
                        put("end", ScheduleTimelineHelper.formatTime24h(item.endMinutes))
                    }
                )
            }
            return JSONObject().apply {
                put("format", SHARE_FORMAT)
                put("section", schedule.sectionLabel.trim())
                put("updatedAtMillis", schedule.updatedAtMillis)
                put("classes", arr)
            }
        }

        fun deserialize(rawJson: String): SectionSchedule? {
            return try {
                val trimmed = rawJson.trim()
                if (trimmed.isBlank()) return null
                val root = JSONObject(trimmed)
                val section = root.optString("section", "").trim()
                val updatedAt = root.optLong("updatedAtMillis", 0L)
                val arr = root.optJSONArray("classes") ?: root.optJSONArray("entries") ?: JSONArray()
                val parsed = mutableListOf<ScheduleEntry>()

                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val day = ScheduleDay.fromCode(obj.optString("day", "")) ?: continue
                    val code = obj.optString("code", obj.optString("courseCode", "")).trim()
                    val name = obj.optString("name", obj.optString("subjectName", "")).trim()
                    if (code.isBlank() && name.isBlank()) continue

                    val start = ScheduleTimelineHelper.parseTime24h(obj.optString("start", ""))
                        ?: obj.optInt("startMinutes", -1).takeIf { it in 0..1439 }
                        ?: continue
                    val end = ScheduleTimelineHelper.parseTime24h(obj.optString("end", ""))
                        ?: obj.optInt("endMinutes", -1).takeIf { it in (start + 1)..1439 }
                        ?: (start + 55).coerceAtMost(23 * 60 + 59)
                    if (end <= start) continue

                    val id = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() }
                    val room = obj.optString("room", "").trim()
                    val faculty = obj.optString("faculty", "").trim()
                    parsed.add(
                        ScheduleEntry(
                            id = id,
                            day = day,
                            courseCode = code,
                            subjectName = name,
                            room = room,
                            startMinutes = start,
                            endMinutes = end,
                            faculty = faculty
                        )
                    )
                }

                SectionSchedule(
                    sectionLabel = section,
                    entries = ScheduleTimelineHelper.sortEntries(parsed),
                    updatedAtMillis = updatedAt
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
