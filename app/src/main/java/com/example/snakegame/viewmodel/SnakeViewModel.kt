package com.example.snakegame.viewmodel

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.HighScoreEntry
import com.example.snakegame.model.MainMenuState
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.model.SnakeSkin
import com.example.snakegame.model.SnakeSpeed
import com.example.snakegame.model.defaultHighScores
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SnakeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("snake_game_prefs", Context.MODE_PRIVATE)

    private inline fun <reified T : Enum<T>> loadEnumPref(key: String, default: T): T {
        val raw = prefs.getString(key, null) ?: return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }

    private val soundInit = prefs.getBoolean("sound_enabled", true)
    private val vibInit = prefs.getBoolean("vibration_enabled", true)
    private val showKeypadInit = prefs.getBoolean("show_keypad", true)
    private val showDpadInit = prefs.getBoolean("show_dpad", true)
    private val speedInit = loadEnumPref("snake_speed", SnakeSpeed.NORMAL)
    private val themeInit = loadEnumPref("app_theme", AppTheme.DARK)
    private val skinInit = loadEnumPref("snake_skin", SnakeSkin.PURPLE)
    private val campaignCompletedInit = prefs.getBoolean("campaign_completed", false)
    private val normalMapInit = loadEnumPref("selected_normal_map", MapType.OPEN)

    private val maxLenInit = prefs.getInt("stat_max_snake_length", 3)
    private val foodEatenInit = prefs.getInt("stat_total_food_eaten", 0)
    private val bonusColInit = prefs.getInt("stat_total_bonus_collected", 0)
    private val campCompInit = prefs.getInt("stat_campaigns_completed", 0)

    private val vibrator = application.getSystemService(Vibrator::class.java)
    private val toneGen = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    } catch (_: Exception) {
        null
    }

    fun playSound(tone: Int = ToneGenerator.TONE_PROP_BEEP) {
        if (_state.value.soundEnabled) {
            try {
                toneGen?.startTone(tone, 80)
            } catch (_: Exception) {}
        }
    }

    fun vibrate(duration: Long = 40L) {
        if (_state.value.vibrationEnabled) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(duration)
                }
            } catch (_: Exception) {}
        }
    }

    private fun loadHighScores(): List<HighScoreEntry> {
        val jsonStr = prefs.getString("high_scores_entries", null)
        if (!jsonStr.isNullOrBlank()) {
            try {
                val arr = JSONArray(jsonStr)
                val entries = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.optString("name", "Gracz").ifBlank { "Gracz" }
                        val score = obj.optInt("score", 0)
                        val mode = obj.optString("mode", "Normalny")
                        val speed = obj.optString("speed", "Normal")
                        if (score > 0) add(HighScoreEntry(name, score, mode, speed))
                    }
                }
                if (entries.isNotEmpty()) {
                    return entries.sortedByDescending { it.score }.take(5)
                }
            } catch (_: Exception) {}
        }

        val legacyStr = prefs.getString("high_scores_list", null)
        if (!legacyStr.isNullOrBlank()) {
            val migrated = legacyStr.split(",")
                .mapNotNull { it.toIntOrNull() }
                .sortedDescending()
                .distinct()
                .take(5)
                .map { HighScoreEntry("Gracz", it, "Normalny", "Normal") }
            if (migrated.isNotEmpty()) return migrated
        }

        return defaultHighScores()
    }

    private val _state = MutableStateFlow(
        MainMenuState(
            highScores = loadHighScores(),
            lastPlayerName = prefs.getString("last_player_name", "") ?: "",
            soundEnabled = soundInit,
            vibrationEnabled = vibInit,
            showKeypad = showKeypadInit,
            showDpad = showDpadInit,
            snakeSpeed = speedInit,
            appTheme = themeInit,
            snakeSkin = skinInit,
            campaignCompleted = campaignCompletedInit,
            maxSnakeLength = maxLenInit,
            totalFoodEaten = foodEatenInit,
            totalBonusCollected = bonusColInit,
            campaignsCompleted = campCompInit,
            selectedNormalMap = normalMapInit,
        )
    )
    val state: StateFlow<MainMenuState> = _state.asStateFlow()

    private var gameJob: Job? = null

    init {
        loadSavedGameExistence()
    }

    private fun loadSavedGameExistence() {
        val exists = prefs.getBoolean("has_saved_game", false)
        _state.update { it.copy(hasSavedGame = exists) }
    }

    private fun saveGame() {
        val state = _state.value
        if (state.gameStatus == GameStatus.GAME_OVER || state.gameStatus == GameStatus.CAMPAIGN_COMPLETE || state.gameStatus == GameStatus.IDLE) {
            clearSavedGame()
            return
        }
        val snakeJson = JSONArray().apply {
            state.snake.forEach { put(JSONObject().put("x", it.x).put("y", it.y)) }
        }.toString()
        prefs.edit()
            .putBoolean("has_saved_game", true)
            .putInt("saved_score", state.score)
            .putInt("saved_campaign_level", state.campaignLevel)
            .putString("saved_game_mode", state.gameMode.name)
            .putString("saved_map_type", state.mapType.name)
            .putString("saved_snake", snakeJson)
            .putInt("saved_food_x", state.food.x)
            .putInt("saved_food_y", state.food.y)
            .putString("saved_direction", state.direction.name)
            .putInt("saved_food_eaten", state.foodEatenCount)
            .apply()
        _state.update { it.copy(hasSavedGame = true) }
    }

    private fun loadSavedGame() {
        if (!prefs.getBoolean("has_saved_game", false)) return
        try {
            val score = prefs.getInt("saved_score", 0)
            val level = prefs.getInt("saved_campaign_level", 1)
            val gameModeStr = prefs.getString("saved_game_mode", GameMode.NORMAL.name) ?: GameMode.NORMAL.name
            val mapTypeStr = prefs.getString("saved_map_type", MapType.OPEN.name) ?: MapType.OPEN.name
            val gameMode = runCatching { GameMode.valueOf(gameModeStr) }.getOrDefault(GameMode.NORMAL)
            val mapType = runCatching { MapType.valueOf(mapTypeStr) }.getOrDefault(MapType.OPEN)
            val snakeJson = prefs.getString("saved_snake", null)
            val snake = if (snakeJson != null) {
                val arr = JSONArray(snakeJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(Position(obj.getInt("x"), obj.getInt("y")))
                    }
                }
            } else {
                mapType.getInitialSnake()
            }
            val foodX = prefs.getInt("saved_food_x", 10)
            val foodY = prefs.getInt("saved_food_y", 5)
            val food = Position(foodX, foodY)
            val dirStr = prefs.getString("saved_direction", Direction.UP.name) ?: Direction.UP.name
            val direction = runCatching { Direction.valueOf(dirStr) }.getOrDefault(Direction.UP)
            val foodEaten = prefs.getInt("saved_food_eaten", 0)

            _state.update {
                it.copy(
                    currentScreen = GameScreen.GAME,
                    gameMode = gameMode,
                    campaignLevel = level,
                    mapType = mapType,
                    snake = snake,
                    food = food,
                    score = score,
                    foodEatenCount = foodEaten,
                    direction = direction,
                    nextDirection = direction,
                    directionQueue = emptyList(),
                    gameStatus = GameStatus.PAUSED,
                    hasSavedGame = true
                )
            }
            startGameLoop()
        } catch (_: Exception) {
            clearSavedGame()
        }
    }

    private fun clearSavedGame() {
        prefs.edit()
            .remove("has_saved_game")
            .remove("saved_score")
            .remove("saved_campaign_level")
            .remove("saved_game_mode")
            .remove("saved_map_type")
            .remove("saved_snake")
            .remove("saved_food_x")
            .remove("saved_food_y")
            .remove("saved_direction")
            .remove("saved_food_eaten")
            .apply()
        _state.update { it.copy(hasSavedGame = false) }
    }

    fun clearHighScoresAndStats() {
        playSound()
        vibrate()
        prefs.edit()
            .remove("high_scores_entries")
            .remove("high_scores_list")
            .remove("stat_max_snake_length")
            .remove("stat_total_food_eaten")
            .remove("stat_total_bonus_collected")
            .remove("stat_campaigns_completed")
            .apply()

        _state.update {
            it.copy(
                highScores = defaultHighScores(),
                maxSnakeLength = 3,
                totalFoodEaten = 0,
                totalBonusCollected = 0,
                campaignsCompleted = 0
            )
        }
    }

    fun setShowExitConfirmation(show: Boolean) {
        _state.update { it.copy(showExitConfirmation = show) }
    }

    fun setShowClearLeaderboardConfirmation(show: Boolean) {
        _state.update { it.copy(showClearLeaderboardConfirmation = show) }
    }

    fun confirmClearLeaderboard() {
        clearHighScoresAndStats()
        _state.update { it.copy(showClearLeaderboardConfirmation = false) }
    }

    fun submitHighScore(playerName: String) {
        val currentState = _state.value
        val score = currentState.pendingHighScore ?: return
        if (score <= 0) {
            dismissPendingHighScore()
            return
        }
        val cleanName = playerName.trim().ifEmpty { "Gracz" }.take(16)
        val modeStr = if (currentState.gameMode == GameMode.NORMAL) "Normalny" else "Kampania"
        val speedStr = currentState.snakeSpeed.displayName
        val newEntry = HighScoreEntry(cleanName, score, modeStr, speedStr)

        val updated = (loadHighScores() + newEntry)
            .sortedByDescending { it.score }
            .take(5)

        val arr = JSONArray().apply {
            updated.forEach { entry ->
                put(
                    JSONObject().apply {
                        put("name", entry.name)
                        put("score", entry.score)
                        put("mode", entry.mode)
                        put("speed", entry.speed)
                    }
                )
            }
        }
        prefs.edit()
            .putString("high_scores_entries", arr.toString())
            .putString("last_player_name", cleanName)
            .apply()

        _state.update {
            it.copy(
                highScores = updated,
                pendingHighScore = null,
                isNewBestRecord = false,
                lastPlayerName = cleanName,
            )
        }
    }

    fun dismissPendingHighScore() {
        _state.update {
            it.copy(
                pendingHighScore = null,
                isNewBestRecord = false,
            )
        }
    }

    fun moveUp() {
        playSound()
        vibrate()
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
        playSound()
        vibrate()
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
        playSound()
        vibrate()
        _state.update { currentState ->
            if (index in 0 until currentState.currentMenuItems.size) {
                currentState.copy(selectedIndex = index)
            } else {
                currentState
            }
        }
    }

    fun navigateTo(screen: GameScreen) {
        playSound()
        vibrate()
        val currentState = _state.value
        if (currentState.currentScreen == GameScreen.GAME && (currentState.gameStatus == GameStatus.RUNNING || currentState.gameStatus == GameStatus.PAUSED || currentState.gameStatus == GameStatus.WAITING)) {
            saveGame()
        }

        if (screen == GameScreen.GAME) {
            startGame()
        } else {
            gameJob?.cancel()
            _state.update { st ->
                st.copy(
                    currentScreen = screen,
                    selectedIndex = 0,
                    gameStatus = GameStatus.IDLE,
                    pendingHighScore = null,
                    isNewBestRecord = false,
                )
            }
        }
    }

    fun startGame(resetLevel: Boolean = true) {
        playSound(ToneGenerator.TONE_PROP_ACK)
        vibrate(60L)
        clearSavedGame()
        val cols = 20
        val rows = 25
        val currentState = _state.value
        val level = if (resetLevel) 1 else currentState.campaignLevel

        val mapType = if (currentState.gameMode == GameMode.NORMAL) {
            currentState.selectedNormalMap
        } else {
            when (level) {
                1 -> MapType.BOX
                2 -> MapType.TUNNEL
                3 -> MapType.MILL
                4 -> MapType.RAILS
                else -> MapType.APARTMENT
            }
        }

        val obstacles = mapType.getObstacles(cols, rows)
        val initialSnake = mapType.getInitialSnake()
        val initialFood = spawnFood(initialSnake, cols, rows, obstacles)

        _state.update {
            it.copy(
                currentScreen = GameScreen.GAME,
                cols = cols,
                rows = rows,
                mapType = mapType,
                campaignLevel = level,
                snake = initialSnake,
                food = initialFood,
                bonusFood = null,
                bonusTimer = 0,
                levelExit = null,
                foodEatenCount = 0,
                direction = Direction.UP,
                nextDirection = Direction.UP,
                directionQueue = emptyList(),
                gameStatus = GameStatus.WAITING,
                score = if (resetLevel) 0 else it.score,
                pendingHighScore = null,
                isNewBestRecord = false,
            )
        }
        startGameLoop()
    }

    private fun startGameLoop() {
        gameJob?.cancel()
        gameJob = viewModelScope.launch {
            while (true) {
                val delayMs = _state.value.snakeSpeed.delayMs
                delay(delayMs)
                val currentState = _state.value
                if (currentState.gameStatus == GameStatus.RUNNING && currentState.currentScreen == GameScreen.GAME) {
                    tick()
                }
            }
        }
    }

    fun togglePause() {
        playSound()
        vibrate()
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
        if (_state.value.gameStatus == GameStatus.PAUSED) {
            saveGame()
        }
    }

    fun changeDirection(newDir: Direction) {
        _state.update { state ->
            if (state.gameStatus == GameStatus.PAUSED) return@update state

            val newStatus = if (state.gameStatus == GameStatus.WAITING) GameStatus.RUNNING else state.gameStatus

            val currentTarget = state.directionQueue.lastOrNull() ?: state.nextDirection

            val isValid = when (newDir) {
                Direction.UP -> currentTarget != Direction.DOWN
                Direction.DOWN -> currentTarget != Direction.UP
                Direction.LEFT -> currentTarget != Direction.RIGHT
                Direction.RIGHT -> currentTarget != Direction.LEFT
            }

            val notOppositeToCurrent = when (newDir) {
                Direction.UP -> state.direction != Direction.DOWN
                Direction.DOWN -> state.direction != Direction.UP
                Direction.LEFT -> state.direction != Direction.RIGHT
                Direction.RIGHT -> state.direction != Direction.LEFT
            }

            if (isValid && notOppositeToCurrent) {
                val currentQueue = state.directionQueue
                if (currentQueue.size < 2 && currentQueue.lastOrNull() != newDir && state.nextDirection != newDir) {
                    val newQueue = currentQueue + newDir
                    state.copy(
                        directionQueue = newQueue,
                        nextDirection = newQueue.first(),
                        gameStatus = newStatus
                    )
                } else {
                    state.copy(gameStatus = newStatus)
                }
            } else {
                state.copy(gameStatus = newStatus)
            }
        }
    }

    private fun tick() {
        _state.update { state ->
            if (state.gameStatus != GameStatus.RUNNING) return@update state

            val dir: Direction
            val newQueue: List<Direction>
            if (state.directionQueue.isNotEmpty()) {
                dir = state.directionQueue.first()
                newQueue = state.directionQueue.drop(1)
            } else {
                dir = state.nextDirection
                newQueue = emptyList()
            }
            val nextDir = newQueue.firstOrNull() ?: dir

            val head = state.snake.first()
            val rawHead = when (dir) {
                Direction.UP -> Position(head.x, head.y - 1)
                Direction.DOWN -> Position(head.x, head.y + 1)
                Direction.LEFT -> Position(head.x - 1, head.y)
                Direction.RIGHT -> Position(head.x + 1, head.y)
            }

            val obstacles = state.mapType.getObstacles(state.cols, state.rows)

            val newHead = Position(
                x = (rawHead.x + state.cols) % state.cols,
                y = (rawHead.y + state.rows) % state.rows
            )

            // Kolizje z przeszkodami lub sobą
            if (obstacles.contains(newHead) || state.snake.contains(newHead)) {
                playSound(ToneGenerator.TONE_CDMA_ABBR_ALERT)
                vibrate(150L)
                clearSavedGame()
                val currentTop = state.highScores
                val qualifiesForTop = state.score > 0 && (currentTop.size < 5 || state.score > currentTop.last().score)
                val isBestRecord = state.score > (currentTop.firstOrNull()?.score ?: 0)
                return@update state.copy(
                    gameStatus = GameStatus.GAME_OVER,
                    pendingHighScore = if (qualifiesForTop) state.score else null,
                    isNewBestRecord = qualifiesForTop && isBestRecord,
                )
            }

            // Sprawdzenie wejścia w portal wyjścia z poziomu (tylko w trybie kampanii, po 20 punktach)
            if (state.gameMode == GameMode.CAMPAIGN && state.levelExit != null && newHead == state.levelExit) {
                playSound(ToneGenerator.TONE_PROP_ACK)
                vibrate(100L)
                if (state.campaignLevel >= 5) {
                    clearSavedGame()
                    prefs.edit().putBoolean("campaign_completed", true).apply()
                    val finalScore = state.score + 500
                    val currentTop = state.highScores
                    val qualifiesForTop = finalScore > 0 && (currentTop.size < 5 || finalScore > currentTop.last().score)
                    val isBestRecord = finalScore > (currentTop.firstOrNull()?.score ?: 0)

                    val newMaxLen = maxOf(state.maxSnakeLength, state.snake.size)
                    val newCampStat = state.campaignsCompleted + 1
                    prefs.edit()
                        .putInt("stat_max_snake_length", newMaxLen)
                        .putInt("stat_campaigns_completed", newCampStat)
                        .apply()

                    return@update state.copy(
                        gameStatus = GameStatus.CAMPAIGN_COMPLETE,
                        campaignCompleted = true,
                        score = finalScore,
                        pendingHighScore = if (qualifiesForTop) finalScore else null,
                        isNewBestRecord = qualifiesForTop && isBestRecord,
                        levelExit = null,
                        bonusFood = null,
                        bonusTimer = 0,
                        maxSnakeLength = newMaxLen,
                        campaignsCompleted = newCampStat
                    )
                } else {
                    val nextLevel = state.campaignLevel + 1
                    val nextMap = when (nextLevel) {
                        1 -> MapType.BOX
                        2 -> MapType.TUNNEL
                        3 -> MapType.MILL
                        4 -> MapType.RAILS
                        else -> MapType.APARTMENT
                    }
                    val newObs = nextMap.getObstacles(state.cols, state.rows)
                    val newSnake = nextMap.getInitialSnake()
                    val newFood = spawnFood(newSnake, state.cols, state.rows, newObs)
                    return@update state.copy(
                        campaignLevel = nextLevel,
                        mapType = nextMap,
                        snake = newSnake,
                        food = newFood,
                        bonusFood = null,
                        bonusTimer = 0,
                        levelExit = null,
                        foodEatenCount = 0,
                        direction = Direction.UP,
                        nextDirection = Direction.UP,
                        directionQueue = emptyList(),
                        gameStatus = GameStatus.WAITING
                    )
                }
            }

            // Obsługa timera bonusu
            var currentBonus = state.bonusFood
            var currentTimer = state.bonusTimer
            if (currentBonus != null) {
                currentTimer--
                if (currentTimer <= 0) {
                    currentBonus = null
                }
            }

            val ateFood = newHead == state.food
            val ateBonus = currentBonus != null &&
                newHead.x in currentBonus.x..(currentBonus.x + 1) &&
                newHead.y in currentBonus.y..(currentBonus.y + 1)

            var newFood = state.food
            var newBonus = currentBonus
            var newTimer = currentTimer
            var newExit = state.levelExit
            var eatenCount = state.foodEatenCount
            var newScore = state.score

            val occupiedForSpawns = buildList {
                add(newHead)
                addAll(state.snake)
                addAll(obstacles)
            }

            if (ateFood) {
                playSound(ToneGenerator.TONE_PROP_ACK)
                vibrate(50L)
                eatenCount++
                newScore += 10 * state.snakeSpeed.multiplier

                // Spawn small food
                val foodExclude = bonusCells(newBonus) + listOfNotNull(newExit)
                newFood = spawnFood(occupiedForSpawns, state.cols, state.rows, emptyList(), foodExclude)

                // Co 5 zjedzonych punktów pojawia się duży bonus 2x2
                if (eatenCount > 0 && eatenCount % 5 == 0 && newBonus == null) {
                    val bonusExclude = listOfNotNull(newFood, newExit)
                    newBonus = spawnBonus2x2(occupiedForSpawns, state.cols, state.rows, bonusExclude)
                    if (newBonus != null) {
                        newTimer = 50 // ticki zanim zniknie
                    }
                }

                // Po 20 zjedzonych punktach pojawia się kwadracik przejścia na kolejny poziom (tylko w kampanii)
                if (state.gameMode == GameMode.CAMPAIGN && eatenCount >= 20 && newExit == null) {
                    val exitExclude = listOf(newFood) + bonusCells(newBonus)
                    newExit = spawnFood(occupiedForSpawns, state.cols, state.rows, emptyList(), exitExclude)
                }
            }

            if (ateBonus) {
                playSound(ToneGenerator.TONE_PROP_ACK)
                vibrate(80L)
                val bonusPoints = currentTimer * 5 * state.snakeSpeed.multiplier
                newScore += if (bonusPoints > 20) bonusPoints else 50
                newBonus = null
                newTimer = 0
            }

            val newSnake = mutableListOf(newHead).apply {
                addAll(state.snake)
                if (!ateFood && !ateBonus) {
                    removeAt(size - 1)
                }
            }

            val newMaxLen = maxOf(state.maxSnakeLength, newSnake.size)
            val newFoodStat = state.totalFoodEaten + if (ateFood) 1 else 0
            val newBonusStat = state.totalBonusCollected + if (ateBonus) 1 else 0
            val newCampStat = state.campaignsCompleted

            prefs.edit()
                .putInt("stat_max_snake_length", newMaxLen)
                .putInt("stat_total_food_eaten", newFoodStat)
                .putInt("stat_total_bonus_collected", newBonusStat)
                .apply()

            state.copy(
                snake = newSnake,
                food = newFood,
                bonusFood = newBonus,
                bonusTimer = newTimer,
                levelExit = newExit,
                foodEatenCount = eatenCount,
                direction = dir,
                nextDirection = nextDir,
                directionQueue = newQueue,
                score = newScore,
                maxSnakeLength = newMaxLen,
                totalFoodEaten = newFoodStat,
                totalBonusCollected = newBonusStat,
                campaignsCompleted = newCampStat
            )
        }
    }

    private fun bonusCells(bonus: Position?): List<Position> {
        if (bonus == null) return emptyList()
        return listOf(
            Position(bonus.x, bonus.y),
            Position(bonus.x + 1, bonus.y),
            Position(bonus.x, bonus.y + 1),
            Position(bonus.x + 1, bonus.y + 1),
        )
    }

    private fun spawnFood(
        snake: List<Position>,
        cols: Int,
        rows: Int,
        obstacles: List<Position>,
        extraExclude: List<Position> = emptyList(),
    ): Position {
        val blocked = (snake + obstacles + extraExclude).toHashSet()
        val candidates = buildList {
            for (x in 0 until cols) {
                for (y in 0 until rows) {
                    val pos = Position(x, y)
                    if (pos !in blocked) add(pos)
                }
            }
        }
        return candidates.randomOrNull() ?: Position(0, 0)
    }

    private fun spawnBonus2x2(
        occupied: List<Position>,
        cols: Int,
        rows: Int,
        extraExclude: List<Position> = emptyList(),
    ): Position? {
        val blocked = (occupied + extraExclude).toHashSet()
        val candidates = buildList {
            for (x in 0 until (cols - 1)) {
                for (y in 0 until (rows - 1)) {
                    val fits = Position(x, y) !in blocked &&
                        Position(x + 1, y) !in blocked &&
                        Position(x, y + 1) !in blocked &&
                        Position(x + 1, y + 1) !in blocked
                    if (fits) add(Position(x, y))
                }
            }
        }
        return candidates.randomOrNull()
    }

    fun selectNormalMap(mapType: MapType) {
        playSound()
        vibrate()
        prefs.edit().putString("selected_normal_map", mapType.name).apply()
        _state.update { it.copy(selectedNormalMap = mapType) }
    }

    fun nextNormalMap() {
        selectNormalMap(_state.value.selectedNormalMap.next())
    }

    fun previousNormalMap() {
        selectNormalMap(_state.value.selectedNormalMap.previous())
    }

    fun handleSelection() {
        playSound(ToneGenerator.TONE_PROP_BEEP)
        vibrate(50L)
        val currentState = _state.value
        when (currentState.currentScreen) {
            GameScreen.MAIN_MENU -> {
                val items = currentState.currentMenuItems
                val selectedText = items.getOrNull(currentState.selectedIndex) ?: ""
                when (selectedText) {
                    "Kontynuuj" -> loadSavedGame()
                    "Nowa gra" -> navigateTo(GameScreen.NEW_GAME_MENU)
                    "Najlepsze wyniki" -> navigateTo(GameScreen.HIGH_SCORES)
                    "Ustawienia" -> navigateTo(GameScreen.SETTINGS)
                    "Pomoc" -> navigateTo(GameScreen.HELP)
                    "Wyjdź" -> {
                        _state.update { it.copy(showExitConfirmation = true) }
                    }
                }
            }
            GameScreen.NEW_GAME_MENU -> {
                val items = currentState.currentMenuItems
                val selectedText = items.getOrNull(currentState.selectedIndex) ?: ""
                when {
                    selectedText.contains("Normalny") -> navigateTo(GameScreen.NORMAL_MAP_SELECT)
                    selectedText.contains("Kampania") -> {
                        _state.update { it.copy(gameMode = GameMode.CAMPAIGN) }
                        startGame(resetLevel = true)
                    }
                    else -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            GameScreen.NORMAL_MAP_SELECT -> {
                when (currentState.selectedIndex) {
                    0 -> nextNormalMap()
                    1 -> {
                        _state.update { it.copy(gameMode = GameMode.NORMAL) }
                        startGame(resetLevel = true)
                    }
                    2 -> navigateTo(GameScreen.NEW_GAME_MENU)
                }
            }
            GameScreen.HIGH_SCORES -> {
                val items = currentState.currentMenuItems
                val selectedText = items.getOrNull(currentState.selectedIndex) ?: ""
                when (selectedText) {
                    "Wyczyść wyniki" -> {
                        _state.update { it.copy(showClearLeaderboardConfirmation = true) }
                    }
                    "Powrót do menu" -> navigateTo(GameScreen.MAIN_MENU)
                    else -> {
                        if (currentState.selectedIndex == 0) {
                            _state.update { it.copy(showClearLeaderboardConfirmation = true) }
                        } else {
                            navigateTo(GameScreen.MAIN_MENU)
                        }
                    }
                }
            }
            GameScreen.SETTINGS -> {
                when (currentState.selectedIndex) {
                    0 -> {
                        val newVal = !currentState.soundEnabled
                        prefs.edit().putBoolean("sound_enabled", newVal).apply()
                        _state.update { it.copy(soundEnabled = newVal) }
                    }
                    1 -> {
                        val newVal = !currentState.vibrationEnabled
                        prefs.edit().putBoolean("vibration_enabled", newVal).apply()
                        _state.update { it.copy(vibrationEnabled = newVal) }
                    }
                    2 -> {
                        val newVal = !currentState.showKeypad
                        prefs.edit().putBoolean("show_keypad", newVal).apply()
                        _state.update { it.copy(showKeypad = newVal) }
                    }
                    3 -> {
                        val newVal = !currentState.showDpad
                        prefs.edit().putBoolean("show_dpad", newVal).apply()
                        _state.update { it.copy(showDpad = newVal) }
                    }
                    4 -> {
                        val newSpeed = currentState.snakeSpeed.next()
                        prefs.edit().putString("snake_speed", newSpeed.name).apply()
                        _state.update { it.copy(snakeSpeed = newSpeed) }
                    }
                    5 -> {
                        val newTheme = currentState.appTheme.next()
                        prefs.edit().putString("app_theme", newTheme.name).apply()
                        _state.update { it.copy(appTheme = newTheme) }
                    }
                    6 -> {
                        val newSkin = currentState.snakeSkin.next()
                        prefs.edit().putString("snake_skin", newSkin.name).apply()
                        _state.update { it.copy(snakeSkin = newSkin) }
                    }
                    7 -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            GameScreen.HELP -> {
                navigateTo(GameScreen.MAIN_MENU)
            }
            GameScreen.GAME -> {
                if (currentState.gameStatus == GameStatus.PAUSED) {
                    val items = currentState.currentMenuItems
                    val selectedText = items.getOrNull(currentState.selectedIndex) ?: ""
                    when (selectedText) {
                        "Kontynuuj" -> _state.update { it.copy(gameStatus = GameStatus.RUNNING) }
                        "Nowa gra" -> startGame(resetLevel = true)
                        "Ustawienia" -> navigateTo(GameScreen.SETTINGS)
                        "Wyjdź do menu głównego" -> navigateTo(GameScreen.MAIN_MENU)
                        else -> {
                            when (currentState.selectedIndex) {
                                0 -> _state.update { it.copy(gameStatus = GameStatus.RUNNING) }
                                1 -> startGame(resetLevel = true)
                                2 -> navigateTo(GameScreen.SETTINGS)
                                3 -> navigateTo(GameScreen.MAIN_MENU)
                            }
                        }
                    }
                } else if ((currentState.gameStatus == GameStatus.GAME_OVER || currentState.gameStatus == GameStatus.CAMPAIGN_COMPLETE) && currentState.pendingHighScore == null) {
                    startGame(resetLevel = true)
                }
            }
        }
    }

    fun onActionClicked(actionName: String) {
        val currentState = _state.value
        when (actionName) {
            "Choose", "Enter" -> {
                if (currentState.currentScreen == GameScreen.GAME && currentState.gameStatus == GameStatus.RUNNING) {
                    triggerPauseToggle()
                } else {
                    handleSelection()
                }
            }
            "Back" -> {
                when (currentState.currentScreen) {
                    GameScreen.GAME -> {
                        if (currentState.gameStatus == GameStatus.PAUSED) {
                            _state.update { it.copy(gameStatus = GameStatus.RUNNING) }
                        } else {
                            togglePause()
                        }
                    }
                    GameScreen.NORMAL_MAP_SELECT -> navigateTo(GameScreen.NEW_GAME_MENU)
                    GameScreen.MAIN_MENU -> {}
                    else -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            "Up", "2" -> {
                if (currentState.currentScreen == GameScreen.GAME) {
                    changeDirection(Direction.UP)
                } else {
                    moveUp()
                }
            }
            "Down", "8" -> {
                if (currentState.currentScreen == GameScreen.GAME) {
                    changeDirection(Direction.DOWN)
                } else {
                    moveDown()
                }
            }
            "Left", "4" -> {
                if (currentState.currentScreen == GameScreen.GAME) {
                    changeDirection(Direction.LEFT)
                }
            }
            "Right", "6" -> {
                if (currentState.currentScreen == GameScreen.GAME) {
                    changeDirection(Direction.RIGHT)
                }
            }
        }
    }

    private fun triggerPauseToggle() {
        togglePause()
    }

    override fun onCleared() {
        super.onCleared()
        try {
            toneGen?.release()
        } catch (_: Exception) {}
    }
}
