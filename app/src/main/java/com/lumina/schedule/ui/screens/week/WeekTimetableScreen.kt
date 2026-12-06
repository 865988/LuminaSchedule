package com.lumina.schedule.ui.screens.week

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.domain.engine.PositionedSession
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.ui.components.FrostedCard
import com.lumina.schedule.ui.screens.editor.CourseEditorSheet
import com.lumina.schedule.ui.theme.LocalLuminaColors
import com.lumina.schedule.ui.theme.MorandiCoursePalette
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun WeekTimetableScreen(
    scheduleData: ScheduleFullData?,
    allSchedules: List<ScheduleEntity>,
    appearance: AppearanceSettings,
    bottomBarPadding: PaddingValues,
    onSwitchSchedule: (Long) -> Unit,
    onSaveCourse: (CourseEntity, List<CourseSessionEntity>) -> Unit,
    onDeleteCourse: (Long, String) -> Unit,
    onAddNote: (Long, String) -> Unit,
    onToggleNote: (SessionNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    if (scheduleData == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("正在加载课表...", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val schedule = scheduleData.schedule
    val today = remember { LocalDate.now() }
    val currentWeek = remember(schedule.id, schedule.semesterStartDate, schedule.totalWeeks) {
        ScheduleEngine.calculateCurrentWeek(schedule, today)
    }
    val totalWeeks = schedule.totalWeeks.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = (currentWeek - 1).coerceIn(0, totalWeeks - 1),
        pageCount = { totalWeeks }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(schedule.id, schedule.semesterStartDate, schedule.totalWeeks) {
        val target = (currentWeek - 1).coerceIn(0, totalWeeks - 1)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    var showScheduleMenu by remember { mutableStateOf(false) }
    var editorRequest by remember { mutableStateOf<CourseEditorRequest?>(null) }
    var detailCourseId by remember { mutableStateOf<Long?>(null) }

    val selectedWeek = pagerState.currentPage + 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // Floating Morandi Top Bar
        FrostedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            cornerRadius = 20.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showScheduleMenu = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = schedule.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "切换课表",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "第 $selectedWeek 周" +
                                    (if (selectedWeek == currentWeek) " · 本周" else " · 非本周") +
                                    " · ${schedule.roleType.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showScheduleMenu,
                        onDismissRequest = { showScheduleMenu = false }
                    ) {
                        allSchedules.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = item.name,
                                            fontWeight = if (item.id == schedule.id) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = item.roleType.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    showScheduleMenu = false
                                    onSwitchSchedule(item.id)
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedWeek != currentWeek) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch {
                                        pagerState.animateScrollToPage((currentWeek - 1).coerceIn(0, totalWeeks - 1))
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Today,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "回本周",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                editorRequest = CourseEditorRequest(
                                    editingCourse = null,
                                    dayOfWeek = today.dayOfWeek.value.coerceIn(1, schedule.effectiveDisplayDays),
                                    startSlot = 1
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "添加课程",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Swipeable Week Grid
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            val weekNumber = page + 1
            WeekGridPage(
                scheduleData = scheduleData,
                weekNumber = weekNumber,
                isCurrentWeekPage = weekNumber == currentWeek,
                appearance = appearance,
                onTapEmptyCell = { dayOfWeek, slotIndex ->
                    editorRequest = CourseEditorRequest(
                        editingCourse = null,
                        dayOfWeek = dayOfWeek,
                        startSlot = slotIndex
                    )
                },
                onTapCourse = { courseId ->
                    detailCourseId = courseId
                }
            )
        }
    }

    var pendingDeleteCourse by remember { mutableStateOf<Pair<Long, String>?>(null) }

    // Course detail modal sheet
    detailCourseId?.let { cid ->
        val cws = scheduleData.courses.firstOrNull { it.course.id == cid }
        if (cws != null) {
            CourseDetailBottomSheet(
                schedule = schedule,
                courseWithSessions = cws,
                onDismiss = { detailCourseId = null },
                onEdit = {
                    detailCourseId = null
                    editorRequest = CourseEditorRequest(editingCourse = cws)
                },
                onDelete = {
                    detailCourseId = null
                    pendingDeleteCourse = cws.course.id to cws.course.name
                },
                onAddNote = { content -> onAddNote(cws.course.id, content) },
                onToggleNote = onToggleNote,
                onDeleteNote = onDeleteNote
            )
        }
    }

    pendingDeleteCourse?.let { (courseId, courseName) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDeleteCourse = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("确认删除课程") },
            text = { Text("确定要删除「$courseName」及其所有上课时段与备忘吗？此操作无法撤销。") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCourse(courseId, courseName)
                        pendingDeleteCourse = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("确认删除")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingDeleteCourse = null }) {
                    Text("取消")
                }
            }
        )
    }

    // Course editor modal sheet
    editorRequest?.let { req ->
        CourseEditorSheet(
            schedule = schedule,
            timeSlots = scheduleData.timeSlots,
            existingCourses = scheduleData.courses,
            editingCourse = req.editingCourse,
            initialDayOfWeek = req.dayOfWeek,
            initialStartSlot = req.startSlot,
            onDismiss = { editorRequest = null },
            onSave = { course, sessions ->
                onSaveCourse(course, sessions)
                editorRequest = null
            }
        )
    }
}

