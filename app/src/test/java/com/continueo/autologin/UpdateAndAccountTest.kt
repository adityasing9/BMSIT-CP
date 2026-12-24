package com.continueo.autologin

import com.continueo.autologin.automation.AttendanceExtractor
import com.continueo.autologin.automation.StudentPhotoExtractor
import com.continueo.autologin.models.AccountProfile
import com.continueo.autologin.models.AttendanceSnapshot
import com.continueo.autologin.models.AttendanceStatus
import com.continueo.autologin.models.Credentials
import com.continueo.autologin.models.ScheduleDay
import com.continueo.autologin.models.ScheduleEntry
import com.continueo.autologin.models.ScheduleTimelineHelper
import com.continueo.autologin.models.SectionSchedule
import com.continueo.autologin.models.SubjectAttendance
import com.continueo.autologin.models.SubjectNameFormatter
import com.continueo.autologin.security.IaMarksHelper
import com.continueo.autologin.security.IaSubject
import com.continueo.autologin.security.StudentPhotoStore
import com.continueo.autologin.ui.theme.ColorAccent
import com.continueo.autologin.ui.theme.ThemeManager
import com.continueo.autologin.ui.viewmodels.LoginNotificationCoordinator
import com.continueo.autologin.utils.AttendanceUiHelper
import com.continueo.autologin.utils.DisplayRefreshRateHelper
import com.continueo.autologin.utils.FeedbackCategory
import com.continueo.autologin.utils.FeedbackManager
import com.continueo.autologin.utils.RefreshRateCandidate
import com.continueo.autologin.utils.RefreshRateMismatchKind
import com.continueo.autologin.utils.RemoteAnnouncement
import com.continueo.autologin.utils.UpdateManager
import com.continueo.autologin.widget.LiveIconWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateAndAccountTest {

    @Test
    fun testVersionComparison() {
        assertTrue(UpdateManager.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(UpdateManager.isNewerVersion("1.1.0", "1.0.0"))
        assertTrue(UpdateManager.isNewerVersion("v2.0.0", "1.9.9"))
        assertTrue(UpdateManager.isNewerVersion("V1.0.5", "1.0.4"))

        assertFalse(UpdateManager.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(UpdateManager.isNewerVersion("0.9.9", "1.0.0"))
        assertFalse(UpdateManager.isNewerVersion("1.0.0", "1.0.1"))
        assertFalse(UpdateManager.isNewerVersion("1.0", "1.0.0"))
    }

    @Test
    fun testAccountProfileDisplayNameAndMasking() {
        val creds = Credentials(
            usn = "1BM22CS001",
            dobDay = "01",
            dobMonth = "01",
            dobYear = "2004",
            idCardNumber = "ID123456"
        )

        val accountWithLabel = AccountProfile(
            label = "Aditya",
            credentials = creds
        )
        assertEquals("Aditya", accountWithLabel.getDisplayName())
        assertTrue(accountWithLabel.maskedSummary().contains("Aditya"))
        assertTrue(accountWithLabel.maskedSummary().contains("1B***01"))

        val accountWithoutLabel = AccountProfile(
            label = "",
            credentials = creds
        )
        assertEquals("1BM22CS001", accountWithoutLabel.getDisplayName())
        assertTrue(accountWithoutLabel.maskedSummary().contains("1B***01"))
    }

    @Test
    fun testFeedbackEmailValidation() {
        assertTrue(FeedbackManager.isValidEmail("student@bmsit.in"))
        assertFalse(FeedbackManager.isValidEmail("+919876543210"))
        assertFalse(FeedbackManager.isValidEmail(""))
    }

    @Test
    fun testFeedbackPayloadAnonymousAndWithEmail() {
        val anonPayload = FeedbackManager.buildPayloadFields(
            accessKey = "test-key",
            category = FeedbackCategory.COMPLAINT,
            subject = "",
            message = "Marks page table alignment",
            contact = "",
            appVersion = "1.2.15",
            androidVersion = "Android 14 (API 34)",
            deviceModel = "Pixel 8",
            includeDeviceInfo = false
        )
        assertEquals("test-key", anonPayload["access_key"])
        assertEquals("BMSIT CP [Complaint]: Complaint", anonPayload["subject"])
        assertEquals("Anonymous", anonPayload["contact"])
        assertFalse(anonPayload.containsKey("email"))
        assertFalse(anonPayload.containsKey("app_version"))
        assertFalse(anonPayload.containsKey("usn"))

        val emailPayload = FeedbackManager.buildPayloadFields(
            accessKey = "test-key",
            category = FeedbackCategory.BUG,
            subject = "Login timeout",
            message = "Stuck on ID page",
            contact = "student@bmsit.in",
            appVersion = "1.2.15",
            androidVersion = "Android 14 (API 34)",
            deviceModel = "Pixel 8",
            includeDeviceInfo = true
        )
        assertEquals("student@bmsit.in", emailPayload["email"])
        assertEquals("student@bmsit.in", emailPayload["replyto"])
        assertEquals("v1.2.15", emailPayload["app_version"])
        assertEquals("Pixel 8", emailPayload["device"])
    }

    @Test
    fun testSubjectAttendanceClampingAndThresholds() {
        val safe = SubjectAttendance("Algorithms", 85)
        val over = SubjectAttendance("Operating Systems", 120)
        val warnHigh = SubjectAttendance("Networks", 84)
        val warnLow = SubjectAttendance("DBMS", 75)
        val danger = SubjectAttendance("Math", 74)
        val negative = SubjectAttendance("Lab", -5)

        assertEquals(AttendanceStatus.SAFE, safe.status)
        assertEquals(100, over.clampedPercentage)
        assertEquals(AttendanceStatus.SAFE, over.status)

        assertEquals(AttendanceStatus.WARNING, warnHigh.status)
        assertEquals(AttendanceStatus.WARNING, warnLow.status)

        assertEquals(AttendanceStatus.DANGER, danger.status)
        assertEquals(0, negative.clampedPercentage)
        assertEquals(AttendanceStatus.DANGER, negative.status)
    }

    @Test
    fun testAttendanceSnapshotOverallAndHasData() {
        val explicitOverall = AttendanceSnapshot(
            accountId = "acc-1",
            accountName = "Aditya",
            overallPercentage = 104,
            subjects = listOf(SubjectAttendance("CS101", 80)),
            updatedAtMillis = 123456L
        )
        assertEquals(100, explicitOverall.displayOverallPercentage)
        assertTrue(explicitOverall.hasData)

        val derivedOverall = AttendanceSnapshot(
            accountId = "acc-2",
            accountName = "Student",
            overallPercentage = null,
            subjects = listOf(
                SubjectAttendance("Sub 1", 90),
                SubjectAttendance("Sub 2", 80),
                SubjectAttendance("Sub 3", 70)
            ),
            updatedAtMillis = 123456L
        )
        assertEquals(80, derivedOverall.displayOverallPercentage)
        assertTrue(derivedOverall.hasData)

        val overallOnly = AttendanceSnapshot(
            accountId = "acc-3",
            accountName = "Student",
            overallPercentage = 78,
            subjects = emptyList(),
            updatedAtMillis = 123456L
        )
        assertTrue(overallOnly.hasData)

        val empty = AttendanceSnapshot(
            accountId = "acc-4",
            accountName = "Student",
            overallPercentage = null,
            subjects = emptyList(),
            updatedAtMillis = 0L
        )
        assertNull(empty.displayOverallPercentage)
        assertFalse(empty.hasData)
    }

    @Test
    fun testAttendanceExtractorUnquotingAndBlankGuard() {
        val quoted = "\"{\\\"found\\\":true,\\\"overallPercentage\\\":88}\""
        assertEquals(
            "{\"found\":true,\"overallPercentage\":88}",
            AttendanceExtractor.unquoteEvaluateJavascriptResult(quoted)
        )

        val escapedUnicodeAndSlash = """"{\"name\":\"CS\u0026E\/AI\",\"pct\":91}""""
        assertEquals(
            """{"name":"CS&E/AI","pct":91}""",
            AttendanceExtractor.unquoteEvaluateJavascriptResult(escapedUnicodeAndSlash)
        )

        val raw = "{\"found\":false}"
        assertEquals(raw, AttendanceExtractor.unquoteEvaluateJavascriptResult(raw))

        assertNull(AttendanceExtractor.parseExtractedJson("", "acc-1", "Student"))
        assertNull(AttendanceExtractor.parseExtractedJson("   ", "acc-1", "Student"))
        assertNull(AttendanceExtractor.parseExtractedJson("null", "acc-1", "Student"))
    }

    @Test
    fun testNotificationSummarySortingThresholdsAndShouldPost() {
        val snapshot = AttendanceSnapshot(
            accountId = "acc-1",
            accountName = "Aaditya Singh",
            overallPercentage = null,
            subjects = listOf(
                SubjectAttendance("BCS501", 88),
                SubjectAttendance("BAI502", 79),
                SubjectAttendance("BAI503", 68),
                SubjectAttendance("BAIL504", 95)
            ),
            updatedAtMillis = 1_000_000L
        )

        val summary85 = AttendanceUiHelper.buildAlertSummary(snapshot, thresholdPercent = 85)
        assertEquals(68, summary85.sortedSubjects.first().clampedPercentage)
        assertEquals("BAI503", summary85.lowestSubject?.name)
        assertEquals(2, summary85.belowThresholdCount)
        assertEquals(1, summary85.dangerCount)
        assertEquals(AttendanceStatus.DANGER, summary85.severity)
        assertEquals("SHORTAGE", summary85.badgeText)

        val safeSnapshot = AttendanceSnapshot(
            accountId = "acc-2",
            accountName = "Student",
            overallPercentage = null,
            subjects = listOf(
                SubjectAttendance("BCS501", 90),
                SubjectAttendance("BAI502", 86)
            ),
            updatedAtMillis = 1_000_000L
        )
        assertTrue(AttendanceUiHelper.shouldPostNotification(safeSnapshot, onlyBelowThreshold = false, thresholdPercent = 85))
        assertFalse(AttendanceUiHelper.shouldPostNotification(safeSnapshot, onlyBelowThreshold = true, thresholdPercent = 85))
        assertTrue(AttendanceUiHelper.shouldPostNotification(snapshot, onlyBelowThreshold = true, thresholdPercent = 75))
    }

    @Test
    fun testSafeAccountNameMaskingForNotificationsAndWidget() {
        val creds = Credentials("1TD24AI002", "01", "01", "2006", "ID999")
        val unnamed = AccountProfile(id = "a1", label = "1TD24AI002", credentials = creds)
        val named = AccountProfile(id = "a2", label = "Aaditya Singh", credentials = creds)
        val list = listOf(unnamed, named)

        assertEquals("1T***02 (1/2)", AttendanceUiHelper.formatSafeAccountName(unnamed, list))
        assertEquals("Aaditya Singh (2/2)", AttendanceUiHelper.formatSafeAccountName(named, list))
        assertEquals("Aaditya Singh", AttendanceUiHelper.formatSafeAccountName(named, listOf(named)))
    }

    @Test
    fun testRemoteAnnouncementTargetingAndDedupe() {
        val notice = RemoteAnnouncement(
            id = "exam-notice-1",
            enabled = true,
            title = "Portal Maintenance",
            message = "BMSIT portal maintenance tonight",
            actionUrl = "https://bmsit-cp-web.vercel.app",
            minVersionCode = 20,
            maxVersionCode = 30
        )

        assertTrue(notice.shouldDeliver(currentVersionCode = 23, lastSeenId = ""))
        assertFalse(notice.shouldDeliver(currentVersionCode = 23, lastSeenId = "exam-notice-1"))
        assertFalse(notice.shouldDeliver(currentVersionCode = 19, lastSeenId = ""))
        assertFalse(notice.shouldDeliver(currentVersionCode = 31, lastSeenId = ""))
        assertFalse(notice.copy(enabled = false).shouldDeliver(currentVersionCode = 23, lastSeenId = ""))
        assertEquals("https://bmsit-cp-web.vercel.app", notice.sanitizedActionUrl())
        assertEquals("", notice.copy(actionUrl = "javascript:alert(1)").sanitizedActionUrl())
    }

    @Test
    fun testDailySyncReminderConditionsAndDelay() {
        val nowMillis = 1_764_246_000_000L
        val todayKey = AttendanceUiHelper.toLocalDayKey(nowMillis)
        val yesterdayMillis = nowMillis - 86_400_000L

        assertFalse(
            AttendanceUiHelper.shouldSendDailySyncReminder(
                hasAccount = false,
                snapshotUpdatedAtMillis = 0L,
                nowMillis = nowMillis,
                lastReminderDayKey = ""
            )
        )
        assertFalse(
            AttendanceUiHelper.shouldSendDailySyncReminder(
                hasAccount = true,
                snapshotUpdatedAtMillis = nowMillis,
                nowMillis = nowMillis,
                lastReminderDayKey = ""
            )
        )
        assertFalse(
            AttendanceUiHelper.shouldSendDailySyncReminder(
                hasAccount = true,
                snapshotUpdatedAtMillis = yesterdayMillis,
                nowMillis = nowMillis,
                lastReminderDayKey = todayKey
            )
        )
        assertTrue(
            AttendanceUiHelper.shouldSendDailySyncReminder(
                hasAccount = true,
                snapshotUpdatedAtMillis = yesterdayMillis,
                nowMillis = nowMillis,
                lastReminderDayKey = ""
            )
        )

        val delayMs = AttendanceUiHelper.computeInitialDelayMillis(nowMillis, targetHour = 18, targetMinute = 0)
        assertTrue(delayMs in 60_000L..86_400_000L)
    }

    @Test
    fun testScheduleDayParsingAndTimeFormatting() {
        assertEquals(ScheduleDay.MONDAY, ScheduleDay.fromCode("mon"))
        assertEquals(ScheduleDay.SATURDAY, ScheduleDay.fromCode("Saturday"))
        assertEquals(ScheduleDay.SUNDAY, ScheduleDay.fromCode("SUN"))
        assertNull(ScheduleDay.fromCode("FUNDAY"))

        assertEquals(540, ScheduleTimelineHelper.parseTime24h("09:00"))
        assertEquals(825, ScheduleTimelineHelper.parseTime24h("13:45"))
        assertNull(ScheduleTimelineHelper.parseTime24h("25:00"))
        assertNull(ScheduleTimelineHelper.parseTime24h("09:65"))

        assertEquals("9:00 AM", ScheduleTimelineHelper.formatTime12h(540))
        assertEquals("1:45p", ScheduleTimelineHelper.formatCompactTime12h(825))
    }

    @Test
    fun testScheduleTimelineResolutionAndCountdowns() {
        val monMorning = ScheduleEntry(
            id = "e1",
            day = ScheduleDay.MONDAY,
            courseCode = "BCS501",
            subjectName = "Software Engineering",
            room = "B-204",
            startMinutes = 9 * 60,
            endMinutes = 9 * 60 + 55
        )
        val monMid = ScheduleEntry(
            id = "e2",
            day = ScheduleDay.MONDAY,
            courseCode = "BAI502",
            subjectName = "Data Comm",
            room = "B-204",
            startMinutes = 11 * 60 + 5,
            endMinutes = 12 * 60
        )
        val tueMorning = ScheduleEntry(
            id = "e3",
            day = ScheduleDay.TUESDAY,
            courseCode = "BAI503",
            startMinutes = 9 * 60,
            endMinutes = 9 * 60 + 55
        )
        val schedule = SectionSchedule(
            sectionLabel = "SEM 05 SEC B",
            entries = listOf(tueMorning, monMid, monMorning)
        )
        assertEquals(0.5f, ScheduleTimelineHelper.computeClassProgressFraction(540, 600, 570), 0.01f)
        assertEquals(0f, ScheduleTimelineHelper.computeClassProgressFraction(540, 600, 500), 0.01f)
        assertEquals(1f, ScheduleTimelineHelper.computeClassProgressFraction(540, 600, 650), 0.01f)

        val live = ScheduleTimelineHelper.resolveTimeline(schedule, ScheduleDay.MONDAY, nowMinutes = 9 * 60 + 20)
        assertEquals("LIVE NOW", live.statusBadge)
        assertEquals("e1", live.currentClass?.id)
        assertEquals("e2", live.nextClass?.id)
        assertFalse(live.isPreviewNextDay)

        val upcoming = ScheduleTimelineHelper.resolveTimeline(schedule, ScheduleDay.MONDAY, nowMinutes = 10 * 60 + 45)
        assertEquals("UP NEXT", upcoming.statusBadge)
        assertNull(upcoming.currentClass)
        assertEquals("e2", upcoming.nextClass?.id)

        val done = ScheduleTimelineHelper.resolveTimeline(schedule, ScheduleDay.MONDAY, nowMinutes = 16 * 60)
        assertEquals("DONE TODAY", done.statusBadge)
        assertNull(done.currentClass)
        assertEquals("e3", done.nextClass?.id)

        val sunday = ScheduleTimelineHelper.resolveTimeline(schedule, ScheduleDay.SUNDAY, nowMinutes = 10 * 60)
        assertTrue(sunday.isPreviewNextDay)
        assertEquals(ScheduleDay.MONDAY, sunday.displayDay)
        assertEquals("NEXT • MON", sunday.statusBadge)
        assertEquals("e1", sunday.nextClass?.id)
    }

    @Test
    fun testScheduleAttendanceMatching() {
        val snapshot = AttendanceSnapshot(
            accountId = "acc-1",
            accountName = "Aaditya",
            overallPercentage = null,
            subjects = listOf(
                SubjectAttendance("BCS501", 88),
                SubjectAttendance("BAI502", 79)
            ),
            updatedAtMillis = 123456L
        )
        val matchedCode = ScheduleEntry(
            id = "c1",
            day = ScheduleDay.MONDAY,
            courseCode = "BCS501",
            startMinutes = 540,
            endMinutes = 595
        )
        val matchedPrefix = ScheduleEntry(
            id = "c2",
            day = ScheduleDay.MONDAY,
            courseCode = "BAI502 - Lab",
            startMinutes = 600,
            endMinutes = 655
        )
        val unmatched = ScheduleEntry(
            id = "c3",
            day = ScheduleDay.MONDAY,
            courseCode = "BRMK507",
            startMinutes = 700,
            endMinutes = 755
        )

        assertEquals(88, ScheduleTimelineHelper.attendanceForClass(matchedCode, snapshot)?.clampedPercentage)
        assertEquals(79, ScheduleTimelineHelper.attendanceForClass(matchedPrefix, snapshot)?.clampedPercentage)
        assertNull(ScheduleTimelineHelper.attendanceForClass(unmatched, snapshot))
    }

    @Test
    fun testZeroPercentSubjectsExcludedFromAverageAndAlerts() {
        val mixedZeroSnapshot = AttendanceSnapshot(
            accountId = "acc-zero-mix",
            accountName = "Aaditya",
            overallPercentage = null,
            subjects = listOf(
                SubjectAttendance("BCS501", 90),
                SubjectAttendance("BAI502", 86),
                SubjectAttendance("BAI506", 0),
                SubjectAttendance("BAIP508", 0)
            ),
            updatedAtMillis = 1_000_000L
        )
        assertEquals(2, mixedZeroSnapshot.activeSubjects.size)
        assertEquals(88, mixedZeroSnapshot.displayOverallPercentage)

        val summary = AttendanceUiHelper.buildAlertSummary(mixedZeroSnapshot, thresholdPercent = 85)
        assertEquals(88, summary.overallPercentage)
        assertEquals(0, summary.belowThresholdCount)
        assertEquals(0, summary.dangerCount)
        assertEquals("BAI502", summary.lowestSubject?.name)
        assertEquals(2, summary.sortedSubjects.size)
        assertEquals(AttendanceStatus.SAFE, summary.severity)
        assertEquals("ON TRACK", summary.badgeText)
        assertFalse(AttendanceUiHelper.shouldPostNotification(mixedZeroSnapshot, onlyBelowThreshold = true, thresholdPercent = 85))

        val explicitZeroOverallSnapshot = mixedZeroSnapshot.copy(overallPercentage = 0)
        assertEquals(88, explicitZeroOverallSnapshot.displayOverallPercentage)

        val allZeroSnapshot = AttendanceSnapshot(
            accountId = "acc-all-zero",
            accountName = "Student",
            overallPercentage = null,
            subjects = listOf(
                SubjectAttendance("BAI506", 0),
                SubjectAttendance("BAIP508", 0)
            ),
            updatedAtMillis = 1_000_000L
        )
        assertEquals(0, allZeroSnapshot.displayOverallPercentage)
        val allZeroSummary = AttendanceUiHelper.buildAlertSummary(allZeroSnapshot, thresholdPercent = 85)
        assertEquals(0, allZeroSummary.belowThresholdCount)
        assertEquals(0, allZeroSummary.dangerCount)
        assertTrue(allZeroSummary.sortedSubjects.isEmpty())
        assertEquals(AttendanceStatus.SAFE, allZeroSummary.severity)
        assertFalse(AttendanceUiHelper.shouldPostNotification(allZeroSnapshot, onlyBelowThreshold = true, thresholdPercent = 85))
        assertTrue(AttendanceUiHelper.shouldPostNotification(allZeroSnapshot, onlyBelowThreshold = false, thresholdPercent = 85))
    }

    @Test
    fun testDisplayRefreshRateSelectionPicksMaxAtNativeResolution() {
        val modes = listOf(
            RefreshRateCandidate(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f),
            RefreshRateCandidate(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f),
            RefreshRateCandidate(modeId = 3, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 144f),
            RefreshRateCandidate(modeId = 4, physicalWidth = 720, physicalHeight = 1600, refreshRate = 165f)
        )

        assertEquals(
            3,
            DisplayRefreshRateHelper.pickHighestModeId(modes, currentWidth = 1080, currentHeight = 2400)
        )
        assertNull(
            DisplayRefreshRateHelper.pickHighestModeId(emptyList(), currentWidth = 1080, currentHeight = 2400)
        )

        val cap60 = DisplayRefreshRateHelper.selectRefreshRate(
            modes,
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = 60
        )
        assertEquals(1, cap60?.preferredModeId)
        assertEquals(60f, cap60?.preferredRefreshRate ?: 0f, 0.01f)

        val pick120 = DisplayRefreshRateHelper.selectRefreshRate(
            modes,
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = 120
        )
        assertEquals(2, pick120?.preferredModeId)
        assertEquals(120f, pick120?.preferredRefreshRate ?: 0f, 0.01f)

        val pick90FallbackOn60And120 = DisplayRefreshRateHelper.selectRefreshRate(
            modes,
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = 90
        )
        assertEquals(1, pick90FallbackOn60And120?.preferredModeId)
        assertEquals(60f, pick90FallbackOn60And120?.preferredRefreshRate ?: 0f, 0.01f)

        val seamlessVrrModes = listOf(
            RefreshRateCandidate(modeId = 10, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f),
            RefreshRateCandidate(
                modeId = 11,
                physicalWidth = 1080,
                physicalHeight = 2400,
                refreshRate = 120f,
                alternativeRefreshRates = listOf(90f, 144f)
            )
        )
        val seamlessPickMax = DisplayRefreshRateHelper.selectRefreshRate(
            seamlessVrrModes,
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = null
        )
        assertEquals(0, seamlessPickMax?.preferredModeId)
        assertEquals(144f, seamlessPickMax?.preferredRefreshRate ?: 0f, 0.01f)

        val seamlessPick90 = DisplayRefreshRateHelper.selectRefreshRate(
            seamlessVrrModes,
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = 90
        )
        assertEquals(0, seamlessPick90?.preferredModeId)
        assertEquals(90f, seamlessPick90?.preferredRefreshRate ?: 0f, 0.01f)

        val pick144On120Panel = DisplayRefreshRateHelper.selectRefreshRate(
            modes.filter { it.refreshRate <= 120f },
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = 144
        )
        assertEquals(2, pick144On120Panel?.preferredModeId)
        assertEquals(120f, pick144On120Panel?.preferredRefreshRate ?: 0f, 0.01f)

        assertEquals(
            listOf(60, 90, 120, 144),
            DisplayRefreshRateHelper.collectSupportedHz(seamlessVrrModes, 1080, 2400)
        )

        val seamlessOverride60 = DisplayRefreshRateHelper.selectRefreshRate(
            modes,
            currentWidth = 1080,
            currentHeight = 2400,
            targetHz = 60,
            preferSeamlessOnly = true
        )
        assertEquals(0, seamlessOverride60?.preferredModeId)
        assertEquals(60f, seamlessOverride60?.preferredRefreshRate ?: 0f, 0.01f)

        assertEquals(
            RefreshRateMismatchKind.LOCKED_HIGHER,
            DisplayRefreshRateHelper.evaluateMismatch(
                activeHz = 120,
                desiredEffectiveHz = 60,
                maxSupportedHz = 144,
                unsupportedMode = false
            )
        )
        assertEquals(
            RefreshRateMismatchKind.CAPPED_LOWER,
            DisplayRefreshRateHelper.evaluateMismatch(
                activeHz = 120,
                desiredEffectiveHz = 144,
                maxSupportedHz = 144,
                unsupportedMode = false
            )
        )
        assertEquals(
            RefreshRateMismatchKind.NONE,
            DisplayRefreshRateHelper.evaluateMismatch(
                activeHz = 120,
                desiredEffectiveHz = 120,
                maxSupportedHz = 144,
                unsupportedMode = false
            )
        )
    }

    @Test
    fun testLoginNotificationFiresOnlyOncePerLoginSession() {
        val coordinator = LoginNotificationCoordinator()
        assertFalse(coordinator.shouldSyncForSession())
        assertFalse(coordinator.consumeNotificationPermit())

        val firstSession = coordinator.beginNewLoginSession()
        assertTrue(coordinator.shouldSyncForSession(firstSession))
        assertTrue(coordinator.consumeToastPermit(firstSession))
        assertFalse(coordinator.consumeToastPermit(firstSession))
        assertTrue(coordinator.consumeNotificationPermit(firstSession))

        // Clicking sub-pages inside Contineo during the same login session must never notify again
        assertFalse(coordinator.shouldSyncForSession(firstSession))
        assertFalse(coordinator.consumeNotificationPermit(firstSession))
        assertFalse(coordinator.consumeNotificationPermit(firstSession))
        assertFalse(coordinator.consumeToastPermit(firstSession))

        // Returning to login form after logout arms one fresh session
        assertTrue(coordinator.markCompletedLoginFormReturn())
        val logoutReloginSession = coordinator.currentSessionId
        assertTrue(coordinator.shouldSyncForSession(logoutReloginSession))
        assertTrue(coordinator.consumeNotificationPermit(logoutReloginSession))
        assertFalse(coordinator.shouldSyncForSession(logoutReloginSession))

        // Explicit new login / retry starts a new session
        val retrySession = coordinator.beginNewLoginSession()
        assertTrue(retrySession > logoutReloginSession)
        assertTrue(coordinator.shouldSyncForSession(retrySession))
        assertTrue(coordinator.consumeNotificationPermit(retrySession))
    }

    @Test
    fun testSubjectShortNameFormattingFromContineoCourseNames() {
        assertEquals("SEPM", SubjectNameFormatter.format("SOFTWARE ENGINEERING & PROJECT MANAGEMENT", "BCS501"))
        assertEquals("DCN", SubjectNameFormatter.format("DATA COMMUNICATION AND NETWORKING", "BAI502"))
        assertEquals("ML", SubjectNameFormatter.format("MACHINE LEARNING", "BAI503"))
        assertEquals("ML Lab", SubjectNameFormatter.format("MACHINE LEARNING LAB", "BAIL504"))
        assertEquals("Mini Proj", SubjectNameFormatter.format("MINI PROJECT", "BAI506"))
        assertEquals("RM & IPR", SubjectNameFormatter.format("RESEARCH METHODOLOGY AND IPR", "BRMK507"))
        assertEquals("Env Sci", SubjectNameFormatter.format("ENVIRONMENTAL SCIENCE PROJECT", "BAIP508"))
        assertEquals("Blockchain", SubjectNameFormatter.format("BLOCKCHAIN TECHNOLOGY", "BAI505A"))

        // Additional common engineering subjects & edge cases
        assertEquals("DBMS", SubjectNameFormatter.format("DATABASE MANAGEMENT SYSTEMS", "BCS403"))
        assertEquals("DBMS Lab", SubjectNameFormatter.format("DATABASE MANAGEMENT SYSTEM LABORATORY", "BCSL404"))
        assertEquals("DSA", SubjectNameFormatter.format("DATA STRUCTURES AND APPLICATIONS", "BCS304"))
        assertEquals("IoT", SubjectNameFormatter.format("INTERNET OF THINGS"))

        // Fallback when only course code exists (cached snapshot before full-name sync)
        assertEquals("BCS501", SubjectNameFormatter.format("", "BCS501"))
        assertEquals("Maths", SubjectNameFormatter.format("", "Maths"))

        // SubjectAttendance.displayName preserves .name for schedule code matching while displaying short form
        val subj = SubjectAttendance(
            name = "BAI502",
            percentage = 78,
            fullName = "DATA COMMUNICATION AND NETWORKING"
        )
        assertEquals("BAI502", subj.name)
        assertEquals("DCN", subj.displayName)
    }

    @Test
    fun testLiveIconStatusThresholds() {
        assertEquals(AttendanceStatus.SAFE, LiveIconWidgetProvider.resolveStatus(null, 85))
        assertEquals(AttendanceStatus.SAFE, LiveIconWidgetProvider.resolveStatus(85, 85))
        assertEquals(AttendanceStatus.SAFE, LiveIconWidgetProvider.resolveStatus(92, 85))
        assertEquals(AttendanceStatus.WARNING, LiveIconWidgetProvider.resolveStatus(79, 85))
        assertEquals(AttendanceStatus.WARNING, LiveIconWidgetProvider.resolveStatus(75, 85))
        assertEquals(AttendanceStatus.DANGER, LiveIconWidgetProvider.resolveStatus(53, 85))
        assertEquals(AttendanceStatus.DANGER, LiveIconWidgetProvider.resolveStatus(0, 85))

        // Lowered 75% threshold flips 79% from WARNING to SAFE
        assertEquals(AttendanceStatus.SAFE, LiveIconWidgetProvider.resolveStatus(79, 75))
        assertEquals(AttendanceStatus.DANGER, LiveIconWidgetProvider.resolveStatus(74, 75))
    }

    @Test
    fun testNotificationAndWidgetVisualAccentMapping() {
        val styles = ColorAccent.entries.map { ThemeManager.styleForAccent(it) }
        assertEquals(ColorAccent.entries.size, styles.map { it.auroraBgRes }.distinct().size)
        assertEquals(ColorAccent.entries.size, styles.map { it.primaryButtonBgRes }.distinct().size)
        assertEquals(ColorAccent.entries.size, styles.map { it.tintArgb }.distinct().size)
        assertEquals(R.drawable.bg_notif_aurora_purple, ThemeManager.styleForAccent(ColorAccent.PURPLE).auroraBgRes)
    }

    @Test
    fun testIaMarksBestTwoOfThreeAndSanitization() {
        val sepm = IaSubject(id = "s1", name = "SEPM", reducedMax = 30.0, courseCode = "BCS501")
        val dcn = IaSubject(id = "s2", name = "DCN", reducedMax = 20.0, courseCode = "BAI502")
        val remoteDcn = SubjectAttendance(
            name = "BAI502",
            percentage = 78,
            fullName = "DATA COMMUNICATION AND NETWORKING"
        )
        assertTrue(dcn.matchesContineo(remoteDcn))
        assertFalse(sepm.matchesContineo(remoteDcn))
        assertEquals(40.0, sepm.maxPerIa, 0.001)

        // Empty subject
        val emptyCalc = IaMarksHelper.calculate(sepm)
        assertFalse(emptyCalc.hasAnyMark)
        assertTrue(emptyCalc.bestTwoIndices.isEmpty())
        assertNull(emptyCalc.droppedIndex)
        assertEquals(0.0, emptyCalc.exactReduced, 0.001)

        // Best 2 of 3 (SEPM: 36, 28, 38 -> top 2 & 0 dropped 1 -> 74/80*30 = 27.75 -> 28)
        val sepmCalc = IaMarksHelper.calculate(sepm.copy(ia1 = 36.0, ia2 = 28.0, ia3 = 38.0))
        assertTrue(sepmCalc.hasAnyMark)
        assertEquals(setOf(0, 2), sepmCalc.bestTwoIndices)
        assertEquals(1, sepmCalc.droppedIndex)
        assertEquals(27.75, sepmCalc.exactReduced, 0.001)
        assertEquals(28, sepmCalc.roundedReduced)
        assertEquals("(38 + 36) / 80 × 30", sepmCalc.formulaText)

        // DCN (20 max reduced): 32, 35, 24 -> 67/80*20 = 16.75 -> 17
        val dcnCalc = IaMarksHelper.calculate(dcn.copy(ia1 = 32.0, ia2 = 35.0, ia3 = 24.0))
        assertEquals(setOf(0, 1), dcnCalc.bestTwoIndices)
        assertEquals(2, dcnCalc.droppedIndex)
        assertEquals(16.75, dcnCalc.exactReduced, 0.001)
        assertEquals(17, dcnCalc.roundedReduced)

        // Updating maxPerIa clamps existing marks cleanly
        val updated = IaMarksHelper.updateSubjectConfigInList(
            subjects = listOf(sepm.copy(ia1 = 36.0, ia2 = 28.0, ia3 = 38.0)),
            subjectId = "s1",
            name = "SEPM",
            reducedMax = 25.0,
            maxPerIa = 30.0
        ).first()
        assertEquals(25.0, updated.reducedMax, 0.001)
        assertEquals(30.0, updated.maxPerIa, 0.001)
        assertEquals(30.0, updated.ia1 ?: 0.0, 0.001)
        assertEquals(28.0, updated.ia2 ?: 0.0, 0.001)
        assertEquals(30.0, updated.ia3 ?: 0.0, 0.001)

        // Partial marks (only 2 entered): keeps both entered selected and drops blank slot
        val partialCalc = IaMarksHelper.calculate(IaSubject("p", "Custom", 40.0, 30.0, ia1 = 30.0, ia2 = null, ia3 = 34.0))
        assertEquals(setOf(0, 2), partialCalc.bestTwoIndices)
        assertEquals(1, partialCalc.droppedIndex)
        assertEquals(24.0, partialCalc.exactReduced, 0.001)

        // Summary across sample marks on user-configured subjects
        val sampled = IaMarksHelper.applySampleMarks(listOf(sepm, dcn))
        val summary = IaMarksHelper.summarize(sampled.map { IaMarksHelper.calculate(it) })
        assertEquals(50.0, summary.totalMaxReduced, 0.001)
        assertEquals(2, summary.filledSubjectCount)
        assertTrue(summary.totalReducedExact > 0.0)
        assertTrue(summary.overallPercentage in 0.0..100.0)

        // Legacy empty defaults from v1.2.44 are stripped while filled & user-added subjects stay
        val legacyMix = listOf(
            IaSubject(id = "default_rm_ipr", name = "RM IPR", reducedMax = 30.0),
            IaSubject(id = "default_sepm", name = "SEPM", reducedMax = 30.0, ia1 = 32.0),
            IaSubject(id = "user_uuid_1", name = "DIW", reducedMax = 20.0, courseCode = "BCS508")
        )
        val cleanedLegacy = IaMarksHelper.stripLegacyEmptyDefaults(legacyMix)
        assertEquals(listOf("default_sepm", "user_uuid_1"), cleanedLegacy.map { it.id })

        // Input sanitization (0..40)
        assertEquals("", IaMarksHelper.sanitizeMarkInput("", 40.0))
        assertEquals("0.", IaMarksHelper.sanitizeMarkInput(".", 40.0))
        assertEquals("35.5", IaMarksHelper.sanitizeMarkInput("35.5", 40.0))
        assertEquals("40", IaMarksHelper.sanitizeMarkInput("40", 40.0))
        assertNull(IaMarksHelper.sanitizeMarkInput("40.5", 40.0))
        assertNull(IaMarksHelper.sanitizeMarkInput("41", 40.0))
        assertNull(IaMarksHelper.sanitizeMarkInput("-5", 40.0))
        assertNull(IaMarksHelper.sanitizeMarkInput("12a", 40.0))
    }

    @Test
    fun testStudentPhotoParserAndKeyHashing() {
        // Valid inline data URL + HTTPS URL pass validation
        val parsed = StudentPhotoExtractor.validateExtractedFields(
            found = true,
            rawUrl = "https://student.bmsit.ac.in/uploads/1BY23AI001.jpg",
            rawDataUrl = "data:image/jpeg;base64,/9j/4AAQ",
            score = 22
        )
        assertTrue(parsed.found)
        assertEquals("https://student.bmsit.ac.in/uploads/1BY23AI001.jpg", parsed.url)
        assertEquals("data:image/jpeg;base64,/9j/4AAQ", parsed.dataUrl)
        assertEquals(22, parsed.score)

        // Rejects SVG data URLs & javascript:/file: schemes
        val parsedBad = StudentPhotoExtractor.validateExtractedFields(
            found = true,
            rawUrl = "javascript:alert(1)",
            rawDataUrl = "data:image/svg+xml;base64,PHN2Zz4=",
            score = 10
        )
        assertFalse(parsedBad.found)
        assertEquals("invalid_source", parsedBad.reason)

        // Empty WebView result returns empty cleanly
        assertFalse(StudentPhotoExtractor.parseExtractedResult("null").found)
        assertFalse(StudentPhotoExtractor.parseExtractedResult("").found)

        // Unquotes WebView evaluateJavascript output cleanly (no org.json stub dependency)
        val quoted = "\"{\\\"found\\\":true,\\\"url\\\":\\\"https://student.bmsit.ac.in/photo.jpg\\\"}\""
        assertEquals(
            "{\"found\":true,\"url\":\"https://student.bmsit.ac.in/photo.jpg\"}",
            AttendanceExtractor.unquoteEvaluateJavascriptResult(quoted)
        )

        assertTrue(StudentPhotoExtractor.isAllowedPhotoUrl("https://student.bmsit.ac.in/photo.jpg"))
        assertFalse(StudentPhotoExtractor.isAllowedPhotoUrl("file:///etc/passwd"))
        assertFalse(StudentPhotoExtractor.isAllowedPhotoUrl("data:image/png;base64,abc"))

        assertEquals("/9j/4AAQ", StudentPhotoStore.stripDataUrlBase64("data:image/jpeg;base64,/9j/4AAQ"))
        assertNull(StudentPhotoStore.stripDataUrlBase64("data:image/svg+xml;base64,PHN2Zz4="))

        // Deterministic safe hex key with no path-traversal characters
        val keyA = StudentPhotoStore.hashAccountKey("../weird/account-1")
        val keyB = StudentPhotoStore.hashAccountKey("../weird/account-1")
        assertEquals(keyA, keyB)
        assertEquals(24, keyA.length)
        assertTrue(keyA.all { it in '0'..'9' || it in 'a'..'f' })
    }
}
