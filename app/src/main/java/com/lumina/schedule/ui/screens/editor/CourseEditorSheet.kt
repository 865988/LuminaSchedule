package com.lumina.schedule.ui.screens.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.CourseWithSessions
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.local.entity.WeekMode
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.ui.components.CourseColorPicker
import com.lumina.schedule.ui.components.WeekSelectorPanel
import com.lumina.schedule.ui.theme.MorandiCoursePalette

private data class EditableSession(
    val dayOfWeek: Int = 1,
    val startSlot: Int = 1,
    val endSlot: Int = 2,
    val locationOverride: String = "",
    val weekMode: WeekMode = WeekMode.ALL,
    val startWeek: Int = 1,
    val endWeek: Int = 16,
    val customWeeks: Set<Int> = emptySet()
) {
    fun toEntity(courseId: Long): CourseSessionEntity = CourseSessionEntity(
        courseId = courseId,
        dayOfWeek = dayOfWeek,
        startSlot = startSlot,
        endSlot = endSlot.coerceAtLeast(startSlot),
        locationOverride = locationOverride.trim(),
        weekMode = weekMode,
        startWeek = startWeek,
        endWeek = endWeek.coerceAtLeast(startWeek),
        customWeeksCsv = customWeeks.sorted().joinToString(",")
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseEditorSheet(
    schedule: ScheduleEntity,
    timeSlots: List<TimeSlotEntity>,
    existingCourses: List<CourseWithSessions>,
    editingCourse: CourseWithSessions? = null,
    initialDayOfWeek: Int = 1,
    initialStartSlot: Int = 1,
    onDismiss: () -> Unit,
    onSave: (CourseEntity, List<CourseSessionEntity>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxSlot = timeSlots.maxOfOrNull { it.slotIndex } ?: 10
    val defaultEndSlot = (initialStartSlot + 1).coerceAtMost(maxSlot)

    var name by remember { mutableStateOf(editingCourse?.course?.name.orEmpty()) }
    var teacher by remember { mutableStateOf(editingCourse?.course?.teacher.orEmpty()) }
    var targetClass by remember { mutableStateOf(editingCourse?.course?.targetClass.orEmpty()) }
    var location by remember { mutableStateOf(editingCourse?.course?.location.orEmpty()) }
    var creditsText by remember {
        mutableStateOf(
            editingCourse?.course?.credits?.takeIf { it > 0f }?.toString().orEmpty()
        )
    }
    var note by remember { mutableStateOf(editingCourse?.course?.note.orEmpty()) }
    var selectedColor by remember {
        mutableIntStateOf(
            editingCourse?.course?.colorArgb
                ?: MorandiCoursePalette.colorAt(existingCourses.size)
        )
    }

    val sessions = remember {
        mutableStateListOf<EditableSession>().apply {
            if (editingCourse != null && editingCourse.sessions.isNotEmpty()) {
                editingCourse.sessions.forEach { s ->
                    add(
                        EditableSession(
                            dayOfWeek = s.dayOfWeek,
                            startSlot = s.startSlot.coerceIn(1, maxSlot),
                            endSlot = s.endSlot.coerceIn(1, maxSlot),
                            locationOverride = s.locationOverride,
                            weekMode = s.weekMode,
                            startWeek = s.startWeek,
                            endWeek = s.endWeek,
                            customWeeks = s.customWeekSet()
                        )
                    )
                }
            } else {
                add(
                    EditableSession(
                        dayOfWeek = initialDayOfWeek.coerceIn(1, 7),
                        startSlot = initialStartSlot.coerceIn(1, maxSlot),
                        endSlot = defaultEndSlot,
                        startWeek = 1,
                        endWeek = schedule.totalWeeks
                    )
                )
            }
        }
    }

    // Live conflict detection across all candidate sessions
    val conflicts = sessions.flatMap { s ->
        ScheduleEngine.findConflicts(
            candidate = s.toEntity(editingCourse?.course?.id ?: 0L),
            existingCourses = existingCourses,
            excludeCourseId = editingCourse?.course?.id,
            totalWeeks = schedule.totalWeeks
        )
    }.distinctBy { "${it.first.id}-${it.second.id}" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingCourse == null) "添加课程" else "编辑课程",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭")
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("课程名称 *") },
                placeholder = { Text("例如：高等数学 / 语文 / 高中物理") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick subject preset chips tailored to the current schedule role
            val quickSubjects = remember(schedule.roleType) {
                com.lumina.schedule.data.seed.TemplateSeeder.quickSubjectsForRole(schedule.roleType)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "常用学科快捷模板（点击一键填充）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickSubjects.size) { idx ->
                        val preset = quickSubjects[idx]
                        FilterChip(
                            selected = name == preset.name,
                            onClick = {
                                name = preset.name
                                selectedColor = preset.colorArgb
                                if (location.isBlank() && preset.defaultLocation.isNotBlank()) {
                                    location = preset.defaultLocation
                                }
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.colorArgb))
                                )
                            },
                            label = { Text(preset.name, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            // Role-aware primary metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (schedule.roleType == ScheduleRole.TEACHER) {
                    OutlinedTextField(
                        value = targetClass,
                        onValueChange = { targetClass = it },
                        label = { Text("授课班级") },
                        placeholder = { Text("如 高一(3)班") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it },
                        label = { Text("任课老师") },
                        placeholder = { Text("选填") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("教室 / 地点") },
                    placeholder = { Text("如 明理楼 302") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            if (schedule.roleType == ScheduleRole.UNIVERSITY_STUDENT) {
                OutlinedTextField(
                    value = creditsText,
                    onValueChange = { creditsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("学分（选填）") },
                    placeholder = { Text("例如 3.0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("课程备注") },
                placeholder = { Text("考核方式、携带物品、教研说明等") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Color palette
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("莫兰迪卡片配色", style = MaterialTheme.typography.titleMedium)
                CourseColorPicker(
                    selectedColorArgb = selectedColor,
                    onSelectColor = { selectedColor = it }
                )
            }

            // Sessions header
            Text("上课时间", style = MaterialTheme.typography.titleMedium)

            if (sessions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "当前无固定上课节次（如实践周、网课），保存后将展示在周课表底部的「其他课程 / 实践与网课」区域。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Session cards
            sessions.forEachIndexed { index, session ->
                SessionEditorCard(
                    index = index,
                    session = session,
                    timeSlots = timeSlots,
                    totalWeeks = schedule.totalWeeks,
                    showWeekRule = schedule.roleType != ScheduleRole.K12_STUDENT || schedule.totalWeeks > 1,
                    canRemove = true,
                    onUpdate = { updated -> sessions[index] = updated },
                    onRemove = { sessions.removeAt(index) }
                )
            }

            // Full-width button below session cards so it is never squeezed and always easy to tap
            OutlinedButton(
                onClick = {
                    sessions.add(
                        EditableSession(
                            dayOfWeek = ((sessions.lastOrNull()?.dayOfWeek ?: 1) % 5) + 1,
                            startSlot = 1,
                            endSlot = 2.coerceAtMost(maxSlot),
                            startWeek = 1,
                            endWeek = schedule.totalWeeks
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (sessions.isEmpty()) "添加固定上课时段" else "再添加一个上课时段（一周上多次）")
            }

            // Conflict warning banner (non-blocking — user can still save & view side-by-side)
            if (conflicts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFD98A6C).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFFD98A6C).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFB56040),
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "检测到 ${conflicts.size} 处时段重叠",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB56040)
                            )
                            Text(
                                text = "与 ${conflicts.joinToString("、") { it.first.name }} 时间有交集。仍可保存，课表将自动并排展示并标注冲突角标。",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) return@Button
                    val courseId = editingCourse?.course?.id ?: 0L
                    val courseEntity = CourseEntity(
                        id = courseId,
                        scheduleId = schedule.id,
                        name = trimmedName,
                        teacher = teacher.trim(),
                        targetClass = targetClass.trim(),
                        location = location.trim(),
                        credits = creditsText.toFloatOrNull() ?: 0f,
                        colorArgb = selectedColor,
                        note = note.trim()
                    )
                    onSave(courseEntity, sessions.map { it.toEntity(courseId) })
                },
                enabled = name.isNotBlank() && sessions.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (editingCourse == null) "保存课程" else "保存修改",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SessionEditorCard(
    index: Int,
    session: EditableSession,
    timeSlots: List<TimeSlotEntity>,
    totalWeeks: Int,
    showWeekRule: Boolean,
    canRemove: Boolean,
    onUpdate: (EditableSession) -> Unit,
    onRemove: () -> Unit
) {
    val dayNames = listOf("一", "二", "三", "四", "五", "六", "日")
    val maxSlot = timeSlots.maxOfOrNull { it.slotIndex } ?: 10
    val startSlotObj = timeSlots.firstOrNull { it.slotIndex == session.startSlot }
    val endSlotObj = timeSlots.firstOrNull { it.slotIndex == session.endSlot }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "时段 ${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (canRemove) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除时段",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Day of week selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayNames.forEachIndexed { dIdx, label ->
                    val dayVal = dIdx + 1
                    val selected = session.dayOfWeek == dayVal
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable { onUpdate(session.copy(dayOfWeek = dayVal)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Clickable summary pill opening 3-column Apple-style wheel picker
            var showSlotWheel by remember { mutableStateOf(false) }
            val fullDayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
            val dayFull = fullDayNames.getOrElse(session.dayOfWeek - 1) { "周一" }
            val startLabel = startSlotObj?.label ?: session.startSlot.toString()
            val endLabel = endSlotObj?.label ?: session.endSlot.toString()
            val spanCount = (session.endSlot - session.startSlot + 1).coerceAtLeast(1)
            val timeRangeStr = if (startSlotObj != null && endSlotObj != null) {
                "${startSlotObj.startTime} - ${endSlotObj.endTime}"
            } else {
                ""
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showSlotWheel = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (session.startSlot == session.endSlot) {
                                "$dayFull · 第${startLabel}节（单节）"
                            } else {
                                "$dayFull · 第${startLabel} - ${endLabel}节（连堂${spanCount}节）"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (timeRangeStr.isNotBlank()) {
                            Text(
                                text = timeRangeStr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "滑动修改",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // One-tap consecutive period chips (单节 / 连堂2节 / 连堂3节 / 连堂4节)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "单节", 2 to "连堂2节", 3 to "连堂3节", 4 to "连堂4节").forEach { (span, label) ->
                    val targetEnd = (session.startSlot + span - 1).coerceAtMost(maxSlot)
                    val isSelected = (session.endSlot - session.startSlot + 1) == span
                    FilterChip(
                        selected = isSelected,
                        onClick = { onUpdate(session.copy(endSlot = targetEnd)) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            if (showSlotWheel) {
                val sortedSlots = remember(timeSlots) { timeSlots.sortedBy { it.slotIndex } }
                val startIdx = sortedSlots.indexOfFirst { it.slotIndex == session.startSlot }.takeIf { it >= 0 } ?: 0
                val endIdx = sortedSlots.indexOfFirst { it.slotIndex == session.endSlot }.takeIf { it >= 0 } ?: startIdx
                com.lumina.schedule.ui.components.CourseSlotRangeWheelDialog(
                    slotLabels = sortedSlots.map { it.label },
                    initialDayOfWeek = session.dayOfWeek,
                    initialStartIdx = startIdx,
                    initialEndIdx = endIdx,
                    onDismiss = { showSlotWheel = false },
                    onConfirm = { pickedDay, pickedStartIdx, pickedEndIdx ->
                        val newStart = sortedSlots.getOrNull(pickedStartIdx)?.slotIndex ?: (pickedStartIdx + 1)
                        val newEnd = sortedSlots.getOrNull(pickedEndIdx)?.slotIndex ?: (pickedEndIdx + 1)
                        onUpdate(
                            session.copy(
                                dayOfWeek = pickedDay,
                                startSlot = newStart,
                                endSlot = newEnd.coerceAtLeast(newStart)
                            )
                        )
                        showSlotWheel = false
                    }
                )
            }

            OutlinedTextField(
                value = session.locationOverride,
                onValueChange = { onUpdate(session.copy(locationOverride = it)) },
                label = { Text("该时段单独教室（留空则使用默认教室）") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (showWeekRule) {
                WeekSelectorPanel(
                    weekMode = session.weekMode,
                    startWeek = session.startWeek,
                    endWeek = session.endWeek,
                    customWeeks = session.customWeeks,
                    totalWeeks = totalWeeks,
                    onModeChange = { mode ->
                        val custom = if (mode == WeekMode.CUSTOM && session.customWeeks.isEmpty()) {
                            (session.startWeek..session.endWeek).toSet()
                        } else {
                            session.customWeeks
                        }
                        onUpdate(session.copy(weekMode = mode, customWeeks = custom))
                    },
                    onStartWeekChange = { w ->
                        onUpdate(session.copy(startWeek = w, endWeek = session.endWeek.coerceAtLeast(w)))
                    },
                    onEndWeekChange = { w ->
                        onUpdate(session.copy(endWeek = w.coerceAtLeast(session.startWeek)))
                    },
                    onToggleCustomWeek = { w ->
                        val next = session.customWeeks.toMutableSet()
                        if (w in next) next.remove(w) else next.add(w)
                        onUpdate(session.copy(customWeeks = next))
                    },
                    onSetCustomWeeks = { weeks ->
                        onUpdate(session.copy(customWeeks = weeks))
                    }
                )
            }
        }
    }
}
