package com.continueo.autologin.models

enum class AttendanceStatus {
    SAFE,
    WARNING,
    DANGER
}

data class SubjectAttendance(
    val name: String,
    val percentage: Int,
    val detail: String = "",
    val fullName: String = "",
    val shortName: String = ""
) {
    val clampedPercentage: Int
        get() = percentage.coerceIn(0, 100)

    val status: AttendanceStatus
        get() = when {
            clampedPercentage >= 85 -> AttendanceStatus.SAFE
            clampedPercentage >= 75 -> AttendanceStatus.WARNING
            else -> AttendanceStatus.DANGER
        }

    /**
     * Compact UI-friendly subject label derived from Contineo's full course title when available,
     * falling back cleanly to the raw course code or name.
     */
    val displayName: String
        get() = shortName.trim().ifBlank {
            SubjectNameFormatter.format(fullName = fullName, rawName = name)
        }
}

object SubjectNameFormatter {

    private val COURSE_CODE_REGEX = Regex(
        """^(?:\d{2}[A-Z]{2,5}\d{1,3}[A-Z]?|[A-Z]{2,6}\d{2,4}[A-Z]?)$"""
    )

    private val ROMAN_OR_PART_REGEX = Regex("""^(?:[IVX]{1,4}|[1-8])$""")

    private val LAB_WORDS = setOf("LAB", "LABORATORY", "PRACTICAL", "PRACTICALS")

    private val STOP_WORDS = setOf(
        "AND", "OF", "FOR", "THE", "TO", "IN", "ON", "WITH", "USING", "BY", "A", "AN"
    )

    private val GENERIC_SUFFIX_WORDS = setOf(
        "TECHNOLOGY", "TECHNOLOGIES", "COMPUTING", "SYSTEM", "SYSTEMS",
        "ENGINEERING", "SCIENCE", "SCIENCES", "STUDIES", "ESSENTIALS",
        "FUNDAMENTALS", "PRINCIPLES", "CONCEPTS", "APPLICATIONS",
        "APPLICATION", "DEVELOPMENT", "PROGRAMMING", "INTRODUCTION"
    )

    private val PRESERVED_ACRONYMS = setOf(
        "IPR", "IOT", "DBMS", "RDBMS", "OOP", "OOPS", "OS", "CN", "ML", "AI",
        "DL", "NLP", "CG", "UI", "UX", "VLSI", "DSP", "CAD", "CAM", "EVS",
        "SQL", "NOSQL", "API", "AR", "VR", "LLM", "SE", "DCN", "SEPM", "DSA",
        "DAA", "TOC", "AWS", "GCP"
    )

    private val CANONICAL_CORE_MAP = mapOf(
        "SOFTWARE ENGINEERING" to "SE",
        "SOFTWARE ENGINEERING PROJECT MANAGEMENT" to "SEPM",
        "DATA COMMUNICATION NETWORKING" to "DCN",
        "DATABASE MANAGEMENT SYSTEM" to "DBMS",
        "DATABASE MANAGEMENT SYSTEMS" to "DBMS",
        "OPERATING SYSTEM" to "OS",
        "OPERATING SYSTEMS" to "OS",
        "COMPUTER NETWORK" to "CN",
        "COMPUTER NETWORKS" to "CN",
        "MACHINE LEARNING" to "ML",
        "ARTIFICIAL INTELLIGENCE" to "AI",
        "DEEP LEARNING" to "DL",
        "INTERNET THINGS" to "IoT",
        "ENVIRONMENTAL STUDIES" to "EVS",
        "ENVIRONMENTAL SCIENCE" to "Env Sci",
        "ENVIRONMENTAL SCIENCE PROJECT" to "Env Sci",
        "RESEARCH METHODOLOGY IPR" to "RM & IPR",
        "RESEARCH METHODOLOGY INTELLECTUAL PROPERTY RIGHTS" to "RM & IPR",
        "MINI PROJECT" to "Mini Proj",
        "MAJOR PROJECT" to "Major Proj",
        "DATA STRUCTURES" to "DS",
        "DATA STRUCTURES APPLICATIONS" to "DSA",
        "DATA STRUCTURES ALGORITHMS" to "DSA",
        "DESIGN ANALYSIS ALGORITHMS" to "DAA",
        "THEORY COMPUTATION" to "TOC",
        "COMPILER DESIGN" to "CD",
        "DISCRETE MATHEMATICS" to "DM",
        "OBJECT ORIENTED PROGRAMMING" to "OOP",
        "CLOUD COMPUTING" to "Cloud Comp",
        "BLOCKCHAIN TECHNOLOGY" to "Blockchain",
        "WEB TECHNOLOGY" to "Web Tech",
        "WEB PROGRAMMING" to "Web Prog",
        "PYTHON PROGRAMMING" to "Python",
        "FULL STACK DEVELOPMENT" to "Full Stack",
        "CYBER SECURITY" to "Cyber Sec"
    )

