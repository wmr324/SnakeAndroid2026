package com.example.snakegame.model

enum class AppTheme {
    DARK,
    LIGHT,
    NOKIA;

    fun next(): AppTheme {
        return when (this) {
            DARK -> LIGHT
            LIGHT -> NOKIA
            NOKIA -> DARK
        }
    }

    val displayName: String
        get() = when (this) {
            DARK -> "Ciemny (Material You)"
            LIGHT -> "Jasny (Material You)"
            NOKIA -> "Nokia 3310 (2-kolorowy)"
        }
}
