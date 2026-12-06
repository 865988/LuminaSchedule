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

    @Test
    fun highSchoolTeacherSixDayAndDividersImportWorks() {
        val json = """
            {
              "schemaVersion": 1,
              "schedule": {
                "name": "高中物理教师课表",
                "roleType": "TEACHER",
                "semesterStartDate": "2026-09-01",
                "totalWeeks": 20,
                "lunchBreakLabel": "午休",
                "eveningBreakLabel": "晚读（18:50-19:15）"
              },
              "timeSlots": [
                { "slotIndex": 1, "label": "1", "section": "MORNING", "startTime": "07:50", "endTime": "08:30" },
                { "slotIndex": 2, "label": "6", "section": "AFTERNOON", "startTime": "14:30", "endTime": "15:10" },
                { "slotIndex": 3, "label": "晚1", "section": "EVENING", "startTime": "19:20", "endTime": "20:05" }
              ],
              "courses": [
                {
                  "course": {
                    "name": "物理",
                    "targetClass": "高一5班",
                    "colorArgb": "#89A3BC",
                    "note": ""
                  },
                  "sessions": [
                    { "dayOfWeek": 6, "startSlot": 1, "endSlot": 1, "weekMode": "ALL", "startWeek": 1, "endWeek": 20 }
                  ]
                },
                {
                  "course": {
                    "name": "晚自习",
                    "targetClass": "高一8班",
                    "location": "男生7楼",
                    "colorArgb": "#A69BC4",
                    "note": "检查卫生 / 晚上查寝"
                  },
                  "sessions": [
                    { "dayOfWeek": 2, "startSlot": 3, "endSlot": 3, "weekMode": "ALL", "startWeek": 1, "endWeek": 20 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val decoded = ExportEngine.importFromJson(json).getOrThrow()
        assertEquals(6, decoded.schedule.displayDays)
        assertEquals(6, decoded.schedule.effectiveDisplayDays)
        assertEquals("午休", decoded.schedule.lunchBreakLabel)
        assertEquals("晚读（18:50-19:15）", decoded.schedule.eveningBreakLabel)
        assertEquals("检查卫生 / 晚上查寝", decoded.courses[1].course.note)

        val rows = com.lumina.schedule.domain.engine.ScheduleEngine.buildTimetableRows(
            timeSlots = decoded.timeSlots,
            lunchBreakLabel = decoded.schedule.lunchBreakLabel,
            eveningBreakLabel = decoded.schedule.eveningBreakLabel
        )
        assertEquals(5, rows.size)
        assertTrue(rows[1] is com.lumina.schedule.domain.engine.ScheduleEngine.TimetableRow.DividerRow)
        assertEquals("午休", (rows[1] as com.lumina.schedule.domain.engine.ScheduleEngine.TimetableRow.DividerRow).label)
        assertTrue(rows[3] is com.lumina.schedule.domain.engine.ScheduleEngine.TimetableRow.DividerRow)
        assertEquals("晚读（18:50-19:15）", (rows[3] as com.lumina.schedule.domain.engine.ScheduleEngine.TimetableRow.DividerRow).label)
    }
}
