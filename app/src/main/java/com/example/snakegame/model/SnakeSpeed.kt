package com.example.snakegame.model

enum class SnakeSpeed(val delayMs: Long, val multiplier: Int, val displayName: String) {
    SLOW(200L, 1, "Wolny"),
    NORMAL(150L, 2, "Normalny"),
    FAST(100L, 3, "Szybki"),
    TURBO(70L, 4, "Turbo");

    fun next(): SnakeSpeed {
        return when (this) {
            SLOW -> NORMAL
            NORMAL -> FAST
            FAST -> TURBO
            TURBO -> SLOW
        }
    }
}
