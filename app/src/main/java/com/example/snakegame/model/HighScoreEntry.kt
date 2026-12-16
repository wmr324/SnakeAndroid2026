package com.example.snakegame.model

data class HighScoreEntry(
    val name: String,
    val score: Int,
    val mode: String = "Normalny",
    val speed: String = "Normal"
)
