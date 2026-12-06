package com.lumina.schedule.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

enum class LuminaThemeId(
    val displayName: String,
    val description: String,
    val previewColors: List<Color>,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightSecondary: Color,
    val lightBackgroundTop: Color,
    val lightBackgroundBottom: Color,
    val lightSurface: Color,
    val lightSurfaceVariant: Color,
    val lightOnSurface: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkSecondary: Color,
    val darkBackgroundTop: Color,
    val darkBackgroundBottom: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color,
    val darkOnSurface: Color
) {
    MORNING_MIST(
        displayName = "晨雾莫兰迪",
        description = "低饱和雾蓝与奶油微白，温柔耐看",
        previewColors = listOf(Color(0xFF7B93B0), Color(0xFFB8C7D9), Color(0xFFF3F6FA)),
        lightPrimary = Color(0xFF5D7A99),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSecondary = Color(0xFF8FA6BD),
        lightBackgroundTop = Color(0xFFEEF3F8),
        lightBackgroundBottom = Color(0xFFF8F5F2),
        lightSurface = Color(0xFFFFFFFF),
        lightSurfaceVariant = Color(0xFFE5ECF3),
        lightOnSurface = Color(0xFF23303E),
        darkPrimary = Color(0xFF9AB4CE),
        darkOnPrimary = Color(0xFF172330),
        darkSecondary = Color(0xFF7A94AE),
        darkBackgroundTop = Color(0xFF141B24),
        darkBackgroundBottom = Color(0xFF1E242E),
        darkSurface = Color(0xFF1E2631),
        darkSurfaceVariant = Color(0xFF283240),
        darkOnSurface = Color(0xFFE7EEF5)
    ),
    SAKURA_BLUSH(
        displayName = "樱落暖粉",
        description = "烟灰樱粉配杏仁暖底，轻盈治愈",
        previewColors = listOf(Color(0xFFC98B96), Color(0xFFE8C8CE), Color(0xFFFAF3F4)),
        lightPrimary = Color(0xFFB56E7C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSecondary = Color(0xFFD49BA6),
        lightBackgroundTop = Color(0xFFFAF0F2),
        lightBackgroundBottom = Color(0xFFF9F4EE),
        lightSurface = Color(0xFFFFFDFE),
        lightSurfaceVariant = Color(0xFFF3E4E7),
        lightOnSurface = Color(0xFF3A2429),
        darkPrimary = Color(0xFFE3A4B0),
        darkOnPrimary = Color(0xFF34181F),
        darkSecondary = Color(0xFFB57C87),
        darkBackgroundTop = Color(0xFF221619),
        darkBackgroundBottom = Color(0xFF2B1E21),
        darkSurface = Color(0xFF2C1E22),
        darkSurfaceVariant = Color(0xFF3B282E),
        darkOnSurface = Color(0xFFF6E8EB)
    ),
    BAMBOO_BREEZE(
        displayName = "青岚竹影",
        description = "鼠尾草绿与宣纸微白，清雅护眼",
        previewColors = listOf(Color(0xFF6F9483), Color(0xFFB3CCC0), Color(0xFFF2F7F4)),
        lightPrimary = Color(0xFF567D6B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSecondary = Color(0xFF84A696),
        lightBackgroundTop = Color(0xFFEDF5F0),
        lightBackgroundBottom = Color(0xFFF7F7F2),
        lightSurface = Color(0xFFFCFDFC),
        lightSurfaceVariant = Color(0xFFE1ECE6),
        lightOnSurface = Color(0xFF1E3028),
        darkPrimary = Color(0xFF97BDA9),
        darkOnPrimary = Color(0xFF13261D),
        darkSecondary = Color(0xFF6F9483),
        darkBackgroundTop = Color(0xFF131D19),
        darkBackgroundBottom = Color(0xFF1B2621),
        darkSurface = Color(0xFF1B2722),
        darkSurfaceVariant = Color(0xFF26362F),
        darkOnSurface = Color(0xFFE4F0EA)
    ),
    AMBER_LATTE(
        displayName = "琥珀奶咖",
        description = "燕麦拿铁配暖沙质地，温润书卷感",
        previewColors = listOf(Color(0xFFB58C68), Color(0xFFDEC7B1), Color(0xFFFAF6F0)),
        lightPrimary = Color(0xFF9C724E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSecondary = Color(0xFFC29E7D),
        lightBackgroundTop = Color(0xFFF8F2E9),
        lightBackgroundBottom = Color(0xFFF6EFE7),
        lightSurface = Color(0xFFFFFDF9),
        lightSurfaceVariant = Color(0xFFEFE4D7),
        lightOnSurface = Color(0xFF36281D),
        darkPrimary = Color(0xFFD8B28E),
        darkOnPrimary = Color(0xFF2E1E10),
        darkSecondary = Color(0xFFA88362),
        darkBackgroundTop = Color(0xFF1E1813),
        darkBackgroundBottom = Color(0xFF29211A),
        darkSurface = Color(0xFF282019),
        darkSurfaceVariant = Color(0xFF372C22),
        darkOnSurface = Color(0xFFF3EAE0)
    ),
    STARRY_NIGHT(
        displayName = "星空深邃",
        description = "深黛紫灰与微光卡片，夜间专注首选",
        previewColors = listOf(Color(0xFF7D7AA8), Color(0xFF3B3F5C), Color(0xFF181A28)),
        lightPrimary = Color(0xFF635F91),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSecondary = Color(0xFF8C89B5),
        lightBackgroundTop = Color(0xFFEEEFF7),
        lightBackgroundBottom = Color(0xFFF5F3FA),
        lightSurface = Color(0xFFFCFCFF),
        lightSurfaceVariant = Color(0xFFE4E4F2),
        lightOnSurface = Color(0xFF222138),
        darkPrimary = Color(0xFFB2AFE0),
        darkOnPrimary = Color(0xFF1C1938),
        darkSecondary = Color(0xFF8480B2),
        darkBackgroundTop = Color(0xFF121320),
        darkBackgroundBottom = Color(0xFF1C1D30),
        darkSurface = Color(0xFF1C1E2E),
        darkSurfaceVariant = Color(0xFF282A40),
        darkOnSurface = Color(0xFFE8E8F6)
    )
}

enum class DarkModePreference(val displayName: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

object MorandiCoursePalette {
    val colors: List<Int> = listOf(
        0xFF89A3BC.toInt(), // 雾霾蓝
        0xFFD69FA6.toInt(), // 烟灰粉
        0xFF8FB3A0.toInt(), // 鼠尾草绿
        0xFFDAB792.toInt(), // 燕麦杏
        0xFFA69BC4.toInt(), // 香芋紫
        0xFF7EB0B5.toInt(), // 海盐青
        0xFFC99383.toInt(), // 陶土橘
        0xFF9BB48E.toInt(), // 抹茶青
        0xFFC8A4B8.toInt(), // 藕荷紫
        0xFFD2C088.toInt(), // 奶油姜黄
        0xFF7D95AE.toInt(), // 静谧蓝灰
        0xFFB59688.toInt(), // 可可奶咖
        0xFF86ABA6.toInt(), // 冰川薄荷
        0xFFC78F9B.toInt(), // 玫瑰豆沙
        0xFF9A9EC2.toInt(), // 暮色蓝紫
        0xFFAEAE9A.toInt()  // 亚麻灰绿
    )

    fun colorAt(index: Int): Int = colors[index.mod(colors.size)]

    fun contentColorFor(backgroundArgb: Int): Color {
        val bg = Color(backgroundArgb)
        return if (bg.luminance() > 0.56f) Color(0xFF212934) else Color(0xFFFFFFFF)
    }

    fun accentBorderFor(backgroundArgb: Int): Color {
        val bg = Color(backgroundArgb)
        return if (bg.luminance() > 0.56f) {
            Color(0xFF1E293B).copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.35f)
        }
    }

    fun asComposeColors(): List<Color> = colors.map { Color(it) }
}
