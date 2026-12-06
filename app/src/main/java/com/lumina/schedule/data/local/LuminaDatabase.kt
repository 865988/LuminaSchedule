package com.lumina.schedule.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.lumina.schedule.data.local.dao.ScheduleDao
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.local.entity.SlotSection
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.local.entity.WeekMode

class LuminaTypeConverters {
    @TypeConverter
    fun fromScheduleRole(role: ScheduleRole): String = role.name

    @TypeConverter
    fun toScheduleRole(value: String): ScheduleRole =
        runCatching { ScheduleRole.valueOf(value) }.getOrDefault(ScheduleRole.UNIVERSITY_STUDENT)

    @TypeConverter
    fun fromSlotSection(section: SlotSection): String = section.name

    @TypeConverter
    fun toSlotSection(value: String): SlotSection =
        runCatching { SlotSection.valueOf(value) }.getOrDefault(SlotSection.MORNING)

    @TypeConverter
    fun fromWeekMode(mode: WeekMode): String = mode.name

    @TypeConverter
    fun toWeekMode(value: String): WeekMode =
        runCatching { WeekMode.valueOf(value) }.getOrDefault(WeekMode.ALL)
}

@Database(
    entities = [
        ScheduleEntity::class,
        TimeSlotEntity::class,
        CourseEntity::class,
        CourseSessionEntity::class,
        SessionNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(LuminaTypeConverters::class)
abstract class LuminaDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: LuminaDatabase? = null

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE schedules ADD COLUMN displayDays INTEGER NOT NULL DEFAULT 5")
                db.execSQL("UPDATE schedules SET displayDays = CASE WHEN showWeekend = 1 THEN 7 ELSE 5 END")
                db.execSQL("ALTER TABLE schedules ADD COLUMN lunchBreakLabel TEXT NOT NULL DEFAULT '午休'")
                db.execSQL("ALTER TABLE schedules ADD COLUMN eveningBreakLabel TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): LuminaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LuminaDatabase::class.java,
                    "lumina_schedule.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
