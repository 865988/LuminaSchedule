package com.lumina.schedule.data.seed

import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.local.entity.SlotSection
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.local.entity.WeekMode
import com.lumina.schedule.ui.theme.MorandiCoursePalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class SeedCourseSpec(
    val course: CourseEntity,
    val sessions: List<CourseSessionEntity>,
    val notes: List<SessionNoteEntity> = emptyList()
)

data class SeedScheduleBundle(
    val schedule: ScheduleEntity,
    val timeSlots: List<TimeSlotEntity>,
    val courses: List<SeedCourseSpec>
)

enum class ScheduleTemplateId(
    val title: String,
    val badge: String,
    val description: String,
    val role: ScheduleRole,
    val accentColorIndex: Int
) {
    PRIMARY_SCHOOL(
        title = "小学五年级课表",
        badge = "小学",
        description = "语数英科美音体均衡排布，含晨读与兴趣社团",
        role = ScheduleRole.K12_STUDENT,
        accentColorIndex = 7
    ),
    MIDDLE_SCHOOL(
        title = "初中九年级课表",
        badge = "初中",
        description = "语数英物化道法历史全覆盖，含早读与晚自习",
        role = ScheduleRole.K12_STUDENT,
        accentColorIndex = 2
    ),
    HIGH_SCHOOL(
        title = "高中理科示范课表",
        badge = "高中",
        description = "高一/高二物化生标准节律，含早晚自习与作业清单",
        role = ScheduleRole.K12_STUDENT,
        accentColorIndex = 5
    ),
    UNI_CS(
        title = "大学理工 · 计算机系",
        badge = "大学理工",
        description = "数据结构、高数、操作系统、AI导论，含单双周选修",
        role = ScheduleRole.UNIVERSITY_STUDENT,
        accentColorIndex = 0
    ),
    UNI_ARTS(
        title = "大学人文 · 艺术设计",
        badge = "大学文创",
        description = "视觉传达、艺术史、交互美学、摄影工作坊与研讨课",
        role = ScheduleRole.UNIVERSITY_STUDENT,
        accentColorIndex = 1
    ),
    GRADUATE(
        title = "研究生科研与研讨",
        badge = "研究生",
        description = "组会、文献精读、学术写作、实验排班与专题讨论",
        role = ScheduleRole.UNIVERSITY_STUDENT,
        accentColorIndex = 4
    ),
    TEACHER_K12(
        title = "中小学学科教师",
        badge = "中小学教师",
        description = "多班级授课标注、竞赛培优、教研组集体备课与班会",
        role = ScheduleRole.TEACHER,
        accentColorIndex = 3
    ),
    TEACHER_UNI(
        title = "高校教师授课表",
        badge = "高校教师",
        description = "本科大班授课、研究生讨论班、Office Hour 答疑与组会",
        role = ScheduleRole.TEACHER,
        accentColorIndex = 6
    )
}

data class SubjectQuickPreset(
    val name: String,
    val colorArgb: Int,
    val defaultLocation: String = ""
)

object TemplateSeeder {

