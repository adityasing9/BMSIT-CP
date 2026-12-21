package com.continueo.autologin.security

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

data class IaSubject(
    val id: String,
    val name: String,
    val maxPerIa: Double = 40.0,
    val reducedMax: Double,
    val ia1: Double? = null,
    val ia2: Double? = null,
    val ia3: Double? = null
) {
    fun markAt(index: Int): Double? = when (index) {
        0 -> ia1
        1 -> ia2
        2 -> ia3
        else -> null
    }

    fun withMark(index: Int, value: Double?): IaSubject = when (index) {
        0 -> copy(ia1 = value)
        1 -> copy(ia2 = value)
        2 -> copy(ia3 = value)
        else -> this
    }
}

data class IaSubjectCalculation(
    val subject: IaSubject,
    val hasAnyMark: Boolean,
    val bestTwoIndices: Set<Int>,
    val droppedIndex: Int?,
    val bestTwoSum: Double,
    val combinedMax: Double,
    val exactReduced: Double,
    val roundedReduced: Int,
    val percentage: Double,
    val formulaText: String
)

data class IaSummary(
    val totalReducedExact: Double,
    val totalReducedRounded: Int,
    val totalMaxReduced: Double,
    val overallPercentage: Double,
    val subjectCount: Int,
    val filledSubjectCount: Int,
    val hasAnyMark: Boolean
)

object IaMarksHelper {

    const val DEFAULT_MAX_PER_IA = 40.0

    fun defaultSubjects(): List<IaSubject> = listOf(
        IaSubject(id = "default_sepm", name = "SEPM", maxPerIa = DEFAULT_MAX_PER_IA, reducedMax = 30.0),
        IaSubject(id = "default_dcn", name = "DCN", maxPerIa = DEFAULT_MAX_PER_IA, reducedMax = 20.0),
        IaSubject(id = "default_ml", name = "ML", maxPerIa = DEFAULT_MAX_PER_IA, reducedMax = 30.0),
        IaSubject(id = "default_rm_ipr", name = "RM IPR", maxPerIa = DEFAULT_MAX_PER_IA, reducedMax = 30.0)
    )

    fun calculate(subject: IaSubject): IaSubjectCalculation {
        val maxIa = subject.maxPerIa.coerceAtLeast(1.0)
        val reducedMax = subject.reducedMax.coerceAtLeast(1.0)
        val combinedMax = maxIa * 2.0
        val rawMarks = listOf(subject.ia1, subject.ia2, subject.ia3)
        val hasAnyMark = rawMarks.any { it != null }

        if (!hasAnyMark) {
            return IaSubjectCalculation(
                subject = subject,
                hasAnyMark = false,
                bestTwoIndices = emptySet(),
                droppedIndex = null,
                bestTwoSum = 0.0,
                combinedMax = combinedMax,
                exactReduced = 0.0,
                roundedReduced = 0,
                percentage = 0.0,
                formulaText = "(IAa + IAb) / ${formatCompact(combinedMax)} × ${formatCompact(reducedMax)}"
            )
        }

        // Prefer entered marks over blank slots, then highest numeric value, then earliest IA index
        val ranked = rawMarks.withIndex().sortedWith(
            compareByDescending<IndexedValue<Double?>> { it.value != null }
                .thenByDescending { (it.value ?: 0.0).coerceIn(0.0, maxIa) }
                .thenBy { it.index }
        )

        val topTwo = ranked.take(2)
        val dropped = ranked.last()

        val topTwoClamped = topTwo.map { (it.value ?: 0.0).coerceIn(0.0, maxIa) }
        val sumBestTwo = topTwoClamped.sum()
        val rawExact = (sumBestTwo / combinedMax) * reducedMax
        // Avoid IEEE-754 artifacts like 22.499999999999996 before rounding
        val cleanExact = (round(rawExact * 1_000_000.0) / 1_000_000.0).coerceIn(0.0, reducedMax)
        val rounded = cleanExact.roundToInt().coerceIn(0, reducedMax.roundToInt())
        val pct = ((sumBestTwo / combinedMax) * 100.0).coerceIn(0.0, 100.0)

        // Highlight green only for entered marks inside top 2
        val highlightedIndices = topTwo.filter { it.value != null }.map { it.index }.toSet()
        // Dim/strikethrough the dropped lowest IA (always index of the 3rd ranked slot)
        val droppedIndex = dropped.index

        val formula = "(${formatCompact(topTwoClamped[0])} + ${formatCompact(topTwoClamped[1])}) / " +
            "${formatCompact(combinedMax)} × ${formatCompact(reducedMax)}"

        return IaSubjectCalculation(
            subject = subject,
            hasAnyMark = true,
            bestTwoIndices = highlightedIndices,
            droppedIndex = droppedIndex,
            bestTwoSum = sumBestTwo,
            combinedMax = combinedMax,
            exactReduced = cleanExact,
            roundedReduced = rounded,
            percentage = pct,
            formulaText = formula
        )
    }

