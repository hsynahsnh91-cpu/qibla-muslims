package com.agon.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.agon.app.R
import com.agon.app.data.AccentColor
import com.agon.app.data.ThemeMode

val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
)
val Amiri = FontFamily(Font(R.font.amiri_regular))

private fun typography(scale: Float): Typography {
    fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = Tajawal, fontSize = (size * scale).sp, lineHeight = (line * scale).sp, fontWeight = weight,
    )
    return Typography(
        displayLarge = style(52, 62, FontWeight.Bold),
        displayMedium = style(42, 52, FontWeight.Bold),
        displaySmall = style(34, 44, FontWeight.Bold),
        headlineLarge = style(30, 40, FontWeight.Bold),
        headlineMedium = style(26, 36, FontWeight.Bold),
        headlineSmall = style(23, 32, FontWeight.Bold),
        titleLarge = style(20, 28, FontWeight.Bold),
        titleMedium = style(17, 25, FontWeight.Medium),
        titleSmall = style(15, 22, FontWeight.Medium),
        bodyLarge = style(16, 26),
        bodyMedium = style(14, 22),
        bodySmall = style(12, 18),
        labelLarge = style(14, 20, FontWeight.Medium),
        labelMedium = style(12, 16, FontWeight.Medium),
        labelSmall = style(11, 16, FontWeight.Medium),
    )
}

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.AMOLED -> true
}

@Composable
fun AgonAppTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    accent: AccentColor = AccentColor.BRASS,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val dark = isDark(mode)
    val (lightShade, darkShade) = accentShades(accent)
    val scheme = if (!dark) {
        val paper = Color(0xFFF6F2E9)
        lightColorScheme(
            primary = lightShade, onPrimary = Color.White,
            primaryContainer = lerp(lightShade, Color.White, 0.82f), onPrimaryContainer = lerp(lightShade, Color.Black, 0.45f),
            secondary = lightShade, secondaryContainer = lerp(lightShade, Color.White, 0.86f), onSecondaryContainer = lerp(lightShade, Color.Black, 0.5f),
            background = paper, onBackground = Color(0xFF14202E),
            surface = paper, onSurface = Color(0xFF14202E),
            surfaceVariant = Color(0xFFEAE4D6), onSurfaceVariant = Color(0xFF4A5362),
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFFCF6),
            surfaceContainer = Color(0xFFFFFBF3), surfaceContainerHigh = Color(0xFFF1ECE0), surfaceContainerHighest = Color(0xFFEAE4D6),
            outline = Color(0xFF7A7F89), outlineVariant = Color(0xFFD8D1C1),
            error = Color(0xFFB3261E),
        )
    } else {
        val black = mode == ThemeMode.AMOLED
        val bg = if (black) Color.Black else Color(0xFF0A1220)
        darkColorScheme(
            primary = darkShade, onPrimary = lerp(darkShade, Color.Black, 0.75f),
            primaryContainer = lerp(darkShade, Color.Black, 0.65f), onPrimaryContainer = lerp(darkShade, Color.White, 0.6f),
            secondary = darkShade, secondaryContainer = lerp(darkShade, Color.Black, 0.7f), onSecondaryContainer = lerp(darkShade, Color.White, 0.6f),
            background = bg, onBackground = Color(0xFFEAEDF4),
            surface = bg, onSurface = Color(0xFFEAEDF4),
            surfaceVariant = if (black) Color(0xFF17191D) else Color(0xFF1D2A3F), onSurfaceVariant = Color(0xFFB8C1D1),
            surfaceContainerLowest = bg,
            surfaceContainerLow = if (black) Color(0xFF07080A) else Color(0xFF0F1929),
            surfaceContainer = if (black) Color(0xFF0C0D10) else Color(0xFF131F32),
            surfaceContainerHigh = if (black) Color(0xFF131519) else Color(0xFF19263C),
            surfaceContainerHighest = if (black) Color(0xFF1A1C21) else Color(0xFF213049),
            outline = Color(0xFF8A93A5), outlineVariant = if (black) Color(0xFF26292F) else Color(0xFF2A3850),
            error = Color(0xFFFFB4AB),
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    val type = remember(fontScale) { typography(fontScale) }
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
