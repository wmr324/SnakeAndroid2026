package com.example.snakegame

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.model.SnakeSkin
import com.example.snakegame.model.SnakeSpeed
import com.example.snakegame.viewmodel.SnakeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnakeViewModelInstrumentedTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("snake_game_prefs", Context.MODE_PRIVATE).edit(commit = true) {
            clear()
        }
    }

    @Test
    fun testInitialStateAndNavigation() {
        val viewModel = SnakeViewModel(app)

        assertEquals(GameScreen.MAIN_MENU, viewModel.state.value.currentScreen)
        assertFalse(viewModel.state.value.hasSavedGame)

        viewModel.navigateTo(GameScreen.HIGH_SCORES)
        assertEquals(GameScreen.HIGH_SCORES, viewModel.state.value.currentScreen)

        viewModel.navigateTo(GameScreen.SETTINGS)
        assertEquals(GameScreen.SETTINGS, viewModel.state.value.currentScreen)

        viewModel.navigateTo(GameScreen.HELP)
        assertEquals(GameScreen.HELP, viewModel.state.value.currentScreen)

        viewModel.navigateTo(GameScreen.MAIN_MENU)
        assertEquals(GameScreen.MAIN_MENU, viewModel.state.value.currentScreen)
    }

    @Test
    fun testGameStartAndDirectionQueue() {
        val viewModel = SnakeViewModel(app)

        viewModel.startGame(resetLevel = true)
        assertEquals(GameScreen.GAME, viewModel.state.value.currentScreen)
        assertEquals(GameStatus.WAITING, viewModel.state.value.gameStatus)

        // Szybki zawrót U-turn (UP -> RIGHT -> DOWN) buforowany w kolejce
        viewModel.changeDirection(Direction.RIGHT)
        viewModel.changeDirection(Direction.DOWN)
        val state = viewModel.state.value
        assertEquals(GameStatus.RUNNING, state.gameStatus)
        assertEquals(2, state.directionQueue.size)
        assertEquals(Direction.RIGHT, state.directionQueue[0])
        assertEquals(Direction.DOWN, state.directionQueue[1])
    }

    @Test
    fun testPauseAndResumeToggleAndMenuNavigation() {
        val viewModel = SnakeViewModel(app)

        viewModel.startGame(resetLevel = true)
        assertEquals(GameStatus.WAITING, viewModel.state.value.gameStatus)

        viewModel.togglePause()
        assertEquals(GameStatus.PAUSED, viewModel.state.value.gameStatus)
        assertTrue(viewModel.state.value.hasSavedGame)
        assertEquals(0, viewModel.state.value.selectedIndex)

        // Nawigacja w menu pauzy przez D-Pad / klawiaturę powinna przesuwać selectedIndex
        viewModel.onActionClicked("Down")
        assertEquals(1, viewModel.state.value.selectedIndex)
        viewModel.onActionClicked("8")
        assertEquals(2, viewModel.state.value.selectedIndex)
        viewModel.onActionClicked("Up")
        assertEquals(1, viewModel.state.value.selectedIndex)
        viewModel.onActionClicked("2")
        assertEquals(0, viewModel.state.value.selectedIndex)

        // Wybór "Kontynuuj" wznawia grę
        viewModel.handleSelection()
        assertEquals(GameStatus.RUNNING, viewModel.state.value.gameStatus)
    }

    @Test
    fun testSaveAndRestoreFullGameStateAcrossInstances() {
        val vm1 = SnakeViewModel(app)
        vm1.updateStateForTest {
            it.copy(
                currentScreen = GameScreen.GAME,
                gameMode = GameMode.CAMPAIGN,
                campaignLevel = 3,
                mapType = MapType.MILL,
                score = 420,
                foodEatenCount = 20,
                snake = listOf(Position(5, 7), Position(5, 8), Position(5, 9), Position(5, 10)),
                food = Position(2, 2),
                bonusFood = Position(14, 14),
                bonusTimer = 33,
                levelExit = Position(17, 20),
                direction = Direction.LEFT,
                nextDirection = Direction.LEFT,
                gameStatus = GameStatus.RUNNING,
            )
        }

        // Pauza zapisuje pełny stan do SharedPreferences
        vm1.pauseIfRunning()
        assertEquals(GameStatus.PAUSED, vm1.state.value.gameStatus)
        assertTrue(vm1.state.value.hasSavedGame)

        // Nowa instancja ViewModelu widzi zapisaną grę i wczytuje ją przez "Kontynuuj"
        val vm2 = SnakeViewModel(app)
        assertTrue(vm2.state.value.hasSavedGame)
        assertEquals("Kontynuuj", vm2.state.value.currentMenuItems.first())

        vm2.onMenuItemSelected(0)
        vm2.handleSelection()

        val restored = vm2.state.value
        assertEquals(GameScreen.GAME, restored.currentScreen)
        assertEquals(GameStatus.PAUSED, restored.gameStatus)
        assertEquals(GameMode.CAMPAIGN, restored.gameMode)
        assertEquals(3, restored.campaignLevel)
        assertEquals(MapType.MILL, restored.mapType)
        assertEquals(420, restored.score)
        assertEquals(20, restored.foodEatenCount)
        assertEquals(4, restored.snake.size)
        assertEquals(Position(2, 2), restored.food)
        assertEquals(Position(14, 14), restored.bonusFood)
        assertEquals(33, restored.bonusTimer)
        assertEquals(Position(17, 20), restored.levelExit)
        assertEquals(Direction.LEFT, restored.direction)
    }

    @Test
    fun testLoadSavedGameClearsCorruptedSaveGracefully() {
        app.getSharedPreferences("snake_game_prefs", Context.MODE_PRIVATE).edit(commit = true) {
            putBoolean("has_saved_game", true)
            putString("saved_snake", "NOT_VALID_JSON{{{")
        }

        val vm = SnakeViewModel(app)
        assertTrue(vm.state.value.hasSavedGame)

        vm.onMenuItemSelected(0)
        vm.handleSelection() // "Kontynuuj"

        assertFalse(vm.state.value.hasSavedGame)
        assertEquals(GameScreen.MAIN_MENU, vm.state.value.currentScreen)
    }

    @Test
    fun testNormalMapSelectionAndKeypadNavigationAndPersistence() {
        val vm1 = SnakeViewModel(app)
        vm1.navigateTo(GameScreen.NORMAL_MAP_SELECT)
        assertEquals(MapType.OPEN, vm1.state.value.selectedNormalMap)

        vm1.onActionClicked("6")
        assertEquals(MapType.BOX, vm1.state.value.selectedNormalMap)

        vm1.onActionClicked("4")
        assertEquals(MapType.OPEN, vm1.state.value.selectedNormalMap)

        vm1.selectNormalMap(MapType.RAILS)
        assertEquals(MapType.RAILS, vm1.state.value.selectedNormalMap)

        // Wybór mapy utrzymuje się po restarcie ViewModelu
        val vm2 = SnakeViewModel(app)
        assertEquals(MapType.RAILS, vm2.state.value.selectedNormalMap)
    }

    @Test
    fun testSettingsToggleAndPersistence() {
        val vm1 = SnakeViewModel(app)
        vm1.navigateTo(GameScreen.SETTINGS)

        for (index in 0..6) {
            vm1.onMenuItemSelected(index)
            vm1.handleSelection()
        }

        val s1 = vm1.state.value
        assertFalse(s1.soundEnabled)
        assertFalse(s1.vibrationEnabled)
        assertFalse(s1.showKeypad)
        assertFalse(s1.showDpad)
        assertEquals(SnakeSpeed.FAST, s1.snakeSpeed)
        assertEquals(AppTheme.LIGHT, s1.appTheme)
        assertEquals(SnakeSkin.GREEN, s1.snakeSkin)

        // Po ponownym utworzeniu ViewModelu ustawienia są wczytane z SharedPreferences
        val vm2 = SnakeViewModel(app)
        val s2 = vm2.state.value
        assertFalse(s2.soundEnabled)
        assertFalse(s2.vibrationEnabled)
        assertFalse(s2.showKeypad)
        assertFalse(s2.showDpad)
        assertEquals(SnakeSpeed.FAST, s2.snakeSpeed)
        assertEquals(AppTheme.LIGHT, s2.appTheme)
        assertEquals(SnakeSkin.GREEN, s2.snakeSkin)
    }

    @Test
    fun testSubmitHighScoreSortingSanitizationAndPersistence() {
        val vm1 = SnakeViewModel(app)
        vm1.updateStateForTest {
            it.copy(
                gameMode = GameMode.CAMPAIGN,
                snakeSpeed = SnakeSpeed.TURBO,
                pendingHighScore = 750,
                isNewBestRecord = true,
            )
        }

        vm1.submitHighScore("   SuperDlugaNazwaGracza123456   ")

        val s1 = vm1.state.value
        assertNull(s1.pendingHighScore)
        assertFalse(s1.isNewBestRecord)
        assertEquals("SuperDlugaNazwaG", s1.lastPlayerName)
        assertEquals(5, s1.highScores.size)
        assertEquals(750, s1.highScores.first().score)
        assertEquals("SuperDlugaNazwaG", s1.highScores.first().name)
        assertEquals("Kampania", s1.highScores.first().mode)
        assertEquals("Turbo", s1.highScores.first().speed)

        // Puste imię -> domyślne "Gracz"
        vm1.updateStateForTest { it.copy(pendingHighScore = 900) }
        vm1.submitHighScore("   ")
        assertEquals("Gracz", vm1.state.value.highScores.first().name)
        assertEquals(900, vm1.state.value.highScores.first().score)

        // Trwałość tablicy wyników po restarcie
        val vm2 = SnakeViewModel(app)
        assertEquals(900, vm2.state.value.highScores.first().score)
        assertEquals(750, vm2.state.value.highScores[1].score)
    }

    @Test
    fun testLegacyHighScoresMigration() {
        app.getSharedPreferences("snake_game_prefs", Context.MODE_PRIVATE).edit(commit = true) {
            putString("high_scores_list", "120,450,300,450,abc,900")
        }

        val vm = SnakeViewModel(app)
        val scores = vm.state.value.highScores.map { it.score }
        assertEquals(listOf(900, 450, 300, 120), scores)
    }

    @Test
    fun testHandleSystemBackAcrossScreensAndDialogs() {
        val vm = SnakeViewModel(app)

        // Na menu głównym otwiera dialog wyjścia, ponowny Back go zamyka
        vm.handleSystemBack()
        assertTrue(vm.state.value.showExitConfirmation)
        vm.handleSystemBack()
        assertFalse(vm.state.value.showExitConfirmation)

        // Wybór mapy -> Nowa gra -> Menu główne
        vm.navigateTo(GameScreen.NORMAL_MAP_SELECT)
        vm.handleSystemBack()
        assertEquals(GameScreen.NEW_GAME_MENU, vm.state.value.currentScreen)
        vm.handleSystemBack()
        assertEquals(GameScreen.MAIN_MENU, vm.state.value.currentScreen)

        // Dialog potwierdzenia czyszczenia wyników zamyka się na Back
        vm.navigateTo(GameScreen.HIGH_SCORES)
        vm.setShowClearLeaderboardConfirmation(true)
        vm.handleSystemBack()
        assertFalse(vm.state.value.showClearLeaderboardConfirmation)
        assertEquals(GameScreen.HIGH_SCORES, vm.state.value.currentScreen)

        // W trakcie gry: WAITING/RUNNING -> PAUSED -> RUNNING
        vm.startGame(resetLevel = true)
        vm.handleSystemBack()
        assertEquals(GameStatus.PAUSED, vm.state.value.gameStatus)
        vm.handleSystemBack()
        assertEquals(GameStatus.RUNNING, vm.state.value.gameStatus)

        // Z otwartym dialogiem pendingHighScore: Back zamyka dialog, kolejny wraca do menu
        vm.updateStateForTest { it.copy(gameStatus = GameStatus.GAME_OVER, pendingHighScore = 500) }
        vm.handleSystemBack()
        assertNull(vm.state.value.pendingHighScore)
        assertEquals(GameScreen.GAME, vm.state.value.currentScreen)
        vm.handleSystemBack()
        assertEquals(GameScreen.MAIN_MENU, vm.state.value.currentScreen)
    }

    @Test
    fun testClearHighScoresAndStats() {
        val viewModel = SnakeViewModel(app)
        viewModel.updateStateForTest {
            it.copy(
                maxSnakeLength = 25,
                totalFoodEaten = 40,
                totalBonusCollected = 5,
                campaignsCompleted = 2,
                showClearLeaderboardConfirmation = true,
            )
        }

        viewModel.confirmClearLeaderboard()
        val state = viewModel.state.value
        assertFalse(state.showClearLeaderboardConfirmation)
        assertEquals(3, state.maxSnakeLength)
        assertEquals(0, state.totalFoodEaten)
        assertEquals(0, state.totalBonusCollected)
        assertEquals(0, state.campaignsCompleted)
        assertNotNull(state.highScores.firstOrNull())
        assertEquals(5, state.highScores.size)
    }

    @Test
    fun testSettingsOpenedFromPauseReturnsToPausedGamePreservingState() {
        val vm = SnakeViewModel(app)
        vm.startGame(resetLevel = true)
        vm.updateStateForTest {
            it.copy(
                score = 180,
                gameStatus = GameStatus.RUNNING,
            )
        }

        // Pauza -> "Ustawienia" (indeks 2 w menu pauzy)
        vm.togglePause()
        assertEquals(GameStatus.PAUSED, vm.state.value.gameStatus)
        vm.onMenuItemSelected(2)
        vm.handleSelection()

        assertEquals(GameScreen.SETTINGS, vm.state.value.currentScreen)
        assertTrue(vm.state.value.settingsReturnToGame)
        assertEquals("Powrót do gry", vm.state.value.currentMenuItems.last())

        // Zmiana ustawienia w trakcie pauzy (wyłączenie dźwięku)
        vm.onMenuItemSelected(0)
        vm.handleSelection()
        assertFalse(vm.state.value.soundEnabled)

        // Powrót przez Back wraca do zapauzowanej gry z zachowanym wynikiem
        vm.handleSystemBack()
        assertEquals(GameScreen.GAME, vm.state.value.currentScreen)
        assertEquals(GameStatus.PAUSED, vm.state.value.gameStatus)
        assertEquals(180, vm.state.value.score)
        assertFalse(vm.state.value.settingsReturnToGame)

        // Natomiast Ustawienia otwarte z Menu głównego wracają do Menu głównego
        vm.navigateTo(GameScreen.MAIN_MENU)
        vm.navigateTo(GameScreen.SETTINGS)
        assertFalse(vm.state.value.settingsReturnToGame)
        assertEquals("Powrót do menu", vm.state.value.currentMenuItems.last())
        vm.onActionClicked("Back")
        assertEquals(GameScreen.MAIN_MENU, vm.state.value.currentScreen)
    }

    @Test
    fun testGameLoopStopsOnPauseAndBackgroundAndStartsOnlyWhenRunning() {
        val vm = SnakeViewModel(app)
        vm.startGame(resetLevel = true)
        assertEquals(GameStatus.WAITING, vm.state.value.gameStatus)
        assertFalse(vm.isGameLoopActiveForTest())

        // Pierwszy ruch uruchamia grę i pętlę ticków
        vm.changeDirection(Direction.RIGHT)
        assertEquals(GameStatus.RUNNING, vm.state.value.gameStatus)
        assertTrue(vm.isGameLoopActiveForTest())

        // Przejście w tło (onPause) zatrzymuje pętlę natychmiast
        vm.pauseIfRunning()
        assertEquals(GameStatus.PAUSED, vm.state.value.gameStatus)
        assertFalse(vm.isGameLoopActiveForTest())

        // Wznowienie ponownie uruchamia pętlę
        vm.togglePause()
        assertEquals(GameStatus.RUNNING, vm.state.value.gameStatus)
        assertTrue(vm.isGameLoopActiveForTest())

        // Pauza ponownie zatrzymuje pętlę
        vm.togglePause()
        assertEquals(GameStatus.PAUSED, vm.state.value.gameStatus)
        assertFalse(vm.isGameLoopActiveForTest())
    }
}
