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

    fun importFromJson(rawJson: String): Result<LuminaBackupPayload> {
        return runCatching {
            val cleaned = rawJson.trim()
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val payload = json.decodeFromString<LuminaBackupPayload>(cleaned)
            require(payload.schedule.name.isNotBlank()) { "课表名称为空" }
            require(payload.timeSlots.isNotEmpty()) { "作息时间表为空" }
            payload
        }
    }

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

        val dayCount = if (data.schedule.showWeekend) 7 else 5
        val weekDates = ScheduleEngine.datesForWeek(data.schedule, weekNumber)
        val dayLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

        val axisWidth = 136f
        val gridLeft = 40f + axisWidth
        val gridRight = width - 40f
        val gridTop = 290f
        val gridBottom = height - 90f
        val colWidth = (gridRight - gridLeft) / dayCount
        val slotCount = data.timeSlots.size.coerceAtLeast(1)
        val rowHeight = (gridBottom - gridTop) / slotCount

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

        // 4. Grid lines & time axis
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

        data.timeSlots.forEachIndexed { idx, slot ->
            val y = gridTop + idx * rowHeight
            if (appearance.showGridLines) {
                canvas.drawLine(gridLeft, y, gridRight, y, linePaint)
            }
            val cx = 40f + axisWidth / 2f
            canvas.drawText(slot.label, cx, y + rowHeight * 0.42f, slotLabelPaint)
            canvas.drawText(slot.startTime, cx, y + rowHeight * 0.68f, slotTimePaint)
            canvas.drawText(slot.endTime, cx, y + rowHeight * 0.86f, slotTimePaint)
        }

        // 5. Course cards
        val slotIndexToRow = data.timeSlots.mapIndexed { idx, slot -> slot.slotIndex to idx }.toMap()
        val cardRadius = appearance.cardCornerRadiusDp * 2.5f

        for (day in 1..dayCount) {
            val positioned = ScheduleEngine.resolveDayLayout(
                courses = data.courses,
                dayOfWeek = day,
                weekNumber = weekNumber,
                showNonCurrentWeek = appearance.showNonCurrentWeek
            )
            for (item in positioned) {
                val startRow = slotIndexToRow[item.session.startSlot] ?: continue
                val endRow = (slotIndexToRow[item.session.endSlot] ?: startRow).coerceAtLeast(startRow)

                val cellW = colWidth / item.columnCount
                val left = gridLeft + (day - 1) * colWidth + item.columnIndex * cellW + 6f
                val right = left + cellW - 12f
                val top = gridTop + startRow * rowHeight + 6f
                val bottom = gridTop + (endRow + 1) * rowHeight - 6f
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

                val subtitle = ScheduleEngine.cardSubtitle(data.schedule.roleType, item.course, item.session)
                drawWrappedText(
                    canvas = canvas,
                    title = item.course.name,
                    subtitle = if (item.isCurrentWeek) subtitle else "[非本周]\n$subtitle",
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
