package com.lumina.schedule.domain.engine

import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.local.entity.WeekMode
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class PositionedSession(
    val course: CourseEntity,
    val session: CourseSessionEntity,
    val isCurrentWeek: Boolean,
    val columnIndex: Int,
    val columnCount: Int,
    val hasConflict: Boolean,
    val hiddenOverlapCount: Int = 0
)

data class TodaySessionItem(
    val course: CourseEntity,
    val session: CourseSessionEntity,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val startSlotLabel: String,
    val endSlotLabel: String,
    val status: SessionLiveStatus,
    val progress: Float // 0f..1f when ONGOING
)

enum class SessionLiveStatus {
    UPCOMING, ONGOING, FINISHED
}

data class TodaySummary(
    val currentWeek: Int,
    val date: LocalDate,
    val items: List<TodaySessionItem>,
    val ongoingItem: TodaySessionItem?,
    val nextItem: TodaySessionItem?,
    val minutesUntilNext: Long?
)

data class ScheduleStatistics(
    val totalCourses: Int,
    val weeklyPeriodCount: Int,
    val totalCredits: Float,
    val courseHoursBreakdown: List<Pair<CourseEntity, Int>>, // course -> periods per week
    val teacherClassBreakdown: List<Pair<String, Int>>       // targetClass -> periods per week
)

object ScheduleEngine {

    fun parseLocalDate(iso: String, fallback: LocalDate = LocalDate.now()): LocalDate {
        return runCatching { LocalDate.parse(iso) }.getOrDefault(fallback)
    }

    fun parseLocalTime(hhmm: String, fallback: LocalTime = LocalTime.of(8, 0)): LocalTime {
        return runCatching { LocalTime.parse(hhmm) }.getOrDefault(fallback)
    }

    /**
     * Calculates the 1-based current week number relative to [schedule.semesterStartDate].
     * Clamped to [1, schedule.totalWeeks].
     */
    fun calculateCurrentWeek(
        schedule: ScheduleEntity,
        today: LocalDate = LocalDate.now()
    ): Int {
        val startMonday = parseLocalDate(schedule.semesterStartDate, today)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val todayMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val diffWeeks = ChronoUnit.WEEKS.between(startMonday, todayMonday).toInt() + 1
        return diffWeeks.coerceIn(1, schedule.totalWeeks.coerceAtLeast(1))
    }

    /**
     * Returns the Monday..Sunday dates for a given 1-based [weekNumber].
     */
    fun datesForWeek(schedule: ScheduleEntity, weekNumber: Int): List<LocalDate> {
        val startMonday = parseLocalDate(schedule.semesterStartDate)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val targetMonday = startMonday.plusWeeks((weekNumber - 1).toLong())
        return (0L..6L).map { targetMonday.plusDays(it) }
    }

    /**
     * Checks whether [session] is active in the specified 1-based [weekNumber].
     */
    fun isSessionActiveInWeek(session: CourseSessionEntity, weekNumber: Int): Boolean {
        return when (session.weekMode) {
            WeekMode.ALL -> weekNumber in session.startWeek..session.endWeek
            WeekMode.ODD -> weekNumber in session.startWeek..session.endWeek && weekNumber % 2 == 1
            WeekMode.EVEN -> weekNumber in session.startWeek..session.endWeek && weekNumber % 2 == 0
            WeekMode.CUSTOM -> weekNumber in session.customWeekSet()
        }
    }

    /**
     * Checks if two sessions overlap in day, slot range, AND at least one common week.
     */
    fun sessionsConflict(
        a: CourseSessionEntity,
        b: CourseSessionEntity,
        totalWeeks: Int
    ): Boolean {
        if (a.dayOfWeek != b.dayOfWeek) return false
        val slotsOverlap = a.startSlot <= b.endSlot && b.startSlot <= a.endSlot
        if (!slotsOverlap) return false
        return (1..totalWeeks.coerceAtLeast(1)).any { w ->
            isSessionActiveInWeek(a, w) && isSessionActiveInWeek(b, w)
        }
    }

