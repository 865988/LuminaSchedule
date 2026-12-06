package com.lumina.schedule.domain.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.lumina.schedule.data.local.LuminaDatabase
import com.lumina.schedule.domain.engine.ScheduleEngine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL_ID = "lumina_class_reminder"
    const val EXTRA_COURSE_NAME = "extra_course_name"
    const val EXTRA_LOCATION = "extra_location"
    const val EXTRA_TARGET_CLASS = "extra_target_class"
    const val EXTRA_START_TIME = "extra_start_time"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
    private const val REQUEST_CODE = 4201

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "课前提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "在上课前提前发送通知提醒课程名称、时间与教室/班级"
        }
        manager.createNotificationChannel(channel)
    }

    suspend fun scheduleNextReminder(context: Context) {
        ensureChannel(context)
        val dao = LuminaDatabase.getInstance(context).scheduleDao()
        val schedule = dao.getActiveScheduleOnce()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (schedule == null || !schedule.reminderEnabled) {
            cancelScheduled(context, alarmManager)
            return
        }

        val slots = dao.getTimeSlotsOnce(schedule.id)
        val courses = dao.getCoursesWithSessionsOnce(schedule.id)
        if (slots.isEmpty() || courses.isEmpty()) {
            cancelScheduled(context, alarmManager)
            return
        }

        val now = LocalDateTime.now()
        val leadMinutes = schedule.reminderLeadMinutes.coerceIn(1, 120).toLong()

        var bestTrigger: LocalDateTime? = null
        var bestTitle = ""
        var bestLocation = ""
        var bestTargetClass = ""
        var bestStartTime = ""

        // Search today and the next 7 days for the earliest upcoming class reminder
        for (offsetDays in 0L..7L) {
            val date = LocalDate.now().plusDays(offsetDays)
            val summary = ScheduleEngine.buildTodaySummary(
                schedule = schedule,
                timeSlots = slots,
                courses = courses,
                date = date,
                nowTime = if (offsetDays == 0L) now.toLocalTime() else java.time.LocalTime.MIN
            )
            for (item in summary.items) {
                val classStart = LocalDateTime.of(date, item.startTime)
                val triggerAt = classStart.minusMinutes(leadMinutes)
                if (triggerAt.isAfter(now)) {
                    if (bestTrigger == null || triggerAt.isBefore(bestTrigger)) {
                        bestTrigger = triggerAt
                        bestTitle = item.course.name
                        bestLocation = item.session.locationOverride.ifBlank { item.course.location }
                        bestTargetClass = item.course.targetClass
                        bestStartTime = "%02d:%02d".format(item.startTime.hour, item.startTime.minute)
                    }
                }
            }
            if (bestTrigger != null) break
        }

        if (bestTrigger == null) {
            cancelScheduled(context, alarmManager)
            return
        }

        val triggerMillis = bestTrigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_COURSE_NAME, bestTitle)
            putExtra(EXTRA_LOCATION, bestLocation)
            putExtra(EXTRA_TARGET_CLASS, bestTargetClass)
            putExtra(EXTRA_START_TIME, bestStartTime)
            putExtra(EXTRA_LEAD_MINUTES, schedule.reminderLeadMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    private fun cancelScheduled(context: Context, alarmManager: AlarmManager) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}
