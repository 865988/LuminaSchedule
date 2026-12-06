package com.lumina.schedule.domain.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.ui.theme.MorandiCoursePalette
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Serializable
data class BackupCourseBundle(
    val course: CourseEntity,
    val sessions: List<CourseSessionEntity>,
    val notes: List<SessionNoteEntity> = emptyList()
)

@Serializable
data class LuminaBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: String = LocalDateTime.now().toString(),
    val schedule: ScheduleEntity,
    val timeSlots: List<TimeSlotEntity>,
    val courses: List<BackupCourseBundle>
)

object ExportEngine {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportToJson(data: ScheduleFullData): String {
        val payload = LuminaBackupPayload(
            schedule = data.schedule,
            timeSlots = data.timeSlots,
            courses = data.courses.map {
                BackupCourseBundle(
                    course = it.course,
                    sessions = it.sessions,
                    notes = it.notes
                )
            }
        )
        return json.encodeToString(payload)
    }

    const val AI_IMAGE_IMPORT_PROMPT: String = """请识别图片中的课程表，并严格按照以下 JSON 格式输出（不要输出多余解释，只输出 JSON 代码块）：

【填写规则】
1. schedule.roleType 只能取："K12_STUDENT"（中小学）、"UNIVERSITY_STUDENT"（大学/研究生）、"TEACHER"（教师）。
2. schedule.semesterStartDate 格式为 "yyyy-MM-dd"，默认填本学期第一周起始日期（如 "2026-09-01"）；totalWeeks 默认 20。
3. schedule.displayDays 填 5（周一~五）、6（周一~六）或 7（周一~日），按图片实际列数填写；若有「午休」「晚读（18:50-19:15）」等横条，可填入 lunchBreakLabel 与 eveningBreakLabel（无则留空 ""）。
4. timeSlots 按图片左侧节次顺序填写（如教务表按四大节排课，可展开为 1-8 小节或按大节编号）：slotIndex 从 1 递增；section 取 "MORNING_EXTRA"（早读/早自习）/ "MORNING"（上午）/ "AFTERNOON"（下午）/ "EVENING"（晚间/晚自习）；startTime 与 endTime 为 "HH:mm"。
5. courses 中同名且同班级的课程合并为一项，多个上课时段放入 sessions：
   - colorArgb 可填莫兰迪十六进制色值（如 "#89A3BC"、"#D69FA6"、"#8FB3A0"、"#DAB792"、"#A69BC4"、"#D2C088"）；
   - dayOfWeek：1=周一 .. 7=周日；startSlot/endSlot 对应 slotIndex；
   - locationOverride 填该时段教室；
   - note 可填值班、检查卫生、查寝等附加说明，将在课表卡片上展示；
   - 如果是不固定周次（如 4-9,11,13-18 或 4,9,13,17 或 10），直接设 weekMode="CUSTOM" 并在 weeks（或 customWeeksCsv）填 "4-9,11,13-18" 即可，无需展开！
   - 连续周次可设 weekMode="ALL"/"ODD"/"EVEN" 并填 startWeek 与 endWeek。
6. 同一格子若存在不同周次的另一门课（如第 10 周劳动教育），请分别作为独立课程条目输出，不要遗漏。
7. 教师课表请将授课班级填入 targetClass；同一学科教不同班级时建议拆分为独立条目并配不同颜色。
8. 表底「实践课程 / 其他课程 / 网课」等无固定星期节次的课程，请同样输出到 courses 中，设 "sessions": [] 并在 note 中注明周次与说明（如 "6-7周 / 实践周"）。

【JSON 模板】
{
  "schemaVersion": 1,
  "schedule": {
    "name": "学校或班级课表名称",
    "roleType": "UNIVERSITY_STUDENT",
    "semesterStartDate": "2026-09-01",
    "totalWeeks": 20,
    "displayDays": 5,
    "lunchBreakLabel": "午休",
    "eveningBreakLabel": ""
  },
  "timeSlots": [
    { "slotIndex": 1, "label": "1", "section": "MORNING", "startTime": "08:30", "endTime": "09:15" }
  ],
  "courses": [
    {
      "course": {
        "name": "课程名",
        "teacher": "任课老师",
        "targetClass": "",
        "location": "默认教室",
        "credits": 0.0,
        "colorArgb": "#89A3BC",
        "note": ""
      },
      "sessions": [
        {
          "dayOfWeek": 1,
          "startSlot": 1,
          "endSlot": 2,
          "locationOverride": "具体教室",
          "weekMode": "CUSTOM",
          "weeks": "4-9,11,13-18"
        }
      ]
    }
  ]
}"""

