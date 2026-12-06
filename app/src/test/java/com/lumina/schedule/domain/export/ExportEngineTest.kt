package com.lumina.schedule.domain.export

import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.seed.TemplateSeeder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExportEngineTest {

    private fun sampleFullData(): ScheduleFullData {
        val bundle = TemplateSeeder.buildDemoBundle(ScheduleRole.TEACHER, LocalDate.of(2026, 3, 16))
        return ScheduleFullData(
            schedule = bundle.schedule.copy(id = 1L),
            timeSlots = bundle.timeSlots,
            courses = bundle.courses.mapIndexed { idx, spec ->
                CourseWithSessions(
                    course = spec.course.copy(id = idx + 1L, scheduleId = 1L),
                    sessions = spec.sessions.mapIndexed { sIdx, s -> s.copy(id = sIdx + 1L, courseId = idx + 1L) },
                    notes = spec.notes
                )
            }
        )
    }

    @Test
    fun jsonExportAndImportRoundTripPreservesAllData() {
        val original = sampleFullData()
        val rawJson = ExportEngine.exportToJson(original)
        val decoded = ExportEngine.importFromJson(rawJson).getOrThrow()

        assertEquals(original.schedule.name, decoded.schedule.name)
        assertEquals(original.schedule.roleType, decoded.schedule.roleType)
        assertEquals(original.timeSlots.size, decoded.timeSlots.size)
        assertEquals(original.courses.size, decoded.courses.size)
        assertEquals(original.courses.first().course.targetClass, decoded.courses.first().course.targetClass)
    }

    @Test
    fun jsonImportStripsMarkdownCodeFences() {
        val rawJson = ExportEngine.exportToJson(sampleFullData())
        val wrapped = "```json\n$rawJson\n```"
        val decoded = ExportEngine.importFromJson(wrapped).getOrThrow()
        assertEquals("中小学教师 · 数学组", decoded.schedule.name)
    }

    @Test
    fun icsExportProducesValidRfc5545CalendarEvents() {
        val ics = ExportEngine.exportToIcs(sampleFullData())
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("VERSION:2.0"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("SUMMARY:高中数学 · 必修二"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }
}