    fun quickSubjectsForRole(role: ScheduleRole): List<SubjectQuickPreset> = when (role) {
        ScheduleRole.K12_STUDENT -> listOf(
            SubjectQuickPreset("语文", MorandiCoursePalette.colorAt(1), "本班教室"),
            SubjectQuickPreset("数学", MorandiCoursePalette.colorAt(0), "本班教室"),
            SubjectQuickPreset("英语", MorandiCoursePalette.colorAt(4), "本班教室"),
            SubjectQuickPreset("物理", MorandiCoursePalette.colorAt(5), "物理实验室"),
            SubjectQuickPreset("化学", MorandiCoursePalette.colorAt(2), "化学实验室"),
            SubjectQuickPreset("生物", MorandiCoursePalette.colorAt(7), "本班教室"),
            SubjectQuickPreset("历史", MorandiCoursePalette.colorAt(3), "本班教室"),
            SubjectQuickPreset("地理", MorandiCoursePalette.colorAt(12), "本班教室"),
            SubjectQuickPreset("道德与法治", MorandiCoursePalette.colorAt(8), "本班教室"),
            SubjectQuickPreset("体育", MorandiCoursePalette.colorAt(6), "操场"),
            SubjectQuickPreset("美术/音乐", MorandiCoursePalette.colorAt(9), "艺术教室"),
            SubjectQuickPreset("晚自习", MorandiCoursePalette.colorAt(10), "本班教室")
        )

        ScheduleRole.UNIVERSITY_STUDENT -> listOf(
            SubjectQuickPreset("高等数学", MorandiCoursePalette.colorAt(0), "主教学楼"),
            SubjectQuickPreset("大学英语", MorandiCoursePalette.colorAt(4), "外语楼"),
            SubjectQuickPreset("线性代数", MorandiCoursePalette.colorAt(5), "明理楼"),
            SubjectQuickPreset("数据结构", MorandiCoursePalette.colorAt(2), "信息楼"),
            SubjectQuickPreset("大学物理", MorandiCoursePalette.colorAt(10), "理科楼"),
            SubjectQuickPreset("专业研讨课", MorandiCoursePalette.colorAt(1), "研讨室"),
            SubjectQuickPreset("通识选修课", MorandiCoursePalette.colorAt(3), "人文馆"),
            SubjectQuickPreset("体育专项", MorandiCoursePalette.colorAt(7), "体育馆"),
            SubjectQuickPreset("学术组会", MorandiCoursePalette.colorAt(8), "实验室")
        )

        ScheduleRole.TEACHER -> listOf(
            SubjectQuickPreset("学科正课", MorandiCoursePalette.colorAt(0)),
            SubjectQuickPreset("实验指导课", MorandiCoursePalette.colorAt(5), "实验楼"),
            SubjectQuickPreset("习题讲评", MorandiCoursePalette.colorAt(2)),
            SubjectQuickPreset("竞赛培优", MorandiCoursePalette.colorAt(4), "科创中心"),
            SubjectQuickPreset("教研组备课", MorandiCoursePalette.colorAt(3), "会议室"),
            SubjectQuickPreset("班会课", MorandiCoursePalette.colorAt(1)),
            SubjectQuickPreset("答疑 Office Hour", MorandiCoursePalette.colorAt(7), "教师办公室"),
            SubjectQuickPreset("晚自习值班", MorandiCoursePalette.colorAt(10))
        )
    }

    fun defaultSemesterStartDate(today: LocalDate = LocalDate.now()): String {
        return LocalDate.of(today.year, 9, 1).toString()
    }

    fun defaultSemesterStartMonday(today: LocalDate = LocalDate.now()): String {
        return defaultSemesterStartDate(today)
    }

