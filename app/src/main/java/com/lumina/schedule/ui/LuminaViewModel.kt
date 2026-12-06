package com.lumina.schedule.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lumina.schedule.LuminaApplication
import com.lumina.schedule.data.local.entity.CourseEntity
import com.lumina.schedule.data.local.entity.CourseSessionEntity
import com.lumina.schedule.data.local.entity.ScheduleEntity
import com.lumina.schedule.data.local.entity.ScheduleFullData
import com.lumina.schedule.data.local.entity.ScheduleRole
import com.lumina.schedule.data.local.entity.SessionNoteEntity
import com.lumina.schedule.data.local.entity.TimeSlotEntity
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.domain.export.ExportEngine
import com.lumina.schedule.ui.theme.DarkModePreference
import com.lumina.schedule.ui.theme.LuminaThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LuminaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LuminaApplication
    val repository = app.repository

    val appearance: StateFlow<AppearanceSettings> = repository.appearanceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppearanceSettings())

    val allSchedules: StateFlow<List<ScheduleEntity>> = repository.allSchedulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeScheduleData: StateFlow<ScheduleFullData?> = repository.activeScheduleFullDataFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()

    fun notifyUser(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    fun completeOnboarding(role: ScheduleRole, loadDemo: Boolean) {
        viewModelScope.launch {
            repository.completeOnboarding(role, loadDemo)
            notifyUser(if (loadDemo) "已为你准备好${role.displayName}示范课表" else "新课表已就绪，点击空白格即可添课")
        }
    }

    fun createSchedule(
        name: String,
        role: ScheduleRole,
        includeMorningEvening: Boolean,
        displayDays: Int,
        loadDemoCourses: Boolean
    ) {
        viewModelScope.launch {
            repository.createNewSchedule(name, role, includeMorningEvening, displayDays, loadDemoCourses)
            notifyUser("已创建并切换到新课表")
        }
    }

    fun applyScheduleTemplate(templateId: com.lumina.schedule.data.seed.ScheduleTemplateId) {
        viewModelScope.launch {
            val bundle = com.lumina.schedule.data.seed.TemplateSeeder.buildTemplateBundle(templateId)
            repository.createScheduleFromBundle(bundle, activate = true)
            notifyUser("已套用模板「${templateId.title}」并切换为当前课表")
        }
    }

    fun switchSchedule(scheduleId: Long) {
        viewModelScope.launch {
            repository.switchActiveSchedule(scheduleId)
        }
    }

    fun updateSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            repository.updateSchedule(schedule)
            notifyUser("课表设置已保存")
        }
    }

    fun deleteSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
            notifyUser("已删除课表「${schedule.name}」")
        }
    }

    fun saveTimeSlots(
        scheduleId: Long,
        slots: List<TimeSlotEntity>,
        lunchBreakLabel: String? = null,
        eveningBreakLabel: String? = null,
        sessionShiftDelta: Int = 0
    ) {
        viewModelScope.launch {
            repository.updateTimeSlots(
                scheduleId = scheduleId,
                slots = slots,
                lunchBreakLabel = lunchBreakLabel,
                eveningBreakLabel = eveningBreakLabel,
                sessionShiftDelta = sessionShiftDelta
            )
            notifyUser("作息时间表已更新")
        }
    }

    fun saveCourse(course: CourseEntity, sessions: List<CourseSessionEntity>) {
        viewModelScope.launch {
            repository.saveCourse(course, sessions)
            notifyUser("课程「${course.name}」已保存")
        }
    }

    fun deleteCourse(courseId: Long, courseName: String) {
        viewModelScope.launch {
            repository.deleteCourse(courseId)
            notifyUser("已删除课程「$courseName」")
        }
    }

    fun addNote(courseId: Long, content: String, dateIso: String = "") {
        viewModelScope.launch {
            repository.addNote(courseId, content, dateIso)
        }
    }

    fun toggleNoteDone(note: SessionNoteEntity) {
        viewModelScope.launch {
            repository.toggleNoteDone(note)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    // --- Appearance ---
    fun updateTheme(themeId: LuminaThemeId) = viewModelScope.launch { repository.updateTheme(themeId) }
    fun updateDarkMode(mode: DarkModePreference) = viewModelScope.launch { repository.updateDarkMode(mode) }
    fun updateWallpaperBlur(dp: Float) = viewModelScope.launch { repository.updateWallpaperBlur(dp) }
    fun updateWallpaperScrim(alpha: Float) = viewModelScope.launch { repository.updateWallpaperScrim(alpha) }
    fun updateCardOpacity(opacity: Float) = viewModelScope.launch { repository.updateCardOpacity(opacity) }
    fun updateCardCornerRadius(dp: Float) = viewModelScope.launch { repository.updateCardCornerRadius(dp) }
    fun updateFontScale(scale: Float) = viewModelScope.launch { repository.updateFontScale(scale) }
    fun updateShowGridLines(show: Boolean) = viewModelScope.launch { repository.updateShowGridLines(show) }
    fun updateShowNonCurrentWeek(show: Boolean) = viewModelScope.launch { repository.updateShowNonCurrentWeek(show) }
    fun updateShowCardNote(show: Boolean) = viewModelScope.launch { repository.updateShowCardNote(show) }
    fun resetAppearance() = viewModelScope.launch {
        repository.resetAppearanceDefaults()
        notifyUser("已恢复默认莫兰迪视觉设置")
    }

    fun importWallpaper(uri: Uri) {
        viewModelScope.launch {
            repository.importWallpaperFromUri(uri)
                .onSuccess { notifyUser("壁纸已应用，可调节模糊与透明度") }
                .onFailure { notifyUser("壁纸导入失败：${it.localizedMessage}") }
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch {
            repository.clearWallpaper()
            notifyUser("已恢复主题渐变背景")
        }
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { ExportEngine.importFromJson(rawJson) }
            result.onSuccess { payload ->
                repository.importBackupPayload(payload)
                notifyUser("成功导入课表「${payload.schedule.name}」")
            }.onFailure { err ->
                notifyUser("导入失败：${err.localizedMessage ?: "JSON 格式无效"}")
            }
        }
    }
}
