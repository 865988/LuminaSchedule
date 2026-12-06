package com.lumina.schedule

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.lumina.schedule.ui.theme.LuminaTheme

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
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.WEEK) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LuminaTheme(appearance = appearance) {
        LuminaWallpaperBackground(appearance = appearance) {
            if (!appearance.onboardingCompleted && allSchedules.isEmpty()) {
                OnboardingScreen(
                    onComplete = { role, loadDemo ->
                        viewModel.completeOnboarding(role, loadDemo)
                    }
                )
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 84.dp)
                        )
                    },
                    bottomBar = {
                        FloatingGlassBottomBar(
                            currentTab = currentTab,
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
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        FrostedCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp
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
    }
}
