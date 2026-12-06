package com.lumina.schedule.ui.screens.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.domain.engine.SessionLiveStatus
import com.lumina.schedule.domain.engine.TodaySessionItem
import com.lumina.schedule.ui.components.FrostedCard
import com.lumina.schedule.ui.theme.LocalLuminaColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    scheduleData: ScheduleFullData?,
    bottomBarPadding: PaddingValues,
    onAddNote: (Long, String) -> Unit,
    onToggleNote: (SessionNoteEntity) -> Unit
) {
    if (scheduleData == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("正在加载今日日程...", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    var showTomorrow by remember { mutableStateOf(false) }
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            delay(30_000L)
        }
    }

    val targetDate = remember(showTomorrow) {
        if (showTomorrow) LocalDate.now().plusDays(1) else LocalDate.now()
    }
    val summary = remember(scheduleData, targetDate, nowTime, showTomorrow) {
        ScheduleEngine.buildTodaySummary(
            schedule = scheduleData.schedule,
            timeSlots = scheduleData.timeSlots,
            courses = scheduleData.courses,
            date = targetDate,
            nowTime = if (showTomorrow) LocalTime.MIN else nowTime
        )
    }
    val notesByCourse = remember(scheduleData.courses) {
        scheduleData.courses.associate { it.course.id to it.notes }
    }
    val luminaColors = LocalLuminaColors.current
    val dateHeader = targetDate.format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINESE))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomBarPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Today/Tomorrow switch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (showTomorrow) "明日预告" else "今日日程",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "$dateHeader · 第 ${summary.currentWeek} 周",
                        style = MaterialTheme.typography.labelMedium,
                        color = luminaColors.subtleText
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showTomorrow,
                        onClick = { showTomorrow = false },
                        label = { Text("今天") }
                    )
                    FilterChip(
                        selected = showTomorrow,
                        onClick = { showTomorrow = true },
                        label = { Text("明天") }
                    )
                }
            }
        }

        // Hero Live Countdown / Ongoing Card
        if (!showTomorrow) {
            item {
                LiveStatusHeroCard(
                    ongoing = summary.ongoingItem,
                    next = summary.nextItem,
                    minutesUntilNext = summary.minutesUntilNext,
                    totalToday = summary.items.size
                )
            }
        }

        if (summary.items.isEmpty()) {
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 42.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (showTomorrow) "明天没有安排课程" else "今天没有安排课程",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "可以趁着空闲整理笔记、阅读或放松一下",
                            style = MaterialTheme.typography.bodyMedium,
                            color = luminaColors.subtleText
                        )
                    }
                }
            }
        } else {
            items(summary.items, key = { "${it.course.id}_${it.session.id}" }) { item ->
                TodayCourseCard(
                    item = item,
                    role = scheduleData.schedule.roleType,
                    notes = notesByCourse[item.course.id].orEmpty(),
                    onAddNote = { content -> onAddNote(item.course.id, content) },
                    onToggleNote = onToggleNote
                )
            }
        }
    }
}

@Composable
private fun LiveStatusHeroCard(
    ongoing: TodaySessionItem?,
    next: TodaySessionItem?,
    minutesUntilNext: Long?,
    totalToday: Int
) {
    val accent = when {
        ongoing != null -> Color(ongoing.course.colorArgb)
        next != null -> Color(next.course.colorArgb)
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                ongoing != null -> {
                    Text(
                        text = "正在上课 · 第${ongoing.startSlotLabel}-${ongoing.endSlotLabel}节",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = ongoing.course.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    val loc = ongoing.session.locationOverride.ifBlank { ongoing.course.location }
                    Text(
                        text = "${"%02d:%02d".format(ongoing.startTime.hour, ongoing.startTime.minute)} - " +
                            "${"%02d:%02d".format(ongoing.endTime.hour, ongoing.endTime.minute)}" +
                            if (loc.isNotBlank()) " · $loc" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { ongoing.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.25f)
                    )
                }

                next != null -> {
                    val waitText = when {
                        minutesUntilNext == null -> ""
                        minutesUntilNext >= 60 -> "距离下节课还有 ${minutesUntilNext / 60} 小时 ${minutesUntilNext % 60} 分钟"
                        else -> "距离下节课还有 $minutesUntilNext 分钟"
                    }
                    Text(
                        text = waitText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "下一节：${next.course.name}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    val loc = next.session.locationOverride.ifBlank { next.course.location }
                    Text(
                        text = "${"%02d:%02d".format(next.startTime.hour, next.startTime.minute)} 开始" +
                            if (loc.isNotBlank()) " · @$loc" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {
                    Text(
                        text = if (totalToday > 0) "今日 $totalToday 节课已全部完成" else "今日轻松模式",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "保持好节奏，明天继续发光",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayCourseCard(
    item: TodaySessionItem,
    role: ScheduleRole,
    notes: List<SessionNoteEntity>,
    onAddNote: (String) -> Unit,
    onToggleNote: (SessionNoteEntity) -> Unit
) {
    val accent = Color(item.course.colorArgb)
    val loc = item.session.locationOverride.ifBlank { item.course.location }
    var expandedAddNote by remember { mutableStateOf(false) }
    var draftNote by remember { mutableStateOf("") }
    val statusAlpha = if (item.status == SessionLiveStatus.FINISHED) 0.58f else 1f

    FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = statusAlpha))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.course.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = statusAlpha)
                        )
                        if (item.status == SessionLiveStatus.ONGOING) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "进行中",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${"%02d:%02d".format(item.startTime.hour, item.startTime.minute)}-${"%02d:%02d".format(item.endTime.hour, item.endTime.minute)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (loc.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = loc,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    val extraMeta = if (role == ScheduleRole.TEACHER) {
                        item.course.targetClass.takeIf { it.isNotBlank() }?.let { "班级：$it" }
                    } else {
                        item.course.teacher.takeIf { it.isNotBlank() }?.let { "教师：$it" }
                    }
                    if (!extraMeta.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (role == ScheduleRole.TEACHER) Icons.Rounded.School else Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = extraMeta,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(onClick = { expandedAddNote = !expandedAddNote }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "添加备忘",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (notes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    notes.forEach { n ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleNote(n) }
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (n.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (n.isDone) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = n.content,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (n.isDone) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (n.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (expandedAddNote) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftNote,
                        onValueChange = { draftNote = it },
                        placeholder = { Text("记录作业、随堂要点或备课清单...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (draftNote.isNotBlank()) {
                                    onAddNote(draftNote)
                                    draftNote = ""
                                    expandedAddNote = false
                                }
                            }
                    ) {
                        Text(
                            text = "保存",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
