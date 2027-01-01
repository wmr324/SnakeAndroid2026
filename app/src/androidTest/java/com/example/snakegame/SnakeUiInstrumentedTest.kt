package com.example.snakegame

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.MapType
import com.example.snakegame.ui.screens.SnakeAppShell
import com.example.snakegame.ui.screens.SnakeGameScreen
import com.example.snakegame.ui.screens.SnakeMainMenuScreen
import com.example.snakegame.ui.screens.SnakeNewGameMenuScreen
import com.example.snakegame.ui.screens.SnakeNormalMapSelectScreen
import com.example.snakegame.ui.screens.SnakeSubMenuScreen
import com.example.snakegame.ui.theme.SnakeGameTheme
import com.example.snakegame.viewmodel.SnakeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnakeUiInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("snake_game_prefs", Context.MODE_PRIVATE).edit(commit = true) {
            clear()
        }
    }

    @Test
    fun mainMenu_exitDialogFlowWorks() {
        val viewModel = SnakeViewModel(app)
        var exited = false

        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                SnakeMainMenuScreen(viewModel = viewModel, onExit = { exited = true })
            }
        }

        composeRule.onNodeWithText("Nowa gra").assertIsDisplayed()
        composeRule.onNodeWithText("Wyjdź").performClick()

        composeRule.onNodeWithText("Zamknąć aplikację?").assertIsDisplayed()
        composeRule.onNodeWithText("Nie").performClick()
        assertFalse(exited)

        composeRule.onNodeWithText("Wyjdź").performClick()
        composeRule.onNodeWithText("Tak").performClick()
        assertTrue(exited)
    }

    @Test
    fun newGameMenu_navigatesToNormalMapSelect() {
        val viewModel = SnakeViewModel(app)
        viewModel.navigateTo(GameScreen.NEW_GAME_MENU)

        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                SnakeNewGameMenuScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Tryb Normalny (Otwarta)").performClick()
        assertEquals(GameScreen.NORMAL_MAP_SELECT, viewModel.state.value.currentScreen)
    }

    @Test
    fun normalMapSelect_previewButtonsAndStartGame() {
        val viewModel = SnakeViewModel(app)
        viewModel.navigateTo(GameScreen.NORMAL_MAP_SELECT)

        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                SnakeNormalMapSelectScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("PODGLĄD MAPY").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Następna mapa").performClick()
        assertEquals(MapType.BOX, viewModel.state.value.selectedNormalMap)

        composeRule.onNodeWithContentDescription("Poprzednia mapa").performClick()
        assertEquals(MapType.OPEN, viewModel.state.value.selectedNormalMap)

        composeRule.onNodeWithText("Młyn").performScrollTo().performClick()
        assertEquals(MapType.MILL, viewModel.state.value.selectedNormalMap)

        composeRule.onNodeWithText("Rozpocznij grę").performClick()
        assertEquals(GameScreen.GAME, viewModel.state.value.currentScreen)
        assertEquals(GameMode.NORMAL, viewModel.state.value.gameMode)
        assertEquals(MapType.MILL, viewModel.state.value.mapType)
    }

    @Test
    fun settingsScreen_togglesSoundOption() {
        val viewModel = SnakeViewModel(app)
        viewModel.navigateTo(GameScreen.SETTINGS)

        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                SnakeSubMenuScreen(title = "Ustawienia", viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Dźwięk: Włączony").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Dźwięk: Wyłączony").assertIsDisplayed()
        assertFalse(viewModel.state.value.soundEnabled)
    }

    @Test
    fun highScoresScreen_clearConfirmationDialogResetsStats() {
        val viewModel = SnakeViewModel(app)
        viewModel.updateStateForTest { it.copy(totalFoodEaten = 42) }
        viewModel.navigateTo(GameScreen.HIGH_SCORES)

        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                SnakeSubMenuScreen(title = "Najlepsze wyniki", viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("TABLICA WYNIKÓW (TOP 5)").assertIsDisplayed()
        composeRule.onNodeWithText("Wyczyść wyniki").performClick()
        composeRule.onNodeWithText("Wyczyścić wyniki i statystyki?").assertIsDisplayed()
        composeRule.onNodeWithText("Tak, wyczyść").performClick()

        assertEquals(0, viewModel.state.value.totalFoodEaten)
    }

    @Test
    fun helpScreen_showsUpdatedNormalModeDescription() {
        val viewModel = SnakeViewModel(app)
        viewModel.navigateTo(GameScreen.HELP)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                SnakeSubMenuScreen(title = "Pomoc", viewModel = viewModel)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("STEROWANIE I TRYBY GRY").assertExists()
        composeRule.onNodeWithText("• Tryb Normalny: wybór jednej z 6 map (od otwartej planszy po układy z przeszkodami).")
            .assertExists()
    }

    @Test
    fun appShell_controlsStayPinnedAcrossAllScreens() {
        val viewModel = SnakeViewModel(app)

        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SnakeAppShell(viewModel = viewModel, onExit = {})
                }
            }
        }

        // Na menu głównym widoczne są zarówno D-Pad jak i klawiatura
        composeRule.onNodeWithContentDescription("Down").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()

        // Nawigacja w dół D-Padem i wejście w Ustawienia — sterowanie nadal na ekranie
        viewModel.navigateTo(GameScreen.SETTINGS)
        composeRule.onNodeWithText("Ustawienia").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Down").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()

        // Wybór mapy — sterowanie nadal przypięte
        viewModel.navigateTo(GameScreen.NORMAL_MAP_SELECT)
        composeRule.onNodeWithText("PODGLĄD MAPY").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Right").performClick()
        assertEquals(MapType.BOX, viewModel.state.value.selectedNormalMap)
    }

    @Test
    fun gameScreen_pauseOverlayAndDpadNavigationWork() {
        val viewModel = SnakeViewModel(app)
        viewModel.startGame(resetLevel = true)
        viewModel.updateStateForTest { it.copy(showKeypad = false, showDpad = true) }

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SnakeAppShell(viewModel = viewModel, onExit = {})
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Wciśnij strzałkę lub przesuń palcem").assertIsDisplayed()
        composeRule.onNodeWithText("Pauza").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("PAUZA").assertIsDisplayed()

        // Nawigacja w menu pauzy za pomocą D-Pada
        assertEquals(0, viewModel.state.value.selectedIndex)
        composeRule.onNodeWithContentDescription("Down").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(1, viewModel.state.value.selectedIndex)

        composeRule.onNodeWithContentDescription("Up").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(0, viewModel.state.value.selectedIndex)
    }

    @Test
    fun gameScreen_highScoreDialogVisibleAndSubmitsInLandscapeMode() {
        val viewModel = SnakeViewModel(app)
        viewModel.startGame(resetLevel = true)
        viewModel.updateStateForTest {
            it.copy(
                gameStatus = GameStatus.GAME_OVER,
                score = 888,
                pendingHighScore = 888,
                isNewBestRecord = true,
            )
        }

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                // Orientacja pozioma (maxWidth > maxHeight), mieszcząca się też na ekranie pionowym
                Box(modifier = Modifier.size(360.dp, 240.dp)) {
                    SnakeGameScreen(viewModel = viewModel)
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Nowy rekord!").assertIsDisplayed()
        composeRule.onNodeWithText("Imię gracza").performTextInput("MistrzUI")
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Zapisz").performClick()
        composeRule.mainClock.advanceTimeByFrame()

        assertNull(viewModel.state.value.pendingHighScore)
        assertEquals("MistrzUI", viewModel.state.value.highScores.first().name)
        assertEquals(888, viewModel.state.value.highScores.first().score)
    }

    @Test
    fun gameScreen_campaignCompleteShowsCongratulations() {
        val viewModel = SnakeViewModel(app)
        viewModel.startGame(resetLevel = true)
        viewModel.updateStateForTest {
            it.copy(
                gameMode = GameMode.CAMPAIGN,
                gameStatus = GameStatus.CAMPAIGN_COMPLETE,
                score = 1230,
                pendingHighScore = null,
            )
        }

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            SnakeGameTheme(dynamicColor = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SnakeGameScreen(viewModel = viewModel)
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Gratulacje! Ukończyłeś Kampanię!").assertIsDisplayed()
        composeRule.onNodeWithText("Wynik końcowy: 1230").assertIsDisplayed()
    }
}