    fun importFromJson(rawJson: String): Result<LuminaBackupPayload> {
        return runCatching {
            val extracted = extractJsonObject(rawJson)
            val root = json.parseToJsonElement(extracted) as? kotlinx.serialization.json.JsonObject
                ?: error("未找到有效的 JSON 对象")

            val scheduleObj = root["schedule"] as? kotlinx.serialization.json.JsonObject
                ?: error("缺少 schedule 字段")
            val scheduleName = scheduleObj.str("name").ifBlank { error("课表名称为空") }
            val roleType = runCatching {
                com.lumina.schedule.data.local.entity.ScheduleRole.valueOf(
                    scheduleObj.str("roleType").uppercase()
                )
            }.getOrDefault(com.lumina.schedule.data.local.entity.ScheduleRole.UNIVERSITY_STUDENT)

            val defaultSept1 = LocalDate.of(LocalDate.now().year, 9, 1).toString()
            val totalWeeks = scheduleObj.int("totalWeeks", 20).coerceIn(1, 30)

            val slotsArray = root["timeSlots"] as? kotlinx.serialization.json.JsonArray
                ?: error("缺少 timeSlots 作息时间表")
            val timeSlots = slotsArray.mapIndexed { idx, el ->
                val obj = el as? kotlinx.serialization.json.JsonObject
                    ?: error("第 ${idx + 1} 个作息节次格式无效")
                val slotIndex = obj.int("slotIndex", idx + 1)
                val section = runCatching {
                    com.lumina.schedule.data.local.entity.SlotSection.valueOf(
                        obj.str("section").uppercase()
                    )
                }.getOrDefault(com.lumina.schedule.data.local.entity.SlotSection.MORNING)
                TimeSlotEntity(
                    id = 0L,
                    scheduleId = 0L,
                    slotIndex = slotIndex,
                    label = obj.str("label").ifBlank { slotIndex.toString() },
                    section = section,
                    startTime = obj.str("startTime").ifBlank { "08:00" },
                    endTime = obj.str("endTime").ifBlank { "08:45" }
                )
            }
            require(timeSlots.isNotEmpty()) { "作息时间表为空" }

            val coursesArray = root["courses"] as? kotlinx.serialization.json.JsonArray
                ?: kotlinx.serialization.json.JsonArray(emptyList())
            val courses = coursesArray.mapIndexedNotNull { idx, el ->
                val itemObj = el as? kotlinx.serialization.json.JsonObject ?: return@mapIndexedNotNull null
                val courseObj = (itemObj["course"] as? kotlinx.serialization.json.JsonObject) ?: itemObj
                val courseName = courseObj.str("name").ifBlank { return@mapIndexedNotNull null }
                val colorArgb = parseFlexibleColorArgb(
                    courseObj["colorArgb"] ?: courseObj["color"],
                    fallback = MorandiCoursePalette.colorAt(idx)
                )
                val courseEntity = CourseEntity(
                    id = 0L,
                    scheduleId = 0L,
                    name = courseName,
                    teacher = courseObj.str("teacher"),
                    targetClass = courseObj.str("targetClass"),
                    location = courseObj.str("location"),
                    credits = courseObj.float("credits", 0f),
                    colorArgb = colorArgb,
                    note = courseObj.str("note")
                )

                val sessionsArray = itemObj["sessions"] as? kotlinx.serialization.json.JsonArray
                    ?: kotlinx.serialization.json.JsonArray(emptyList())
                val sessions = sessionsArray.mapNotNull { sEl ->
                    val sObj = sEl as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
                    val startSlot = sObj.int("startSlot", 1).coerceAtLeast(1)
                    val endSlot = sObj.int("endSlot", startSlot).coerceAtLeast(startSlot)
                    val rawWeekExpr = sObj.str("weeks").ifBlank { sObj.str("customWeeksCsv") }
                    val parsedExprWeeks = if (rawWeekExpr.isNotBlank()) {
                        ScheduleEngine.parseWeekExpression(rawWeekExpr, totalWeeks.coerceAtLeast(30))
                    } else {
                        emptySet()
                    }
                    val parsedMode = runCatching {
                        com.lumina.schedule.data.local.entity.WeekMode.valueOf(
                            sObj.str("weekMode").uppercase()
                        )
                    }.getOrNull()

                    val finalMode = when {
                        parsedExprWeeks.isNotEmpty() -> com.lumina.schedule.data.local.entity.WeekMode.CUSTOM
                        parsedMode != null -> parsedMode
                        else -> com.lumina.schedule.data.local.entity.WeekMode.ALL
                    }
                    val startW = sObj.int("startWeek", parsedExprWeeks.minOrNull() ?: 1).coerceAtLeast(1)
                    val endW = sObj.int("endWeek", parsedExprWeeks.maxOrNull() ?: totalWeeks).coerceAtLeast(startW)
                    val finalCustomCsv = if (finalMode == com.lumina.schedule.data.local.entity.WeekMode.CUSTOM) {
                        parsedExprWeeks.sorted().joinToString(",")
                    } else {
                        ""
                    }

                    CourseSessionEntity(
                        id = 0L,
                        courseId = 0L,
                        dayOfWeek = sObj.int("dayOfWeek", 1).coerceIn(1, 7),
                        startSlot = startSlot,
                        endSlot = endSlot,
                        locationOverride = sObj.str("locationOverride"),
                        weekMode = finalMode,
                        startWeek = startW,
                        endWeek = endW,
                        customWeeksCsv = finalCustomCsv
                    )
                }

                val notesArray = itemObj["notes"] as? kotlinx.serialization.json.JsonArray
                    ?: kotlinx.serialization.json.JsonArray(emptyList())
                val notes = notesArray.mapNotNull { nEl ->
                    val nObj = nEl as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
                    val content = nObj.str("content").ifBlank { return@mapNotNull null }
                    SessionNoteEntity(
                        id = 0L,
                        courseId = 0L,
                        dateIso = nObj.str("dateIso"),
                        content = content,
                        isDone = nObj.bool("isDone", false)
                    )
                }

                BackupCourseBundle(course = courseEntity, sessions = sessions, notes = notes)
            }

            val maxSessionDay = courses.flatMap { it.sessions }.maxOfOrNull { it.dayOfWeek } ?: 5
            val explicitDisplayDays = if (scheduleObj.containsKey("displayDays")) {
                scheduleObj.int("displayDays", 5).coerceIn(5, 7)
            } else {
                null
            }
            val legacyShowWeekend = scheduleObj.bool("showWeekend", false)
            val resolvedDisplayDays = explicitDisplayDays ?: when {
                maxSessionDay >= 7 -> 7
                maxSessionDay == 6 -> 6
                legacyShowWeekend -> 7
                else -> 5
            }
            val lunchBreakLabel = if (scheduleObj.containsKey("lunchBreakLabel")) {
                scheduleObj.str("lunchBreakLabel")
            } else {
                "午休"
            }
            val eveningBreakLabel = if (scheduleObj.containsKey("eveningBreakLabel")) {
                scheduleObj.str("eveningBreakLabel")
            } else {
                ""
            }

            val schedule = ScheduleEntity(
                id = 0L,
                name = scheduleName,
                roleType = roleType,
                semesterStartDate = scheduleObj.str("semesterStartDate").ifBlank { defaultSept1 },
                totalWeeks = totalWeeks,
                showWeekend = resolvedDisplayDays > 5,
                displayDays = resolvedDisplayDays,
                showMorningEvening = scheduleObj.bool("showMorningEvening", false),
                lunchBreakLabel = lunchBreakLabel,
                eveningBreakLabel = eveningBreakLabel,
                reminderEnabled = scheduleObj.bool("reminderEnabled", true),
                reminderLeadMinutes = scheduleObj.int("reminderLeadMinutes", 15).coerceIn(1, 120),
                isActive = true
            )

            LuminaBackupPayload(
                schemaVersion = root.int("schemaVersion", 1),
                exportedAt = root.str("exportedAt").ifBlank { LocalDateTime.now().toString() },
                schedule = schedule,
                timeSlots = timeSlots,
                courses = courses
            )
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace in 0 until lastBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1)
        }
        return trimmed
    }

    private fun parseFlexibleColorArgb(
        element: kotlinx.serialization.json.JsonElement?,
        fallback: Int
    ): Int {
        val primitive = element as? kotlinx.serialization.json.JsonPrimitive ?: return fallback
        val content = primitive.content.trim()
        content.toIntOrNull()?.let { return it }
        if (content.startsWith("#")) {
            val hex = content.removePrefix("#")
            val parsed = when (hex.length) {
                6 -> ("FF$hex").toLongOrNull(16)
                8 -> hex.toLongOrNull(16)
                else -> null
            }
            if (parsed != null) return parsed.toInt()
        }
        return fallback
    }

    private fun kotlinx.serialization.json.JsonObject.str(key: String): String =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)
            ?.takeIf { it.isString || it.content != "null" }
            ?.content
            ?.trim()
            .orEmpty()

    private fun kotlinx.serialization.json.JsonObject.int(key: String, default: Int): Int =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull() ?: default

    private fun kotlinx.serialization.json.JsonObject.float(key: String, default: Float): Float =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toFloatOrNull() ?: default

    private fun kotlinx.serialization.json.JsonObject.bool(key: String, default: Boolean): Boolean =
        (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: default

    /**
     * Generates a standard RFC 5545 iCalendar (.ics) string for all courses across all active weeks.
     */
    fun exportToIcs(data: ScheduleFullData): String {
        val sb = StringBuilder()
        val dtStamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"))
        val slotMap = data.timeSlots.associateBy { it.slotIndex }

        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//LuminaSchedule//拾光课表//CN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("X-WR-CALNAME:${escapeIcs(data.schedule.name)}")

        var uidCounter = 1
        val totalWeeks = data.schedule.totalWeeks.coerceAtLeast(1)

        for (week in 1..totalWeeks) {
            val weekDates = ScheduleEngine.datesForWeek(data.schedule, week)
            for (cws in data.courses) {
                for (session in cws.sessions) {
                    if (!ScheduleEngine.isSessionActiveInWeek(session, week)) continue
                    val dayIdx = (session.dayOfWeek - 1).coerceIn(0, 6)
                    val date = weekDates[dayIdx]
                    val startSlot = slotMap[session.startSlot]
                    val endSlot = slotMap[session.endSlot] ?: startSlot
                    val startTime = ScheduleEngine.parseLocalTime(startSlot?.startTime ?: "08:00")
                    val endTime = ScheduleEngine.parseLocalTime(endSlot?.endTime ?: "08:45")

                    val dtStart = formatIcsDateTime(date, startTime.hour, startTime.minute)
                    val dtEnd = formatIcsDateTime(date, endTime.hour, endTime.minute)
                    val location = session.locationOverride.ifBlank { cws.course.location }
                    val descParts = buildList {
                        if (cws.course.teacher.isNotBlank()) add("教师: ${cws.course.teacher}")
                        if (cws.course.targetClass.isNotBlank()) add("班级: ${cws.course.targetClass}")
                        if (cws.course.note.isNotBlank()) add("备注: ${cws.course.note}")
                        add("第 $week 周")
                    }

                    sb.appendLine("BEGIN:VEVENT")
                    sb.appendLine("UID:lumina-${data.schedule.id}-${uidCounter++}@lumina.schedule")
                    sb.appendLine("DTSTAMP:$dtStamp")
                    sb.appendLine("DTSTART:$dtStart")
                    sb.appendLine("DTEND:$dtEnd")
                    sb.appendLine("SUMMARY:${escapeIcs(cws.course.name)}")
                    if (location.isNotBlank()) {
                        sb.appendLine("LOCATION:${escapeIcs(location)}")
                    }
                    sb.appendLine("DESCRIPTION:${escapeIcs(descParts.joinToString(" | "))}")
                    sb.appendLine("END:VEVENT")
                }
            }
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    private fun formatIcsDateTime(date: LocalDate, hour: Int, minute: Int): String {
        return "%04d%02d%02dT%02d%02d00".format(date.year, date.monthValue, date.dayOfMonth, hour, minute)
    }

    private fun escapeIcs(text: String): String {
        return text
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
    }

    /**
     * Renders a high-resolution Morandi-styled timetable PNG poster (1440 x 2560).
     */
    fun renderTimetableBitmap(
        data: ScheduleFullData,
        weekNumber: Int,
        appearance: AppearanceSettings,
        isDark: Boolean
    ): Bitmap {
        val width = 1440
        val height = 2560
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val theme = appearance.themeId
        val bgTop = (if (isDark) theme.darkBackgroundTop else theme.lightBackgroundTop).toArgb()
        val bgBottom = (if (isDark) theme.darkBackgroundBottom else theme.lightBackgroundBottom).toArgb()
        val onSurface = (if (isDark) theme.darkOnSurface else theme.lightOnSurface).toArgb()
        val primary = (if (isDark) theme.darkPrimary else theme.lightPrimary).toArgb()

        // 1. Background gradient or wallpaper
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        appearance.wallpaperPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                runCatching {
                    val wp = BitmapFactory.decodeFile(file.absolutePath)
                    if (wp != null) {
                        val scale = maxOf(width.toFloat() / wp.width, height.toFloat() / wp.height)
                        val scaledW = (wp.width * scale).toInt()
                        val scaledH = (wp.height * scale).toInt()
                        val left = (width - scaledW) / 2
                        val top = (height - scaledH) / 2
                        canvas.drawBitmap(wp, null, Rect(left, top, left + scaledW, top + scaledH), null)
                        wp.recycle()
                        val scrimColor = if (isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                        val scrimPaint = Paint().apply {
                            color = scrimColor
                            alpha = (appearance.wallpaperScrimAlpha * 255).toInt().coerceIn(25, 195)
                        }
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
                    }
                }
            }
        }

        // 2. Header
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            textSize = 34f
        }
        canvas.drawText(data.schedule.name, 64f, 130f, titlePaint)
        canvas.drawText(
            "第 $weekNumber 周 · ${data.schedule.roleType.displayName} · 拾光课表",
            64f,
            188f,
            subtitlePaint
        )

        val dayCount = data.schedule.effectiveDisplayDays
        val weekDates = ScheduleEngine.datesForWeek(data.schedule, weekNumber)
        val dayLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

        val axisWidth = 136f
        val gridLeft = 40f + axisWidth
        val gridRight = width - 40f
        val gridTop = 290f
        val gridBottom = height - 90f
        val colWidth = (gridRight - gridLeft) / dayCount

        val rows = ScheduleEngine.buildTimetableRows(
            timeSlots = data.timeSlots,
            lunchBreakLabel = data.schedule.lunchBreakLabel,
            eveningBreakLabel = data.schedule.eveningBreakLabel
        )
        val dividerCount = rows.count { it is ScheduleEngine.TimetableRow.DividerRow }
        val slotCount = data.timeSlots.size.coerceAtLeast(1)
        val dividerHeight = 58f
        val availableForSlots = (gridBottom - gridTop - dividerCount * dividerHeight).coerceAtLeast(240f)
        val rowHeight = availableForSlots / slotCount

        // 3. Day headers
        val dayTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dayDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface
            alpha = 160
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        for (d in 0 until dayCount) {
            val cx = gridLeft + d * colWidth + colWidth / 2f
            canvas.drawText(dayLabels[d], cx, 244f, dayTitlePaint)
            val date = weekDates[d]
            canvas.drawText("${date.monthValue}/${date.dayOfMonth}", cx, 276f, dayDatePaint)
        }

        // 4. Grid lines, dividers & time axis
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface
            alpha = 30
            strokeWidth = 2f
        }
        val slotLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val slotTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurface
            alpha = 155
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }
        val dividerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            alpha = 26
        }
        val dividerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val slotTopY = mutableMapOf<Int, Float>()
        var cursorY = gridTop
        for (row in rows) {
            when (row) {
                is ScheduleEngine.TimetableRow.DividerRow -> {
                    val bannerRect = RectF(40f, cursorY + 8f, gridRight, cursorY + dividerHeight - 8f)
                    canvas.drawRoundRect(bannerRect, 14f, 14f, dividerBgPaint)
                    val textY = bannerRect.centerY() - (dividerTextPaint.ascent() + dividerTextPaint.descent()) / 2f
                    canvas.drawText(row.label, bannerRect.centerX(), textY, dividerTextPaint)
                    cursorY += dividerHeight
                }
                is ScheduleEngine.TimetableRow.SlotRow -> {
                    val slot = row.slot
                    slotTopY[slot.slotIndex] = cursorY
                    if (appearance.showGridLines) {
                        canvas.drawLine(gridLeft, cursorY, gridRight, cursorY, linePaint)
                    }
                    val cx = 40f + axisWidth / 2f
                    canvas.drawText(slot.label, cx, cursorY + rowHeight * 0.42f, slotLabelPaint)
                    canvas.drawText(slot.startTime, cx, cursorY + rowHeight * 0.68f, slotTimePaint)
                    canvas.drawText(slot.endTime, cx, cursorY + rowHeight * 0.86f, slotTimePaint)
                    cursorY += rowHeight
                }
            }
        }

        // 5. Course cards
        val cardRadius = appearance.cardCornerRadiusDp * 2.5f

        for (day in 1..dayCount) {
            val positioned = ScheduleEngine.resolveDayLayout(
                courses = data.courses,
                dayOfWeek = day,
                weekNumber = weekNumber,
                showNonCurrentWeek = appearance.showNonCurrentWeek
            )
            for (item in positioned) {
                val startTop = slotTopY[item.session.startSlot] ?: continue
                val endTop = slotTopY[item.session.endSlot] ?: startTop

                val cellW = colWidth / item.columnCount
                val left = gridLeft + (day - 1) * colWidth + item.columnIndex * cellW + 6f
                val right = left + cellW - 12f
                val top = startTop + 6f
                val bottom = maxOf(startTop, endTop) + rowHeight - 6f
                val rect = RectF(left, top, right, bottom)

                val cardAlpha = if (item.isCurrentWeek) {
                    (appearance.cardOpacity * 255).toInt().coerceIn(140, 255)
                } else {
                    85
                }
                val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.course.colorArgb
                    alpha = cardAlpha
                }
                canvas.drawRoundRect(rect, cardRadius, cardRadius, cardPaint)

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = MorandiCoursePalette.accentBorderFor(item.course.colorArgb).toArgb()
                }
                canvas.drawRoundRect(rect, cardRadius, cardRadius, borderPaint)

                val textColor = MorandiCoursePalette.contentColorFor(item.course.colorArgb).toArgb()
                val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColor
                    alpha = if (item.isCurrentWeek) 255 else 150
                    textSize = (28f * appearance.fontScale).coerceIn(22f, 36f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColor
                    alpha = if (item.isCurrentWeek) 215 else 130
                    textSize = (22f * appearance.fontScale).coerceIn(18f, 28f)
                }

                val baseSub = ScheduleEngine.cardSubtitle(data.schedule.roleType, item.course, item.session)
                val fullSub = listOfNotNull(
                    "[非本周]".takeIf { !item.isCurrentWeek },
                    baseSub.takeIf { it.isNotBlank() },
                    item.course.note.trim().takeIf { appearance.showCardNote && it.isNotBlank() }
                ).joinToString("\n")
                drawWrappedText(
                    canvas = canvas,
                    title = item.course.name,
                    subtitle = fullSub,
                    rect = RectF(rect.left + 14f, rect.top + 16f, rect.right - 14f, rect.bottom - 12f),
                    titlePaint = namePaint,
                    subtitlePaint = subPaint
                )
            }
        }

        return bitmap
    }

    private fun drawWrappedText(
        canvas: Canvas,
        title: String,
        subtitle: String,
        rect: RectF,
        titlePaint: Paint,
        subtitlePaint: Paint
    ) {
        val maxW = (rect.width()).coerceAtLeast(20f)
        var y = rect.top - titlePaint.ascent()

        fun drawLines(text: String, paint: Paint, maxLines: Int) {
            var remaining = text
            var lines = 0
            val lineHeight = paint.fontSpacing
            while (remaining.isNotEmpty() && lines < maxLines && y <= rect.bottom) {
                val nlIdx = remaining.indexOf('\n')
                val segment = if (nlIdx >= 0) remaining.substring(0, nlIdx) else remaining
                val count = paint.breakText(segment, true, maxW, null).coerceAtLeast(1)
                canvas.drawText(segment.substring(0, count), rect.left, y, paint)
                y += lineHeight
                lines++
                remaining = if (nlIdx >= 0 && count >= segment.length) {
                    remaining.substring(nlIdx + 1)
                } else if (count < segment.length) {
                    segment.substring(count) + if (nlIdx >= 0) remaining.substring(nlIdx) else ""
                } else {
                    ""
                }
            }
        }

        drawLines(title, titlePaint, maxLines = 3)
        if (subtitle.isNotBlank() && y < rect.bottom) {
            y += 6f
            drawLines(subtitle, subtitlePaint, maxLines = 4)
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Result<Uri> {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LuminaSchedule")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("无法创建相册图片")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("无法写入相册图片")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        }
    }

    fun saveBitmapToCacheForShare(context: Context, bitmap: Bitmap, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }
}
