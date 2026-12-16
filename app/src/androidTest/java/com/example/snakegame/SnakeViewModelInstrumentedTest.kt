package com.example.snakegame

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.viewmodel.SnakeViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnakeViewModelInstrumentedTest {

    @Test
    fun testInitialStateAndNavigation() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = SnakeViewModel(app)

        assertEquals(GameScreen.MAIN_MENU, viewModel.state.value.currentScreen)
        viewModel.navigateTo(GameScreen.HIGH_SCORES)
        assertEquals(GameScreen.HIGH_SCORES, viewModel.state.value.currentScreen)
    }

    @Test
    fun testGameStartAndDirectionQueue() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = SnakeViewModel(app)

        viewModel.startGame(resetLevel = true)
        assertEquals(GameScreen.GAME, viewModel.state.value.currentScreen)
        assertEquals(GameStatus.WAITING, viewModel.state.value.gameStatus)

        // Test direction change queue buffering
        viewModel.changeDirection(Direction.RIGHT)
        viewModel.changeDirection(Direction.DOWN)
        val state = viewModel.state.value
        assertEquals(2, state.directionQueue.size)
        assertEquals(Direction.RIGHT, state.directionQueue[0])
        assertEquals(Direction.DOWN, state.directionQueue[1])
    }

    @Test
    fun testPauseAndResumeToggle() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = SnakeViewModel(app)

        viewModel.startGame(resetLevel = true)
        assertEquals(GameStatus.WAITING, viewModel.state.value.gameStatus)

        viewModel.togglePause()
        assertEquals(GameStatus.PAUSED, viewModel.state.value.gameStatus)
        assertTrue(viewModel.state.value.hasSavedGame)

        viewModel.togglePause()
        assertEquals(GameStatus.RUNNING, viewModel.state.value.gameStatus)
    }

    @Test
    fun testClearHighScoresAndStats() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = SnakeViewModel(app)

        viewModel.clearHighScoresAndStats()
        val state = viewModel.state.value
        assertEquals(3, state.maxSnakeLength)
        assertEquals(0, state.totalFoodEaten)
        assertTrue(state.highScores.isNotEmpty())
    }
}