    fun defaultTimeSlotsForRole(
        role: ScheduleRole,
        includeMorningEvening: Boolean = (role == ScheduleRole.K12_STUDENT),
        scheduleId: Long = 0L
    ): List<TimeSlotEntity> {
        val raw = when (role) {
            ScheduleRole.K12_STUDENT -> buildList {
                if (includeMorningEvening) {
                    add(Triple("早读", SlotSection.MORNING_EXTRA, "07:20" to "07:50"))
                }
                add(Triple("1", SlotSection.MORNING, "08:00" to "08:45"))
                add(Triple("2", SlotSection.MORNING, "08:55" to "09:40"))
                add(Triple("3", SlotSection.MORNING, "10:05" to "10:50"))
                add(Triple("4", SlotSection.MORNING, "11:00" to "11:45"))
                add(Triple("5", SlotSection.AFTERNOON, "14:00" to "14:45"))
                add(Triple("6", SlotSection.AFTERNOON, "14:55" to "15:40"))
                add(Triple("7", SlotSection.AFTERNOON, "15:55" to "16:40"))
                add(Triple("8", SlotSection.AFTERNOON, "16:50" to "17:35"))
                if (includeMorningEvening) {
                    add(Triple("晚1", SlotSection.EVENING, "19:00" to "19:50"))
                    add(Triple("晚2", SlotSection.EVENING, "20:00" to "20:50"))
                }
            }

            ScheduleRole.UNIVERSITY_STUDENT -> buildList {
                if (includeMorningEvening) {
                    add(Triple("早自习", SlotSection.MORNING_EXTRA, "07:30" to "07:55"))
                }
                add(Triple("1", SlotSection.MORNING, "08:00" to "08:45"))
                add(Triple("2", SlotSection.MORNING, "08:55" to "09:40"))
                add(Triple("3", SlotSection.MORNING, "10:00" to "10:45"))
                add(Triple("4", SlotSection.MORNING, "10:55" to "11:40"))
                add(Triple("5", SlotSection.AFTERNOON, "14:00" to "14:45"))
                add(Triple("6", SlotSection.AFTERNOON, "14:55" to "15:40"))
                add(Triple("7", SlotSection.AFTERNOON, "16:00" to "16:45"))
                add(Triple("8", SlotSection.AFTERNOON, "16:55" to "17:40"))
                add(Triple("9", SlotSection.EVENING, "19:00" to "19:45"))
                add(Triple("10", SlotSection.EVENING, "19:55" to "20:40"))
                if (includeMorningEvening) {
                    add(Triple("11", SlotSection.EVENING, "20:50" to "21:35"))
                }
            }

            ScheduleRole.TEACHER -> buildList {
                if (includeMorningEvening) {
                    add(Triple("早读", SlotSection.MORNING_EXTRA, "07:30" to "07:55"))
                }
                add(Triple("1", SlotSection.MORNING, "08:00" to "08:45"))
                add(Triple("2", SlotSection.MORNING, "08:55" to "09:40"))
                add(Triple("3", SlotSection.MORNING, "10:00" to "10:45"))
                add(Triple("4", SlotSection.MORNING, "10:55" to "11:40"))
                add(Triple("5", SlotSection.AFTERNOON, "14:00" to "14:45"))
                add(Triple("6", SlotSection.AFTERNOON, "14:55" to "15:40"))
                add(Triple("7", SlotSection.AFTERNOON, "15:55" to "16:40"))
                add(Triple("8", SlotSection.AFTERNOON, "16:50" to "17:35"))
                if (includeMorningEvening) {
                    add(Triple("晚修", SlotSection.EVENING, "19:00" to "20:30"))
                }
            }
        }

        return raw.mapIndexed { idx, (label, section, times) ->
            TimeSlotEntity(
                scheduleId = scheduleId,
                slotIndex = idx + 1,
                label = label,
                section = section,
                startTime = times.first,
                endTime = times.second
            )
        }
    }

    /**
     * High-school preset: 5 morning + 4 afternoon + 3 evening self-study periods
     * (optional morning reading slot at top).
     */
    fun highSchoolTimeSlots(
        scheduleId: Long = 0L,
        includeMorningRead: Boolean = false
    ): List<TimeSlotEntity> {
        val raw = buildList {
            if (includeMorningRead) {
                add(Triple("早读", SlotSection.MORNING_EXTRA, "07:20" to "07:45"))
            }
            add(Triple("1", SlotSection.MORNING, "07:50" to "08:30"))
            add(Triple("2", SlotSection.MORNING, "08:40" to "09:20"))
            add(Triple("3", SlotSection.MORNING, "09:35" to "10:15"))
            add(Triple("4", SlotSection.MORNING, "10:25" to "11:05"))
            add(Triple("5", SlotSection.MORNING, "11:15" to "12:02"))
            add(Triple("6", SlotSection.AFTERNOON, "14:30" to "15:10"))
            add(Triple("7", SlotSection.AFTERNOON, "15:20" to "16:00"))
            add(Triple("8", SlotSection.AFTERNOON, "16:10" to "16:50"))
            add(Triple("9", SlotSection.AFTERNOON, "17:00" to "17:45"))
            add(Triple("晚1", SlotSection.EVENING, "19:20" to "20:05"))
            add(Triple("晚2", SlotSection.EVENING, "20:20" to "21:00"))
            add(Triple("晚3", SlotSection.EVENING, "21:20" to "21:50"))
        }
        return raw.mapIndexed { idx, (label, section, times) ->
            TimeSlotEntity(
                scheduleId = scheduleId,
                slotIndex = idx + 1,
                label = label,
                section = section,
                startTime = times.first,
                endTime = times.second
            )
        }
    }