    /**
     * Finds all existing courses/sessions that conflict with the candidate [session].
     */
    fun findConflicts(
        candidate: CourseSessionEntity,
        existingCourses: List<CourseWithSessions>,
        excludeCourseId: Long?,
        totalWeeks: Int
    ): List<Pair<CourseEntity, CourseSessionEntity>> {
        val result = mutableListOf<Pair<CourseEntity, CourseSessionEntity>>()
        for (cws in existingCourses) {
            if (excludeCourseId != null && cws.course.id == excludeCourseId) continue
            for (other in cws.sessions) {
                if (sessionsConflict(candidate, other, totalWeeks)) {
                    result += cws.course to other
                }
            }
        }
        return result
    }

    /**
     * Resolves day-level layout positions for all sessions in a given [dayOfWeek] and [weekNumber].
     * Overlapping sessions are grouped into connected components and assigned side-by-side columns.
     */
    fun resolveDayLayout(
        courses: List<CourseWithSessions>,
        dayOfWeek: Int,
        weekNumber: Int,
        showNonCurrentWeek: Boolean
    ): List<PositionedSession> {
        data class RawItem(
            val course: CourseEntity,
            val session: CourseSessionEntity,
            val isCurrentWeek: Boolean
        )

        val dayItems = courses.flatMap { cws ->
            cws.sessions
                .filter { it.dayOfWeek == dayOfWeek }
                .mapNotNull { session ->
                    val active = isSessionActiveInWeek(session, weekNumber)
                    if (!active && !showNonCurrentWeek) null
                    else RawItem(cws.course, session, active)
                }
        }.sortedWith(
            compareByDescending<RawItem> { it.isCurrentWeek }
                .thenBy { it.session.startSlot }
                .thenByDescending { it.session.endSlot - it.session.startSlot }
        )

        if (dayItems.isEmpty()) return emptyList()

        // If an active session overlaps a non-current-week session, prefer showing active ones prominently;
        // if multiple active sessions overlap, place them side by side with conflict badges.
        val activeItems = dayItems.filter { it.isCurrentWeek }
        val nonActiveCandidates = dayItems.filter { item ->
            !item.isCurrentWeek && activeItems.none { other ->
                other.session.startSlot <= item.session.endSlot &&
                    item.session.startSlot <= other.session.endSlot
            }
        }

        // Collapse overlapping non-current-week items so 3-5 staggered courses don't squish into unreadable slivers.
        // Prefer the earliest upcoming session (>= weekNumber), then earliest overall week.
        fun nextWeekSortKey(session: CourseSessionEntity): Int {
            val activeWeeks = (1..30).filter { isSessionActiveInWeek(session, it) }
            val upcoming = activeWeeks.firstOrNull { it >= weekNumber }
            return upcoming ?: ((activeWeeks.firstOrNull() ?: 99) + 100)
        }

        val sortedNonActive = nonActiveCandidates.sortedWith(
            compareBy<RawItem> { nextWeekSortKey(it.session) }
                .thenBy { it.session.startSlot }
                .thenByDescending { it.session.endSlot - it.session.startSlot }
        )
        val keptNonActive = mutableListOf<RawItem>()
        val hiddenCountMap = mutableMapOf<Int, Int>() // index in keptNonActive -> hidden overlap count

        for (candidate in sortedNonActive) {
            val overlapIdx = keptNonActive.indexOfFirst { rep ->
                rep.session.startSlot <= candidate.session.endSlot &&
                    candidate.session.startSlot <= rep.session.endSlot
            }
            if (overlapIdx == -1) {
                keptNonActive += candidate
            } else {
                hiddenCountMap[overlapIdx] = (hiddenCountMap[overlapIdx] ?: 0) + 1
            }
        }

        data class LayoutNode(val raw: RawItem, val hiddenCount: Int)
        val filtered = activeItems.map { LayoutNode(it, 0) } +
            keptNonActive.mapIndexed { idx, raw -> LayoutNode(raw, hiddenCountMap[idx] ?: 0) }

        // Connected components by slot overlap
        val visited = BooleanArray(filtered.size)
        val positioned = mutableListOf<PositionedSession>()

        for (i in filtered.indices) {
            if (visited[i]) continue
            val component = mutableListOf<LayoutNode>()
            val queue = ArrayDeque<Int>()
            queue.add(i)
            visited[i] = true

            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val cur = filtered[idx]
                component += cur
                for (j in filtered.indices) {
                    if (!visited[j]) {
                        val other = filtered[j]
                        if (cur.raw.session.startSlot <= other.raw.session.endSlot &&
                            other.raw.session.startSlot <= cur.raw.session.endSlot
                        ) {
                            visited[j] = true
                            queue.add(j)
                        }
                    }
                }
            }

            // Greedy interval graph coloring to assign columns
            val sortedComp = component.sortedBy { it.raw.session.startSlot }
            val columnEndSlots = mutableListOf<Int>()
            val assigned = mutableListOf<Pair<LayoutNode, Int>>()

            for (node in sortedComp) {
                var col = columnEndSlots.indexOfFirst { endSlot -> endSlot < node.raw.session.startSlot }
                if (col == -1) {
                    col = columnEndSlots.size
                    columnEndSlots += node.raw.session.endSlot
                } else {
                    columnEndSlots[col] = node.raw.session.endSlot
                }
                assigned += node to col
            }

            val totalCols = columnEndSlots.size.coerceAtLeast(1)
            val activeConflict = totalCols > 1 && component.count { it.raw.isCurrentWeek } > 1

            for ((node, col) in assigned) {
                positioned += PositionedSession(
                    course = node.raw.course,
                    session = node.raw.session,
                    isCurrentWeek = node.raw.isCurrentWeek,
                    columnIndex = col,
                    columnCount = totalCols,
                    hasConflict = activeConflict && node.raw.isCurrentWeek,
                    hiddenOverlapCount = node.hiddenCount
                )
            }
        }