private data class CourseEditorRequest(
    val editingCourse: CourseWithSessions? = null,
    val dayOfWeek: Int = 1,
    val startSlot: Int = 1
)

@Composable
private fun WeekGridPage(
    scheduleData: ScheduleFullData,
    weekNumber: Int,
    isCurrentWeekPage: Boolean,
    appearance: AppearanceSettings,
    onTapEmptyCell: (dayOfWeek: Int, slotIndex: Int) -> Unit,
    onTapCourse: (courseId: Long) -> Unit
) {
    val schedule = scheduleData.schedule
    val timeSlots = scheduleData.timeSlots
    val dayCount = schedule.effectiveDisplayDays
    val weekDates = remember(schedule.semesterStartDate, weekNumber) {
        ScheduleEngine.datesForWeek(schedule, weekNumber)
    }
    val today = remember { LocalDate.now() }
    val dayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val luminaColors = LocalLuminaColors.current

    val axisWidth = 44.dp
    val rowHeight: Dp = 64.dp
    val dividerHeight: Dp = 28.dp

    val rows = remember(timeSlots, schedule.lunchBreakLabel, schedule.eveningBreakLabel) {
        ScheduleEngine.buildTimetableRows(
            timeSlots = timeSlots,
            lunchBreakLabel = schedule.lunchBreakLabel,
            eveningBreakLabel = schedule.eveningBreakLabel
        )
    }

    val (slotTopY, dividerOffsets, totalHeight) = remember(rows) {
        val topMap = mutableMapOf<Int, Dp>()
        val divs = mutableListOf<Pair<Dp, String>>()
        var y = 0.dp
        for (row in rows) {
            when (row) {
                is ScheduleEngine.TimetableRow.DividerRow -> {
                    divs += y to row.label
                    y += dividerHeight
                }
                is ScheduleEngine.TimetableRow.SlotRow -> {
                    topMap[row.slot.slotIndex] = y
                    y += rowHeight
                }
            }
        }
        Triple(topMap, divs, y.coerceAtLeast(rowHeight))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Day Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(axisWidth),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${weekDates.first().monthValue}月",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            for (d in 0 until dayCount) {
                val date = weekDates[d]
                val isToday = date == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayNames[d],
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${date.dayOfMonth}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (isToday) MaterialTheme.colorScheme.primary else luminaColors.subtleText
                    )
                }
            }
        }

        // Scrollable Grid Body
        val scrollState = rememberScrollState()

        val unscheduledCourses = remember(scheduleData.courses) {
            scheduleData.courses.filter { it.sessions.isEmpty() }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Left Time Axis
                    Column(
                        modifier = Modifier
                            .width(axisWidth)
                            .fillMaxHeight()
                    ) {
                        rows.forEach { row ->
                            when (row) {
                                is ScheduleEngine.TimetableRow.DividerRow -> {
                                    Spacer(modifier = Modifier.height(dividerHeight))
                                }
                                is ScheduleEngine.TimetableRow.SlotRow -> {
                                    val slot = row.slot
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(rowHeight),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = slot.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = slot.startTime,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                            color = luminaColors.subtleText
                                        )
                                        Text(
                                            text = slot.endTime,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                            color = luminaColors.subtleText.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Multi-Day Canvas
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val colWidth = maxWidth / dayCount

                        // Background clickable grid cells
                        Column(modifier = Modifier.fillMaxSize()) {
                            rows.forEach { row ->
                                when (row) {
                                    is ScheduleEngine.TimetableRow.DividerRow -> {
                                        Spacer(modifier = Modifier.height(dividerHeight))
                                    }
                                    is ScheduleEngine.TimetableRow.SlotRow -> {
                                        val slot = row.slot
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(rowHeight)
                                        ) {
                                            for (d in 1..dayCount) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .clickable { onTapEmptyCell(d, slot.slotIndex) }
                                                ) {
                                                    if (appearance.showGridLines) {
                                                        HorizontalDivider(
                                                            thickness = 0.5.dp,
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Course cards per day
                        for (day in 1..dayCount) {
                            val positioned = remember(
                                scheduleData.courses,
                                day,
                                weekNumber,
                                appearance.showNonCurrentWeek
                            ) {
                                ScheduleEngine.resolveDayLayout(
                                    courses = scheduleData.courses,
                                    dayOfWeek = day,
                                    weekNumber = weekNumber,
                                    showNonCurrentWeek = appearance.showNonCurrentWeek
                                )
                            }

                            positioned.forEach { item ->
                                val yStart = slotTopY[item.session.startSlot] ?: return@forEach
                                val yEnd = slotTopY[item.session.endSlot] ?: yStart
                                val cardW = colWidth / item.columnCount
                                val xOffset = colWidth * (day - 1) + cardW * item.columnIndex
                                val cardH = (yEnd - yStart).coerceAtLeast(0.dp) + rowHeight
                                val slotSpan = (item.session.endSlot - item.session.startSlot + 1).coerceAtLeast(1)

                                CourseGridCard(
                                    item = item,
                                    role = schedule.roleType,
                                    appearance = appearance,
                                    slotSpan = slotSpan,
                                    modifier = Modifier
                                        .offset(x = xOffset, y = yStart)
                                        .width(cardW)
                                        .height(cardH)
                                        .padding(2.dp),
                                    onClick = { onTapCourse(item.course.id) }
                                )
                            }
                        }

                        // Current time indicator line
                        if (isCurrentWeekPage) {
                            val nowTime = LocalTime.now()
                            val indicatorOffsetY = computeCurrentTimeOffset(timeSlots, slotTopY, nowTime, rowHeight)
                            if (indicatorOffsetY != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset(y = indicatorOffsetY),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD96B6B))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.5.dp)
                                            .background(Color(0xFFD96B6B).copy(alpha = 0.78f))
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-width section divider banners (e.g. 午休 / 晚读（18:50-19:15）)
                dividerOffsets.forEach { (yOffset, label) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = yOffset)
                            .height(dividerHeight)
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = (11f * appearance.fontScale).sp,
                                letterSpacing = 1.5.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (unscheduledCourses.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "其他课程 / 实践与网课（${unscheduledCourses.size}）",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    unscheduledCourses.forEach { cws ->
                        val c = cws.course
                        val cardColor = Color(c.colorArgb).copy(alpha = appearance.cardOpacity)
                        val textColor = MorandiCoursePalette.contentColorFor(c.colorArgb)
                        val borderColor = MorandiCoursePalette.accentBorderFor(c.colorArgb)
                        val meta = listOfNotNull(
                            c.teacher.takeIf { it.isNotBlank() },
                            c.targetClass.takeIf { schedule.roleType == ScheduleRole.TEACHER && it.isNotBlank() },
                            c.location.takeIf { it.isNotBlank() }?.let { "@$it" },
                            c.credits.takeIf { it > 0f }?.let { "${it}学分" }
                        ).joinToString(" · ")
                        Surface(
                            shape = RoundedCornerShape(appearance.cardCornerRadiusDp.dp),
                            color = cardColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(appearance.cardCornerRadiusDp.dp))
                                .clickable { onTapCourse(c.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = c.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColor.copy(alpha = 0.85f)
                                    )
                                }
                                if (c.note.isNotBlank()) {
                                    Text(
                                        text = c.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.76f)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

private fun computeCurrentTimeOffset(
    timeSlots: List<com.lumina.schedule.data.local.entity.TimeSlotEntity>,
    slotTopY: Map<Int, Dp>,
    now: LocalTime,
    rowHeight: Dp
): Dp? {
    if (timeSlots.isEmpty()) return null
    val firstStart = ScheduleEngine.parseLocalTime(timeSlots.first().startTime)
    val lastEnd = ScheduleEngine.parseLocalTime(timeSlots.last().endTime)
    if (now.isBefore(firstStart) || now.isAfter(lastEnd)) return null

    timeSlots.forEachIndexed { idx, slot ->
        val top = slotTopY[slot.slotIndex] ?: return@forEachIndexed
        val st = ScheduleEngine.parseLocalTime(slot.startTime)
        val et = ScheduleEngine.parseLocalTime(slot.endTime)
        if (!now.isBefore(st) && !now.isAfter(et)) {
            val total = Duration.between(st, et).toMinutes().coerceAtLeast(1)
            val elapsed = Duration.between(st, now).toMinutes().coerceIn(0, total)
            return top + rowHeight * (elapsed.toFloat() / total.toFloat())
        }
        if (idx < timeSlots.lastIndex) {
            val nextSlot = timeSlots[idx + 1]
            val nextStart = ScheduleEngine.parseLocalTime(nextSlot.startTime)
            if (now.isAfter(et) && now.isBefore(nextStart)) {
                val nextTop = slotTopY[nextSlot.slotIndex] ?: (top + rowHeight)
                val gapStart = top + rowHeight
                val totalGap = Duration.between(et, nextStart).toMinutes().coerceAtLeast(1)
                val elapsedGap = Duration.between(et, now).toMinutes().coerceIn(0, totalGap)
                return gapStart + (nextTop - gapStart) * (elapsedGap.toFloat() / totalGap.toFloat())
            }
        }
    }
    return null
}

@Composable
private fun CourseGridCard(
    item: PositionedSession,
    role: ScheduleRole,
    appearance: AppearanceSettings,
    slotSpan: Int = 1,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgAlpha = if (item.isCurrentWeek) appearance.cardOpacity else 0.28f
    val bgColor = Color(item.course.colorArgb).copy(alpha = bgAlpha)
    val fgColor = if (item.isCurrentWeek) {
        MorandiCoursePalette.contentColorFor(item.course.colorArgb)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    }
    val borderColor = if (item.isCurrentWeek) {
        MorandiCoursePalette.accentBorderFor(item.course.colorArgb)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    }
    val subtitle = ScheduleEngine.cardSubtitle(role, item.course, item.session)
    val cardNote = if (appearance.showCardNote) item.course.note.trim() else ""
    val shape = RoundedCornerShape(appearance.cardCornerRadiusDp.dp)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.course.name,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (11.5f * appearance.fontScale).sp,
                        lineHeight = (14f * appearance.fontScale).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = fgColor,
                    maxLines = if (slotSpan >= 2) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.isCurrentWeek) {
                    Text(
                        text = "[非本周]",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                        color = fgColor.copy(alpha = 0.8f)
                    )
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (9.5f * appearance.fontScale).sp,
                            lineHeight = (12f * appearance.fontScale).sp
                        ),
                        color = fgColor.copy(alpha = 0.86f),
                        maxLines = if (slotSpan >= 2) 3 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (cardNote.isNotBlank()) {
                    Text(
                        text = cardNote,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (8.5f * appearance.fontScale).sp,
                            lineHeight = (11f * appearance.fontScale).sp
                        ),
                        color = fgColor.copy(alpha = 0.74f),
                        maxLines = if (slotSpan >= 2) 4 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (item.hasConflict) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE05D5D))
                )
            } else if (item.hiddenOverlapCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "+${item.hiddenOverlapCount}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = fgColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseDetailBottomSheet(
    schedule: ScheduleEntity,
    courseWithSessions: CourseWithSessions,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddNote: (String) -> Unit,
    onToggleNote: (SessionNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val course = courseWithSessions.course
    var newNoteText by remember { mutableStateOf("") }
    val dayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(course.colorArgb))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }

            if (course.targetClass.isNotBlank()) {
                DetailInfoRow(Icons.Rounded.School, "授课班级", course.targetClass)
            }
            if (course.teacher.isNotBlank()) {
                DetailInfoRow(Icons.Rounded.PersonOutline, "任课教师", course.teacher)
            }
            if (course.location.isNotBlank()) {
                DetailInfoRow(Icons.Rounded.LocationOn, "上课地点", course.location)
            }
            if (schedule.roleType == ScheduleRole.UNIVERSITY_STUDENT && course.credits > 0f) {
                DetailInfoRow(Icons.Rounded.School, "课程学分", "${course.credits} 学分")
            }

            // Sessions summary
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("上课时间安排", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    courseWithSessions.sessions.forEach { s ->
                        val dayText = dayNames.getOrElse(s.dayOfWeek - 1) { "周一" }
                        val loc = s.locationOverride.ifBlank { course.location }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$dayText 第${s.startSlot}-${s.endSlot}节 · ${ScheduleEngine.formatWeekRule(s)}" +
                                    if (loc.isNotBlank()) " · $loc" else "",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (course.note.isNotBlank()) {
                Text(
                    text = "备注：${course.note}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Quick Notes / Homework checklist
            Text("课程备忘 / 作业清单", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newNoteText,
                    onValueChange = { newNoteText = it },
                    placeholder = { Text("添加作业、备课或待办...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newNoteText.isNotBlank()) {
                            onAddNote(newNoteText)
                            newNoteText = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("添加")
                }
            }

            courseWithSessions.notes.forEach { noteItem ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleNote(noteItem) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (noteItem.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (noteItem.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = noteItem.content,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (noteItem.isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (noteItem.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeleteNote(noteItem.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除备忘", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("删除课程")
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("编辑课程")
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text("$label：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
