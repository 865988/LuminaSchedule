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
    fun jsonImportHandlesLenientAiOutputWithHexColorsAndProse() {
        val aiResponse = """
            好的，已为您识别课表图片，请复制以下 JSON 导入拾光课表：
            ```json
            {
              "schedule": {
                "name": "AI 识别课表",
                "roleType": "UNIVERSITY_STUDENT",
                "semesterStartDate": "2026-08-31"
              },
              "timeSlots": [
                { "slotIndex": 1, "startTime": "08:30", "endTime": "09:15" },
                { "slotIndex": 2, "startTime": "09:25", "endTime": "10:10" }
              ],
              "courses": [
                {
                  "name": "基础化学",
                  "teacher": "王盼盼",
                  "colorArgb": "#C78F9B",
                  "sessions": [
                    { "dayOfWeek": 2, "startSlot": 1, "endSlot": 2, "locationOverride": "西主教503", "weeks": "4-9,11,13-18" }
                  ]
                }
              ]
            }
            ```
            祝您学习愉快！
        """.trimIndent()

        val decoded = ExportEngine.importFromJson(aiResponse).getOrThrow()
        assertEquals("AI 识别课表", decoded.schedule.name)
        assertEquals(20, decoded.schedule.totalWeeks)
        assertEquals(2, decoded.timeSlots.size)
        assertEquals(1, decoded.courses.size)
        assertEquals("基础化学", decoded.courses.first().course.name)
        assertEquals(0xFFC78F9B.toInt(), decoded.courses.first().course.colorArgb)
        assertEquals("西主教503", decoded.courses.first().sessions.first().locationOverride)
        assertEquals(com.lumina.schedule.data.local.entity.WeekMode.CUSTOM, decoded.courses.first().sessions.first().weekMode)
        assertEquals(
            setOf(4, 5, 6, 7, 8, 9, 11, 13, 14, 15, 16, 17, 18),
            decoded.courses.first().sessions.first().customWeekSet()
        )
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
