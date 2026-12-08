package com.example.snakegame.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.MainMenuState
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SnakeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("snake_game_prefs", Context.MODE_PRIVATE)

    private fun loadHighScores(): List<Int> {
        val str = prefs.getString("high_scores_list", null)
        if (str.isNullOrBlank()) {
            return listOf(500, 300, 200, 100, 50)
        }
        return str.split(",")
            .mapNotNull { it.toIntOrNull() }
            .sortedDescending()
            .distinct()
            .take(5)
    }

    private val _state = MutableStateFlow(MainMenuState(highScores = loadHighScores()))
    val state: StateFlow<MainMenuState> = _state.asStateFlow()

    private var gameJob: Job? = null

    private fun saveHighScore(score: Int) {
        if (score <= 0) return
        val currentScores = loadHighScores().toMutableList()
        currentScores.add(score)
        val topScores = currentScores
            .sortedDescending()
            .distinct()
            .take(5)
        prefs.edit().putString("high_scores_list", topScores.joinToString(",")).apply()
        _state.update { it.copy(highScores = topScores) }
    }

    fun moveUp() {
        _state.update { currentState ->
            val itemsCount = currentState.currentMenuItems.size
            if (itemsCount == 0) return@update currentState
            val newIndex = if (currentState.selectedIndex > 0) {
                currentState.selectedIndex - 1
            } else {
                itemsCount - 1
            }
            currentState.copy(selectedIndex = newIndex)
        }
    }

    fun moveDown() {
        _state.update { currentState ->
            val itemsCount = currentState.currentMenuItems.size
            if (itemsCount == 0) return@update currentState
            val newIndex = if (currentState.selectedIndex < itemsCount - 1) {
                currentState.selectedIndex + 1
            } else {
                0
            }
            currentState.copy(selectedIndex = newIndex)
        }
    }

    fun onMenuItemSelected(index: Int) {
        _state.update { currentState ->
            if (index in 0 until currentState.currentMenuItems.size) {
                currentState.copy(selectedIndex = index)
            } else {
                currentState
            }
        }
    }

    fun navigateTo(screen: GameScreen) {
        if (screen == GameScreen.GAME) {
            startGame()
        } else {
            gameJob?.cancel()
            _state.update { currentState ->
                currentState.copy(
                    currentScreen = screen,
                    selectedIndex = 0,
                    gameStatus = GameStatus.IDLE
                )
            }
        }
    }

    fun startGame() {
        val cols = 20
        val rows = 25
        val currentState = _state.value
        val mapType = if (currentState.gameMode == GameMode.NORMAL) {
            MapType.OPEN
        } else {
            when (currentState.campaignLevel) {
                1 -> MapType.OPEN
                2 -> MapType.BOX
                else -> MapType.RAILS
            }
        }

        val obstacles = getObstacles(mapType, cols, rows)
        val initialSnake = listOf(Position(10, 12), Position(10, 13), Position(10, 14))
        val initialFood = spawnFood(initialSnake, cols, rows, obstacles)

        _state.update {
            it.copy(
                currentScreen = GameScreen.GAME,
                cols = cols,
                rows = rows,
                mapType = mapType,
                snake = initialSnake,
                food = initialFood,
                direction = Direction.UP,
                nextDirection = Direction.UP,
                gameStatus = GameStatus.WAITING,
                score = 0
            )
        }
        startGameLoop()
    }

    private fun startGameLoop() {
        gameJob?.cancel()
        gameJob = viewModelScope.launch {
            while (true) {
                delay(150L)
                val currentState = _state.value
                if (currentState.gameStatus == GameStatus.RUNNING && currentState.currentScreen == GameScreen.GAME) {
                    tick()
                }
            }
        }
    }

    fun togglePause() {
        _state.update { state ->
            if (state.currentScreen == GameScreen.GAME) {
                when (state.gameStatus) {
                    GameStatus.RUNNING, GameStatus.WAITING -> state.copy(gameStatus = GameStatus.PAUSED, selectedIndex = 0)
                    GameStatus.PAUSED -> state.copy(gameStatus = GameStatus.RUNNING)
                    else -> state
                }
            } else {
                state
            }
        }
    }

    fun changeDirection(newDir: Direction) {
        _state.update { state ->
            if (state.gameStatus == GameStatus.PAUSED) return@update state

            val newStatus = if (state.gameStatus == GameStatus.WAITING) GameStatus.RUNNING else state.gameStatus

            val currentDir = state.direction
            val isValid = when (newDir) {
                Direction.UP -> currentDir != Direction.DOWN
                Direction.DOWN -> currentDir != Direction.UP
                Direction.LEFT -> currentDir != Direction.RIGHT
                Direction.RIGHT -> currentDir != Direction.LEFT
            }
            if (isValid) {
                state.copy(nextDirection = newDir, gameStatus = newStatus)
            } else {
                state.copy(gameStatus = newStatus)
            }
        }
    }

    private fun tick() {
        _state.update { state ->
            if (state.gameStatus != GameStatus.RUNNING) return@update state

            val dir = state.nextDirection
            val head = state.snake.first()
            val rawHead = when (dir) {
                Direction.UP -> Position(head.x, head.y - 1)
                Direction.DOWN -> Position(head.x, head.y + 1)
                Direction.LEFT -> Position(head.x - 1, head.y)
                Direction.RIGHT -> Position(head.x + 1, head.y)
            }

            val obstacles = getObstacles(state.mapType, state.cols, state.rows)

            val newHead = Position(
                x = (rawHead.x + state.cols) % state.cols,
                y = (rawHead.y + state.rows) % state.rows
            )

            if (obstacles.contains(newHead)) {
                saveHighScore(state.score)
                return@update state.copy(gameStatus = GameStatus.GAME_OVER)
            }

            if (state.snake.contains(newHead)) {
                saveHighScore(state.score)
                return@update state.copy(gameStatus = GameStatus.GAME_OVER)
            }

            val ateFood = newHead == state.food
            val newSnake = mutableListOf(newHead).apply {
                addAll(state.snake)
                if (!ateFood) {
                    removeAt(size - 1)
                }
            }

            val newFood = if (ateFood) spawnFood(newSnake, state.cols, state.rows, obstacles) else state.food
            val newScore = if (ateFood) state.score + 10 else state.score

            state.copy(
                snake = newSnake,
                food = newFood,
                direction = dir,
                score = newScore
            )
        }
    }

    private fun getObstacles(mapType: MapType, cols: Int, rows: Int): List<Position> {
        return when (mapType) {
            MapType.OPEN -> emptyList()
            MapType.BOX -> {
                val list = mutableListOf<Position>()
                for (x in 6..13) {
                    list.add(Position(x, 8))
                    list.add(Position(x, 16))
                }
                for (y in 9..15) {
                    list.add(Position(6, y))
                    list.add(Position(13, y))
                }
                list
            }
            MapType.RAILS -> {
                val list = mutableListOf<Position>()
                for (x in 3..16) {
                    list.add(Position(x, 8))
                    list.add(Position(x, 16))
                }
                list
            }
        }
    }

    private fun spawnFood(snake: List<Position>, cols: Int, rows: Int, obstacles: List<Position>): Position {
        var pos: Position
        do {
            pos = Position((0 until cols).random(), (0 until rows).random())
        } while (snake.contains(pos) || obstacles.contains(pos))
        return pos
    }

    fun handleSelection() {
        val currentState = _state.value
        when (currentState.currentScreen) {
            GameScreen.MAIN_MENU -> {
                when (currentState.selectedIndex) {
                    0 -> navigateTo(GameScreen.NEW_GAME_MENU)
                    1 -> navigateTo(GameScreen.HIGH_SCORES)
                    2 -> navigateTo(GameScreen.SETTINGS)
                    3 -> navigateTo(GameScreen.HELP)
                    4 -> {
                        // Exit
                    }
                }
            }
            GameScreen.NEW_GAME_MENU -> {
                when (currentState.selectedIndex) {
                    0 -> {
                        _state.update { it.copy(gameMode = GameMode.NORMAL) }
                        startGame()
                    }
                    1 -> {
                        _state.update { it.copy(gameMode = GameMode.CAMPAIGN) }
                        startGame()
                    }
                    2 -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            GameScreen.SETTINGS -> {
                when (currentState.selectedIndex) {
                    0 -> {}
                    1 -> {}
                    2 -> {
                        _state.update { it.copy(showKeypad = !it.showKeypad) }
                    }
                    3 -> {
                        _state.update { it.copy(showDpad = !it.showDpad) }
                    }
                    4 -> {
                        _state.update { it.copy(appTheme = it.appTheme.next()) }
                    }
                    5 -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            GameScreen.HIGH_SCORES, GameScreen.HELP -> {
                navigateTo(GameScreen.MAIN_MENU)
            }
            GameScreen.GAME -> {
                if (currentState.gameStatus == GameStatus.PAUSED) {
                    when (currentState.selectedIndex) {
                        0 -> _state.update { it.copy(gameStatus = GameStatus.RUNNING) }
                        1 -> startGame()
                        2 -> navigateTo(GameScreen.SETTINGS)
                        3 -> navigateTo(GameScreen.MAIN_MENU)
                    }
                } else if (currentState.gameStatus == GameStatus.GAME_OVER) {
                    startGame()
                }
            }
        }
    }

    fun onActionClicked(actionName: String) {
        when (actionName) {
            "Choose", "Enter" -> {
                val state = _state.value
                if (state.currentScreen == GameScreen.GAME && state.gameStatus == GameStatus.RUNNING) {
                    togglePause()
                } else {
                    handleSelection()
                }
            }
            "Back" -> {
                val currentState = _state.value
                if (currentState.currentScreen == GameScreen.GAME) {
                    if (currentState.gameStatus == GameStatus.PAUSED) {
                        _state.update { it.copy(gameStatus = GameStatus.RUNNING) }
                    } else {
                        togglePause()
                    }
                } else if (currentState.currentScreen != GameScreen.MAIN_MENU) {
                    navigateTo(GameScreen.MAIN_MENU)
                }
            }
            "Up", "2" -> changeDirection(Direction.UP)
            "Down", "8" -> changeDirection(Direction.DOWN)
            "Left", "4" -> changeDirection(Direction.LEFT)
            "Right", "6" -> changeDirection(Direction.RIGHT)
        }
    }
}
