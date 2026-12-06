package com.lumina.schedule.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.lumina.schedule.MainActivity
import com.lumina.schedule.data.local.LuminaDatabase
import com.lumina.schedule.domain.engine.PositionedSession
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.ui.theme.MorandiCoursePalette
import java.time.LocalDate

class WeekScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = LuminaDatabase.getInstance(context).scheduleDao()
        val schedule = dao.getActiveScheduleOnce()
        val courses = schedule?.let { dao.getCoursesWithSessionsOnce(it.id) }.orEmpty()

        val today = LocalDate.now()
        val currentWeek = schedule?.let { ScheduleEngine.calculateCurrentWeek(it, today) } ?: 1
        val dayCount = if (schedule?.showWeekend == true) 7 else 5
        val daySessions: List<List<PositionedSession>> = (1..dayCount).map { day ->
            ScheduleEngine.resolveDayLayout(
                courses = courses,
                dayOfWeek = day,
                weekNumber = currentWeek,
                showNonCurrentWeek = false
            )
        }

        provideContent {
            GlanceTheme {
                WeekWidgetContent(
                    scheduleName = schedule?.name ?: "拾光课表",
                    weekNumber = currentWeek,
                    todayDayOfWeek = today.dayOfWeek.value,
                    daySessions = daySessions
                )
            }
        }
    }
}

@Composable
private fun WeekWidgetContent(
    scheduleName: String,
    weekNumber: Int,
    todayDayOfWeek: Int,
    daySessions: List<List<PositionedSession>>
) {
    val dayNames = listOf("一", "二", "三", "四", "五", "六", "日")
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xF2F5F7FA))
            .cornerRadius(20.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = scheduleName,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = ColorProvider(Color(0xFF23303E)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = "第 $weekNumber 周",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF5D7A99)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(modifier = GlanceModifier.fillMaxSize()) {
            daySessions.forEachIndexed { idx, sessions ->
                val isToday = (idx + 1) == todayDayOfWeek
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(if (isToday) Color(0xFF5D7A99) else Color.Transparent)
                            .cornerRadius(8.dp)
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayNames[idx],
                            style = TextStyle(
                                color = ColorProvider(if (isToday) Color.White else Color(0xFF5A6B7C)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    sessions.take(4).forEach { item ->
                        val bg = Color(item.course.colorArgb)
                        val fg = MorandiCoursePalette.contentColorFor(item.course.colorArgb)
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(bg)
                                .cornerRadius(7.dp)
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.course.name,
                                style = TextStyle(
                                    color = ColorProvider(fg),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

class WeekScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekScheduleWidget()
}
