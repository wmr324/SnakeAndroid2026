package com.example.snakegame.model

import androidx.compose.ui.graphics.Color
import com.example.snakegame.ui.components.FigmaSnakePurple

enum class SnakeSkin(val displayName: String) {
    PURPLE("Fioletowy"),
    GREEN("Klasyczny Zielony"),
    NEON("Neonowy"),
    GOLD("Złoty");

    fun next(): SnakeSkin {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    fun getBodyColor(isNokia: Boolean): Color {
        if (isNokia) return Color(0xFF1F2E1F)
        return when (this) {
            PURPLE -> FigmaSnakePurple
            GREEN -> Color(0xFF4CAF50)
            NEON -> Color(0xFF00E676)
            GOLD -> Color(0xFFFFD700)
        }
    }
}
