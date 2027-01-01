package com.example.snakegame

import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.HighScoreEntry
import com.example.snakegame.model.MainMenuState
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.model.SnakeGameEngine
import com.example.snakegame.model.SnakeSpeed
import com.example.snakegame.model.TickSoundEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnakeGameEngineTest {

    private fun runningState(
        snake: List<Position> = listOf(Position(10, 12), Position(10, 13), Position(10, 14)),
        direction: Direction = Direction.UP,
        food: Position = Position(2, 2),
        mapType: MapType = MapType.OPEN,
        gameMode: GameMode = GameMode.NORMAL,
        campaignLevel: Int = 1,
        score: Int = 0,
        foodEatenCount: Int = 0,
        bonusFood: Position? = null,
        bonusTimer: Int = 0,
        levelExit: Position? = null,
        speed: SnakeSpeed = SnakeSpeed.NORMAL,
        highScores: List<HighScoreEntry> = MainMenuState().highScores,
    ): MainMenuState = MainMenuState(
        currentScreen = GameScreen.GAME,
        gameStatus = GameStatus.RUNNING,
        gameMode = gameMode,
        campaignLevel = campaignLevel,
        mapType = mapType,
        snake = snake,
        direction = direction,
        nextDirection = direction,
        food = food,
        score = score,
        foodEatenCount = foodEatenCount,
        bonusFood = bonusFood,
        bonusTimer = bonusTimer,
        levelExit = levelExit,
        snakeSpeed = speed,
        highScores = highScores,
        maxSnakeLength = maxOf(3, snake.size),
    )

    @Test
    fun isOpposite_allDirectionPairs() {
        assertTrue(SnakeGameEngine.isOpposite(Direction.UP, Direction.DOWN))
        assertTrue(SnakeGameEngine.isOpposite(Direction.DOWN, Direction.UP))
        assertTrue(SnakeGameEngine.isOpposite(Direction.LEFT, Direction.RIGHT))
        assertTrue(SnakeGameEngine.isOpposite(Direction.RIGHT, Direction.LEFT))
        assertFalse(SnakeGameEngine.isOpposite(Direction.UP, Direction.LEFT))
        assertFalse(SnakeGameEngine.isOpposite(Direction.UP, Direction.UP))
    }

    @Test
    fun campaignMapForLevel_mapsAllFiveLevels() {
        assertEquals(MapType.BOX, SnakeGameEngine.campaignMapForLevel(1))
        assertEquals(MapType.TUNNEL, SnakeGameEngine.campaignMapForLevel(2))
        assertEquals(MapType.MILL, SnakeGameEngine.campaignMapForLevel(3))
        assertEquals(MapType.RAILS, SnakeGameEngine.campaignMapForLevel(4))
        assertEquals(MapType.APARTMENT, SnakeGameEngine.campaignMapForLevel(5))
        assertEquals(MapType.APARTMENT, SnakeGameEngine.campaignMapForLevel(99))
    }

    @Test
    fun enqueueDirection_allowsQuickUTurnInSingleTick() {
        val waiting = runningState().copy(gameStatus = GameStatus.WAITING)

        val afterRight = SnakeGameEngine.enqueueDirection(waiting, Direction.RIGHT)
        val afterDown = SnakeGameEngine.enqueueDirection(afterRight, Direction.DOWN)

        assertEquals(GameStatus.RUNNING, afterDown.gameStatus)
        assertEquals(listOf(Direction.RIGHT, Direction.DOWN), afterDown.directionQueue)

        val tick1 = SnakeGameEngine.stepTick(afterDown, Random(42))
        assertEquals(Direction.RIGHT, tick1.state.direction)
        assertEquals(Position(11, 12), tick1.state.snake.first())
        assertEquals(listOf(Direction.DOWN), tick1.state.directionQueue)

        val tick2 = SnakeGameEngine.stepTick(tick1.state, Random(42))
        assertEquals(Direction.DOWN, tick2.state.direction)
        assertEquals(Position(11, 13), tick2.state.snake.first())
        assertTrue(tick2.state.directionQueue.isEmpty())
        assertEquals(GameStatus.RUNNING, tick2.state.gameStatus)
    }

    @Test
    fun enqueueDirection_rejectsDirectOppositeTurn() {
        val state = runningState(direction = Direction.UP)
        val updated = SnakeGameEngine.enqueueDirection(state, Direction.DOWN)

        assertTrue(updated.directionQueue.isEmpty())
        assertEquals(Direction.UP, updated.nextDirection)
    }

    @Test
    fun enqueueDirection_capsQueueAtTwoAndIgnoresDuplicates() {
        val state = runningState(direction = Direction.UP)
        val s1 = SnakeGameEngine.enqueueDirection(state, Direction.RIGHT)
        val s1Dup = SnakeGameEngine.enqueueDirection(s1, Direction.RIGHT)
        assertEquals(listOf(Direction.RIGHT), s1Dup.directionQueue)

        val s2 = SnakeGameEngine.enqueueDirection(s1Dup, Direction.DOWN)
        val s3Overflow = SnakeGameEngine.enqueueDirection(s2, Direction.LEFT)
        assertEquals(listOf(Direction.RIGHT, Direction.DOWN), s3Overflow.directionQueue)
    }

    @Test
    fun enqueueDirection_pressingCurrentDirectionStartsWaitingGame() {
        val waiting = runningState(direction = Direction.UP).copy(gameStatus = GameStatus.WAITING)
        val started = SnakeGameEngine.enqueueDirection(waiting, Direction.UP)

        assertEquals(GameStatus.RUNNING, started.gameStatus)
        assertTrue(started.directionQueue.isEmpty())
    }

    @Test
    fun enqueueDirection_ignoresInputWhenPausedGameOverOrIdle() {
        for (status in listOf(GameStatus.PAUSED, GameStatus.GAME_OVER, GameStatus.CAMPAIGN_COMPLETE, GameStatus.IDLE)) {
            val state = runningState().copy(gameStatus = status)
            assertEquals(state, SnakeGameEngine.enqueueDirection(state, Direction.RIGHT))
        }
    }

    @Test
    fun stepTick_noOpWhenNotRunningOrSnakeEmpty() {
        for (status in listOf(GameStatus.IDLE, GameStatus.WAITING, GameStatus.PAUSED, GameStatus.GAME_OVER, GameStatus.CAMPAIGN_COMPLETE)) {
            val state = runningState().copy(gameStatus = status)
            val result = SnakeGameEngine.stepTick(state, Random(1))
            assertEquals(state, result.state)
            assertEquals(TickSoundEvent.NONE, result.soundEvent)
        }

        val emptySnake = runningState(snake = emptyList())
        val emptyResult = SnakeGameEngine.stepTick(emptySnake, Random(1))
        assertEquals(emptySnake, emptyResult.state)
    }

    @Test
    fun stepTick_allowsMovingIntoVacatingTailCell() {
        // 4-segmentowa pętla 2x2: głowa (5,5) idzie w lewo na pole ogona (4,5)
        val loopSnake = listOf(
            Position(5, 5),
            Position(5, 6),
            Position(4, 6),
            Position(4, 5),
        )
        val state = runningState(snake = loopSnake, direction = Direction.LEFT, food = Position(0, 0))

        val result = SnakeGameEngine.stepTick(state, Random(1))

        assertEquals(GameStatus.RUNNING, result.state.gameStatus)
        assertEquals(Position(4, 5), result.state.snake.first())
        assertEquals(4, result.state.snake.size)
        assertFalse(result.statsChanged)
    }

    @Test
    fun stepTick_growingOnTailCellCausesCollision() {
        // Jeśli wąż rośnie (zjada bonus 2x2 pokrywający pole ogona), ogon nie znika -> kolizja
        val loopSnake = listOf(
            Position(5, 5),
            Position(5, 6),
            Position(4, 6),
            Position(4, 5),
        )
        val state = runningState(
            snake = loopSnake,
            direction = Direction.LEFT,
            bonusFood = Position(3, 4), // obejmuje (4,5)
            bonusTimer = 10,
        )

        val result = SnakeGameEngine.stepTick(state, Random(1))

        assertEquals(GameStatus.GAME_OVER, result.state.gameStatus)
    }

    @Test
    fun stepTick_bodyCollisionTriggersGameOverAndTop5Qualification() {
        val snake = listOf(
            Position(5, 5),
            Position(6, 5),
            Position(6, 6),
            Position(5, 6),
            Position(4, 6),
        )

        // Nowy rekord (#1 > 500)
        val best = SnakeGameEngine.stepTick(runningState(snake = snake, direction = Direction.DOWN, score = 600), Random(1))
        assertEquals(GameStatus.GAME_OVER, best.state.gameStatus)
        assertEquals(TickSoundEvent.GAME_OVER, best.soundEvent)
        assertTrue(best.clearSavedGame)
        assertEquals(600, best.state.pendingHighScore)
        assertTrue(best.state.isNewBestRecord)

        // Kwalifikuje się do TOP 5 (250 > 50), ale nie bije rekordu (250 <= 500)
        val top5 = SnakeGameEngine.stepTick(runningState(snake = snake, direction = Direction.DOWN, score = 250), Random(1))
        assertEquals(250, top5.state.pendingHighScore)
        assertFalse(top5.state.isNewBestRecord)

        // Za niski wynik (<= 50) nie kwalifikuje się do TOP 5
        val low = SnakeGameEngine.stepTick(runningState(snake = snake, direction = Direction.DOWN, score = 40), Random(1))
        assertNull(low.state.pendingHighScore)
        assertFalse(low.state.isNewBestRecord)

        // Wynik 0 nigdy nie kwalifikuje się nawet przy pustej tablicy wyników
        val zero = SnakeGameEngine.stepTick(
            runningState(snake = snake, direction = Direction.DOWN, score = 0, highScores = emptyList()),
            Random(1),
        )
        assertNull(zero.state.pendingHighScore)
    }

    @Test
    fun stepTick_wrapsAroundAllFourEdgesOnOpenMap() {
        val left = SnakeGameEngine.stepTick(
            runningState(snake = listOf(Position(0, 5), Position(1, 5), Position(2, 5)), direction = Direction.LEFT),
            Random(1),
        )
        assertEquals(Position(19, 5), left.state.snake.first())

        val right = SnakeGameEngine.stepTick(
            runningState(snake = listOf(Position(19, 5), Position(18, 5), Position(17, 5)), direction = Direction.RIGHT),
            Random(1),
        )
        assertEquals(Position(0, 5), right.state.snake.first())

        val up = SnakeGameEngine.stepTick(
            runningState(snake = listOf(Position(5, 0), Position(5, 1), Position(5, 2)), direction = Direction.UP),
            Random(1),
        )
        assertEquals(Position(5, 24), up.state.snake.first())

        val down = SnakeGameEngine.stepTick(
            runningState(snake = listOf(Position(5, 24), Position(5, 23), Position(5, 22)), direction = Direction.DOWN),
            Random(1),
        )
        assertEquals(Position(5, 0), down.state.snake.first())
    }

    @Test
    fun stepTick_obstacleCollisionTriggersGameOverOnBoxMap() {
        val state = runningState(
            snake = listOf(Position(5, 1), Position(5, 2), Position(5, 3)),
            direction = Direction.UP,
            mapType = MapType.BOX,
        )

        val result = SnakeGameEngine.stepTick(state, Random(1))

        assertEquals(GameStatus.GAME_OVER, result.state.gameStatus)
        assertEquals(TickSoundEvent.GAME_OVER, result.soundEvent)
    }

    @Test
    fun stepTick_foodScoreScalesWithSpeedMultiplier() {
        for (speed in SnakeSpeed.entries) {
            val state = runningState(
                snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
                direction = Direction.UP,
                food = Position(10, 9),
                speed = speed,
            )
            val result = SnakeGameEngine.stepTick(state, Random(1))
            assertEquals(10 * speed.multiplier, result.state.score)
        }
    }

    @Test
    fun stepTick_eatingFifthFoodSpawnsBonusAndUpdatesStats() {
        val state = runningState(
            snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
            direction = Direction.UP,
            food = Position(10, 9),
            foodEatenCount = 4,
            speed = SnakeSpeed.NORMAL, // multiplier = 2
        )

        val result = SnakeGameEngine.stepTick(state, Random(7))

        assertEquals(GameStatus.RUNNING, result.state.gameStatus)
        assertEquals(TickSoundEvent.FOOD, result.soundEvent)
        assertEquals(20, result.state.score)
        assertEquals(4, result.state.snake.size)
        assertEquals(5, result.state.foodEatenCount)
        assertEquals(1, result.state.totalFoodEaten)
        assertNotNull(result.state.bonusFood)
        assertEquals(50, result.state.bonusTimer)
        assertTrue(result.statsChanged)

        // Nowy bonus i nowe jedzenie nie mogą nachodzić na siebie ani na węża
        val bonusCells = SnakeGameEngine.bonusCells(result.state.bonusFood).toSet()
        assertFalse(result.state.food in bonusCells)
        assertTrue(result.state.snake.none { it in bonusCells })
        assertFalse(result.state.food in result.state.snake)
    }

    @Test
    fun stepTick_eatingBonusAwardsPointsAndMinimumFallback() {
        val state = runningState(
            snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
            direction = Direction.UP,
            bonusFood = Position(9, 8), // zajmuje (9,8), (10,8), (9,9), (10,9)
            bonusTimer = 21, // po dekrementacji 20 -> 20 * 5 * 2 = 200 pkt
            speed = SnakeSpeed.NORMAL,
        )

        val result = SnakeGameEngine.stepTick(state, Random(3))

        assertEquals(TickSoundEvent.BONUS, result.soundEvent)
        assertEquals(200, result.state.score)
        assertNull(result.state.bonusFood)
        assertEquals(0, result.state.bonusTimer)
        assertEquals(1, result.state.totalBonusCollected)
        assertEquals(4, result.state.snake.size)
        assertTrue(result.statsChanged)

        // Minimalny bonus (timer po dekrementacji = 1, SLOW multiplier = 1 -> 5 <= 20 -> fallback 50 pkt)
        val lowBonusState = runningState(
            snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
            direction = Direction.UP,
            bonusFood = Position(9, 8),
            bonusTimer = 2,
            speed = SnakeSpeed.SLOW,
        )
        val lowBonusResult = SnakeGameEngine.stepTick(lowBonusState, Random(3))
        assertEquals(50, lowBonusResult.state.score)
    }

    @Test
    fun stepTick_bonusExpiresWhenTimerReachesZero() {
        val state = runningState(
            bonusFood = Position(2, 2),
            bonusTimer = 1,
        )

        val result = SnakeGameEngine.stepTick(state, Random(3))

        assertNull(result.state.bonusFood)
        assertEquals(0, result.state.bonusTimer)
    }

    @Test
    fun stepTick_campaignSpawnsExitAt20FoodAndAdvancesLevel() {
        val state = runningState(
            snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
            direction = Direction.UP,
            food = Position(10, 9),
            gameMode = GameMode.CAMPAIGN,
            mapType = MapType.BOX,
            campaignLevel = 1,
            foodEatenCount = 19,
        )

        val ateTwentieth = SnakeGameEngine.stepTick(state, Random(11))
        assertNotNull(ateTwentieth.state.levelExit)
        assertFalse(ateTwentieth.state.levelExit in ateTwentieth.state.snake)

        val beforeExit = ateTwentieth.state.copy(
            snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
            direction = Direction.UP,
            nextDirection = Direction.UP,
            levelExit = Position(10, 9),
        )
        val enteredExit = SnakeGameEngine.stepTick(beforeExit, Random(11))

        assertEquals(2, enteredExit.state.campaignLevel)
        assertEquals(MapType.TUNNEL, enteredExit.state.mapType)
        assertEquals(GameStatus.WAITING, enteredExit.state.gameStatus)
        assertNull(enteredExit.state.levelExit)
        assertEquals(0, enteredExit.state.foodEatenCount)
    }

    @Test
    fun stepTick_normalModeDoesNotSpawnExitAt20Food() {
        val state = runningState(
            snake = listOf(Position(10, 10), Position(10, 11), Position(10, 12)),
            direction = Direction.UP,
            food = Position(10, 9),
            gameMode = GameMode.NORMAL,
            foodEatenCount = 19,
        )

        val result = SnakeGameEngine.stepTick(state, Random(11))
        assertNull(result.state.levelExit)
    }

    @Test
    fun stepTick_campaignLevel5ExitCompletesCampaignWith500Bonus() {
        val state = runningState(
            snake = listOf(Position(5, 17), Position(5, 18), Position(5, 19)),
            direction = Direction.UP,
            gameMode = GameMode.CAMPAIGN,
            mapType = MapType.APARTMENT,
            campaignLevel = 5,
            score = 400,
            levelExit = Position(5, 16),
        )

        val result = SnakeGameEngine.stepTick(state, Random(5))

        assertEquals(GameStatus.CAMPAIGN_COMPLETE, result.state.gameStatus)
        assertTrue(result.state.campaignCompleted)
        assertTrue(result.campaignJustCompleted)
        assertTrue(result.clearSavedGame)
        assertEquals(900, result.state.score)
        assertEquals(900, result.state.pendingHighScore)
        assertTrue(result.state.isNewBestRecord)
        assertEquals(1, result.state.campaignsCompleted)
    }

    @Test
    fun spawnFood_avoidsBlockedCellsAndFallsBackWhenBoardFull() {
        val occupied = buildList {
            for (x in 0 until 3) {
                for (y in 0 until 3) {
                    if (x != 2 || y != 1) add(Position(x, y))
                }
            }
        }
        val onlyFree = SnakeGameEngine.spawnFood(occupied, cols = 3, rows = 3, obstacles = emptyList(), random = Random(1))
        assertEquals(Position(2, 1), onlyFree)

        val completelyFull = occupied + Position(2, 1)
        val fallback = SnakeGameEngine.spawnFood(completelyFull, cols = 3, rows = 3, obstacles = emptyList(), random = Random(1))
        assertEquals(Position(0, 0), fallback)
    }

    @Test
    fun spawnBonus2x2_respectsBoundsBlockedCellsAndReturnsNullWhenNoSpace() {
        val bonus = SnakeGameEngine.spawnBonus2x2(
            occupied = listOf(Position(0, 0)),
            cols = 3,
            rows = 3,
            random = Random(1),
        )
        assertNotNull(bonus)
        val cells = SnakeGameEngine.bonusCells(bonus)
        assertEquals(4, cells.size)
        assertTrue(cells.all { it.x in 0 until 3 && it.y in 0 until 3 })
        assertFalse(Position(0, 0) in cells)

        // Zablokowanie środka (1,1) na planszy 3x3 uniemożliwia wstawienie żadnego kwadratu 2x2
        val noSpace = SnakeGameEngine.spawnBonus2x2(
            occupied = listOf(Position(1, 1)),
            cols = 3,
            rows = 3,
            random = Random(1),
        )
        assertNull(noSpace)
        assertTrue(SnakeGameEngine.bonusCells(null).isEmpty())
    }
}
