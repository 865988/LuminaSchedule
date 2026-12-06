package com.lumina.schedule.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumina.schedule.ui.theme.DarkModePreference
import com.lumina.schedule.ui.theme.LuminaThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lumina_appearance_prefs"
)

data class AppearanceSettings(
    val themeId: LuminaThemeId = LuminaThemeId.MORNING_MIST,
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val wallpaperPath: String? = null,
    val wallpaperBlurDp: Float = 8f,
    val wallpaperScrimAlpha: Float = 0.22f,
    val cardOpacity: Float = 0.88f,
    val cardCornerRadiusDp: Float = 12f,
    val fontScale: Float = 1.0f,
    val showGridLines: Boolean = true,
    val showNonCurrentWeek: Boolean = false,
    val showCardNote: Boolean = true,
    val onboardingCompleted: Boolean = false
)

class AppearancePreferences(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_BLUR_DP = floatPreferencesKey("wallpaper_blur_dp")
        val WALLPAPER_SCRIM_ALPHA = floatPreferencesKey("wallpaper_scrim_alpha")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val CARD_CORNER_RADIUS_DP = floatPreferencesKey("card_corner_radius_dp")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val SHOW_GRID_LINES = booleanPreferencesKey("show_grid_lines")
        val SHOW_NON_CURRENT_WEEK = booleanPreferencesKey("show_non_current_week")
        val SHOW_CARD_NOTE = booleanPreferencesKey("show_card_note")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppearanceSettings> = context.appearanceDataStore.data.map { prefs ->
        AppearanceSettings(
            themeId = prefs[Keys.THEME_ID]?.let {
                runCatching { LuminaThemeId.valueOf(it) }.getOrNull()
            } ?: LuminaThemeId.MORNING_MIST,
            darkMode = prefs[Keys.DARK_MODE]?.let {
                runCatching { DarkModePreference.valueOf(it) }.getOrNull()
            } ?: DarkModePreference.SYSTEM,
            wallpaperPath = prefs[Keys.WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperBlurDp = (prefs[Keys.WALLPAPER_BLUR_DP] ?: 8f).coerceIn(0f, 24f),
            wallpaperScrimAlpha = (prefs[Keys.WALLPAPER_SCRIM_ALPHA] ?: 0.22f).coerceIn(0f, 0.75f),
            cardOpacity = (prefs[Keys.CARD_OPACITY] ?: 0.88f).coerceIn(0.55f, 1.0f),
            cardCornerRadiusDp = (prefs[Keys.CARD_CORNER_RADIUS_DP] ?: 12f).coerceIn(6f, 20f),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.20f),
            showGridLines = prefs[Keys.SHOW_GRID_LINES] ?: true,
            showNonCurrentWeek = prefs[Keys.SHOW_NON_CURRENT_WEEK] ?: false,
            showCardNote = prefs[Keys.SHOW_CARD_NOTE] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun updateTheme(themeId: LuminaThemeId) {
        context.appearanceDataStore.edit { it[Keys.THEME_ID] = themeId.name }
    }

    suspend fun updateDarkMode(darkMode: DarkModePreference) {
        context.appearanceDataStore.edit { it[Keys.DARK_MODE] = darkMode.name }
    }

    suspend fun updateWallpaperPath(path: String?) {
        context.appearanceDataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.WALLPAPER_PATH)
            } else {
                it[Keys.WALLPAPER_PATH] = path
            }
        }
    }

    suspend fun updateWallpaperBlur(blurDp: Float) {
        context.appearanceDataStore.edit { it[Keys.WALLPAPER_BLUR_DP] = blurDp.coerceIn(0f, 24f) }
    }

    suspend fun updateWallpaperScrim(alpha: Float) {
        context.appearanceDataStore.edit { it[Keys.WALLPAPER_SCRIM_ALPHA] = alpha.coerceIn(0f, 0.75f) }
    }

    suspend fun updateCardOpacity(opacity: Float) {
        context.appearanceDataStore.edit { it[Keys.CARD_OPACITY] = opacity.coerceIn(0.55f, 1.0f) }
    }

    suspend fun updateCardCornerRadius(radiusDp: Float) {
        context.appearanceDataStore.edit { it[Keys.CARD_CORNER_RADIUS_DP] = radiusDp.coerceIn(6f, 20f) }
    }

    suspend fun updateFontScale(scale: Float) {
        context.appearanceDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.20f) }
    }

    suspend fun updateShowGridLines(show: Boolean) {
        context.appearanceDataStore.edit { it[Keys.SHOW_GRID_LINES] = show }
    }

    suspend fun updateShowNonCurrentWeek(show: Boolean) {
        context.appearanceDataStore.edit { it[Keys.SHOW_NON_CURRENT_WEEK] = show }
    }

    suspend fun updateShowCardNote(show: Boolean) {
        context.appearanceDataStore.edit { it[Keys.SHOW_CARD_NOTE] = show }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.appearanceDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun resetAppearanceDefaults() {
        context.appearanceDataStore.edit { prefs ->
            val onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarded
        }
    }
}
