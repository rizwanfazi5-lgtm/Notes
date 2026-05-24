package com.example.ui.components

import androidx.compose.ui.graphics.Color

data class NoteColorTheme(
    val colorHex: Int,
    val lightColor: Color,
    val darkColor: Color,
    val name: String
)

val NOTE_COLOR_THEMES = listOf(
    NoteColorTheme(0xFFF6F5FA.toInt(), Color(0xFFFFFFFF), Color(0xFF1C1B1F), "Standard"),
    NoteColorTheme(0xFFFADBD8.toInt(), Color(0xFFFFD1D1), Color(0xFF4A2828), "Coral"),
    NoteColorTheme(0xFFFDEBD0.toInt(), Color(0xFFFFECC8), Color(0xFF4A3525), "Peach"),
    NoteColorTheme(0xFFFCF3CF.toInt(), Color(0xFFFEF5C1), Color(0xFF4A4325), "Gold"),
    NoteColorTheme(0xFFD5F5E3.toInt(), Color(0xFFD3FFDF), Color(0xFF243D30), "Mint"),
    NoteColorTheme(0xFFE8F8F5.toInt(), Color(0xFFD9FFFF), Color(0xFF243D3C), "Teal"),
    NoteColorTheme(0xFFD6EAF8.toInt(), Color(0xFFD4F0FF), Color(0xFF253342), "Ocean"),
    NoteColorTheme(0xFFE8E8FF.toInt(), Color(0xFFE6E6FF), Color(0xFF2E2A47), "Indigo"),
    NoteColorTheme(0xFFEBDEF0.toInt(), Color(0xFFF6D9FF), Color(0xFF382542), "Lavender"),
    NoteColorTheme(0xFFFDEDEC.toInt(), Color(0xFFFFD5E0), Color(0xFF4A2535), "Rose")
)

fun getNoteColor(colorHex: Int, isDark: Boolean): Color {
    val theme = NOTE_COLOR_THEMES.find { it.colorHex == colorHex }
    return if (theme != null) {
        if (isDark) theme.darkColor else theme.lightColor
    } else {
        if (isDark) Color(0xFF1E1E2E) else Color(0xFFFFFFFF)
    }
}
