package com.lumina.schedule.data.repository

import android.content.Context
import android.net.Uri
import com.lumina.schedule.data.local.dao.ScheduleDao
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.preferences.AppearancePreferences
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.data.seed.SeedScheduleBundle
import com.lumina.schedule.data.seed.TemplateSeeder
import com.lumina.schedule.domain.export.LuminaBackupPayload
import com.lumina.schedule.domain.reminder.ReminderScheduler
import com.lumina.schedule.ui.theme.DarkModePreference
import com.lumina.schedule.ui.theme.LuminaThemeId
import com.lumina.schedule.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ScheduleRepository(
    private val context: Context,
    private val dao: ScheduleDao,
    private val appearancePreferences: AppearancePreferences
) {

    val appearanceFlow: Flow<AppearanceSettings> = appearancePreferences.settingsFlow

    val allSchedulesFlow: Flow<List<ScheduleEntity>> = dao.observeAllSchedules()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeScheduleFullDataFlow: Flow<ScheduleFullData?> =
        dao.observeActiveSchedule().flatMapLatest { schedule ->
            if (schedule == null) {
                flowOf(null)
            } else {
                combine(
                    dao.observeTimeSlots(schedule.id),
                    dao.observeCoursesWithSessions(schedule.id)
                ) { slots, courses ->
                    ScheduleFullData(schedule, slots, courses)
                }
            }
        }

    suspend fun getActiveScheduleFullDataOnce(): ScheduleFullData? {
        val schedule = dao.getActiveScheduleOnce() ?: return null
        val slots = dao.getTimeSlotsOnce(schedule.id)
        val courses = dao.getCoursesWithSessionsOnce(schedule.id)
        return ScheduleFullData(schedule, slots, courses)
    }

    suspend fun createScheduleFromBundle(bundle: SeedScheduleBundle, activate: Boolean = true): Long {
        if (activate) {
            dao.clearActiveSchedule()
        }
        val scheduleId = dao.insertSchedule(bundle.schedule.copy(id = 0, isActive = activate))
        dao.replaceTimeSlots(scheduleId, bundle.timeSlots)
        for (spec in bundle.courses) {
            val courseId = dao.upsertCourseWithSessions(
                course = spec.course.copy(id = 0, scheduleId = scheduleId),
                sessions = spec.sessions
            )
            for (note in spec.notes) {
                dao.insertNote(note.copy(id = 0, courseId = courseId))
            }
        }
        onDataMutated()
        return scheduleId
    }

    suspend fun completeOnboarding(role: ScheduleRole, loadDemo: Boolean) {
        val bundle = if (loadDemo) {
            TemplateSeeder.buildDemoBundle(role)
        } else {
            TemplateSeeder.buildBlankSchedule(role)
        }
        createScheduleFromBundle(bundle, activate = true)
        appearancePreferences.setOnboardingCompleted(true)
    }

    suspend fun createNewSchedule(
        name: String,
        role: ScheduleRole,
        includeMorningEvening: Boolean,
        displayDays: Int,
        loadDemoCourses: Boolean
    ): Long {
        val clampedDays = displayDays.coerceIn(5, 7)
        val bundle = if (loadDemoCourses) {
            val demo = TemplateSeeder.buildDemoBundle(role)
            demo.copy(
                schedule = demo.schedule.copy(
                    name = name.ifBlank { demo.schedule.name },
                    showWeekend = clampedDays > 5,
                    displayDays = clampedDays
                )
            )
        } else {
            val blank = TemplateSeeder.buildBlankSchedule(role, name.ifBlank { null })
            blank.copy(
                schedule = blank.schedule.copy(
                    showMorningEvening = includeMorningEvening,
                    showWeekend = clampedDays > 5,
                    displayDays = clampedDays
                ),
                timeSlots = TemplateSeeder.defaultTimeSlotsForRole(role, includeMorningEvening)
            )
        }
        return createScheduleFromBundle(bundle, activate = true)
    }

    suspend fun switchActiveSchedule(scheduleId: Long) {
        dao.setActiveSchedule(scheduleId)
        onDataMutated()
    }

    suspend fun updateSchedule(schedule: ScheduleEntity) {
        dao.updateSchedule(schedule)
        onDataMutated()
    }

    suspend fun deleteSchedule(schedule: ScheduleEntity) {
        dao.deleteSchedule(schedule)
        // Ensure another schedule becomes active if the deleted one was active
        val active = dao.getActiveScheduleOnce()
        if (active == null) {
            val count = dao.getScheduleCount()
            if (count == 0) {
                createScheduleFromBundle(
                    TemplateSeeder.buildBlankSchedule(ScheduleRole.UNIVERSITY_STUDENT),
                    activate = true
                )
                return
            }
        }
        onDataMutated()
    }

    suspend fun updateTimeSlots(
        scheduleId: Long,
        slots: List<TimeSlotEntity>,
        lunchBreakLabel: String? = null,
        eveningBreakLabel: String? = null,
        sessionShiftDelta: Int = 0
    ) {
        dao.replaceTimeSlots(scheduleId, slots, sessionShiftDelta)
        if (lunchBreakLabel != null || eveningBreakLabel != null) {
            dao.getScheduleById(scheduleId)?.let { current ->
                dao.updateSchedule(
                    current.copy(
                        lunchBreakLabel = lunchBreakLabel ?: current.lunchBreakLabel,
                        eveningBreakLabel = eveningBreakLabel ?: current.eveningBreakLabel
                    )
                )
            }
        }
        onDataMutated()
    }

    suspend fun saveCourse(course: CourseEntity, sessions: List<CourseSessionEntity>): Long {
        val id = dao.upsertCourseWithSessions(course, sessions)
        onDataMutated()
        return id
    }

    suspend fun deleteCourse(courseId: Long) {
        dao.deleteCourseById(courseId)
        onDataMutated()
    }

    suspend fun addNote(courseId: Long, content: String, dateIso: String = "") {
        if (content.isBlank()) return
        dao.insertNote(
            SessionNoteEntity(
                courseId = courseId,
                dateIso = dateIso,
                content = content.trim()
            )
        )
    }

    suspend fun toggleNoteDone(note: SessionNoteEntity) {
        dao.updateNote(note.copy(isDone = !note.isDone))
    }

    suspend fun deleteNote(noteId: Long) {
        dao.deleteNoteById(noteId)
    }

    suspend fun importBackupPayload(payload: LuminaBackupPayload): Long {
        dao.clearActiveSchedule()
        val scheduleId = dao.insertSchedule(
            payload.schedule.copy(id = 0, isActive = true)
        )
        dao.replaceTimeSlots(scheduleId, payload.timeSlots)
        for (bundle in payload.courses) {
            val courseId = dao.upsertCourseWithSessions(
                course = bundle.course.copy(id = 0, scheduleId = scheduleId),
                sessions = bundle.sessions
            )
            for (note in bundle.notes) {
                dao.insertNote(note.copy(id = 0, courseId = courseId))
            }
        }
        appearancePreferences.setOnboardingCompleted(true)
        onDataMutated()
        return scheduleId
    }

    // --- Appearance actions ---
    suspend fun updateTheme(themeId: LuminaThemeId) = appearancePreferences.updateTheme(themeId)
    suspend fun updateDarkMode(mode: DarkModePreference) = appearancePreferences.updateDarkMode(mode)
    suspend fun updateWallpaperBlur(blurDp: Float) = appearancePreferences.updateWallpaperBlur(blurDp)
    suspend fun updateWallpaperScrim(alpha: Float) = appearancePreferences.updateWallpaperScrim(alpha)
    suspend fun updateCardOpacity(opacity: Float) = appearancePreferences.updateCardOpacity(opacity)
    suspend fun updateCardCornerRadius(radiusDp: Float) = appearancePreferences.updateCardCornerRadius(radiusDp)
    suspend fun updateFontScale(scale: Float) = appearancePreferences.updateFontScale(scale)
    suspend fun updateShowGridLines(show: Boolean) = appearancePreferences.updateShowGridLines(show)
    suspend fun updateShowNonCurrentWeek(show: Boolean) = appearancePreferences.updateShowNonCurrentWeek(show)
    suspend fun updateShowCardNote(show: Boolean) = appearancePreferences.updateShowCardNote(show)
    suspend fun resetAppearanceDefaults() = appearancePreferences.resetAppearanceDefaults()

    suspend fun importWallpaperFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val dest = File(dir, "bg_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("无法读取所选图片")
            // Clean up older wallpapers
            dir.listFiles()?.filter { it.absolutePath != dest.absolutePath }?.forEach { it.delete() }
            appearancePreferences.updateWallpaperPath(dest.absolutePath)
            dest.absolutePath
        }
    }

    suspend fun clearWallpaper() {
        withContext(Dispatchers.IO) {
            File(context.filesDir, "wallpapers").deleteRecursively()
        }
        appearancePreferences.updateWallpaperPath(null)
    }

    private suspend fun onDataMutated() {
        runCatching { ReminderScheduler.scheduleNextReminder(context) }
        runCatching { WidgetUpdater.refreshAll(context) }
    }
}