    fun buildBlankSchedule(
        role: ScheduleRole,
        name: String? = null,
        today: LocalDate = LocalDate.now()
    ): SeedScheduleBundle {
        val defaultName = name ?: when (role) {
            ScheduleRole.K12_STUDENT -> "我的新学期课表"
            ScheduleRole.UNIVERSITY_STUDENT -> "2026 秋季学期课表"
            ScheduleRole.TEACHER -> "本学期授课安排"
        }
        val includeExtra = role == ScheduleRole.K12_STUDENT
        val schedule = ScheduleEntity(
            name = defaultName,
            roleType = role,
            semesterStartDate = defaultSemesterStartDate(today),
            totalWeeks = 20,
            showWeekend = role == ScheduleRole.UNIVERSITY_STUDENT,
            showMorningEvening = includeExtra,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            isActive = true
        )
        return SeedScheduleBundle(
            schedule = schedule,
            timeSlots = defaultTimeSlotsForRole(role, includeExtra),
            courses = emptyList()
        )
    }

    fun buildDemoBundle(
        role: ScheduleRole,
        today: LocalDate = LocalDate.now()
    ): SeedScheduleBundle = when (role) {
        ScheduleRole.UNIVERSITY_STUDENT -> buildTemplateBundle(ScheduleTemplateId.UNI_CS, today)
        ScheduleRole.K12_STUDENT -> buildTemplateBundle(ScheduleTemplateId.HIGH_SCHOOL, today)
        ScheduleRole.TEACHER -> buildTemplateBundle(ScheduleTemplateId.TEACHER_K12, today)
    }

    fun buildTemplateBundle(
        templateId: ScheduleTemplateId,
        today: LocalDate = LocalDate.now()
    ): SeedScheduleBundle = when (templateId) {
        ScheduleTemplateId.PRIMARY_SCHOOL -> buildPrimaryDemo(today)
        ScheduleTemplateId.MIDDLE_SCHOOL -> buildMiddleSchoolDemo(today)
        ScheduleTemplateId.HIGH_SCHOOL -> buildHighSchoolDemo(today)
        ScheduleTemplateId.UNI_CS -> buildUniversityCsDemo(today)
        ScheduleTemplateId.UNI_ARTS -> buildUniversityArtsDemo(today)
        ScheduleTemplateId.GRADUATE -> buildGraduateDemo(today)
        ScheduleTemplateId.TEACHER_K12 -> buildTeacherK12Demo(today)
        ScheduleTemplateId.TEACHER_UNI -> buildTeacherUniDemo(today)
    }