    fun summarize(calculations: List<IaSubjectCalculation>): IaSummary {
        val totalMax = calculations.sumOf { it.subject.reducedMax.coerceAtLeast(0.0) }
        val totalExactRaw = calculations.sumOf { it.exactReduced }
        val totalExact = round(totalExactRaw * 1_000_000.0) / 1_000_000.0
        val totalRounded = calculations.sumOf { it.roundedReduced }
        val overallPct = if (totalMax > 0.0) ((totalExact / totalMax) * 100.0).coerceIn(0.0, 100.0) else 0.0
        val filledCount = calculations.count { it.hasAnyMark }
        return IaSummary(
            totalReducedExact = totalExact,
            totalReducedRounded = totalRounded,
            totalMaxReduced = totalMax,
            overallPercentage = overallPct,
            subjectCount = calculations.size,
            filledSubjectCount = filledCount,
            hasAnyMark = filledCount > 0
        )
    }

    fun sanitizeMarkInput(raw: String, maxPerIa: Double = DEFAULT_MAX_PER_IA): String? {
        if (raw.isEmpty()) return ""
        val normalized = if (raw == ".") "0." else raw
        if (!Regex("""^\d{0,3}(\.\d{0,2})?$""").matches(normalized)) return null
        if (normalized.endsWith(".")) {
            val whole = normalized.dropLast(1).toDoubleOrNull() ?: return ""
            return if (whole <= maxPerIa) normalized else null
        }
        val parsed = normalized.toDoubleOrNull() ?: return null
        return if (parsed in 0.0..maxPerIa) normalized else null
    }

    fun formatCompact(value: Double): String {
        val roundedInt = value.roundToInt()
        return if (abs(value - roundedInt) < 0.0005) {
            roundedInt.toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun formatDecimal2(value: Double): String = String.format(Locale.US, "%.2f", value)

    fun formatPercent(value: Double): String {
        val rounded = value.roundToInt()
        return if (abs(value - rounded) < 0.05) {
            "$rounded%"
        } else {
            String.format(Locale.US, "%.1f%%", value)
        }
    }

    fun applySampleMarks(subjects: List<IaSubject>): List<IaSubject> {
        val samples = listOf(
            Triple(36.0, 28.0, 38.0),
            Triple(32.0, 35.0, 24.0),
            Triple(22.0, 30.0, 27.0),
            Triple(18.0, 25.0, 21.0)
        )
        return subjects.mapIndexed { idx, subject ->
            val max = subject.maxPerIa.coerceAtLeast(1.0)
            val ratio = max / DEFAULT_MAX_PER_IA
            val preset = when {
                subject.name.equals("SEPM", ignoreCase = true) -> samples[0]
                subject.name.equals("DCN", ignoreCase = true) -> samples[1]
                subject.name.equals("ML", ignoreCase = true) -> samples[2]
                subject.name.equals("RM IPR", ignoreCase = true) -> samples[3]
                else -> samples[idx % samples.size]
            }
            subject.copy(
                ia1 = (round(preset.first * ratio * 2.0) / 2.0).coerceIn(0.0, max),
                ia2 = (round(preset.second * ratio * 2.0) / 2.0).coerceIn(0.0, max),
                ia3 = (round(preset.third * ratio * 2.0) / 2.0).coerceIn(0.0, max)
            )
        }
    }
}

/**
 * Non-sensitive SharedPreferences store for the offline IA Marks Converter, keyed by active
 * account/profile ID so multi-profile switching stays isolated. Never touches EncryptedSharedPreferences.
 */
class IaMarksStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun keyFor(accountId: String): String {
        val safeId = accountId.trim().ifBlank { DEFAULT_PROFILE_KEY }
        return "$KEY_PREFIX$safeId"
    }

    fun getSubjects(accountId: String): List<IaSubject> {
        val key = keyFor(accountId)
        val raw = prefs.getString(key, null)
        if (raw == null) {
            val seeded = IaMarksHelper.defaultSubjects()
            saveSubjects(accountId, seeded)
            return seeded
        }
        return deserialize(raw) ?: IaMarksHelper.defaultSubjects().also {
            saveSubjects(accountId, it)
        }
    }

    fun saveSubjects(accountId: String, subjects: List<IaSubject>) {
        prefs.edit().putString(keyFor(accountId), serialize(subjects)).apply()
    }

    fun addSubject(
        accountId: String,
        name: String,
        reducedMax: Double,
        maxPerIa: Double = IaMarksHelper.DEFAULT_MAX_PER_IA
    ): List<IaSubject> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return getSubjects(accountId)
        val current = getSubjects(accountId)
        val updated = current + IaSubject(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            maxPerIa = maxPerIa.coerceAtLeast(1.0),
            reducedMax = reducedMax.coerceAtLeast(1.0)
        )
        saveSubjects(accountId, updated)
        return updated
    }

