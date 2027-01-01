package com.example.snakegame.viewmodel

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.snakegame.audio.GameSoundManager
import com.example.snakegame.audio.SoundEffect
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.HighScoreEntry
import com.example.snakegame.model.MainMenuState
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.model.SnakeGameEngine
import com.example.snakegame.model.SnakeSkin
import com.example.snakegame.model.SnakeSpeed
import com.example.snakegame.model.TickSoundEvent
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
import kotlin.time.Duration.Companion.milliseconds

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
    private val soundManager = GameSoundManager(application)

    fun playSound(effect: SoundEffect = SoundEffect.MENU_MOVE) {
        if (_state.value.soundEnabled) {
            soundManager.play(effect)
        }
    }

    fun vibrate(duration: Long = 40L) {
        if (_state.value.vibrationEnabled) {
            try {
                vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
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
                .asSequence()
                .mapNotNull { it.toIntOrNull() }
                .sortedDescending()
                .distinct()
                .take(5)
                .map { HighScoreEntry("Gracz", it, "Normalny", "Normal") }
                .toList()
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
        prefs.edit {
            putBoolean("has_saved_game", true)
            putInt("saved_score", state.score)
            putInt("saved_campaign_level", state.campaignLevel)
            putString("saved_game_mode", state.gameMode.name)
            putString("saved_map_type", state.mapType.name)
            putString("saved_snake", snakeJson)
            putInt("saved_food_x", state.food.x)
            putInt("saved_food_y", state.food.y)
            putString("saved_direction", state.direction.name)
            putInt("saved_food_eaten", state.foodEatenCount)
            val bonus = state.bonusFood
            if (bonus != null && state.bonusTimer > 0) {
                putInt("saved_bonus_x", bonus.x)
                putInt("saved_bonus_y", bonus.y)
                putInt("saved_bonus_timer", state.bonusTimer)
            } else {
                remove("saved_bonus_x")
                remove("saved_bonus_y")
                remove("saved_bonus_timer")
            }
            val exit = state.levelExit
            if (exit != null) {
                putInt("saved_exit_x", exit.x)
                putInt("saved_exit_y", exit.y)
            } else {
                remove("saved_exit_x")
                remove("saved_exit_y")
            }
        }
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
            val parsedSnake = if (snakeJson != null) {
                val arr = JSONArray(snakeJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(Position(obj.getInt("x"), obj.getInt("y")))
                    }
                }
            } else {
                emptyList()
            }
            val snake = parsedSnake.ifEmpty { mapType.getInitialSnake() }
            val foodX = prefs.getInt("saved_food_x", 10)
            val foodY = prefs.getInt("saved_food_y", 5)
            val food = Position(foodX, foodY)
            val dirStr = prefs.getString("saved_direction", Direction.UP.name) ?: Direction.UP.name
            val direction = runCatching { Direction.valueOf(dirStr) }.getOrDefault(Direction.UP)
            val foodEaten = prefs.getInt("saved_food_eaten", 0)

            val savedBonusTimer = prefs.getInt("saved_bonus_timer", 0)
            val savedBonusX = prefs.getInt("saved_bonus_x", -1)
            val savedBonusY = prefs.getInt("saved_bonus_y", -1)
            val bonusFood = if (savedBonusTimer > 0 && savedBonusX >= 0 && savedBonusY >= 0) {
                Position(savedBonusX, savedBonusY)
            } else {
                null
            }

            val savedExitX = prefs.getInt("saved_exit_x", -1)
            val savedExitY = prefs.getInt("saved_exit_y", -1)
            val levelExit = if (gameMode == GameMode.CAMPAIGN && savedExitX >= 0 && savedExitY >= 0) {
                Position(savedExitX, savedExitY)
            } else {
                null
            }

            _state.update {
                it.copy(
                    currentScreen = GameScreen.GAME,
                    selectedIndex = 0,
                    gameMode = gameMode,
                    campaignLevel = level,
                    mapType = mapType,
                    snake = snake,
                    food = food,
                    bonusFood = bonusFood,
                    bonusTimer = if (bonusFood != null) savedBonusTimer else 0,
                    levelExit = levelExit,
                    score = score,
                    foodEatenCount = foodEaten,
                    direction = direction,
                    nextDirection = direction,
                    directionQueue = emptyList(),
                    gameStatus = GameStatus.PAUSED,
                    pendingHighScore = null,
                    isNewBestRecord = false,
                    hasSavedGame = true,
                )
            }
            stopGameLoop()
        } catch (_: Exception) {
            clearSavedGame()
        }
    }

    private fun clearSavedGame() {
        prefs.edit {
            remove("has_saved_game")
            remove("saved_score")
            remove("saved_campaign_level")
            remove("saved_game_mode")
            remove("saved_map_type")
            remove("saved_snake")
            remove("saved_food_x")
            remove("saved_food_y")
            remove("saved_direction")
            remove("saved_food_eaten")
            remove("saved_bonus_x")
            remove("saved_bonus_y")
            remove("saved_bonus_timer")
            remove("saved_exit_x")
            remove("saved_exit_y")
        }
        _state.update { it.copy(hasSavedGame = false) }
    }

    fun clearHighScoresAndStats() {
        playSound()
        vibrate()
        prefs.edit {
            remove("high_scores_entries")
            remove("high_scores_list")
            remove("stat_max_snake_length")
            remove("stat_total_food_eaten")
            remove("stat_total_bonus_collected")
            remove("stat_campaigns_completed")
        }

        _state.update {
            it.copy(
                highScores = defaultHighScores(),
                maxSnakeLength = 3,
                totalFoodEaten = 0,
                totalBonusCollected = 0,
                campaignsCompleted = 0,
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
        prefs.edit {
            putString("high_scores_entries", arr.toString())
            putString("last_player_name", cleanName)
        }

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
            if (index in currentState.currentMenuItems.indices) {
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
        if (currentState.currentScreen == GameScreen.GAME &&
            (currentState.gameStatus == GameStatus.RUNNING ||
                currentState.gameStatus == GameStatus.PAUSED ||
                currentState.gameStatus == GameStatus.WAITING)
        ) {
            saveGame()
        }

        if (screen == GameScreen.GAME) {
            startGame()
        } else {
            stopGameLoop()
            _state.update { st ->
                st.copy(
                    currentScreen = screen,
                    selectedIndex = 0,
                    gameStatus = GameStatus.IDLE,
                    pendingHighScore = null,
                    isNewBestRecord = false,
                    settingsReturnToGame = false,
                )
            }
        }
    }

    private fun openSettingsFromPause() {
        playSound(SoundEffect.MENU_SELECT)
        vibrate()
        saveGame()
        stopGameLoop()
        _state.update { st ->
            st.copy(
                currentScreen = GameScreen.SETTINGS,
                selectedIndex = 0,
                settingsReturnToGame = true,
            )
        }
    }

    fun exitSettings() {
        if (_state.value.settingsReturnToGame) {
            playSound(SoundEffect.MENU_MOVE)
            vibrate()
            stopGameLoop()
            _state.update { st ->
                st.copy(
                    currentScreen = GameScreen.GAME,
                    gameStatus = GameStatus.PAUSED,
                    selectedIndex = 0,
                    settingsReturnToGame = false,
                )
            }
        } else {
            navigateTo(GameScreen.MAIN_MENU)
        }
    }

    fun pauseIfRunning() {
        soundManager.onPause()
        stopGameLoop()
        val currentState = _state.value
        if (currentState.currentScreen != GameScreen.GAME) return
        when (currentState.gameStatus) {
            GameStatus.RUNNING -> {
                _state.update { it.copy(gameStatus = GameStatus.PAUSED, selectedIndex = 0) }
                saveGame()
            }
            GameStatus.PAUSED, GameStatus.WAITING -> {
                saveGame()
            }
            else -> {}
        }
    }

    fun onAppResumed() {
        soundManager.onResume()
    }

    private fun resumeGame() {
        _state.update { it.copy(gameStatus = GameStatus.RUNNING) }
        startGameLoop()
    }

    fun handleSystemBack() {
        val currentState = _state.value
        if (currentState.showExitConfirmation) {
            setShowExitConfirmation(false)
            return
        }
        if (currentState.showClearLeaderboardConfirmation) {
            setShowClearLeaderboardConfirmation(false)
            return
        }
        if (currentState.pendingHighScore != null) {
            dismissPendingHighScore()
            return
        }
        when (currentState.currentScreen) {
            GameScreen.MAIN_MENU -> setShowExitConfirmation(true)
            GameScreen.NORMAL_MAP_SELECT -> navigateTo(GameScreen.NEW_GAME_MENU)
            GameScreen.SETTINGS -> exitSettings()
            GameScreen.GAME -> {
                when (currentState.gameStatus) {
                    GameStatus.RUNNING, GameStatus.WAITING -> togglePause()
                    GameStatus.PAUSED -> resumeGame()
                    else -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            else -> navigateTo(GameScreen.MAIN_MENU)
        }
    }

    fun startGame(resetLevel: Boolean = true) {
        playSound(SoundEffect.START_GAME)
        vibrate(60L)
        clearSavedGame()
        val cols = 20
        val rows = 25
        val currentState = _state.value
        val level = if (resetLevel) 1 else currentState.campaignLevel

        val mapType = if (currentState.gameMode == GameMode.NORMAL) {
            currentState.selectedNormalMap
        } else {
            SnakeGameEngine.campaignMapForLevel(level)
        }

        val obstacles = mapType.getObstacles(cols, rows)
        val initialSnake = mapType.getInitialSnake()
        val initialFood = SnakeGameEngine.spawnFood(initialSnake, cols, rows, obstacles)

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
                settingsReturnToGame = false,
            )
        }
        stopGameLoop()
    }

    private fun startGameLoop() {
        if (gameJob?.isActive == true) return
        gameJob = viewModelScope.launch {
            while (_state.value.gameStatus == GameStatus.RUNNING && _state.value.currentScreen == GameScreen.GAME) {
                val delayMs = _state.value.snakeSpeed.delayMs
                delay(delayMs.milliseconds)
                val currentState = _state.value
                if (currentState.gameStatus == GameStatus.RUNNING && currentState.currentScreen == GameScreen.GAME) {
                    tick()
                }
            }
        }
    }

    private fun stopGameLoop() {
        gameJob?.cancel()
        gameJob = null
    }

    fun togglePause() {
        playSound()
        vibrate()
        val current = _state.value
        if (current.currentScreen != GameScreen.GAME) return
        when (current.gameStatus) {
            GameStatus.RUNNING, GameStatus.WAITING -> {
                stopGameLoop()
                _state.update { it.copy(gameStatus = GameStatus.PAUSED, selectedIndex = 0) }
                saveGame()
            }
            GameStatus.PAUSED -> {
                resumeGame()
            }
            else -> {}
        }
    }

    fun changeDirection(newDir: Direction) {
        _state.update { state -> SnakeGameEngine.enqueueDirection(state, newDir) }
        val updated = _state.value
        if (updated.currentScreen == GameScreen.GAME && updated.gameStatus == GameStatus.RUNNING) {
            startGameLoop()
        }
    }

    private fun tick() {
        val result = SnakeGameEngine.stepTick(_state.value)
        if (result.state == _state.value) return

        _state.value = result.state

        when (result.soundEvent) {
            TickSoundEvent.FOOD -> playSound(SoundEffect.EAT_FOOD)
            TickSoundEvent.BONUS -> playSound(SoundEffect.EAT_BONUS)
            TickSoundEvent.LEVEL_EXIT -> {
                playSound(
                    if (result.campaignJustCompleted) SoundEffect.CAMPAIGN_COMPLETE else SoundEffect.LEVEL_EXIT
                )
            }
            TickSoundEvent.GAME_OVER -> playSound(SoundEffect.GAME_OVER)
            TickSoundEvent.NONE -> {}
        }

        if (result.vibrateMs > 0L) {
            vibrate(result.vibrateMs)
        }

        if (result.clearSavedGame) {
            clearSavedGame()
        }

        if (result.statsChanged || result.campaignJustCompleted) {
            val s = result.state
            prefs.edit {
                if (result.campaignJustCompleted) {
                    putBoolean("campaign_completed", true)
                    putInt("stat_campaigns_completed", s.campaignsCompleted)
                }
                if (result.statsChanged) {
                    putInt("stat_max_snake_length", s.maxSnakeLength)
                    putInt("stat_total_food_eaten", s.totalFoodEaten)
                    putInt("stat_total_bonus_collected", s.totalBonusCollected)
                }
            }
        }
    }

    fun selectNormalMap(mapType: MapType) {
        playSound()
        vibrate()
        prefs.edit { putString("selected_normal_map", mapType.name) }
        _state.update { it.copy(selectedNormalMap = mapType) }
    }

    fun nextNormalMap() {
        selectNormalMap(_state.value.selectedNormalMap.next())
    }

    fun previousNormalMap() {
        selectNormalMap(_state.value.selectedNormalMap.previous())
    }

    fun handleSelection() {
        playSound(SoundEffect.MENU_SELECT)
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
                        prefs.edit { putBoolean("sound_enabled", newVal) }
                        _state.update { it.copy(soundEnabled = newVal) }
                    }
                    1 -> {
                        val newVal = !currentState.vibrationEnabled
                        prefs.edit { putBoolean("vibration_enabled", newVal) }
                        _state.update { it.copy(vibrationEnabled = newVal) }
                    }
                    2 -> {
                        val newVal = !currentState.showKeypad
                        prefs.edit { putBoolean("show_keypad", newVal) }
                        _state.update { it.copy(showKeypad = newVal) }
                    }
                    3 -> {
                        val newVal = !currentState.showDpad
                        prefs.edit { putBoolean("show_dpad", newVal) }
                        _state.update { it.copy(showDpad = newVal) }
                    }
                    4 -> {
                        val newSpeed = currentState.snakeSpeed.next()
                        prefs.edit { putString("snake_speed", newSpeed.name) }
                        _state.update { it.copy(snakeSpeed = newSpeed) }
                    }
                    5 -> {
                        val newTheme = currentState.appTheme.next()
                        prefs.edit { putString("app_theme", newTheme.name) }
                        _state.update { it.copy(appTheme = newTheme) }
                    }
                    6 -> {
                        val newSkin = currentState.snakeSkin.next()
                        prefs.edit { putString("snake_skin", newSkin.name) }
                        _state.update { it.copy(snakeSkin = newSkin) }
                    }
                    7 -> exitSettings()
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
                        "Kontynuuj" -> resumeGame()
                        "Nowa gra" -> startGame(resetLevel = true)
                        "Ustawienia" -> openSettingsFromPause()
                        "Wyjdź do menu głównego" -> navigateTo(GameScreen.MAIN_MENU)
                        else -> {
                            when (currentState.selectedIndex) {
                                0 -> resumeGame()
                                1 -> startGame(resetLevel = true)
                                2 -> openSettingsFromPause()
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
        val isActiveGameplay = currentState.currentScreen == GameScreen.GAME &&
            (currentState.gameStatus == GameStatus.RUNNING || currentState.gameStatus == GameStatus.WAITING)

        when (actionName) {
            "Choose", "Enter" -> {
                if (isActiveGameplay) {
                    togglePause()
                } else {
                    handleSelection()
                }
            }
            "5" -> {
                if (currentState.currentScreen == GameScreen.GAME &&
                    (currentState.gameStatus == GameStatus.RUNNING ||
                        currentState.gameStatus == GameStatus.WAITING ||
                        currentState.gameStatus == GameStatus.PAUSED)
                ) {
                    togglePause()
                } else {
                    playSound(SoundEffect.KEYPAD_PRESS)
                }
            }
            "Back" -> {
                when (currentState.currentScreen) {
                    GameScreen.GAME -> {
                        when (currentState.gameStatus) {
                            GameStatus.PAUSED -> resumeGame()
                            GameStatus.RUNNING, GameStatus.WAITING -> togglePause()
                            else -> navigateTo(GameScreen.MAIN_MENU)
                        }
                    }
                    GameScreen.NORMAL_MAP_SELECT -> navigateTo(GameScreen.NEW_GAME_MENU)
                    GameScreen.SETTINGS -> exitSettings()
                    GameScreen.MAIN_MENU -> setShowExitConfirmation(true)
                    else -> navigateTo(GameScreen.MAIN_MENU)
                }
            }
            "Up", "2" -> {
                if (isActiveGameplay) {
                    if (actionName == "2") playSound(SoundEffect.KEYPAD_PRESS)
                    changeDirection(Direction.UP)
                } else {
                    moveUp()
                }
            }
            "Down", "8" -> {
                if (isActiveGameplay) {
                    if (actionName == "8") playSound(SoundEffect.KEYPAD_PRESS)
                    changeDirection(Direction.DOWN)
                } else {
                    moveDown()
                }
            }
            "Left", "4" -> {
                when {
                    isActiveGameplay -> {
                        if (actionName == "4") playSound(SoundEffect.KEYPAD_PRESS)
                        changeDirection(Direction.LEFT)
                    }
                    currentState.currentScreen == GameScreen.NORMAL_MAP_SELECT -> previousNormalMap()
                    actionName == "4" -> playSound(SoundEffect.KEYPAD_PRESS)
                }
            }
            "Right", "6" -> {
                when {
                    isActiveGameplay -> {
                        if (actionName == "6") playSound(SoundEffect.KEYPAD_PRESS)
                        changeDirection(Direction.RIGHT)
                    }
                    currentState.currentScreen == GameScreen.NORMAL_MAP_SELECT -> nextNormalMap()
                    actionName == "6" -> playSound(SoundEffect.KEYPAD_PRESS)
                }
            }
            "0", "1", "3", "7", "9", "*", "#" -> {
                playSound(SoundEffect.KEYPAD_PRESS)
            }
        }
    }

    @VisibleForTesting
    internal fun updateStateForTest(transform: (MainMenuState) -> MainMenuState) {
        _state.update(transform)
    }

    @VisibleForTesting
    internal fun isGameLoopActiveForTest(): Boolean = gameJob?.isActive == true

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        soundManager.release()
    }
}
