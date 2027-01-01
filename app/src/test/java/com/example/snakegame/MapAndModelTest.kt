package com.example.snakegame

import androidx.compose.ui.graphics.Color
import com.example.snakegame.audio.SoundEffect
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.MainMenuState
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.model.SnakeSkin
import com.example.snakegame.model.SnakeSpeed
import com.example.snakegame.model.defaultHighScores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapAndModelTest {

    private val cols = 20
    private val rows = 25

    @Test
    fun allMaps_obstaclesWithinBoardBounds() {
        for (map in MapType.entries) {
            val obstacles = map.getObstacles(cols, rows)
            for (pos in obstacles) {
                assertTrue("Obstacle $pos out of x bounds on $map", pos.x in 0 until cols)
                assertTrue("Obstacle $pos out of y bounds on $map", pos.y in 0 until rows)
            }
        }
    }

    @Test
    fun allMaps_initialSnakeValidAndSafeFromObstacles() {
        for (map in MapType.entries) {
            val snake = map.getInitialSnake()
            val obstacles = map.getObstacles(cols, rows).toSet()

            assertEquals("Initial snake should have 3 segments on $map", 3, snake.size)
            assertEquals("Initial snake segments must be distinct on $map", snake.size, snake.toSet().size)

            for (seg in snake) {
                assertTrue("Segment $seg out of bounds on $map", seg.x in 0 until cols && seg.y in 0 until rows)
                assertFalse("Segment $seg overlaps obstacle on $map", seg in obstacles)
            }

            // Pierwszy ruch domyślnie w górę — pole nad głową musi być wolne
            val head = snake.first()
            val ahead = Position(head.x, (head.y - 1 + rows) % rows)
            assertFalse("Cell directly ahead $ahead of head is blocked on $map", ahead in obstacles)

            // Segmenty powinny być ciągłe (pionowo w dół od głowy)
            assertEquals(Position(head.x, head.y + 1), snake[1])
            assertEquals(Position(head.x, head.y + 2), snake[2])
        }
    }

    @Test
    fun mapType_openHasNoObstaclesAndOthersHaveObstacles() {
        assertTrue(MapType.OPEN.getObstacles(cols, rows).isEmpty())
        for (map in MapType.entries.filter { it != MapType.OPEN }) {
            assertTrue("Expected obstacles on $map", map.getObstacles(cols, rows).isNotEmpty())
        }
    }

    @Test
    fun mapType_nextAndPreviousCycleAndAreInverses() {
        var current = MapType.entries.first()
        val visited = mutableListOf<MapType>()
        repeat(MapType.entries.size) {
            visited.add(current)
            assertEquals(current, current.next().previous())
            assertEquals(current, current.previous().next())
            current = current.next()
        }
        assertEquals(MapType.entries, visited)
        assertEquals(MapType.entries.first(), current)
    }

    @Test
    fun mapType_allHaveNonBlankMetadata() {
        for (map in MapType.entries) {
            assertTrue(map.displayName.isNotBlank())
            assertTrue(map.description.isNotBlank())
        }
    }

    @Test
    fun snakeSpeed_cycleAndMonotonicProperties() {
        assertEquals(SnakeSpeed.NORMAL, SnakeSpeed.SLOW.next())
        assertEquals(SnakeSpeed.FAST, SnakeSpeed.NORMAL.next())
        assertEquals(SnakeSpeed.TURBO, SnakeSpeed.FAST.next())
        assertEquals(SnakeSpeed.SLOW, SnakeSpeed.TURBO.next())

        val ordered = listOf(SnakeSpeed.SLOW, SnakeSpeed.NORMAL, SnakeSpeed.FAST, SnakeSpeed.TURBO)
        for (i in 0 until ordered.lastIndex) {
            assertTrue(ordered[i].delayMs > ordered[i + 1].delayMs)
            assertTrue(ordered[i].multiplier < ordered[i + 1].multiplier)
        }
    }

    @Test
    fun snakeSkin_cycleAndColors() {
        var skin = SnakeSkin.entries.first()
        val visited = mutableListOf<SnakeSkin>()
        repeat(SnakeSkin.entries.size) {
            visited.add(skin)
            assertEquals(Color(0xFF1F2E1F), skin.getBodyColor(isNokia = true))
            skin = skin.next()
        }
        assertEquals(SnakeSkin.entries, visited)
        assertEquals(SnakeSkin.entries.first(), skin)

        val nonNokiaColors = SnakeSkin.entries.map { it.getBodyColor(isNokia = false) }.toSet()
        assertEquals(SnakeSkin.entries.size, nonNokiaColors.size)
    }

    @Test
    fun appTheme_cycleAndDisplayNames() {
        assertEquals(AppTheme.LIGHT, AppTheme.DARK.next())
        assertEquals(AppTheme.NOKIA, AppTheme.LIGHT.next())
        assertEquals(AppTheme.DARK, AppTheme.NOKIA.next())
        for (theme in AppTheme.entries) {
            assertTrue(theme.displayName.isNotBlank())
        }
    }

    @Test
    fun mainMenuState_currentMenuItemsForAllScreens() {
        val mainWithoutSave = MainMenuState(currentScreen = GameScreen.MAIN_MENU, hasSavedGame = false)
        assertEquals(
            listOf("Nowa gra", "Najlepsze wyniki", "Ustawienia", "Pomoc", "Wyjdź"),
            mainWithoutSave.currentMenuItems,
        )

        val mainWithSave = mainWithoutSave.copy(hasSavedGame = true)
        assertEquals("Kontynuuj", mainWithSave.currentMenuItems.first())
        assertEquals(6, mainWithSave.currentMenuItems.size)

        val newGameMenu = MainMenuState(
            currentScreen = GameScreen.NEW_GAME_MENU,
            selectedNormalMap = MapType.TUNNEL,
        )
        assertEquals(
            listOf("Tryb Normalny (Tunel)", "Kampania (5 poziomów)", "Powrót do menu"),
            newGameMenu.currentMenuItems,
        )

        val mapSelect = MainMenuState(
            currentScreen = GameScreen.NORMAL_MAP_SELECT,
            selectedNormalMap = MapType.MILL,
        )
        assertEquals(
            listOf("Mapa: Młyn", "Rozpocznij grę", "Powrót"),
            mapSelect.currentMenuItems,
        )

        val highScores = MainMenuState(currentScreen = GameScreen.HIGH_SCORES)
        assertEquals(listOf("Wyczyść wyniki", "Powrót do menu"), highScores.currentMenuItems)

        val help = MainMenuState(currentScreen = GameScreen.HELP)
        assertEquals(listOf("Powrót do menu"), help.currentMenuItems)

        val runningGame = MainMenuState(currentScreen = GameScreen.GAME, gameStatus = GameStatus.RUNNING)
        assertTrue(runningGame.currentMenuItems.isEmpty())

        val pausedGame = MainMenuState(currentScreen = GameScreen.GAME, gameStatus = GameStatus.PAUSED)
        assertEquals(
            listOf("Kontynuuj", "Nowa gra", "Ustawienia", "Wyjdź do menu głównego"),
            pausedGame.currentMenuItems,
        )
    }

    @Test
    fun mainMenuState_settingsLabelsReflectTogglesAndGoldSkinLock() {
        val lockedGold = MainMenuState(
            currentScreen = GameScreen.SETTINGS,
            soundEnabled = false,
            vibrationEnabled = false,
            showKeypad = false,
            showDpad = false,
            snakeSpeed = SnakeSpeed.TURBO,
            appTheme = AppTheme.NOKIA,
            snakeSkin = SnakeSkin.GOLD,
            campaignCompleted = false,
        )
        assertEquals(
            listOf(
                "Dźwięk: Wyłączony",
                "Wibracje: Wyłączone",
                "Klawiatura: Ukryta",
                "D-Pad: Ukryty",
                "Szybkość: Turbo",
                "Motyw: Nokia 3310 (2-kolorowy)",
                "Skórka węża: Złoty (Zablokowana)",
                "Powrót do menu",
            ),
            lockedGold.currentMenuItems,
        )

        val unlockedGold = lockedGold.copy(campaignCompleted = true)
        assertEquals("Skórka węża: Złoty", unlockedGold.currentMenuItems[6])

        val fromPause = unlockedGold.copy(settingsReturnToGame = true)
        assertEquals("Powrót do gry", fromPause.currentMenuItems.last())
    }

    @Test
    fun soundEffects_uiUsesToneGeneratorAndGameplayHasRawResources() {
        val uiEffects = setOf(SoundEffect.MENU_MOVE, SoundEffect.MENU_SELECT, SoundEffect.KEYPAD_PRESS)

        for (effect in SoundEffect.entries) {
            assertTrue("Fallback duration must be positive for $effect", effect.fallbackDurationMs > 0)
            if (effect in uiEffects) {
                assertNull("UI effect $effect should use ToneGenerator directly", effect.rawResId)
            } else {
                val resId = effect.rawResId
                assertTrue("Gameplay effect $effect should reference a valid R.raw resource", resId != null && resId != 0)
            }
        }
    }

    @Test
    fun defaultHighScores_areFiveSortedPositiveEntries() {
        val defaults = defaultHighScores()
        assertEquals(5, defaults.size)
        assertTrue(defaults.all { it.score > 0 && it.name.isNotBlank() })
        assertEquals(defaults.sortedByDescending { it.score }, defaults)
    }
}