    fun deleteSubject(accountId: String, subjectId: String): List<IaSubject> {
        val updated = getSubjects(accountId).filterNot { it.id == subjectId }
        saveSubjects(accountId, updated)
        return updated
    }

    fun updateMark(
        accountId: String,
        subjectId: String,
        iaIndex: Int,
        value: Double?
    ): List<IaSubject> {
        val updated = getSubjects(accountId).map { subject ->
            if (subject.id == subjectId) {
                val clamped = value?.coerceIn(0.0, subject.maxPerIa.coerceAtLeast(1.0))
                subject.withMark(iaIndex, clamped)
            } else {
                subject
            }
        }
        saveSubjects(accountId, updated)
        return updated
    }

    fun clearAllMarks(accountId: String): List<IaSubject> {
        val updated = getSubjects(accountId).map { it.copy(ia1 = null, ia2 = null, ia3 = null) }
        saveSubjects(accountId, updated)
        return updated
    }

    fun loadSampleMarks(accountId: String): List<IaSubject> {
        val base = getSubjects(accountId).ifEmpty { IaMarksHelper.defaultSubjects() }
        val sampled = IaMarksHelper.applySampleMarks(base)
        saveSubjects(accountId, sampled)
        return sampled
    }

    fun resetToDefaults(accountId: String): List<IaSubject> {
        val defaults = IaMarksHelper.defaultSubjects()
        saveSubjects(accountId, defaults)
        return defaults
    }

    fun deleteAccountData(accountId: String) {
        prefs.edit().remove(keyFor(accountId)).apply()
    }

    companion object {
        private const val PREFS_NAME = "bmsit_cp_ia_marks"
        private const val KEY_PREFIX = "ia_marks_"
        private const val DEFAULT_PROFILE_KEY = "default_profile"
        private const val FORMAT = "bmsit_cp_ia_marks_v1"

        fun serialize(subjects: List<IaSubject>): String {
            val arr = JSONArray()
            for (s in subjects) {
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name.trim())
                        put("maxPerIa", s.maxPerIa)
                        put("reducedMax", s.reducedMax)
                        if (s.ia1 != null) put("ia1", s.ia1)
                        if (s.ia2 != null) put("ia2", s.ia2)
                        if (s.ia3 != null) put("ia3", s.ia3)
                    }
                )
            }
            return JSONObject().apply {
                put("format", FORMAT)
                put("updatedAtMillis", System.currentTimeMillis())
                put("subjects", arr)
            }.toString()
        }

        fun deserialize(rawJson: String): List<IaSubject>? {
            return try {
                val trimmed = rawJson.trim()
                if (trimmed.isBlank()) return null
                val root = JSONObject(trimmed)
                val arr = root.optJSONArray("subjects") ?: return null
                val result = mutableListOf<IaSubject>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val maxPerIa = obj.optDouble("maxPerIa", IaMarksHelper.DEFAULT_MAX_PER_IA)
                        .takeIf { it.isFinite() && it > 0.0 } ?: IaMarksHelper.DEFAULT_MAX_PER_IA
                    val reducedMax = obj.optDouble("reducedMax", 30.0)
                        .takeIf { it.isFinite() && it > 0.0 } ?: 30.0
                    val id = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() }
                    result.add(
                        IaSubject(
                            id = id,
                            name = name,
                            maxPerIa = maxPerIa,
                            reducedMax = reducedMax,
                            ia1 = obj.optMark("ia1", maxPerIa),
                            ia2 = obj.optMark("ia2", maxPerIa),
                            ia3 = obj.optMark("ia3", maxPerIa)
                        )
                    )
                }
                result
            } catch (_: Exception) {
                null
            }
        }

        private fun JSONObject.optMark(key: String, maxPerIa: Double): Double? {
            if (!has(key) || isNull(key)) return null
            val v = optDouble(key, Double.NaN)
            return if (v.isFinite()) v.coerceIn(0.0, maxPerIa) else null
        }
    }
}
