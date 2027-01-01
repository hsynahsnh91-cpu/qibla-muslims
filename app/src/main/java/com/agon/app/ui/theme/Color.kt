package com.agon.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.agon.app.data.AccentColor

/** Light-theme and dark-theme shade for each accent. */
fun accentShades(accent: AccentColor): Pair<Color, Color> = when (accent) {
    AccentColor.BRASS -> Color(0xFF80590F) to Color(0xFFE6BE6A)
    AccentColor.EMERALD -> Color(0xFF0B6B4B) to Color(0xFF6FD8AE)
    AccentColor.TURQUOISE -> Color(0xFF00687A) to Color(0xFF66D3E6)
    AccentColor.LAPIS -> Color(0xFF2F52A8) to Color(0xFFA9C0FF)
    AccentColor.ROSE -> Color(0xFF9C3459) to Color(0xFFFFB0C6)
    AccentColor.AMETHYST -> Color(0xFF66489C) to Color(0xFFD3BBFF)
}
