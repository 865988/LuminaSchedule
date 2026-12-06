package com.lumina.schedule.ui.components

import android.icu.util.ChineseCalendar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

/**
 * Reusable smooth-snapping vertical wheel picker column matching the modern mobile OS aesthetic:
 * 5 visible rows with bold centered item and smooth alpha/size fade above and below.
 */
@Composable
fun WheelPickerColumn(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    headerLabel: String? = null
) {
    val itemHeight = 44.dp
    val visibleCount = 5
    val halfVisible = visibleCount / 2
    val safeInitial = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitial)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    var lastTickedIndex by remember { mutableIntStateOf(safeInitial) }

    LaunchedEffect(Unit) {
        WheelTickFeedback.warmUp(context)
    }

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val closest = layoutInfo.visibleItemsInfo.minByOrNull { info ->
                abs((info.offset + info.size / 2) - viewportCenter)
            }
            // Account for the top padding items (halfVisible)
            ((closest?.index ?: halfVisible) - halfVisible).coerceIn(0, (items.size - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(centerIndex) {
        if (centerIndex in items.indices) {
            if (centerIndex != lastTickedIndex) {
                lastTickedIndex = centerIndex
                WheelTickFeedback.playTick(context, view)
            }
            onSelectedIndexChange(centerIndex)
        }
    }

    LaunchedEffect(selectedIndex) {
        if (!listState.isScrollInProgress && selectedIndex in items.indices && selectedIndex != centerIndex) {
            listState.scrollToItem(selectedIndex)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!headerLabel.isNullOrBlank()) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Box(
            modifier = Modifier.height(itemHeight * visibleCount),
            contentAlignment = Alignment.Center
        ) {
            // Subtle centered highlight band
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(itemHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            )

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                modifier = Modifier.height(itemHeight * visibleCount),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(halfVisible) {
                    Spacer(Modifier.height(itemHeight))
                }
                items(items.size) { idx ->
                    val dist = abs(idx - centerIndex)
                    val alphaVal = when (dist) {
                        0 -> 1f
                        1 -> 0.42f
                        else -> 0.18f
                    }
                    val fontSize = when (dist) {
                        0 -> 26.sp
                        1 -> 21.sp
                        else -> 17.sp
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clickable {
                                scope.launch { listState.animateScrollToItem(idx) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = items[idx],
                            fontSize = fontSize,
                            fontWeight = if (dist == 0) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.alpha(alphaVal)
                        )
                    }
                }
                items(halfVisible) {
                    Spacer(Modifier.height(itemHeight))
                }
            }
        }
    }
}

@Composable
private fun WheelModalContainer(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(16.dp))
                content()
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) {
                        Text("取消", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) {
                        Text("完成", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Centered wheel dialog for selecting total semester weeks (1..30, default 20).
 */
@Composable
fun TotalWeeksWheelDialog(
    initialWeeks: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val weekOptions = remember { (1..30).map { "%02d".format(it) } }
    var selectedIdx by remember { mutableIntStateOf((initialWeeks - 1).coerceIn(0, weekOptions.lastIndex)) }

    WheelModalContainer(
        title = "学期总周数",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(selectedIdx + 1) }
    ) {
        WheelPickerColumn(
            items = weekOptions,
            selectedIndex = selectedIdx,
            onSelectedIndexChange = { selectedIdx = it },
            headerLabel = "周数（1 - 30 周）",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Reusable single-column numeric wheel dialog (e.g. class duration or break minutes).
 */
@Composable
fun NumberWheelDialog(
    title: String,
    headerLabel: String,
    range: IntRange,
    initialValue: Int,
    unitSuffix: String = "分钟",
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val values = remember(range) { range.toList() }
    val labels = remember(values, unitSuffix) { values.map { "$it $unitSuffix" } }
    val initIdx = values.indexOf(initialValue).takeIf { it >= 0 } ?: 0
    var selectedIdx by remember { mutableIntStateOf(initIdx) }

    WheelModalContainer(
        title = title,
        onDismiss = onDismiss,
        onConfirm = { onConfirm(values[selectedIdx]) }
    ) {
        WheelPickerColumn(
            items = labels,
            selectedIndex = selectedIdx,
            onSelectedIndexChange = { selectedIdx = it },
            headerLabel = headerLabel,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Centered dual-column wheel dialog for selecting HH:mm class start/end times.
 */
@Composable
fun TimeWheelPickerDialog(
    title: String,
    initialHHmm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initialHHmm.split(":")
    val initHour = (parts.getOrNull(0)?.toIntOrNull() ?: 8).coerceIn(0, 23)
    val initMin = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)

    val hours = remember { (0..23).map { "%02d".format(it) } }
    val minutes = remember { (0..59).map { "%02d".format(it) } }

    var hourIdx by remember { mutableIntStateOf(initHour) }
    var minuteIdx by remember { mutableIntStateOf(initMin) }

    WheelModalContainer(
        title = title,
        onDismiss = onDismiss,
        onConfirm = { onConfirm("${hours[hourIdx]}:${minutes[minuteIdx]}") }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WheelPickerColumn(
                items = hours,
                selectedIndex = hourIdx,
                onSelectedIndexChange = { hourIdx = it },
                headerLabel = "时",
                modifier = Modifier.weight(1f)
            )
            WheelPickerColumn(
                items = minutes,
                selectedIndex = minuteIdx,
                onSelectedIndexChange = { minuteIdx = it },
                headerLabel = "分",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Three-column wheel dialog for picking weekday + start period + end period (with iOS tick sound).
 */
@Composable
fun CourseSlotRangeWheelDialog(
    slotLabels: List<String>,
    initialDayOfWeek: Int,
    initialStartIdx: Int,
    initialEndIdx: Int,
    onDismiss: () -> Unit,
    onConfirm: (dayOfWeek: Int, startIdx: Int, endIdx: Int) -> Unit
) {
    val dayNames = remember { listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日") }
    val safeSlots = remember(slotLabels) {
        if (slotLabels.isEmpty()) (1..10).map { "第${it}节" }
        else slotLabels.map { if (it.all { ch -> ch.isDigit() }) "第${it}节" else it }
    }

    var dayIdx by remember { mutableIntStateOf((initialDayOfWeek - 1).coerceIn(0, 6)) }
    var startIdx by remember { mutableIntStateOf(initialStartIdx.coerceIn(0, safeSlots.lastIndex)) }
    var endIdx by remember { mutableIntStateOf(initialEndIdx.coerceIn(startIdx, safeSlots.lastIndex)) }

    WheelModalContainer(
        title = "选择上课时间与连堂节次",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(dayIdx + 1, startIdx, endIdx.coerceAtLeast(startIdx)) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WheelPickerColumn(
                items = dayNames,
                selectedIndex = dayIdx,
                onSelectedIndexChange = { dayIdx = it },
                headerLabel = "星期",
                modifier = Modifier.weight(1f)
            )
            WheelPickerColumn(
                items = safeSlots,
                selectedIndex = startIdx,
                onSelectedIndexChange = { next ->
                    startIdx = next
                    if (endIdx < next) endIdx = next
                },
                headerLabel = "开始",
                modifier = Modifier.weight(1f)
            )
            WheelPickerColumn(
                items = safeSlots,
                selectedIndex = endIdx,
                onSelectedIndexChange = { next ->
                    endIdx = next.coerceAtLeast(startIdx)
                },
                headerLabel = "结束",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Chinese Lunar + Solar Perpetual Calendar (1900 - 2100) using Android 13+ native ICU ChineseCalendar.
 */
object ChineseLunarHelper {
    private val lunarMonths = arrayOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月"
    )
    private val lunarDays = arrayOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )

    data class LunarDisplay(
        val label: String,
        val isFestival: Boolean
    )

    fun lunarLabelFor(date: LocalDate): LunarDisplay {
        // Common Solar festivals
        val solarFestival = when (date.monthValue to date.dayOfMonth) {
            1 to 1 -> "元旦"
            5 to 1 -> "劳动节"
            6 to 1 -> "儿童节"
            9 to 10 -> "教师节"
            10 to 1 -> "国庆"
            else -> null
        }

        val cal = ChineseCalendar()
        cal.timeInMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val month = cal.get(ChineseCalendar.MONTH) // 0..11
        val isLeap = cal.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        val day = cal.get(ChineseCalendar.DAY_OF_MONTH) // 1..30

        val lunarFestival = if (!isLeap) {
            when ((month + 1) to day) {
                1 to 1 -> "春节"
                1 to 15 -> "元宵"
                5 to 5 -> "端午"
                7 to 7 -> "七夕"
                8 to 15 -> "中秋"
                9 to 9 -> "重阳"
                12 to 8 -> "腊八"
                else -> null
            }
        } else null

        if (lunarFestival != null) return LunarDisplay(lunarFestival, true)
        if (solarFestival != null) return LunarDisplay(solarFestival, true)

        if (day == 1) {
            val mText = lunarMonths.getOrElse(month) { "${month + 1}月" }
            return LunarDisplay(if (isLeap) "闰$mText" else mText, false)
        }
        return LunarDisplay(lunarDays.getOrElse(day - 1) { "${day}日" }, false)
    }
}

/**
 * Full Perpetual Calendar Dialog (1900 - 2100) with Solar + Chinese Lunar + Festivals,
 * expandable Year/Month wheel switcher, and quick "今天" / "9月1日" shortcuts.
 */
@Composable
fun PerpetualCalendarDialog(
    currentIsoDate: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val initialDate = remember(currentIsoDate) {
        runCatching { LocalDate.parse(currentIsoDate) }
            .getOrDefault(LocalDate.of(today.year, 9, 1))
    }

    var selectedDate by remember { mutableStateOf(initialDate) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var pickingYearMonth by remember { mutableStateOf(false) }

    val yearList = remember { (1900..2100).map { "${it}年" } }
    val monthList = remember { (1..12).map { "${it}月" } }

    WheelModalContainer(
        title = "万年历 · 第一周起始日期",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(selectedDate.toString()) }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month & Year header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (displayedMonth.year > 1900 || displayedMonth.monthValue > 1) {
                            displayedMonth = displayedMonth.minusMonths(1)
                        }
                    },
                    enabled = !pickingYearMonth
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "上个月")
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { pickingYearMonth = !pickingYearMonth }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${displayedMonth.year}年 ${displayedMonth.monthValue}月",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "切换年月",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (displayedMonth.year < 2100 || displayedMonth.monthValue < 12) {
                            displayedMonth = displayedMonth.plusMonths(1)
                        }
                    },
                    enabled = !pickingYearMonth
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "下个月")
                }
            }

            if (pickingYearMonth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WheelPickerColumn(
                        items = yearList,
                        selectedIndex = (displayedMonth.year - 1900).coerceIn(0, yearList.lastIndex),
                        onSelectedIndexChange = { idx ->
                            displayedMonth = YearMonth.of(1900 + idx, displayedMonth.monthValue)
                        },
                        headerLabel = "年份",
                        modifier = Modifier.weight(1.2f)
                    )
                    WheelPickerColumn(
                        items = monthList,
                        selectedIndex = displayedMonth.monthValue - 1,
                        onSelectedIndexChange = { idx ->
                            displayedMonth = YearMonth.of(displayedMonth.year, idx + 1)
                        },
                        headerLabel = "月份",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                // Weekday header (Mon..Sun)
                val weekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Month days grid with lunar labels
                val firstDay = displayedMonth.atDay(1)
                val leadingBlanks = firstDay.dayOfWeek.value - 1 // Mon=0 .. Sun=6
                val daysInMonth = displayedMonth.lengthOfMonth()
                val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
                val weeksCount = totalCells / 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (row in 0 until weeksCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val cellIdx = row * 7 + col
                                val dayNum = cellIdx - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = displayedMonth.atDay(dayNum)
                                    val isSelected = date == selectedDate
                                    val isToday = date == today
                                    val lunar = remember(date) { ChineseLunarHelper.lunarLabelFor(date) }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDate = date }
                                            .padding(vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = lunar.label,
                                            fontSize = 9.sp,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                                lunar.isFestival -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Quick shortcut pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedDate = today
                            displayedMonth = YearMonth.from(today)
                            pickingYearMonth = false
                        }
                ) {
                    Text(
                        text = "回到今天",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val sept1 = LocalDate.of(displayedMonth.year, 9, 1)
                            selectedDate = sept1
                            displayedMonth = YearMonth.from(sept1)
                            pickingYearMonth = false
                        }
                ) {
                    Text(
                        text = "设为 9月1日",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = selectedDate.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