    private fun buildPrimaryDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "小学五年级(2)班",
            roleType = ScheduleRole.K12_STUDENT,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 20,
            showWeekend = false,
            showMorningEvening = false,
            reminderEnabled = true,
            reminderLeadMinutes = 10,
            isActive = true
        )
        val slots = listOf(
            TimeSlotEntity(scheduleId = 0, slotIndex = 1, label = "晨读", section = SlotSection.MORNING_EXTRA, startTime = "08:00", endTime = "08:20"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 2, label = "1", section = SlotSection.MORNING, startTime = "08:30", endTime = "09:10"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 3, label = "2", section = SlotSection.MORNING, startTime = "09:20", endTime = "10:00"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 4, label = "3", section = SlotSection.MORNING, startTime = "10:25", endTime = "11:05"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 5, label = "4", section = SlotSection.MORNING, startTime = "11:15", endTime = "11:55"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 6, label = "5", section = SlotSection.AFTERNOON, startTime = "14:00", endTime = "14:40"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 7, label = "6", section = SlotSection.AFTERNOON, startTime = "14:55", endTime = "15:35"),
            TimeSlotEntity(scheduleId = 0, slotIndex = 8, label = "社团", section = SlotSection.AFTERNOON, startTime = "15:50", endTime = "16:40")
        )
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "晨读时光", teacher = "林老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(9)),
                (1..5).map { CourseSessionEntity(courseId = 0, dayOfWeek = it, startSlot = 1, endSlot = 1) }
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "语文", teacher = "林老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 3, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 3, endSlot = 3)
                ),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "背诵古诗《山居秋暝》并抄写生字"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "数学", teacher = "陈老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(0)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 3, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 3, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 3, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 2, endSlot = 2)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "英语", teacher = "Miss Li", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 4, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 4, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 4, endSlot = 4)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "科学实验", teacher = "周老师", location = "科学实验室", colorArgb = MorandiCoursePalette.colorAt(5)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 6, endSlot = 6),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 6, endSlot = 6)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "美术与手工", teacher = "苏老师", location = "美术室 201", colorArgb = MorandiCoursePalette.colorAt(3)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 6, endSlot = 7),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 7, endSlot = 7)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "音乐合唱", teacher = "吴老师", location = "音乐厅", colorArgb = MorandiCoursePalette.colorAt(8)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 4, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 6, endSlot = 6)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "阳光体育", teacher = "赵老师", location = "田径场", colorArgb = MorandiCoursePalette.colorAt(7)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 5, endSlot = 5),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 6, endSlot = 6),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 7, endSlot = 7)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "编程与机器人社团", teacher = "科创老师", location = "创客教室", colorArgb = MorandiCoursePalette.colorAt(12)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 8, endSlot = 8),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 8, endSlot = 8)
                )
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildMiddleSchoolDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "初中九年级(1)班",
            roleType = ScheduleRole.K12_STUDENT,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 20,
            showWeekend = false,
            showMorningEvening = true,
            reminderEnabled = true,
            reminderLeadMinutes = 10,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.K12_STUDENT, includeMorningEvening = true)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "语英早读", teacher = "班主任", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(9)),
                (1..5).map { CourseSessionEntity(courseId = 0, dayOfWeek = it, startSlot = 1, endSlot = 1) }
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "数学", teacher = "郑老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(0)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 2, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 3, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 2, endSlot = 2)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "语文", teacher = "陆老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 4, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 3, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 3, endSlot = 4)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "英语", teacher = "何老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 6, endSlot = 6),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 3, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 6, endSlot = 6),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 6, endSlot = 6)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "物理", teacher = "孙老师", location = "理化楼 102", colorArgb = MorandiCoursePalette.colorAt(5)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 7, endSlot = 8),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 6, endSlot = 7)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "化学", teacher = "方老师", location = "理化楼 205", colorArgb = MorandiCoursePalette.colorAt(2)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 6, endSlot = 7),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 7, endSlot = 7)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "道德与法治 / 历史", teacher = "钱老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(3)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 8, endSlot = 8),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 8, endSlot = 8),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 7, endSlot = 8)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "晚自习 · 专项刷题", teacher = "值班老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(10)),
                (1..4).map { CourseSessionEntity(courseId = 0, dayOfWeek = it, startSlot = 10, endSlot = 11) }
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildHighSchoolDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "高一(3)班 · 理科课表",
            roleType = ScheduleRole.K12_STUDENT,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 20,
            showWeekend = false,
            showMorningEvening = true,
            reminderEnabled = true,
            reminderLeadMinutes = 10,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.K12_STUDENT, includeMorningEvening = true)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "语文早读", teacher = "张雅宁", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 1, endSlot = 1),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 1, endSlot = 1),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 1, endSlot = 1)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "英语早读", teacher = "李薇", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 1, endSlot = 1),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 1, endSlot = 1)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "数学", teacher = "王建国", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(0)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 2, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 4, endSlot = 5),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 2, endSlot = 2)
                ),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "练习册 P42 三角函数大题 1-5 题"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "语文", teacher = "张雅宁", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 2, endSlot = 3),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 2, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 3, endSlot = 4)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "英语", teacher = "李薇", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 4, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 3, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 6, endSlot = 6)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "物理", teacher = "刘明", location = "物理实验室", colorArgb = MorandiCoursePalette.colorAt(5)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 6, endSlot = 7),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 6, endSlot = 6),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 7, endSlot = 7)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "化学", teacher = "陈思", location = "化学楼 201", colorArgb = MorandiCoursePalette.colorAt(2)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 6, endSlot = 7),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 6, endSlot = 6)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "生物", teacher = "周然", location = "生物实验室", colorArgb = MorandiCoursePalette.colorAt(7)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 4, endSlot = 5),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 7, endSlot = 7)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "体育与社团活动", teacher = "孙强", location = "田径操场", colorArgb = MorandiCoursePalette.colorAt(6)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 8, endSlot = 9),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 8, endSlot = 9)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "晚自习 · 自主复习", teacher = "值班老师", location = "本班教室", colorArgb = MorandiCoursePalette.colorAt(10)),
                (1..4).map { CourseSessionEntity(courseId = 0, dayOfWeek = it, startSlot = 10, endSlot = 11) }
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildUniversityCsDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "大学理工 · 计算机系",
            roleType = ScheduleRole.UNIVERSITY_STUDENT,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 18,
            showWeekend = false,
            showMorningEvening = false,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.UNIVERSITY_STUDENT, includeMorningEvening = false)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "数据结构与算法", teacher = "林致远", location = "明理楼 B302", credits = 4.0f, colorArgb = MorandiCoursePalette.colorAt(0), note = "需携带笔记本电脑上机演练"),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 3, endSlot = 4, startWeek = 1, endWeek = 16)
                ),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "完成红黑树插入实验报告（周五前提交）"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "人机交互与界面美学", teacher = "沈清浅", location = "艺术设计馆 204", credits = 2.5f, colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 5, endSlot = 6, startWeek = 1, endWeek = 16)),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "整理莫兰迪色彩系统调研 PPT"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "高等数学 (下)", teacher = "周明轩", location = "主教学楼 105", credits = 5.0f, colorArgb = MorandiCoursePalette.colorAt(2)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "操作系统原理", teacher = "陈景行", location = "信息楼 A408", credits = 3.5f, colorArgb = MorandiCoursePalette.colorAt(3)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 5, endSlot = 6, startWeek = 1, endWeek = 16),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 3, endSlot = 4, weekMode = WeekMode.ODD, startWeek = 1, endWeek = 15)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "大学英语口语研讨", teacher = "Emily Wang", location = "外语楼 312", credits = 2.0f, colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "人工智能导论", teacher = "许墨白", location = "实验中心 501", credits = 3.0f, colorArgb = MorandiCoursePalette.colorAt(5)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 5, endSlot = 7, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "摄影与光影构图（双周）", teacher = "陆川", location = "人文馆 108", credits = 1.5f, colorArgb = MorandiCoursePalette.colorAt(6)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 9, endSlot = 10, weekMode = WeekMode.EVEN, startWeek = 2, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "羽毛球专项体育", teacher = "赵健", location = "综合体育馆 2F", credits = 1.0f, colorArgb = MorandiCoursePalette.colorAt(7)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 5, endSlot = 6, startWeek = 1, endWeek = 16))
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildUniversityArtsDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "大学人文 · 艺术设计",
            roleType = ScheduleRole.UNIVERSITY_STUDENT,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 18,
            showWeekend = false,
            showMorningEvening = false,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.UNIVERSITY_STUDENT, includeMorningEvening = false)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "视觉传达与字体设计", teacher = "叶知秋", location = "美术馆 302", credits = 3.5f, colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 3, endSlot = 4, startWeek = 1, endWeek = 16),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 3, endSlot = 4, startWeek = 1, endWeek = 16)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "西方现代艺术史", teacher = "顾念", location = "人文楼 201", credits = 2.0f, colorArgb = MorandiCoursePalette.colorAt(8)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "色彩心理学与品牌美学", teacher = "温宁", location = "设计工坊 104", credits = 3.0f, colorArgb = MorandiCoursePalette.colorAt(3)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 5, endSlot = 7, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "胶片摄影工作坊", teacher = "梁言", location = "暗房实验室", credits = 2.0f, colorArgb = MorandiCoursePalette.colorAt(11)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 5, endSlot = 6, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "世界电影赏析（双周）", teacher = "程风", location = "学术报告厅", credits = 1.5f, colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 9, endSlot = 10, weekMode = WeekMode.EVEN, startWeek = 2, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "插画与版画创作", teacher = "许愿", location = "艺术楼 405", credits = 3.0f, colorArgb = MorandiCoursePalette.colorAt(2)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 1, endSlot = 3, startWeek = 1, endWeek = 16))
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildGraduateDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "研究生 · 科研与研讨",
            roleType = ScheduleRole.UNIVERSITY_STUDENT,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 18,
            showWeekend = false,
            showMorningEvening = false,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.UNIVERSITY_STUDENT, includeMorningEvening = false)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "课题组每周例会", teacher = "导师团队", location = "科研楼 608", credits = 0f, colorArgb = MorandiCoursePalette.colorAt(0)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 3, endSlot = 4, startWeek = 1, endWeek = 18)),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "准备本周实验消融结果汇报 slides"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "深度学习前沿研讨", teacher = "张教授", location = "信息楼 502", credits = 3.0f, colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 5, endSlot = 7, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "学术论文写作与规范", teacher = "Prof. Chen", location = "研究生院 210", credits = 2.0f, colorArgb = MorandiCoursePalette.colorAt(2)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 14))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "顶会文献精读 Seminar", teacher = "实验室小组", location = "科研楼 608", credits = 1.0f, colorArgb = MorandiCoursePalette.colorAt(5)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 5, endSlot = 6, weekMode = WeekMode.ODD, startWeek = 1, endWeek = 17))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "实验室集群实验排班", teacher = "自主科研", location = "AI Lab 305", credits = 0f, colorArgb = MorandiCoursePalette.colorAt(10)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 3, endSlot = 6, startWeek = 1, endWeek = 18))
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildTeacherK12Demo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "中小学教师 · 数学组",
            roleType = ScheduleRole.TEACHER,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 20,
            showWeekend = false,
            showMorningEvening = false,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.TEACHER, includeMorningEvening = false)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "高中数学 · 必修二", targetClass = "高一(3)班", location = "博学楼 303", colorArgb = MorandiCoursePalette.colorAt(0), note = "本周进度：空间向量与立体几何"),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 1, endSlot = 2),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 3, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 1, endSlot = 1)
                ),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "打印随堂小测卷 48 份"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "高中数学 · 必修二", targetClass = "高一(5)班", location = "博学楼 305", colorArgb = MorandiCoursePalette.colorAt(2)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 3, endSlot = 4),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 5, endSlot = 6),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 2, endSlot = 2)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "数学竞赛培优", targetClass = "高一竞赛班", location = "科创中心 202", colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 7, endSlot = 8),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 7, endSlot = 8)
                ),
                notes = listOf(SessionNoteEntity(courseId = 0, content = "准备数论专题例题讲义"))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "数学教研组集体备课", targetClass = "高一数学教研组", location = "行政楼 410 会议室", colorArgb = MorandiCoursePalette.colorAt(3)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 5, endSlot = 6))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "班会与学情谈话", targetClass = "高一(3)班", location = "博学楼 303", colorArgb = MorandiCoursePalette.colorAt(1)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 7, endSlot = 8))
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }

    private fun buildTeacherUniDemo(today: LocalDate): SeedScheduleBundle {
        val schedule = ScheduleEntity(
            name = "高校教师 · 计算机学院",
            roleType = ScheduleRole.TEACHER,
            semesterStartDate = defaultSemesterStartMonday(today),
            totalWeeks = 18,
            showWeekend = false,
            showMorningEvening = false,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            isActive = true
        )
        val slots = defaultTimeSlotsForRole(ScheduleRole.UNIVERSITY_STUDENT, includeMorningEvening = false)
        val courses = listOf(
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "软件工程导论", targetClass = "软工2301-2302班", location = "明理楼 A201", colorArgb = MorandiCoursePalette.colorAt(0)),
                listOf(
                    CourseSessionEntity(courseId = 0, dayOfWeek = 1, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16),
                    CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 1, endSlot = 2, startWeek = 1, endWeek = 16)
                )
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "移动应用架构设计", targetClass = "计科2201班", location = "信息楼 B405", colorArgb = MorandiCoursePalette.colorAt(5)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 2, startSlot = 5, endSlot = 6, startWeek = 1, endWeek = 16))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "Office Hour 学生答疑", targetClass = "本科生开放预约", location = "信息楼 518 办公室", colorArgb = MorandiCoursePalette.colorAt(7)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 3, startSlot = 5, endSlot = 6, startWeek = 1, endWeek = 18))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "研究生专题讨论班", targetClass = "硕博课题组", location = "科研楼 608", colorArgb = MorandiCoursePalette.colorAt(4)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 4, startSlot = 3, endSlot = 4, startWeek = 1, endWeek = 18))
            ),
            SeedCourseSpec(
                CourseEntity(scheduleId = 0, name = "学院教学工作例会", targetClass = "计算机学院", location = "学院会议室 301", colorArgb = MorandiCoursePalette.colorAt(3)),
                listOf(CourseSessionEntity(courseId = 0, dayOfWeek = 5, startSlot = 5, endSlot = 6, weekMode = WeekMode.ODD, startWeek = 1, endWeek = 17))
            )
        )
        return SeedScheduleBundle(schedule, slots, courses)
    }
}
