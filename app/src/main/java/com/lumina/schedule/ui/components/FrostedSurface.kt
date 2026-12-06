package com.lumina.schedule.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lumina.schedule.data.preferences.AppearanceSettings
import com.lumina.schedule.ui.theme.LocalAppearanceSettings
import com.lumina.schedule.ui.theme.LocalLuminaColors
import java.io.File

/**
 * Renders the full-screen Morandi gradient or user-selected wallpaper with native Android 13+
 * RenderEffect blur and readable scrim overlay.
 */
@Composable
fun LuminaWallpaperBackground(
    modifier: Modifier = Modifier,
    appearance: AppearanceSettings = LocalAppearanceSettings.current,
    content: @Composable BoxScope.() -> Unit
) {
    val luminaColors = LocalLuminaColors.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(luminaColors.backgroundTop, luminaColors.backgroundBottom)
                )
            )
    ) {
        val wpPath = appearance.wallpaperPath
        if (!wpPath.isNullOrBlank()) {
            val file = File(wpPath)
            if (file.exists()) {
                AsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(appearance.wallpaperBlurDp.dp)
                )
                val scrimColor = if (luminaColors.isDark) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimColor.copy(alpha = appearance.wallpaperScrimAlpha))
                )
            }
        }
        content()
    }
}

/**
 * Translucent Morandi frosted-glass container card with soft specular border.
 */
@Composable
fun FrostedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = LocalLuminaColors.current.glassSurface,
    borderColor: Color = LocalLuminaColors.current.glassBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        content = content
    )
}
