package com.lumina.schedule.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable

@Serializable
enum class ScheduleRole(val displayName: String, val subtitle: String) {
    K12_STUDENT("中小学模式", "固定周课表 · 早读/晚自习 · 清晰学科视图"),
    UNIVERSITY_STUDENT("大学/研究生", "单双周/自定义周 · 教室楼栋 · 学分与周次推算"),
    TEACHER("教师授课模式", "授课班级标注 · 课时统计 · 多课表切换")
}

@Serializable
enum class SlotSection(val displayName: String) {
    MORNING_EXTRA("早读"),
    MORNING("上午"),
    AFTERNOON("下午"),
    EVENING("晚间")
}

@Serializable
enum class WeekMode(val displayName: String) {
    ALL("每周"),
    ODD("单周"),
    EVEN("双周"),
    CUSTOM("自定义")
}

@Entity(tableName = "schedules")
@Serializable
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val roleType: ScheduleRole = ScheduleRole.UNIVERSITY_STUDENT,
    val semesterStartDate: String, // ISO-8601 yyyy-MM-dd
    val totalWeeks: Int = 20,
    val showWeekend: Boolean = true,
    val displayDays: Int = if (showWeekend) 7 else 5, // 5 (Mon-Fri), 6 (Mon-Sat), or 7 (Mon-Sun)
    val showMorningEvening: Boolean = false,
    val lunchBreakLabel: String = "午休",
    val eveningBreakLabel: String = "",
    val reminderEnabled: Boolean = true,
    val reminderLeadMinutes: Int = 15,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val effectiveDisplayDays: Int
        get() = displayDays.coerceIn(5, 7)
}

@Entity(
    tableName = "time_slots",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scheduleId")]
)
@Serializable
data class TimeSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long,
    val slotIndex: Int, // 1-based ordering index
    val label: String, // e.g., "早读", "1", "2", "晚1"
    val section: SlotSection = SlotSection.MORNING,
    val startTime: String, // HH:mm
    val endTime: String    // HH:mm
)

@Entity(
    tableName = "courses",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scheduleId")]
)
@Serializable
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long,
    val name: String,
    val teacher: String = "",
    val targetClass: String = "", // Primarily used in TEACHER role
    val location: String = "",
    val credits: Float = 0f,      // Primarily used in UNIVERSITY_STUDENT role
    val colorArgb: Int,
    val note: String = ""
)

@Entity(
    tableName = "course_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
@Serializable
data class CourseSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val startSlot: Int, // matches TimeSlotEntity.slotIndex
    val endSlot: Int,
    val locationOverride: String = "",
    val weekMode: WeekMode = WeekMode.ALL,
    val startWeek: Int = 1,
    val endWeek: Int = 20,
    val customWeeksCsv: String = "" // e.g. "1,2,4,6,8"
) {
    fun customWeekSet(): Set<Int> {
        if (customWeeksCsv.isBlank()) return emptySet()
        return customWeeksCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
    }
}

@Entity(
    tableName = "session_notes",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
@Serializable
data class SessionNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val dateIso: String = "", // optional specific date yyyy-MM-dd
    val content: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class CourseWithSessions(
    @Embedded val course: CourseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "courseId"
    )
    val sessions: List<CourseSessionEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "courseId"
    )
    val notes: List<SessionNoteEntity> = emptyList()
)

data class ScheduleFullData(
    val schedule: ScheduleEntity,
    val timeSlots: List<TimeSlotEntity>,
    val courses: List<CourseWithSessions>
)
