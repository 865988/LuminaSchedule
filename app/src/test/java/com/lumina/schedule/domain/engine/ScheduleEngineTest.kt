package com.lumina.schedule.domain.engine

import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.local.entity.WeekMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ScheduleEngineTest {

    private val baseSchedule = ScheduleEntity(
        id = 1L,
        name = "测试课表",
        roleType = ScheduleRole.UNIVERSITY_STUDENT,
        semesterStartDate = "2026-03-02", // Monday
        totalWeeks = 18
    )

    @Test
    fun calculateCurrentWeek_computesExactWeekAndClamps() {
        assertEquals(1, ScheduleEngine.calculateCurrentWeek(baseSchedule, LocalDate.of(2026, 3, 2)))
        assertEquals(1, ScheduleEngine.calculateCurrentWeek(baseSchedule, LocalDate.of(2026, 3, 8)))
        assertEquals(2, ScheduleEngine.calculateCurrentWeek(baseSchedule, LocalDate.of(2026, 3, 9)))
        assertEquals(1, ScheduleEngine.calculateCurrentWeek(baseSchedule, LocalDate.of(2026, 2, 1)))
        assertEquals(18, ScheduleEngine.calculateCurrentWeek(baseSchedule, LocalDate.of(2026, 10, 1)))
    }

    @Test
    fun isSessionActiveInWeek_supportsAllOddEvenCustom() {
        val odd = CourseSessionEntity(courseId = 1, dayOfWeek = 1, startSlot = 1, endSlot = 2, weekMode = WeekMode.ODD, startWeek = 1, endWeek = 10)
        val even = CourseSessionEntity(courseId = 1, dayOfWeek = 1, startSlot = 1, endSlot = 2, weekMode = WeekMode.EVEN, startWeek = 2, endWeek = 10)
        val custom = CourseSessionEntity(courseId = 1, dayOfWeek = 1, startSlot = 1, endSlot = 2, weekMode = WeekMode.CUSTOM, customWeeksCsv = "1,4,7")

        assertTrue(ScheduleEngine.isSessionActiveInWeek(odd, 3))
        assertFalse(ScheduleEngine.isSessionActiveInWeek(odd, 4))
        assertTrue(ScheduleEngine.isSessionActiveInWeek(even, 4))
        assertFalse(ScheduleEngine.isSessionActiveInWeek(even, 3))
        assertTrue(ScheduleEngine.isSessionActiveInWeek(custom, 4))
        assertFalse(ScheduleEngine.isSessionActiveInWeek(custom, 5))
    }

    @Test
    fun resolveDayLayout_assignsSideBySideColumnsForOverlappingActiveCourses() {
        val c1 = CourseWithSessions(
            course = CourseEntity(id = 1, scheduleId = 1, name = "高数", colorArgb = 0xFF89A3BC.toInt()),
            sessions = listOf(CourseSessionEntity(id = 1, courseId = 1, dayOfWeek = 1, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16))
        )
        val c2 = CourseWithSessions(
            course = CourseEntity(id = 2, scheduleId = 1, name = "选修课", colorArgb = 0xFFD69FA6.toInt()),
            sessions = listOf(CourseSessionEntity(id = 2, courseId = 2, dayOfWeek = 1, startSlot = 2, endSlot = 3, startWeek = 1, endWeek = 16))
        )

        val positioned = ScheduleEngine.resolveDayLayout(
            courses = listOf(c1, c2),
            dayOfWeek = 1,
            weekNumber = 3,
            showNonCurrentWeek = true
        )

        assertEquals(2, positioned.size)
        assertEquals(2, positioned[0].columnCount)
        assertEquals(2, positioned[1].columnCount)
        assertTrue(positioned[0].hasConflict)
        assertTrue(positioned[1].hasConflict)
        assertEquals(setOf(0, 1), positioned.map { it.columnIndex }.toSet())
    }

    @Test
    fun buildTodaySummary_calculatesOngoingAndNextCountdown() {
        val slots = listOf(
            TimeSlotEntity(id = 1, scheduleId = 1, slotIndex = 1, label = "1", startTime = "08:00", endTime = "08:45"),
            TimeSlotEntity(id = 2, scheduleId = 1, slotIndex = 2, label = "2", startTime = "08:55", endTime = "09:40"),
            TimeSlotEntity(id = 3, scheduleId = 1, slotIndex = 3, label = "3", startTime = "10:00", endTime = "10:45")
        )
        val courses = listOf(
            CourseWithSessions(
                course = CourseEntity(id = 1, scheduleId = 1, name = "数据结构", colorArgb = 0xFF89A3BC.toInt()),
                sessions = listOf(CourseSessionEntity(id = 1, courseId = 1, dayOfWeek = 1, startSlot = 1, endSlot = 2))
            ),
            CourseWithSessions(
                course = CourseEntity(id = 2, scheduleId = 1, name = "算法设计", colorArgb = 0xFF8FB3A0.toInt()),
                sessions = listOf(CourseSessionEntity(id = 2, courseId = 2, dayOfWeek = 1, startSlot = 3, endSlot = 3))
            )
        )

        val summary = ScheduleEngine.buildTodaySummary(
            schedule = baseSchedule,
            timeSlots = slots,
            courses = courses,
            date = LocalDate.of(2026, 3, 2), // Monday Week 1
            nowTime = LocalTime.of(8, 50)
        )

        assertNotNull(summary.ongoingItem)
        assertEquals("数据结构", summary.ongoingItem?.course?.name)
        assertEquals("算法设计", summary.nextItem?.course?.name)
        assertEquals(70L, summary.minutesUntilNext)
    }

    @Test
    fun parseAndFormatComplexNonFixedWeekExpressions() {
        val parsed = ScheduleEngine.parseWeekExpression("4-9,11,13-18(全部)", maxWeek = 20)
        assertEquals(setOf(4, 5, 6, 7, 8, 9, 11, 13, 14, 15, 16, 17, 18), parsed)
        assertEquals("4-9,11,13-18", ScheduleEngine.formatWeekSetCompact(parsed))

        val sparse = ScheduleEngine.parseWeekExpression("4,9,13,17(全部)", maxWeek = 20)
        assertEquals(setOf(4, 9, 13, 17), sparse)
        assertEquals("4,9,13,17", ScheduleEngine.formatWeekSetCompact(sparse))
    }

    @Test
    fun generateTimeSlots_computesMorningAfternoonEveningWithLongBreak() {
        val slots = ScheduleEngine.generateTimeSlots(
            scheduleId = 1L,
            classDurationMinutes = 45,
            shortBreakMinutes = 10,
            longBreakMinutes = 20,
            morningStart = "08:30",
            morningCount = 4,
            afternoonStart = "14:20",
            afternoonCount = 4,
            eveningStart = "19:30",
            eveningCount = 2
        )

        assertEquals(10, slots.size)
        assertEquals("08:30" to "09:15", slots[0].startTime to slots[0].endTime)
        assertEquals("09:25" to "10:10", slots[1].startTime to slots[1].endTime)
        assertEquals("10:30" to "11:15", slots[2].startTime to slots[2].endTime) // 20min long break
        assertEquals("11:25" to "12:10", slots[3].startTime to slots[3].endTime)
        assertEquals("14:20" to "15:05", slots[4].startTime to slots[4].endTime)
        assertEquals("19:30" to "20:15", slots[8].startTime to slots[8].endTime)
        assertEquals("20:25" to "21:10", slots[9].startTime to slots[9].endTime)
    }
}
