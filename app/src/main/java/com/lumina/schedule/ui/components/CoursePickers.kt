package com.lumina.schedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumina.schedule.data.local.entity.WeekMode
import com.lumina.schedule.ui.theme.MorandiCoursePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseColorPicker(
    selectedColorArgb: Int,
    onSelectColor: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MorandiCoursePalette.colors.forEach { argb ->
            val selected = argb == selectedColorArgb
            val fg = MorandiCoursePalette.contentColorFor(argb)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .then(
                        if (selected) {
                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        }
                    )
                    .clickable { onSelectColor(argb) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选颜色",
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeekSelectorPanel(
    weekMode: WeekMode,
    startWeek: Int,
    endWeek: Int,
    customWeeks: Set<Int>,
    totalWeeks: Int,
    onModeChange: (WeekMode) -> Unit,
    onStartWeekChange: (Int) -> Unit,
    onEndWeekChange: (Int) -> Unit,
    onToggleCustomWeek: (Int) -> Unit,
    onSetCustomWeeks: (Set<Int>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeekMode.entries.forEach { mode ->
                FilterChip(
                    selected = weekMode == mode,
                    onClick = { onModeChange(mode) },
                    label = { Text(mode.displayName, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        if (weekMode != WeekMode.CUSTOM) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WeekStepper(
                    label = "起始周",
                    value = startWeek,
                    range = 1..endWeek.coerceAtLeast(1),
                    onValueChange = onStartWeekChange
                )
                WeekStepper(
                    label = "结束周",
                    value = endWeek,
                    range = startWeek.coerceAtLeast(1)..totalWeeks.coerceAtLeast(1),
                    onValueChange = onEndWeekChange
                )
            }
        } else {
            val compactText = androidx.compose.runtime.remember(customWeeks) {
                com.lumina.schedule.domain.engine.ScheduleEngine.formatWeekSetCompact(customWeeks)
            }
            var exprInput by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(compactText) }
            androidx.compose.runtime.LaunchedEffect(compactText) {
                val parsedCurrent = com.lumina.schedule.domain.engine.ScheduleEngine.parseWeekExpression(exprInput, totalWeeks)
                if (parsedCurrent != customWeeks) {
                    exprInput = compactText
                }
            }
            androidx.compose.material3.OutlinedTextField(
                value = exprInput,
                onValueChange = { next ->
                    exprInput = next
                    val parsed = com.lumina.schedule.domain.engine.ScheduleEngine.parseWeekExpression(next, totalWeeks)
                    onSetCustomWeeks(parsed)
                },
                label = { Text("快捷输入周次表达式（如 4-9,11,13-18）") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..totalWeeks.coerceAtLeast(1)).forEach { week ->
                    val selected = week in customWeeks
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onToggleCustomWeek(week) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = week.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStepper(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = value > range.first) { onValueChange((value - 1).coerceIn(range)) },
            contentAlignment = Alignment.Center
        ) {
            Text("-", fontWeight = FontWeight.Bold)
        }
        Text("第${value}周", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = value < range.last) { onValueChange((value + 1).coerceIn(range)) },
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontWeight = FontWeight.Bold)
        }
    }
}