    private val STEM_ABBREVIATIONS = mapOf(
        "PROJECT" to "Proj",
        "MANAGEMENT" to "Mgmt",
        "ENGINEERING" to "Engg",
        "COMPUTING" to "Comp",
        "COMPUTER" to "Comp",
        "TECHNOLOGY" to "Tech",
        "TECHNOLOGIES" to "Tech",
        "SECURITY" to "Sec",
        "SCIENCE" to "Sci",
        "ENVIRONMENTAL" to "Env",
        "PROGRAMMING" to "Prog",
        "DEVELOPMENT" to "Dev",
        "MATHEMATICS" to "Maths",
        "APPLICATIONS" to "Apps",
        "COMMUNICATION" to "Comm",
        "NETWORKING" to "Net",
        "NETWORKS" to "Net",
        "DISTRIBUTED" to "Dist",
        "SYSTEM" to "Sys",
        "SYSTEMS" to "Sys",
        "INTRODUCTION" to "Intro"
    )

    /**
     * Converts a long official course title (e.g. "DATA COMMUNICATION AND NETWORKING")
     * into a compact badge-friendly short form ("DCN"). Preserves short labels and course codes.
     */
    fun format(fullName: String, rawName: String = ""): String {
        val primary = fullName.trim().ifBlank { rawName.trim() }
        if (primary.isBlank()) return ""

        val cleanedInput = cleanCourseTitle(primary)
        if (cleanedInput.isBlank()) return primary

        val upperExact = cleanedInput.uppercase()
        if (COURSE_CODE_REGEX.matches(upperExact)) {
            return upperExact
        }

        // Preserve already concise labels, formatting all-caps single words cleanly (not codes/acronyms)
        if (cleanedInput.length <= 10 && !looksAllUpperMultiWord(cleanedInput)) {
            if (upperExact in PRESERVED_ACRONYMS) return upperExact
            if (cleanedInput == upperExact && cleanedInput.all { it.isLetter() }) {
                return titleWord(cleanedInput)
            }
            return cleanedInput
        }

        val normalizedSpace = cleanedInput
            .replace("&", " AND ")
            .replace("/", " ")
            .replace("+", " ")
            .replace(Regex("""[–—-]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val rawTokens = normalizedSpace
            .split(' ')
            .map { it.trim(',', '.', ':', ';', '(', ')') }
            .filter { it.isNotEmpty() }
            .toMutableList()
        if (rawTokens.isEmpty()) return cleanedInput

        var isLab = false
        if (rawTokens.size >= 2 && rawTokens.last().uppercase() in LAB_WORDS) {
            isLab = true
            rawTokens.removeAt(rawTokens.lastIndex)
        }

        var partSuffix = ""
        if (rawTokens.size >= 2 && ROMAN_OR_PART_REGEX.matches(rawTokens.last().uppercase())) {
            partSuffix = " ${rawTokens.removeAt(rawTokens.lastIndex).uppercase()}"
        }

        val contentWords = rawTokens
            .map { it.uppercase() }
            .filter { it !in STOP_WORDS }

        if (contentWords.isEmpty()) return cleanedInput

        val canonicalKey = contentWords.joinToString(" ")
        val canonicalHit = CANONICAL_CORE_MAP[canonicalKey]
        if (canonicalHit != null) {
            return appendSuffixes(canonicalHit, partSuffix, isLab)
        }

        val coreShort = buildCoreShortName(contentWords, normalizedSpace)
        return appendSuffixes(coreShort, partSuffix, isLab)
    }

    private fun buildCoreShortName(contentWords: List<String>, normalizedSpace: String): String {
        val last = contentWords.last()

        // Pattern like "RESEARCH METHODOLOGY AND IPR" -> "RM & IPR"
        if (contentWords.size >= 3 && last in PRESERVED_ACRONYMS && normalizedSpace.contains(" AND ", ignoreCase = true)) {
            val prefix = contentWords.dropLast(1)
            val prefixShort = if (prefix.size == 1) titleWord(prefix[0]) else prefix.joinToString("") { it.take(1) }
            val joined = "$prefixShort & $last"
            if (joined.length <= 11) return joined
        }

        // Pattern like "<Topic> PROJECT"
        if (last == "PROJECT" && contentWords.size >= 2) {
            val base = contentWords.dropLast(1)
            return if (base.size == 1) {
                "${titleWord(base[0]).take(6)} Proj"
            } else {
                abbreviateTwoOrMoreWords(base)
            }
        }

        return when (contentWords.size) {
            1 -> {
                val w = contentWords[0]
                if (w in PRESERVED_ACRONYMS) w else titleWord(w).take(11)
            }
            2 -> abbreviateTwoWords(contentWords[0], contentWords[1])
            else -> contentWords.take(5).joinToString("") { it.take(1) }
        }
    }

    private fun abbreviateTwoOrMoreWords(words: List<String>): String {
        if (words.size == 2) return abbreviateTwoWords(words[0], words[1])
        return words.take(5).joinToString("") { it.take(1) }
    }

    private fun abbreviateTwoWords(w1: String, w2: String): String {
        val t1 = titleWord(w1)
        val t2 = titleWord(w2)
        if ("$t1 $t2".length <= 10) return "$t1 $t2"

        if (w2 in PRESERVED_ACRONYMS) {
            val candidate = "$t1 $w2"
            if (candidate.length <= 11) return candidate
            val stemmed = "${STEM_ABBREVIATIONS[w1] ?: t1.take(4)} $w2"
            if (stemmed.length <= 11) return stemmed
        }

        if (w2 in GENERIC_SUFFIX_WORDS) {
            val stem2 = STEM_ABBREVIATIONS[w2]
            if (w1.length <= 5 && stem2 != null && "$t1 $stem2".length <= 10) {
                return "$t1 $stem2"
            }
            if (w1.length <= 11) return t1
        }

        val stem1 = STEM_ABBREVIATIONS[w1]
        val stem2 = STEM_ABBREVIATIONS[w2]
        if (stem1 != null || stem2 != null) {
            val left = stem1 ?: t1
            val right = stem2 ?: t2
            val stemmed = "$left $right"
            if (stemmed.length <= 11) return stemmed
        }

        return "${w1.take(1)}${w2.take(1)}"
    }

    private fun appendSuffixes(base: String, partSuffix: String, isLab: Boolean): String {
        val sb = StringBuilder(base)
        if (partSuffix.isNotEmpty() && !base.endsWith(partSuffix)) {
            sb.append(partSuffix)
        }
        if (isLab && !base.endsWith("Lab", ignoreCase = true)) {
            sb.append(" Lab")
        }
        return sb.toString()
    }

    private fun cleanCourseTitle(raw: String): String {
        var text = raw.replace(Regex("""\s+"""), " ").trim()
        // Strip trailing parenthetical code like "Machine Learning (BAI503)"
        text = text.replace(Regex("""\s*\([^)]{2,12}\)\s*$"""), "").trim()
        // Strip leading code prefix like "BCS501 - Software Engineering"
        text = text.replace(
            Regex("""^(?:\d{2}[A-Z]{2,5}\d{1,3}[A-Z]?|[A-Z]{2,6}\d{2,4}[A-Z]?)\s*[-–:]\s*"""),
            ""
        ).trim()
        return text.ifBlank { raw.trim() }
    }

    private fun looksAllUpperMultiWord(text: String): Boolean {
        return text.contains(' ') && text == text.uppercase()
    }

    private fun titleWord(word: String): String {
        if (word in PRESERVED_ACRONYMS) return word
        val lower = word.lowercase()
        return lower.replaceFirstChar { it.titlecase() }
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