        return positioned.sortedWith(compareBy({ it.session.startSlot }, { it.columnIndex }))
    }

    /**
     * Builds the agenda & live countdown summary for a specific [date] and [nowTime].
     */
    fun buildTodaySummary(
        schedule: ScheduleEntity,
        timeSlots: List<TimeSlotEntity>,
        courses: List<CourseWithSessions>,
        date: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): TodaySummary {
        val currentWeek = calculateCurrentWeek(schedule, date)
        val dayOfWeek = date.dayOfWeek.value // 1..7
        val slotByIndex = timeSlots.associateBy { it.slotIndex }

        val items = courses.flatMap { cws ->
            cws.sessions
                .filter { it.dayOfWeek == dayOfWeek && isSessionActiveInWeek(it, currentWeek) }
                .map { session ->
                    val startSlot = slotByIndex[session.startSlot]
                    val endSlot = slotByIndex[session.endSlot] ?: startSlot
                    val startTime = parseLocalTime(startSlot?.startTime ?: "08:00")
                    val endTime = parseLocalTime(endSlot?.endTime ?: "08:45")

                    val (status, progress) = when {
                        nowTime.isBefore(startTime) -> SessionLiveStatus.UPCOMING to 0f
                        nowTime.isAfter(endTime) -> SessionLiveStatus.FINISHED to 1f
                        else -> {
                            val totalMin = Duration.between(startTime, endTime).toMinutes().coerceAtLeast(1)
                            val elapsedMin = Duration.between(startTime, nowTime).toMinutes().coerceIn(0, totalMin)
                            SessionLiveStatus.ONGOING to (elapsedMin.toFloat() / totalMin.toFloat())
                        }
                    }

                    TodaySessionItem(
                        course = cws.course,
                        session = session,
                        startTime = startTime,
                        endTime = endTime,
                        startSlotLabel = startSlot?.label ?: session.startSlot.toString(),
                        endSlotLabel = endSlot?.label ?: session.endSlot.toString(),
                        status = status,
                        progress = progress
                    )
                }
        }.sortedWith(compareBy({ it.startTime }, { it.session.startSlot }))

        val ongoing = items.firstOrNull { it.status == SessionLiveStatus.ONGOING }
        val next = items.firstOrNull { it.status == SessionLiveStatus.UPCOMING }
        val minutesUntilNext = next?.let {
            Duration.between(nowTime, it.startTime).toMinutes().coerceAtLeast(0)
        }

        return TodaySummary(
            currentWeek = currentWeek,
            date = date,
            items = items,
            ongoingItem = ongoing,
            nextItem = next,
            minutesUntilNext = minutesUntilNext
        )
    }

    /**
     * Computes role-aware weekly statistics for the active schedule in [weekNumber].
     */
    fun computeStatistics(
        schedule: ScheduleEntity,
        courses: List<CourseWithSessions>,
        weekNumber: Int
    ): ScheduleStatistics {
        val breakdown = courses.map { cws ->
            val periods = cws.sessions
                .filter { isSessionActiveInWeek(it, weekNumber) }
                .sumOf { (it.endSlot - it.startSlot + 1).coerceAtLeast(1) }
            cws.course to periods
        }.filter { it.second > 0 }.sortedByDescending { it.second }

        val classBreakdown = if (schedule.roleType == ScheduleRole.TEACHER) {
            breakdown.groupBy { (course, _) ->
                course.targetClass.ifBlank { "未标注班级" }
            }.map { (cls, list) ->
                cls to list.sumOf { it.second }
            }.sortedByDescending { it.second }
        } else {
            emptyList()
        }

        return ScheduleStatistics(
            totalCourses = courses.size,
            weeklyPeriodCount = breakdown.sumOf { it.second },
            totalCredits = courses.sumOf { it.course.credits.toDouble() }.toFloat(),
            courseHoursBreakdown = breakdown,
            teacherClassBreakdown = classBreakdown
        )
    }

    /**
     * Formats role-aware subtitle text for a course card.
     */
    fun cardSubtitle(
        role: ScheduleRole,
        course: CourseEntity,
        session: CourseSessionEntity
    ): String {
        val loc = session.locationOverride.ifBlank { course.location }
        return when (role) {
            ScheduleRole.TEACHER -> listOfNotNull(
                course.targetClass.takeIf { it.isNotBlank() },
                loc.takeIf { it.isNotBlank() }?.let { "@$it" }
            ).joinToString("\n")

            ScheduleRole.K12_STUDENT -> listOfNotNull(
                course.teacher.takeIf { it.isNotBlank() },
                loc.takeIf { it.isNotBlank() && it != "本班教室" }?.let { "@$it" }
            ).joinToString("\n")

            ScheduleRole.UNIVERSITY_STUDENT -> listOfNotNull(
                loc.takeIf { it.isNotBlank() }?.let { "@$it" },
                course.teacher.takeIf { it.isNotBlank() }
            ).joinToString("\n")
        }
    }

    fun formatWeekRule(session: CourseSessionEntity): String {
        return when (session.weekMode) {
            WeekMode.ALL -> "第 ${session.startWeek}-${session.endWeek} 周"
            WeekMode.ODD -> "第 ${session.startWeek}-${session.endWeek} 周（单周）"
            WeekMode.EVEN -> "第 ${session.startWeek}-${session.endWeek} 周（双周）"
            WeekMode.CUSTOM -> {
                val compact = formatWeekSetCompact(session.customWeekSet())
                if (compact.isEmpty()) "未指定周次" else "第 $compact 周"
            }
        }
    }

    /**
     * Parses flexible week expressions like "4-9,11,13-18", "4,9,13,17", "10(全部)", "1-16(单)".
     */
    fun parseWeekExpression(expression: String, maxWeek: Int = 30): Set<Int> {
        val cleaned = expression
            .replace("，", ",")
            .replace("、", ",")
            .replace("；", ",")
            .replace(";", ",")
            .replace("—", "-")
            .replace("–", "-")
            .replace("~", "-")
            .replace("至", "-")
            .replace("（", "(")
            .replace("）", ")")
            .replace("第", "")
            .replace("周", "")
            .trim()
        if (cleaned.isBlank()) return emptySet()

        val result = mutableSetOf<Int>()
        for (rawToken in cleaned.split(",")) {
            val token = rawToken.trim()
            if (token.isEmpty()) continue
            val isOddOnly = token.contains("单")
            val isEvenOnly = token.contains("双")
            val core = token.substringBefore("(").trim()
            if (core.contains("-")) {
                val parts = core.split("-")
                val start = parts.getOrNull(0)?.trim()?.toIntOrNull()
                val end = parts.getOrNull(1)?.trim()?.toIntOrNull()
                if (start != null && end != null) {
                    val lo = minOf(start, end).coerceIn(1, maxWeek)
                    val hi = maxOf(start, end).coerceIn(1, maxWeek)
                    for (w in lo..hi) {
                        if (isOddOnly && w % 2 == 0) continue
                        if (isEvenOnly && w % 2 == 1) continue
                        result += w
                    }
                }
            } else {
                val single = core.toIntOrNull()
                if (single != null && single in 1..maxWeek) {
                    result += single
                }
            }
        }
        return result
    }

    /**
     * Compresses a set of week numbers into a compact range string, e.g. {4,5,6,7,8,9,11,13,14} -> "4-9,11,13-14".
     */
    fun formatWeekSetCompact(weeks: Set<Int>): String {
        val sorted = weeks.sorted()
        if (sorted.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var rangeStart = sorted.first()
        var prev = rangeStart
        for (i in 1 until sorted.size) {
            val cur = sorted[i]
            if (cur == prev + 1) {
                prev = cur
            } else {
                parts += if (rangeStart == prev) "$rangeStart" else "$rangeStart-$prev"
                rangeStart = cur
                prev = cur
            }
        }
        parts += if (rangeStart == prev) "$rangeStart" else "$rangeStart-$prev"
        return parts.joinToString(",")
    }

    /**
     * Auto-generates a full day's bell schedule from class duration, short break, optional long break
     * (applied after the 2nd period of morning/afternoon), and section start times & counts.
     */
    fun generateTimeSlots(
        scheduleId: Long,
        classDurationMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        morningStart: String,
        morningCount: Int,
        afternoonStart: String,
        afternoonCount: Int,
        eveningStart: String,
        eveningCount: Int
    ): List<TimeSlotEntity> {
        val duration = classDurationMinutes.coerceIn(10, 180).toLong()
        val shortBreak = shortBreakMinutes.coerceIn(0, 60).toLong()
        val longBreak = longBreakMinutes.coerceIn(0, 90).toLong()
        val result = mutableListOf<TimeSlotEntity>()
        var slotIdx = 1

        fun appendSection(
            startHHmm: String,
            count: Int,
            section: com.lumina.schedule.data.local.entity.SlotSection
        ) {
            if (count <= 0) return
            var cursor = parseLocalTime(startHHmm)
            for (i in 1..count) {
                val end = cursor.plusMinutes(duration)
                result += TimeSlotEntity(
                    scheduleId = scheduleId,
                    slotIndex = slotIdx,
                    label = slotIdx.toString(),
                    section = section,
                    startTime = "%02d:%02d".format(cursor.hour, cursor.minute),
                    endTime = "%02d:%02d".format(end.hour, end.minute)
                )
                slotIdx++
                val breakMin = if (
                    longBreak > 0 &&
                    (section == com.lumina.schedule.data.local.entity.SlotSection.MORNING ||
                        section == com.lumina.schedule.data.local.entity.SlotSection.AFTERNOON) &&
                    i == 2 &&
                    count >= 3
                ) {
                    longBreak
                } else {
                    shortBreak
                }
                cursor = end.plusMinutes(breakMin)
            }
        }

        appendSection(morningStart, morningCount, com.lumina.schedule.data.local.entity.SlotSection.MORNING)
        appendSection(afternoonStart, afternoonCount, com.lumina.schedule.data.local.entity.SlotSection.AFTERNOON)
        appendSection(eveningStart, eveningCount, com.lumina.schedule.data.local.entity.SlotSection.EVENING)
        return result
    }

    sealed class TimetableRow {
        data class SlotRow(val slot: TimeSlotEntity) : TimetableRow()
        data class DividerRow(val label: String) : TimetableRow()
    }

    /**
     * Builds the vertical row sequence for the week timetable grid and PNG export,
     * inserting optional full-width section dividers between Morning -> Afternoon
     * and Afternoon -> Evening transitions.
     */
    fun buildTimetableRows(
        timeSlots: List<TimeSlotEntity>,
        lunchBreakLabel: String,
        eveningBreakLabel: String
    ): List<TimetableRow> {
        if (timeSlots.isEmpty()) return emptyList()
        val rows = mutableListOf<TimetableRow>()
        val lunchText = lunchBreakLabel.trim()
        val eveningText = eveningBreakLabel.trim()
        var lunchInserted = false
        var eveningInserted = false
        var prevSection: com.lumina.schedule.data.local.entity.SlotSection? = null

        for (slot in timeSlots) {
            val section = slot.section
            if (!lunchInserted &&
                lunchText.isNotEmpty() &&
                section == com.lumina.schedule.data.local.entity.SlotSection.AFTERNOON &&
                (prevSection == com.lumina.schedule.data.local.entity.SlotSection.MORNING ||
                    prevSection == com.lumina.schedule.data.local.entity.SlotSection.MORNING_EXTRA)
            ) {
                rows += TimetableRow.DividerRow(lunchText)
                lunchInserted = true
            }
            if (!eveningInserted &&
                eveningText.isNotEmpty() &&
                section == com.lumina.schedule.data.local.entity.SlotSection.EVENING &&
                prevSection != null &&
                prevSection != com.lumina.schedule.data.local.entity.SlotSection.EVENING
            ) {
                rows += TimetableRow.DividerRow(eveningText)
                eveningInserted = true
            }
            rows += TimetableRow.SlotRow(slot)
            prevSection = section
        }
        return rows
    }

    /**
     * Shifts start/end times of slots belonging to [targetSections] by [deltaMinutes]
     * (e.g., -30 for Winter schedule, +30 for Summer schedule), clamped to 00:00..23:59.
     */
    fun shiftTimeSlots(
        slots: List<TimeSlotEntity>,
        targetSections: Set<com.lumina.schedule.data.local.entity.SlotSection>,
        deltaMinutes: Int
    ): List<TimeSlotEntity> {
        if (deltaMinutes == 0 || targetSections.isEmpty()) return slots
        fun shiftHHmm(hhmm: String): String {
            val t = parseLocalTime(hhmm)
            val totalMins = (t.hour * 60 + t.minute + deltaMinutes).coerceIn(0, 23 * 60 + 59)
            return "%02d:%02d".format(totalMins / 60, totalMins % 60)
        }
        return slots.map { slot ->
            if (slot.section in targetSections) {
                slot.copy(
                    startTime = shiftHHmm(slot.startTime),
                    endTime = shiftHHmm(slot.endTime)
                )
            } else {
                slot
            }
        }
    }
}
