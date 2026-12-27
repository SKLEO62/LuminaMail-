package com.skleo.luminamail.data

import androidx.compose.ui.graphics.Color

data class ThemePreset(
    val id: String,
    val title: String,
    val background: Color,
    val surface: Color,
    val accent: Color,
    val onBackground: Color
)

object LuminaThemes {
    val all = listOf(
        ThemePreset("aurora", "Aurora", Color(0xFFF7F6FC), Color.White, Color(0xFF8978D8), Color(0xFF25243A)),
        ThemePreset("midnight", "Midnight", Color(0xFF171725), Color(0xFF242337), Color(0xFFB7A8FF), Color(0xFFF3F0FF)),
        ThemePreset("pearl", "Pearl", Color(0xFFFAFAFC), Color.White, Color(0xFF7186B8), Color(0xFF242A36)),
        ThemePreset("ocean", "Ocean", Color(0xFFEDF5FA), Color.White, Color(0xFF318DAA), Color(0xFF193342)),
        ThemePreset("sakura", "Sakura", Color(0xFFFFF5F8), Color.White, Color(0xFFD77CA4), Color(0xFF422B39)),
        ThemePreset("emerald", "Emerald", Color(0xFF101D1A), Color(0xFF1D302A), Color(0xFF66C5A0), Color(0xFFE6F5EE))
    )
}
