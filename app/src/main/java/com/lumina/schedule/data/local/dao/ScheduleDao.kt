package com.lumina.schedule.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    // --- Schedules ---
    @Query("SELECT * FROM schedules ORDER BY isActive DESC, createdAt ASC")
    fun observeAllSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE isActive = 1 LIMIT 1")
    fun observeActiveSchedule(): Flow<ScheduleEntity?>

    @Query("SELECT * FROM schedules WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveScheduleOnce(): ScheduleEntity?

    @Query("SELECT * FROM schedules WHERE id = :scheduleId LIMIT 1")
    suspend fun getScheduleById(scheduleId: Long): ScheduleEntity?

    @Query("SELECT COUNT(*) FROM schedules")
    suspend fun getScheduleCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: ScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: ScheduleEntity)

    @Query("UPDATE schedules SET isActive = 0")
    suspend fun clearActiveSchedule()

    @Query("UPDATE schedules SET isActive = 1 WHERE id = :scheduleId")
    suspend fun markScheduleActive(scheduleId: Long)

    @Transaction
    suspend fun setActiveSchedule(scheduleId: Long) {
        clearActiveSchedule()
        markScheduleActive(scheduleId)
    }

    // --- TimeSlots ---
    @Query("SELECT * FROM time_slots WHERE scheduleId = :scheduleId ORDER BY slotIndex ASC")
    fun observeTimeSlots(scheduleId: Long): Flow<List<TimeSlotEntity>>

    @Query("SELECT * FROM time_slots WHERE scheduleId = :scheduleId ORDER BY slotIndex ASC")
    suspend fun getTimeSlotsOnce(scheduleId: Long): List<TimeSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimeSlots(slots: List<TimeSlotEntity>)

    @Query("DELETE FROM time_slots WHERE scheduleId = :scheduleId")
    suspend fun deleteTimeSlotsForSchedule(scheduleId: Long)

    @Query(
        "UPDATE course_sessions " +
            "SET startSlot = MAX(1, startSlot + :delta), endSlot = MAX(1, endSlot + :delta) " +
            "WHERE courseId IN (SELECT id FROM courses WHERE scheduleId = :scheduleId)"
    )
    suspend fun shiftSessionsForSchedule(scheduleId: Long, delta: Int)

    @Transaction
    suspend fun replaceTimeSlots(
        scheduleId: Long,
        slots: List<TimeSlotEntity>,
        sessionShiftDelta: Int = 0
    ) {
        deleteTimeSlotsForSchedule(scheduleId)
        insertTimeSlots(slots.mapIndexed { idx, slot ->
            slot.copy(id = 0, scheduleId = scheduleId, slotIndex = idx + 1)
        })
        if (sessionShiftDelta != 0) {
            shiftSessionsForSchedule(scheduleId, sessionShiftDelta)
        }
    }

    // --- Courses & Sessions ---
    @Transaction
    @Query("SELECT * FROM courses WHERE scheduleId = :scheduleId ORDER BY id ASC")
    fun observeCoursesWithSessions(scheduleId: Long): Flow<List<CourseWithSessions>>

    @Transaction
    @Query("SELECT * FROM courses WHERE scheduleId = :scheduleId ORDER BY id ASC")
    suspend fun getCoursesWithSessionsOnce(scheduleId: Long): List<CourseWithSessions>

    @Transaction
    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    suspend fun getCourseWithSessionsById(courseId: Long): CourseWithSessions?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity): Long

    @Update
    suspend fun updateCourse(course: CourseEntity)

    @Delete
    suspend fun deleteCourse(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :courseId")
    suspend fun deleteCourseById(courseId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<CourseSessionEntity>)

    @Query("DELETE FROM course_sessions WHERE courseId = :courseId")
    suspend fun deleteSessionsForCourse(courseId: Long)

    @Transaction
    suspend fun upsertCourseWithSessions(
        course: CourseEntity,
        sessions: List<CourseSessionEntity>
    ): Long {
        val courseId = if (course.id == 0L) {
            insertCourse(course)
        } else {
            updateCourse(course)
            deleteSessionsForCourse(course.id)
            course.id
        }
        if (sessions.isNotEmpty()) {
            insertSessions(sessions.map { it.copy(id = 0, courseId = courseId) })
        }
        return courseId
    }

    // --- Notes ---
    @Query("SELECT * FROM session_notes WHERE courseId = :courseId ORDER BY isDone ASC, createdAt DESC")
    fun observeNotesForCourse(courseId: Long): Flow<List<SessionNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: SessionNoteEntity): Long

    @Update
    suspend fun updateNote(note: SessionNoteEntity)

    @Delete
    suspend fun deleteNote(note: SessionNoteEntity)

    @Query("DELETE FROM session_notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)
}
