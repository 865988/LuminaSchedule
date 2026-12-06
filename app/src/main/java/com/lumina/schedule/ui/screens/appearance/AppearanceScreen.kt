package com.lumina.schedule.ui.screens.appearance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.ui.components.FrostedCard
import com.lumina.schedule.ui.theme.DarkModePreference
import com.lumina.schedule.ui.theme.LocalLuminaColors
import com.lumina.schedule.ui.theme.LuminaThemeId
import com.lumina.schedule.ui.theme.MorandiCoursePalette

@Composable
fun AppearanceScreen(
    appearance: AppearanceSettings,
    bottomBarPadding: PaddingValues,
    onSelectTheme: (LuminaThemeId) -> Unit,
    onSelectDarkMode: (DarkModePreference) -> Unit,
    onImportWallpaper: (Uri) -> Unit,
    onClearWallpaper: () -> Unit,
    onBlurChange: (Float) -> Unit,
    onScrimChange: (Float) -> Unit,
    onCardOpacityChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onGridLinesChange: (Boolean) -> Unit,
    onShowNonCurrentWeekChange: (Boolean) -> Unit,
    onShowCardNoteChange: (Boolean) -> Unit,
    onResetDefaults: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportWallpaper(uri)
    }

    val luminaColors = LocalLuminaColors.current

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("外观美化中心", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "实时调整莫兰迪主题、壁纸毛玻璃与卡片质感",
                        style = MaterialTheme.typography.labelMedium,
                        color = luminaColors.subtleText
                    )
                }
                OutlinedButton(
                    onClick = onResetDefaults,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("重置", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Live Mini Timetable Preview
        item {
            LiveMiniTimetablePreview(appearance = appearance)
        }

        // Built-in Curated Themes
        item {
            FrostedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("精选莫兰迪主题", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(LuminaThemeId.entries) { theme ->
                            val selected = appearance.themeId == theme
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else luminaColors.glassBorder
                                ),
                                modifier = Modifier
                                    .width(136.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectTheme(theme) }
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            theme.previewColors.forEach { c ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(c)
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = theme.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Text("深浅外观模式", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkModePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = appearance.darkMode == mode,
                                onClick = { onSelectDarkMode(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }
                }
            }
        }

        // Custom Wallpaper & Blur
        item {
            FrostedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("自定义壁纸与毛玻璃", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (appearance.wallpaperPath == null) "从相册选择壁纸" else "更换壁纸")
                        }
                        if (appearance.wallpaperPath != null) {
                            OutlinedButton(
                                onClick = onClearWallpaper,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("清除")
                            }
                        }
                    }

                    LabeledSlider(
                        label = "壁纸高斯模糊",
                        valueText = "${appearance.wallpaperBlurDp.toInt()} dp",
                        value = appearance.wallpaperBlurDp,
                        range = 0f..24f,
                        onValueChange = onBlurChange
                    )
                    LabeledSlider(
                        label = "背景柔光蒙层",
                        valueText = "${(appearance.wallpaperScrimAlpha * 100).toInt()}%",
                        value = appearance.wallpaperScrimAlpha,
                        range = 0f..0.75f,
                        onValueChange = onScrimChange
                    )
                }
            }
        }

        // Card Texture & Typography
        item {
            FrostedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("课程卡片质感与排版", style = MaterialTheme.typography.titleMedium)
                    LabeledSlider(
                        label = "卡片不透明度",
                        valueText = "${(appearance.cardOpacity * 100).toInt()}%",
                        value = appearance.cardOpacity,
                        range = 0.55f..1.0f,
                        onValueChange = onCardOpacityChange
                    )
                    LabeledSlider(
                        label = "卡片圆角大小",
                        valueText = "${appearance.cardCornerRadiusDp.toInt()} dp",
                        value = appearance.cardCornerRadiusDp,
                        range = 6f..20f,
                        onValueChange = onCornerRadiusChange
                    )
                    LabeledSlider(
                        label = "课表文字缩放",
                        valueText = "${(appearance.fontScale * 100).toInt()}%",
                        value = appearance.fontScale,
                        range = 0.85f..1.20f,
                        onValueChange = onFontScaleChange
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("显示柔和网格线", style = MaterialTheme.typography.bodyMedium)
                            Text("帮助快速对齐空白节次", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                        }
                        Switch(checked = appearance.showGridLines, onCheckedChange = onGridLinesChange)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("灰显非本周课程", style = MaterialTheme.typography.bodyMedium)
                            Text("关闭后仅显示当前周生效的课程", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                        }
                        Switch(checked = appearance.showNonCurrentWeek, onCheckedChange = onShowNonCurrentWeekChange)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("卡片显示课程备注", style = MaterialTheme.typography.bodyMedium)
                            Text("在周课表格子上展示值班、查寝等简短备注", style = MaterialTheme.typography.labelMedium, color = luminaColors.subtleText)
                        }
                        Switch(checked = appearance.showCardNote, onCheckedChange = onShowCardNoteChange)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMiniTimetablePreview(appearance: AppearanceSettings) {
    FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("实时质感预览", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreviewCourseMiniCard(
                    title = "人机交互美学",
                    sub = "@设计馆 204",
                    colorArgb = MorandiCoursePalette.colorAt(0),
                    appearance = appearance,
                    modifier = Modifier.weight(1f)
                )
                PreviewCourseMiniCard(
                    title = "高等数学",
                    sub = "@主楼 105",
                    colorArgb = MorandiCoursePalette.colorAt(1),
                    appearance = appearance,
                    modifier = Modifier.weight(1f)
                )
                PreviewCourseMiniCard(
                    title = "高一(3)班",
                    sub = "@博学楼 303",
                    colorArgb = MorandiCoursePalette.colorAt(2),
                    appearance = appearance,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PreviewCourseMiniCard(
    title: String,
    sub: String,
    colorArgb: Int,
    appearance: AppearanceSettings,
    modifier: Modifier = Modifier
) {
    val fg = MorandiCoursePalette.contentColorFor(colorArgb)
    val border = MorandiCoursePalette.accentBorderFor(colorArgb)
    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(appearance.cardCornerRadiusDp.dp),
        color = Color(colorArgb).copy(alpha = appearance.cardOpacity),
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (11.5f * appearance.fontScale).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = fg,
                maxLines = 2
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (9.5f * appearance.fontScale).sp
                ),
                color = fg.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
