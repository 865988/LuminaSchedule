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

    @Test
    fun universityWinterScheduleFeaturesWork() {
        val engine = com.lumina.schedule.domain.engine.ScheduleEngine

        // 1. 第X周 & mixed odd/even week expressions
        assertEquals(setOf(12), engine.parseWeekExpression("第12周"))
        assertEquals(setOf(4), engine.parseWeekExpression("第4周"))
        assertEquals(setOf(2, 10, 14, 16, 18), engine.parseWeekExpression("2周,10周,14-18周(双)"))
        assertEquals(setOf(3, 5, 9, 11, 13, 15, 17), engine.parseWeekExpression("3-5周(单),9-17周(单)"))
        assertEquals(setOf(2, 9, 13, 15, 16), engine.parseWeekExpression("2周,9周,13-15周(单),16周"))

        // 2. Seasonal shift (Summer -> Winter: -30 min on afternoon only)
        val summerSlots = listOf(
            com.lumina.schedule.data.local.entity.TimeSlotEntity(1, 1, 1, "1", com.lumina.schedule.data.local.entity.SlotSection.MORNING, "08:10", "08:50"),
            com.lumina.schedule.data.local.entity.TimeSlotEntity(2, 1, 6, "6", com.lumina.schedule.data.local.entity.SlotSection.AFTERNOON, "14:00", "14:40"),
            com.lumina.schedule.data.local.entity.TimeSlotEntity(3, 1, 10, "10", com.lumina.schedule.data.local.entity.SlotSection.EVENING, "18:30", "19:10")
        )
        val winterSlots = engine.shiftTimeSlots(
            slots = summerSlots,
            targetSections = setOf(com.lumina.schedule.data.local.entity.SlotSection.AFTERNOON),
            deltaMinutes = -30
        )
        assertEquals("08:10", winterSlots[0].startTime)
        assertEquals("13:30", winterSlots[1].startTime)
        assertEquals("14:10", winterSlots[1].endTime)
        assertEquals("18:30", winterSlots[2].startTime)

        // 3. Import with 第12周, 4 overlapping non-current-week courses, and unscheduled course
        val raw = """
            {
              "schemaVersion": 1,
              "schedule": {
                "name": "陈佩妍课表（冬令时）",
                "roleType": "UNIVERSITY_STUDENT",
                "semesterStartDate": "2026-09-07",
                "totalWeeks": 20,
                "displayDays": 5
              },
              "timeSlots": [
                { "slotIndex": 6, "label": "6", "section": "AFTERNOON", "startTime": "13:30", "endTime": "14:10" },
                { "slotIndex": 7, "label": "7", "section": "AFTERNOON", "startTime": "14:15", "endTime": "14:55" }
              ],
              "courses": [
                {
                  "course": { "name": "劳动教育", "teacher": "金冰", "colorArgb": "#89A3BC" },
                  "sessions": [{ "dayOfWeek": 1, "startSlot": 6, "endSlot": 7, "weeks": "4周,8周" }]
                },
                {
                  "course": { "name": "形势与政策", "teacher": "介国泽", "colorArgb": "#D69FA6" },
                  "sessions": [{ "dayOfWeek": 1, "startSlot": 6, "endSlot": 7, "weeks": "10周,14-16周" }]
                },
                {
                  "course": { "name": "大学生心理健康教育", "teacher": "许诗颖", "colorArgb": "#8FB3A0" },
                  "sessions": [{ "dayOfWeek": 1, "startSlot": 6, "endSlot": 7, "weeks": "11-13周(单)" }]
                },
                {
                  "course": { "name": "认识实习", "teacher": "程军萍", "colorArgb": "#DAB792" },
                  "sessions": [{ "dayOfWeek": 1, "startSlot": 6, "endSlot": 7, "weeks": "第12周" }]
                },
                {
                  "course": { "name": "艺术鉴赏（学习通）", "teacher": "孙淑桦", "note": "8-18周 / 公共艺术网课", "colorArgb": "#A69BC4" },
                  "sessions": []
                }
              ]
            }
        """.trimIndent()

        val decoded = ExportEngine.importFromJson(raw).getOrThrow()
        assertEquals(5, decoded.courses.size)
        assertEquals(setOf(12), decoded.courses[3].sessions.first().customWeekSet())
        assertTrue(decoded.courses[4].sessions.isEmpty())

        // In week 1, none of the 4 Monday courses are active -> collapse to 1 representative with hiddenOverlapCount = 3
        val cwsList = decoded.courses.mapIndexed { idx, b ->
            CourseWithSessions(b.course.copy(id = idx + 1L), b.sessions, b.notes)
        }
        val layoutW1 = engine.resolveDayLayout(cwsList, dayOfWeek = 1, weekNumber = 1, showNonCurrentWeek = true)
        assertEquals(1, layoutW1.size)
        assertEquals("劳动教育", layoutW1.first().course.name) // earliest upcoming (week 4)
        assertEquals(1, layoutW1.first().columnCount)
        assertEquals(3, layoutW1.first().hiddenOverlapCount)
    }
}
