package com.lumina.schedule.ui.screens.manage

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SlotSection
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.data.seed.TemplateSeeder
import com.lumina.schedule.domain.engine.ScheduleEngine
import com.lumina.schedule.domain.export.ExportEngine
import com.lumina.schedule.ui.components.FrostedCard
import com.lumina.schedule.ui.theme.LocalLuminaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun MoreHubScreen(
    scheduleData: ScheduleFullData?,
    allSchedules: List<ScheduleEntity>,
    appearance: AppearanceSettings,
    bottomBarPadding: PaddingValues,
    onCreateSchedule: (String, ScheduleRole, Boolean, Int, Boolean) -> Unit,
    onApplyTemplate: (com.lumina.schedule.data.seed.ScheduleTemplateId) -> Unit,
    onSwitchSchedule: (Long) -> Unit,
    onUpdateSchedule: (ScheduleEntity) -> Unit,
    onDeleteSchedule: (ScheduleEntity) -> Unit,
    onSaveTimeSlots: (Long, List<TimeSlotEntity>, String?, String?, Int) -> Unit,
    onImportBackupJson: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val luminaColors = LocalLuminaColors.current

    var showCreateScheduleDialog by remember { mutableStateOf(false) }
    var showTimeSlotEditor by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var showExportJsonDialog by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showTotalWeeksDialog by remember { mutableStateOf(false) }
    var pendingDeleteSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<com.lumina.schedule.domain.update.ReleaseUpdateInfo?>(null) }

    val currentVersionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }.getOrDefault("1.0.5").ifBlank { "1.0.5" }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotify(if (granted) "已开启课前提醒通知权限" else "未授予通知权限，可在系统设置中开启")
    }

    val currentWeek = remember(scheduleData) {
        scheduleData?.let { ScheduleEngine.calculateCurrentWeek(it.schedule, LocalDate.now()) } ?: 1
    }
    val stats = remember(scheduleData, currentWeek) {
        scheduleData?.let { ScheduleEngine.computeStatistics(it.schedule, it.courses, currentWeek) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomBarPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("课表管理与统计", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "多学段课表切换、作息时间、课前提醒与导出分享",
                    style = MaterialTheme.typography.labelMedium,
                    color = luminaColors.subtleText
                )
            }
        }

        // 1. Role-aware Insights & Stats
        if (scheduleData != null && stats != null) {
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "第 $currentWeek 周 · 数据概览（${scheduleData.schedule.roleType.displayName}）",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPill("课程数", "${stats.totalCourses} 门", Modifier.weight(1f))
                            StatPill("本周课时", "${stats.weeklyPeriodCount} 节", Modifier.weight(1f))
                            when (scheduleData.schedule.roleType) {
                                ScheduleRole.UNIVERSITY_STUDENT ->
                                    StatPill("总学分", "${"%.1f".format(stats.totalCredits)}", Modifier.weight(1f))
                                ScheduleRole.TEACHER ->
                                    StatPill("授课班级", "${stats.teacherClassBreakdown.size} 个", Modifier.weight(1f))
                                ScheduleRole.K12_STUDENT ->
                                    StatPill("每日节数", "${scheduleData.timeSlots.size} 节", Modifier.weight(1f))
                            }
                        }

                        if (scheduleData.schedule.roleType == ScheduleRole.TEACHER && stats.teacherClassBreakdown.isNotEmpty()) {
                            Text("各班级本周授课量", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                            val maxP = stats.teacherClassBreakdown.maxOf { it.second }.coerceAtLeast(1)
                            stats.teacherClassBreakdown.take(5).forEach { (cls, count) ->
                                StatBarRow(
                                    label = cls,
                                    countText = "$count 节",
                                    fraction = count.toFloat() / maxP,
                                    barColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (stats.courseHoursBreakdown.isNotEmpty()) {
                            Text("本周课时分布", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                            val maxP = stats.courseHoursBreakdown.maxOf { it.second }.coerceAtLeast(1)
                            stats.courseHoursBreakdown.take(5).forEach { (course, count) ->
                                StatBarRow(
                                    label = course.name,
                                    countText = "$count 节",
                                    fraction = count.toFloat() / maxP,
                                    barColor = Color(course.colorArgb)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Active Schedule Quick Settings (Weekend, Reminder, Time Slots)
        if (scheduleData != null) {
            val sched = scheduleData.schedule
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("当前课表设置", style = MaterialTheme.typography.titleMedium)

                        // Total weeks wheel trigger (1..30, default 20)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showTotalWeeksDialog = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("学期总周数", style = MaterialTheme.typography.bodyMedium)
                                    Text("滑动滚轮自由设定（默认 20 周）", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                                }
                                Text(
                                    text = "${sched.totalWeeks} 周 · 修改",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // First week start date (default Sept 1, auto-aligned to Monday of that week)
                        val alignedMonday = remember(sched.semesterStartDate) {
                            ScheduleEngine.parseLocalDate(sched.semesterStartDate)
                                .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showStartDatePicker = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("第一周起始日期", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "已选 ${sched.semesterStartDate}（第1周从 ${alignedMonday.monthValue}月${alignedMonday.dayOfMonth}日 周一起算）",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = luminaColors.subtleText
                                    )
                                }
                                Text(
                                    text = "修改",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("每周显示天数", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "高中单休可选 6 天（周一～周六），不浪费周日空白列",
                                style = MaterialTheme.typography.labelMedium,
                                color = luminaColors.subtleText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    5 to "5天 (周一~五)",
                                    6 to "6天 (周一~六)",
                                    7 to "7天 (周一~日)"
                                ).forEach { (days, label) ->
                                    FilterChip(
                                        selected = sched.effectiveDisplayDays == days,
                                        onClick = {
                                            onUpdateSchedule(
                                                sched.copy(
                                                    displayDays = days,
                                                    showWeekend = days > 5
                                                )
                                            )
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("课前本地提醒通知", style = MaterialTheme.typography.bodyMedium)
                                Text("当前提前 ${sched.reminderLeadMinutes} 分钟发送通知", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                            }
                            Switch(
                                checked = sched.reminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onUpdateSchedule(sched.copy(reminderEnabled = enabled))
                                }
                            )
                        }

                        if (sched.reminderEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                listOf(5, 10, 15, 30).forEach { mins ->
                                    FilterChip(
                                        selected = sched.reminderLeadMinutes == mins,
                                        onClick = { onUpdateSchedule(sched.copy(reminderLeadMinutes = mins)) },
                                        label = { Text("${mins}分") }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showTimeSlotEditor = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("编辑作息时间表（当前 ${scheduleData.timeSlots.size} 节）")
                        }
                    }
                }
            }
        }

        // 2.5 Curated Multi-Stage Course Template Gallery
        item {
            FrostedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text("全学段课程模板库", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "涵盖小学 / 初中 / 高中 / 大学理工 / 文创设计 / 研究生 / 中小学及高校教师，点击一键套用",
                            style = MaterialTheme.typography.labelMedium,
                            color = luminaColors.subtleText
                        )
                    }
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val templates = com.lumina.schedule.data.seed.ScheduleTemplateId.entries
                        items(templates.size) { idx ->
                            val tpl = templates[idx]
                            val accent = Color(com.lumina.schedule.ui.theme.MorandiCoursePalette.colorAt(tpl.accentColorIndex))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .width(176.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onApplyTemplate(tpl) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.28f)
                                    ) {
                                        Text(
                                            text = tpl.badge,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = tpl.description,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = luminaColors.subtleText,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Multi-Schedule Switcher & Creator
        item {
            FrostedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("多课表管理", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { showCreateScheduleDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("新建课表")
                        }
                    }

                    allSchedules.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.isActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSwitchSchedule(item.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${item.roleType.displayName} · 共 ${item.totalWeeks} 周",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = luminaColors.subtleText
                                    )
                                }
                                if (item.isActive) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "当前使用",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else if (allSchedules.size > 1) {
                                    IconButton(
                                        onClick = { pendingDeleteSchedule = item },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "删除课表",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Export & Backup Center
        if (scheduleData != null) {
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("导出、分享与备份", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            val bmp = ExportEngine.renderTimetableBitmap(
                                                data = scheduleData,
                                                weekNumber = currentWeek,
                                                appearance = appearance,
                                                isDark = luminaColors.isDark
                                            )
                                            ExportEngine.saveBitmapToGallery(
                                                context,
                                                bmp,
                                                "拾光课表_${scheduleData.schedule.name}_W$currentWeek"
                                            ).also { bmp.recycle() }
                                        }
                                        onNotify(
                                            if (res.isSuccess) "高清课表长图已保存到相册 Pictures/LuminaSchedule"
                                            else "保存图片失败：${res.exceptionOrNull()?.localizedMessage}"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("存高清长图")
                            }

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            val bmp = ExportEngine.renderTimetableBitmap(
                                                data = scheduleData,
                                                weekNumber = currentWeek,
                                                appearance = appearance,
                                                isDark = luminaColors.isDark
                                            )
                                            ExportEngine.saveBitmapToCacheForShare(
                                                context,
                                                bmp,
                                                "lumina_share_w$currentWeek"
                                            ).also { bmp.recycle() }
                                        }
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "分享拾光课表"))
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("分享图片")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showExportJsonDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("导出 JSON 格式")
                            }
                            OutlinedButton(
                                onClick = { showPasteJsonDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("导入 JSON 格式")
                            }
                        }
                    }
                }
            }
        }

        // 5. About & Check for Updates
        item {
            FrostedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("版本更新", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "当前版本 v$currentVersionName",
                                style = MaterialTheme.typography.labelMedium,
                                color = luminaColors.subtleText
                            )
                        }
                        Button(
                            onClick = {
                                if (isCheckingUpdate) return@Button
                                isCheckingUpdate = true
                                scope.launch {
                                    when (val res = com.lumina.schedule.domain.update.UpdateChecker.checkLatestRelease(currentVersionName)) {
                                        is com.lumina.schedule.domain.update.UpdateCheckResult.UpdateAvailable -> {
                                            availableUpdate = res.info
                                        }
                                        is com.lumina.schedule.domain.update.UpdateCheckResult.UpToDate -> {
                                            onNotify("当前已是最新版本（v${res.currentVersion}）")
                                        }
                                        is com.lumina.schedule.domain.update.UpdateCheckResult.Failed -> {
                                            onNotify(res.message)
                                        }
                                    }
                                    isCheckingUpdate = false
                                }
                            },
                            enabled = !isCheckingUpdate,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            if (isCheckingUpdate) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("检查中...", maxLines = 1, softWrap = false)
                            } else {
                                Text("检查更新", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }

    availableUpdate?.let { info ->
        val openDownloadUrl: (String) -> Unit = { url ->
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
            runCatching { context.startActivity(intent) }
                .onFailure { onNotify("无法打开浏览器：${it.localizedMessage}") }
            availableUpdate = null
        }
        val proxyUrl = info.proxyApkDownloadUrl
            ?: com.lumina.schedule.domain.update.UpdateChecker.buildProxyDownloadUrl(info.apkDownloadUrl)
        AlertDialog(
            onDismissRequest = { availableUpdate = null },
            title = { Text("发现新版本 ${info.tagName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = info.releaseTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "当前版本：v$currentVersionName → 最新版本：${info.tagName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (proxyUrl != null) {
                        Button(
                            onClick = { openDownloadUrl(proxyUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("代理下载（gh-proxy.com）", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { openDownloadUrl(info.apkDownloadUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("直链下载（GitHub）", maxLines = 1, softWrap = false)
                        }
                    } else {
                        Button(
                            onClick = { openDownloadUrl(info.apkDownloadUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("前往发布页下载", maxLines = 1, softWrap = false)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { availableUpdate = null }) {
                    Text("稍后")
                }
            }
        )
    }

    if (showCreateScheduleDialog) {
        CreateScheduleDialog(
            onDismiss = { showCreateScheduleDialog = false },
            onCreate = { name, role, extra, displayDays, demo ->
                onCreateSchedule(name, role, extra, displayDays, demo)
                showCreateScheduleDialog = false
            }
        )
    }

    if (showExportJsonDialog && scheduleData != null) {
        ExportJsonStringDialog(
            scheduleData = scheduleData,
            onDismiss = { showExportJsonDialog = false },
            onNotify = onNotify
        )
    }

    if (showPasteJsonDialog) {
        PasteJsonImportDialog(
            onDismiss = { showPasteJsonDialog = false },
            onImport = { rawJson ->
                onImportBackupJson(rawJson)
                showPasteJsonDialog = false
            },
            onNotify = onNotify
        )
    }

    if (showTotalWeeksDialog && scheduleData != null) {
        com.lumina.schedule.ui.components.TotalWeeksWheelDialog(
            initialWeeks = scheduleData.schedule.totalWeeks,
            onDismiss = { showTotalWeeksDialog = false },
            onConfirm = { newWeeks ->
                onUpdateSchedule(scheduleData.schedule.copy(totalWeeks = newWeeks))
                showTotalWeeksDialog = false
            }
        )
    }

    if (showStartDatePicker && scheduleData != null) {
        com.lumina.schedule.ui.components.PerpetualCalendarDialog(
            currentIsoDate = scheduleData.schedule.semesterStartDate,
            onDismiss = { showStartDatePicker = false },
            onConfirm = { newIsoDate ->
                onUpdateSchedule(scheduleData.schedule.copy(semesterStartDate = newIsoDate))
                showStartDatePicker = false
            }
        )
    }

    pendingDeleteSchedule?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSchedule = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("确认删除课表") },
            text = { Text("确定要删除课表「${target.name}」及其全部课程与作息设置吗？此操作无法撤销。") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSchedule(target)
                        pendingDeleteSchedule = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("确认删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSchedule = null }) {
                    Text("取消")
                }
            }
        )
    }

    if (showTimeSlotEditor && scheduleData != null) {
        TimeSlotEditorSheet(
            schedule = scheduleData.schedule,
            initialSlots = scheduleData.timeSlots,
            onDismiss = { showTimeSlotEditor = false },
            onSave = { updatedSlots, lunchLabel, eveningLabel, shiftDelta ->
                onSaveTimeSlots(
                    scheduleData.schedule.id,
                    updatedSlots,
                    lunchLabel,
                    eveningLabel,
                    shiftDelta
                )
                showTimeSlotEditor = false
            }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatBarRow(
    label: String,
    countText: String,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(countText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun CreateScheduleDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, role: ScheduleRole, includeMorningEvening: Boolean, displayDays: Int, loadDemo: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(ScheduleRole.UNIVERSITY_STUDENT) }
    var includeExtra by remember { mutableStateOf(false) }
    var displayDays by remember { mutableIntStateOf(5) }
    var loadDemo by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建课表") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("课表名称") },
                    placeholder = { Text("例如：2026 秋季学期 / 物理组授课表") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("选择学段/身份模板", style = MaterialTheme.typography.labelMedium)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScheduleRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = {
                                role = r
                                includeExtra = (r == ScheduleRole.K12_STUDENT)
                            },
                            label = { Text(r.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("包含早读 / 晚自习", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = includeExtra, onCheckedChange = { includeExtra = it })
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("每周显示天数", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5 to "5天", 6 to "6天(含周六)", 7 to "7天").forEach { (days, label) ->
                            FilterChip(
                                selected = displayDays == days,
                                onClick = { displayDays = days },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("预填充示范课程", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = loadDemo, onCheckedChange = { loadDemo = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name.trim(), role, includeExtra, displayDays, loadDemo) }) {
                Text("创建")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeSlotEditorSheet(
    schedule: ScheduleEntity,
    initialSlots: List<TimeSlotEntity>,
    onDismiss: () -> Unit,
    onSave: (List<TimeSlotEntity>, String, String, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val slots = remember { mutableStateListOf<TimeSlotEntity>().apply { addAll(initialSlots) } }
    var lunchBreakLabel by remember { mutableStateOf(schedule.lunchBreakLabel) }
    var eveningBreakLabel by remember { mutableStateOf(schedule.eveningBreakLabel) }
    var prependedCount by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("作息时间表编辑", style = MaterialTheme.typography.titleLarge)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        slots.clear()
                        slots.addAll(TemplateSeeder.highSchoolTimeSlots(schedule.id, includeMorningRead = false))
                        lunchBreakLabel = "午休"
                        eveningBreakLabel = "晚读（18:50-19:15）"
                        prependedCount = 0
                    },
                    label = { Text("套用高中(5+4+晚3)") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        slots.clear()
                        slots.addAll(TemplateSeeder.defaultTimeSlotsForRole(ScheduleRole.K12_STUDENT, true, schedule.id))
                        lunchBreakLabel = "午休"
                        eveningBreakLabel = "晚自习"
                        prependedCount = 0
                    },
                    label = { Text("套用中小学(含早晚)") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        slots.clear()
                        slots.addAll(TemplateSeeder.defaultTimeSlotsForRole(ScheduleRole.UNIVERSITY_STUDENT, false, schedule.id))
                        lunchBreakLabel = "午休"
                        eveningBreakLabel = ""
                        prependedCount = 0
                    },
                    label = { Text("套用大学 10 节") }
                )
            }

            // Section divider banners (午休 / 晚读)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("课表时段分隔横条（留空则隐藏）", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = lunchBreakLabel,
                            onValueChange = { lunchBreakLabel = it },
                            label = { Text("上午→下午") },
                            placeholder = { Text("如 午休") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eveningBreakLabel,
                            onValueChange = { eveningBreakLabel = it },
                            label = { Text("下午→晚间") },
                            placeholder = { Text("如 晚读(18:50-19:15)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }

            // Summer / Winter seasonal shift panel
            var shiftIncludeEvening by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("夏令 / 冬令一键偏移", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !shiftIncludeEvening,
                                onClick = { shiftIncludeEvening = false },
                                label = { Text("仅下午", style = MaterialTheme.typography.labelMedium) }
                            )
                            FilterChip(
                                selected = shiftIncludeEvening,
                                onClick = { shiftIncludeEvening = true },
                                label = { Text("下午+晚间", style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val targetSections = if (shiftIncludeEvening) {
                            setOf(SlotSection.AFTERNOON, SlotSection.EVENING)
                        } else {
                            setOf(SlotSection.AFTERNOON)
                        }
                        FilledTonalButton(
                            onClick = {
                                val shifted = ScheduleEngine.shiftTimeSlots(slots.toList(), targetSections, -30)
                                slots.clear()
                                slots.addAll(shifted)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("冬令时 (-30分)", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = {
                                val shifted = ScheduleEngine.shiftTimeSlots(slots.toList(), targetSections, +30)
                                slots.clear()
                                slots.addAll(shifted)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("夏令时 (+30分)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Smart auto-generator panel
            var classDuration by remember { mutableIntStateOf(45) }
            var shortBreak by remember { mutableIntStateOf(10) }
            var longBreak by remember { mutableIntStateOf(20) }
            var morningStart by remember { mutableStateOf(slots.firstOrNull()?.startTime ?: "08:30") }
            var morningCount by remember { mutableIntStateOf(4) }
            var afternoonStart by remember { mutableStateOf("14:20") }
            var afternoonCount by remember { mutableIntStateOf(4) }
            var eveningStart by remember { mutableStateOf("19:30") }
            var eveningCount by remember { mutableIntStateOf(2) }
            var pickingDurationKind by remember { mutableStateOf<String?>(null) }
            var pickingSectionStart by remember { mutableStateOf<String?>(null) }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "一键智能生成全天作息",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Duration & Break wheel triggers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoGenPill(
                            label = "每节时长",
                            value = "${classDuration}分",
                            onClick = { pickingDurationKind = "duration" },
                            modifier = Modifier.weight(1f)
                        )
                        AutoGenPill(
                            label = "课间休息",
                            value = "${shortBreak}分",
                            onClick = { pickingDurationKind = "shortBreak" },
                            modifier = Modifier.weight(1f)
                        )
                        AutoGenPill(
                            label = "大课间",
                            value = if (longBreak == 0) "关闭" else "${longBreak}分",
                            onClick = { pickingDurationKind = "longBreak" },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Morning / Afternoon / Evening start time + period count
                    SectionGenRow(
                        title = "上午",
                        startTime = morningStart,
                        count = morningCount,
                        onPickTime = { pickingSectionStart = "morning" },
                        onCountChange = { morningCount = it.coerceIn(0, 6) }
                    )
                    SectionGenRow(
                        title = "下午",
                        startTime = afternoonStart,
                        count = afternoonCount,
                        onPickTime = { pickingSectionStart = "afternoon" },
                        onCountChange = { afternoonCount = it.coerceIn(0, 6) }
                    )
                    SectionGenRow(
                        title = "晚上",
                        startTime = eveningStart,
                        count = eveningCount,
                        onPickTime = { pickingSectionStart = "evening" },
                        onCountChange = { eveningCount = it.coerceIn(0, 4) }
                    )

                    Button(
                        onClick = {
                            val generated = ScheduleEngine.generateTimeSlots(
                                scheduleId = schedule.id,
                                classDurationMinutes = classDuration,
                                shortBreakMinutes = shortBreak,
                                longBreakMinutes = longBreak,
                                morningStart = morningStart,
                                morningCount = morningCount,
                                afternoonStart = afternoonStart,
                                afternoonCount = afternoonCount,
                                eveningStart = eveningStart,
                                eveningCount = eveningCount
                            )
                            if (generated.isNotEmpty()) {
                                slots.clear()
                                slots.addAll(generated)
                                prependedCount = 0
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("按以上规则自动生成后续全部节次")
                    }
                }
            }

            when (pickingDurationKind) {
                "duration" -> com.lumina.schedule.ui.components.NumberWheelDialog(
                    title = "每节课上课时长",
                    headerLabel = "滑动选择分钟数",
                    range = 20..90,
                    initialValue = classDuration,
                    onDismiss = { pickingDurationKind = null },
                    onConfirm = {
                        classDuration = it
                        pickingDurationKind = null
                    }
                )
                "shortBreak" -> com.lumina.schedule.ui.components.NumberWheelDialog(
                    title = "课间休息时长",
                    headerLabel = "每节课之间的休息时间",
                    range = 0..30,
                    initialValue = shortBreak,
                    onDismiss = { pickingDurationKind = null },
                    onConfirm = {
                        shortBreak = it
                        pickingDurationKind = null
                    }
                )
                "longBreak" -> com.lumina.schedule.ui.components.NumberWheelDialog(
                    title = "大课间休息时长",
                    headerLabel = "第 2 节后生效（0 表示关闭）",
                    range = 0..45,
                    initialValue = longBreak,
                    onDismiss = { pickingDurationKind = null },
                    onConfirm = {
                        longBreak = it
                        pickingDurationKind = null
                    }
                )
            }

            when (pickingSectionStart) {
                "morning" -> com.lumina.schedule.ui.components.TimeWheelPickerDialog(
                    title = "上午第 1 节起始时间",
                    initialHHmm = morningStart,
                    onDismiss = { pickingSectionStart = null },
                    onConfirm = {
                        morningStart = it
                        pickingSectionStart = null
                    }
                )
                "afternoon" -> com.lumina.schedule.ui.components.TimeWheelPickerDialog(
                    title = "下午第 1 节起始时间",
                    initialHHmm = afternoonStart,
                    onDismiss = { pickingSectionStart = null },
                    onConfirm = {
                        afternoonStart = it
                        pickingSectionStart = null
                    }
                )
                "evening" -> com.lumina.schedule.ui.components.TimeWheelPickerDialog(
                    title = "晚上第 1 节起始时间",
                    initialHHmm = eveningStart,
                    onDismiss = { pickingSectionStart = null },
                    onConfirm = {
                        eveningStart = it
                        pickingSectionStart = null
                    }
                )
            }

            var pickingTimeTarget by remember { mutableStateOf<Triple<Int, Boolean, String>?>(null) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "节次列表（点时段可切换）",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = {
                        slots.add(
                            0,
                            TimeSlotEntity(
                                scheduleId = schedule.id,
                                slotIndex = 1,
                                label = "早读",
                                section = SlotSection.MORNING_EXTRA,
                                startTime = "07:20",
                                endTime = "07:50"
                            )
                        )
                        prependedCount += 1
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("顶部插入早读", style = MaterialTheme.typography.labelMedium)
                }
            }

            slots.forEachIndexed { idx, slot ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = slot.label,
                        onValueChange = { slots[idx] = slot.copy(label = it) },
                        label = { Text("节次") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(64.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val sections = SlotSection.entries
                                val nextSection = sections[(sections.indexOf(slot.section) + 1) % sections.size]
                                slots[idx] = slot.copy(section = nextSection)
                            }
                    ) {
                        Text(
                            text = slot.section.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingTimeTarget = Triple(idx, true, slot.startTime) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("上课", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(slot.startTime, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingTimeTarget = Triple(idx, false, slot.endTime) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("下课", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(slot.endTime, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(
                        onClick = {
                            if (slots.size > 1) {
                                if (idx == 0 && prependedCount > 0) {
                                    prependedCount -= 1
                                }
                                slots.removeAt(idx)
                            }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除节次", modifier = Modifier.size(18.dp))
                    }
                }
            }

            pickingTimeTarget?.let { (slotIdx, isStart, initTime) ->
                val slotName = slots.getOrNull(slotIdx)?.label ?: "${slotIdx + 1}"
                com.lumina.schedule.ui.components.TimeWheelPickerDialog(
                    title = "第 $slotName 节 · ${if (isStart) "上课时间" else "下课时间"}",
                    initialHHmm = initTime,
                    onDismiss = { pickingTimeTarget = null },
                    onConfirm = { pickedHHmm ->
                        slots.getOrNull(slotIdx)?.let { cur ->
                            slots[slotIdx] = if (isStart) cur.copy(startTime = pickedHHmm) else cur.copy(endTime = pickedHHmm)
                        }
                        pickingTimeTarget = null
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val eveningCountSoFar = slots.count { it.section == SlotSection.EVENING }
                        val lastEvening = slots.lastOrNull { it.section == SlotSection.EVENING }
                        val (nextStart, nextEnd) = if (lastEvening != null) {
                            val st = ScheduleEngine.parseLocalTime(lastEvening.endTime).plusMinutes(15)
                            val et = st.plusMinutes(40)
                            "%02d:%02d".format(st.hour, st.minute) to "%02d:%02d".format(et.hour, et.minute)
                        } else {
                            "19:20" to "20:05"
                        }
                        slots.add(
                            TimeSlotEntity(
                                scheduleId = schedule.id,
                                slotIndex = slots.size + 1,
                                label = "晚${eveningCountSoFar + 1}",
                                section = SlotSection.EVENING,
                                startTime = nextStart,
                                endTime = nextEnd
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("底部加晚自习")
                }
                Button(
                    onClick = {
                        onSave(
                            slots.toList(),
                            lunchBreakLabel.trim(),
                            eveningBreakLabel.trim(),
                            prependedCount
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存作息")
                }
            }
        }
    }
}

@Composable
private fun PasteJsonImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var jsonText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI 识图 / 粘贴 JSON 导入") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "点下方「复制 AI 提示词」发给任意识图 AI（豆包/Kimi/ChatGPT 等）并附上你的课表截图，复制 AI 返回的内容即可直接导入。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(
                                android.content.ClipData.newPlainText(
                                    "LuminaSchedule AI Prompt",
                                    ExportEngine.AI_IMAGE_IMPORT_PROMPT
                                )
                            )
                            onNotify("已复制 AI 识图提示词！发给任意 AI + 课表截图即可生成 JSON")
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("复制 AI 提示词", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            val clipText = clipboard?.primaryClip
                                ?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)
                                ?.coerceToText(context)
                                ?.toString()
                                .orEmpty()
                            if (clipText.isNotBlank()) {
                                jsonText = clipText
                                errorMessage = null
                            } else {
                                onNotify("剪贴板为空，请先复制课表 JSON")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("粘贴剪贴板", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedTextField(
                    value = jsonText,
                    onValueChange = {
                        jsonText = it
                        errorMessage = null
                    },
                    label = { Text("课表 JSON 内容（自动兼容代码块与前后文字）") },
                    placeholder = { Text("{\"schemaVersion\": 1, \"schedule\": ...}") },
                    minLines = 6,
                    maxLines = 10,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = ExportEngine.importFromJson(jsonText)
                    if (parsed.isSuccess) {
                        onImport(jsonText)
                    } else {
                        errorMessage = "JSON 格式校验失败：${parsed.exceptionOrNull()?.localizedMessage ?: "请检查内容是否完整"}"
                    }
                },
                enabled = jsonText.isNotBlank()
            ) {
                Text("确认导入")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun ExportJsonStringDialog(
    scheduleData: ScheduleFullData,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val jsonString = remember(scheduleData) { ExportEngine.exportToJson(scheduleData) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出 JSON 格式") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "可一键复制到剪贴板，或直接作为文本分享给同学/好友在拾光课表中粘贴导入。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = jsonString,
                    onValueChange = {},
                    readOnly = true,
                    minLines = 8,
                    maxLines = 12,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(
                                android.content.ClipData.newPlainText(
                                    scheduleData.schedule.name,
                                    jsonString
                                )
                            )
                            onNotify("课表 JSON 字符串已复制到剪贴板")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("一键复制")
                    }
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${scheduleData.schedule.name} - 拾光课表 JSON")
                                putExtra(Intent.EXTRA_TEXT, jsonString)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "分享课表 JSON 文本"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("分享文本")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        }
    )
}

@Composable
private fun AutoGenPill(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SectionGenRow(
    title: String,
    startTime: String,
    count: Int,
    onPickTime: () -> Unit,
    onCountChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(38.dp)
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onPickTime)
        ) {
            Text(
                text = "从 $startTime 起",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(enabled = count > 0) { onCountChange(count - 1) },
                contentAlignment = Alignment.Center
            ) {
                Text("-", fontWeight = FontWeight.Bold)
            }
            Text(
                text = "${count}节",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onCountChange(count + 1) },
                contentAlignment = Alignment.Center
            ) {
                Text("+", fontWeight = FontWeight.Bold)
            }
        }
    }
}
