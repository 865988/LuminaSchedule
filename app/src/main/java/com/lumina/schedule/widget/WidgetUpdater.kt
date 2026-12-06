package com.lumina.schedule.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun refreshAll(context: Context) {
        runCatching { TodayScheduleWidget().updateAll(context) }
        runCatching { WeekScheduleWidget().updateAll(context) }
    }
}
