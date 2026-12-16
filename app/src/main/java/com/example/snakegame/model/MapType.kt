package com.example.snakegame.model

enum class MapType(
    val displayName: String,
    val description: String,
) {
    OPEN(
        displayName = "Otwarta",
        description = "Brak przeszkód, przechodzenie przez krawędzie",
    ),
    BOX(
        displayName = "Pudełko",
        description = "Ściany wzdłuż wszystkich krawędzi planszy",
    ),
    TUNNEL(
        displayName = "Tunel",
        description = "Dwa poziome mury z przejściami po bokach",
    ),
    MILL(
        displayName = "Młyn",
        description = "Centralny krzyż wymagający zwinnych skrętów",
    ),
    RAILS(
        displayName = "Tory",
        description = "Dwie równoległe bariery w środku planszy",
    ),
    APARTMENT(
        displayName = "Mieszkanie",
        description = "Cztery pokoje połączone wąskimi przejściami",
    );

    fun next(): MapType {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    fun previous(): MapType {
        val all = entries
        return all[(ordinal - 1 + all.size) % all.size]
    }

    fun getInitialSnake(): List<Position> = when (this) {
        MILL -> listOf(Position(5, 7), Position(5, 8), Position(5, 9))
        APARTMENT -> listOf(Position(5, 17), Position(5, 18), Position(5, 19))
        OPEN, BOX, TUNNEL, RAILS -> listOf(Position(10, 12), Position(10, 13), Position(10, 14))
    }

    fun getObstacles(cols: Int, rows: Int): List<Position> {
        return when (this) {
            OPEN -> emptyList()
            BOX -> {
                // Ramka w kształcie pudełka (box) wzdłuż krawędzi planszy 20x25
                val list = mutableListOf<Position>()
                for (x in 0 until cols) {
                    list.add(Position(x, 0))
                    list.add(Position(x, rows - 1))
                }
                for (y in 1 until (rows - 1)) {
                    list.add(Position(0, y))
                    list.add(Position(cols - 1, y))
                }
                list
            }
            TUNNEL -> {
                val list = mutableListOf<Position>()
                for (x in 2..17) {
                    list.add(Position(x, 6))
                    list.add(Position(x, 18))
                }
                list
            }
            MILL -> {
                val list = mutableListOf<Position>()
                for (x in 8..11) {
                    for (y in 5..19) {
                        if (y in 10..14 || x == 9 || x == 10) list.add(Position(x, y))
                    }
                }
                for (x in 3..16) {
                    list.add(Position(x, 12))
                }
                list
            }
            RAILS -> {
                val list = mutableListOf<Position>()
                for (x in 3..16) {
                    list.add(Position(x, 8))
                    list.add(Position(x, 16))
                }
                list
            }
            APARTMENT -> {
                val list = mutableListOf<Position>()
                for (x in 0..19) {
                    list.add(Position(x, 12))
                }
                for (y in 0..24) {
                    list.add(Position(10, y))
                }
                list.remove(Position(10, 12))
                list.remove(Position(5, 12))
                list.remove(Position(15, 12))
                list.remove(Position(10, 6))
                list.remove(Position(10, 18))
                list
            }
        }
    }
}
