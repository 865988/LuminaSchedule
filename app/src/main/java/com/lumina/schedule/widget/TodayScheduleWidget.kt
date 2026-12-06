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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.lumina.schedule.MainActivity
import com.lumina.schedule.data.local.LuminaDatabase
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.domain.engine.TodaySessionItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TodayScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = LuminaDatabase.getInstance(context).scheduleDao()
        val schedule = dao.getActiveScheduleOnce()
        val slots = schedule?.let { dao.getTimeSlotsOnce(it.id) }.orEmpty()
        val courses = schedule?.let { dao.getCoursesWithSessionsOnce(it.id) }.orEmpty()

        val today = LocalDate.now()
        val summary = schedule?.let {
            ScheduleEngine.buildTodaySummary(it, slots, courses, today)
        }

        provideContent {
            GlanceTheme {
                TodayWidgetContent(
                    scheduleName = schedule?.name ?: "拾光课表",
                    role = schedule?.roleType ?: ScheduleRole.UNIVERSITY_STUDENT,
                    weekNumber = summary?.currentWeek ?: 1,
                    dateLabel = today.format(DateTimeFormatter.ofPattern("M月d日 E", Locale.CHINESE)),
                    items = summary?.items.orEmpty()
                )
            }
        }
    }
}

@Composable
private fun TodayWidgetContent(
    scheduleName: String,
    role: ScheduleRole,
    weekNumber: Int,
    dateLabel: String,
    items: List<TodaySessionItem>
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xF2F5F7FA))
            .cornerRadius(20.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "今日课表 · $dateLabel",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF23303E)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "$scheduleName · 第 $weekNumber 周",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF6B7C8F)),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = "${items.size}节",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF5D7A99)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (items.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "今日无课，好好享受自由时光",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF7B8B9C)),
                        fontSize = 13.sp
                    )
                )
            }
        } else {
            items.take(4).forEach { item ->
                val accent = Color(item.course.colorArgb)
                val loc = item.session.locationOverride.ifBlank { item.course.location }
                val sub = when (role) {
                    ScheduleRole.TEACHER -> listOfNotNull(
                        item.course.targetClass.takeIf { it.isNotBlank() },
                        loc.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    else -> listOfNotNull(
                        loc.takeIf { it.isNotBlank() },
                        item.course.teacher.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                }
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(Color(0xFFFFFFFF))
                        .cornerRadius(12.dp)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .width(4.dp)
                            .height(28.dp)
                            .background(accent)
                            .cornerRadius(2.dp)
                    ) {}
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = item.course.name,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF1F2B38)),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF6B7C8F)),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = "%02d:%02d".format(item.startTime.hour, item.startTime.minute),
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF5D7A99)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

class TodayScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayScheduleWidget()
}
