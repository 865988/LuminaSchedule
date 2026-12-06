package com.lumina.schedule

import android.app.Application
import com.lumina.schedule.data.local.LuminaDatabase
import com.lumina.schedule.data.preferences.AppearancePreferences
import com.lumina.schedule.data.repository.ScheduleRepository
import com.lumina.schedule.domain.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LuminaApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: LuminaDatabase by lazy { LuminaDatabase.getInstance(this) }
    val appearancePreferences: AppearancePreferences by lazy { AppearancePreferences(this) }
    val repository: ScheduleRepository by lazy {
        ScheduleRepository(this, database.scheduleDao(), appearancePreferences)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        applicationScope.launch {
            runCatching { ReminderScheduler.scheduleNextReminder(this@LuminaApplication) }
        }
    }
}
