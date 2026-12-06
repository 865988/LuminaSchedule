package com.lumina.schedule

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lumina.schedule.ui.LuminaViewModel
import com.lumina.schedule.ui.components.FrostedCard
import com.lumina.schedule.ui.components.LuminaWallpaperBackground
import com.lumina.schedule.ui.screens.appearance.AppearanceScreen
import com.lumina.schedule.ui.screens.manage.MoreHubScreen
import com.lumina.schedule.ui.screens.onboarding.OnboardingScreen
import com.lumina.schedule.ui.screens.today.TodayScreen
import com.lumina.schedule.ui.screens.week.WeekTimetableScreen
import com.lumina.schedule.ui.theme.LocalLuminaColors
import com.lumina.schedule.ui.theme.LuminaTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuminaAppRoot()
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    WEEK("课表", Icons.Rounded.CalendarViewWeek),
    TODAY("今日", Icons.Rounded.Today),
    APPEARANCE("外观", Icons.Rounded.Palette),
    MORE("更多", Icons.Rounded.DashboardCustomize)
}

@Composable
fun LuminaAppRoot(viewModel: LuminaViewModel = viewModel()) {
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val allSchedules by viewModel.allSchedules.collectAsStateWithLifecycle()
    val activeScheduleData by viewModel.activeScheduleData.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(MainTab.WEEK) }

    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var bannerSeq by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            bannerMessage = msg
            bannerSeq++
        }
    }

    LaunchedEffect(bannerSeq) {
        if (bannerMessage != null) {
            delay(2600L)
            bannerMessage = null
        }
    }

    LuminaTheme(appearance = appearance) {
        LuminaWallpaperBackground(appearance = appearance) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!appearance.onboardingCompleted && allSchedules.isEmpty()) {
                    OnboardingScreen(
                        onComplete = { role, loadDemo ->
                            viewModel.completeOnboarding(role, loadDemo)
                        }
                    )
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        bottomBar = {
                            FloatingGlassBottomBar(
                                currentTab = currentTab,
                                solidSurface = currentTab == MainTab.MORE || currentTab == MainTab.APPEARANCE,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    ) { innerPadding ->
                        val contentBottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (currentTab) {
                                MainTab.WEEK -> WeekTimetableScreen(
                                    scheduleData = activeScheduleData,
                                    allSchedules = allSchedules,
                                    appearance = appearance,
                                    bottomBarPadding = contentBottomPadding,
                                    onSwitchSchedule = viewModel::switchSchedule,
                                    onSaveCourse = viewModel::saveCourse,
                                    onDeleteCourse = viewModel::deleteCourse,
                                    onAddNote = viewModel::addNote,
                                    onToggleNote = viewModel::toggleNoteDone,
                                    onDeleteNote = viewModel::deleteNote
                                )

                                MainTab.TODAY -> TodayScreen(
                                    scheduleData = activeScheduleData,
                                    bottomBarPadding = contentBottomPadding,
                                    onAddNote = viewModel::addNote,
                                    onToggleNote = viewModel::toggleNoteDone
                                )

                                MainTab.APPEARANCE -> AppearanceScreen(
                                    appearance = appearance,
                                    bottomBarPadding = contentBottomPadding,
                                    onSelectTheme = viewModel::updateTheme,
                                    onSelectDarkMode = viewModel::updateDarkMode,
                                    onImportWallpaper = viewModel::importWallpaper,
                                    onClearWallpaper = viewModel::clearWallpaper,
                                    onBlurChange = viewModel::updateWallpaperBlur,
                                    onScrimChange = viewModel::updateWallpaperScrim,
                                    onCardOpacityChange = viewModel::updateCardOpacity,
                                    onCornerRadiusChange = viewModel::updateCardCornerRadius,
                                    onFontScaleChange = viewModel::updateFontScale,
                                    onGridLinesChange = viewModel::updateShowGridLines,
                                    onShowNonCurrentWeekChange = viewModel::updateShowNonCurrentWeek,
                                    onShowCardNoteChange = viewModel::updateShowCardNote,
                                    onResetDefaults = viewModel::resetAppearance
                                )

                                MainTab.MORE -> MoreHubScreen(
                                    scheduleData = activeScheduleData,
                                    allSchedules = allSchedules,
                                    appearance = appearance,
                                    bottomBarPadding = contentBottomPadding,
                                    onCreateSchedule = viewModel::createSchedule,
                                    onApplyTemplate = viewModel::applyScheduleTemplate,
                                    onSwitchSchedule = viewModel::switchSchedule,
                                    onUpdateSchedule = viewModel::updateSchedule,
                                    onDeleteSchedule = viewModel::deleteSchedule,
                                    onSaveTimeSlots = viewModel::saveTimeSlots,
                                    onImportBackupJson = viewModel::importBackupJson,
                                    onNotify = viewModel::notifyUser
                                )
                            }
                        }
                    }
                }

                // Top themed notification banner (replaces bottom Snackbar)
                TopThemedBanner(
                    message = bannerMessage,
                    onDismiss = { bannerMessage = null },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun TopThemedBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { -it - 40 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it - 40 }) + fadeOut(),
        modifier = modifier
    ) {
        val text = message.orEmpty()
        val isDelete = text.contains("删除")
        val isError = text.contains("失败") || text.contains("无法") || text.contains("未授予")
        val accentColor = when {
            isError -> MaterialTheme.colorScheme.error
            isDelete -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        }
        val icon = when {
            isError -> Icons.Rounded.WarningAmber
            isDelete -> Icons.Rounded.DeleteOutline
            text.contains("已") || text.contains("成功") -> Icons.Rounded.CheckCircle
            else -> Icons.Rounded.Info
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onDismiss)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentTab: MainTab,
    solidSurface: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    val luminaColors = LocalLuminaColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (solidSurface) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                shadowElevation = 4.dp
            ) {
                BottomBarItemsRow(currentTab = currentTab, onSelectTab = onSelectTab)
            }
        } else {
            FrostedCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                containerColor = luminaColors.glassSurface,
                borderColor = luminaColors.glassBorder
            ) {
                BottomBarItemsRow(currentTab = currentTab, onSelectTab = onSelectTab)
            }
        }
    }
}

@Composable
private fun BottomBarItemsRow(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = tint
                )
            }
        }
    }
}
