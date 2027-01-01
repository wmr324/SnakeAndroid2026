package com.example.snakegame.model

import kotlin.random.Random

enum class TickSoundEvent {
    NONE,
    FOOD,
    BONUS,
    LEVEL_EXIT,
    GAME_OVER,
}

data class TickResult(
    val state: MainMenuState,
    val soundEvent: TickSoundEvent = TickSoundEvent.NONE,
    val vibrateMs: Long = 0L,
    val statsChanged: Boolean = false,
    val clearSavedGame: Boolean = false,
    val campaignJustCompleted: Boolean = false,
)

object SnakeGameEngine {

    fun isOpposite(a: Direction, b: Direction): Boolean = when (a) {
        Direction.UP -> b == Direction.DOWN
        Direction.DOWN -> b == Direction.UP
        Direction.LEFT -> b == Direction.RIGHT
        Direction.RIGHT -> b == Direction.LEFT
    }

    fun campaignMapForLevel(level: Int): MapType = when (level) {
        1 -> MapType.BOX
        2 -> MapType.TUNNEL
        3 -> MapType.MILL
        4 -> MapType.RAILS
        else -> MapType.APARTMENT
    }

    fun enqueueDirection(state: MainMenuState, newDir: Direction): MainMenuState {
        if (state.gameStatus != GameStatus.RUNNING && state.gameStatus != GameStatus.WAITING) {
            return state
        }

        val newStatus = if (state.gameStatus == GameStatus.WAITING) GameStatus.RUNNING else state.gameStatus
        val referenceDir = state.directionQueue.lastOrNull() ?: state.direction

        if (!isOpposite(newDir, referenceDir) && newDir != referenceDir && state.directionQueue.size < 2) {
            val newQueue = state.directionQueue + newDir
            return state.copy(
                directionQueue = newQueue,
                nextDirection = newQueue.first(),
                gameStatus = newStatus,
            )
        }

        return if (newStatus != state.gameStatus) {
            state.copy(gameStatus = newStatus)
        } else {
            state
        }
    }

    fun stepTick(state: MainMenuState, random: Random = Random.Default): TickResult {
        if (state.gameStatus != GameStatus.RUNNING) {
            return TickResult(state)
        }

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

        val head = state.snake.firstOrNull() ?: return TickResult(state)
        val rawHead = when (dir) {
            Direction.UP -> Position(head.x, head.y - 1)
            Direction.DOWN -> Position(head.x, head.y + 1)
            Direction.LEFT -> Position(head.x - 1, head.y)
            Direction.RIGHT -> Position(head.x + 1, head.y)
        }

        val obstacles = state.mapType.getObstacles(state.cols, state.rows)
        val newHead = Position(
            x = (rawHead.x + state.cols) % state.cols,
            y = (rawHead.y + state.rows) % state.rows,
        )

        // Obsługa timera bonusu przed sprawdzeniem zjedzenia
        var currentBonus = state.bonusFood
        var currentTimer = state.bonusTimer
        if (currentBonus != null) {
            currentTimer--
            if (currentTimer <= 0) {
                currentBonus = null
                currentTimer = 0
            }
        }

        val ateFood = newHead == state.food
        val ateBonus = currentBonus != null &&
            newHead.x in currentBonus.x..(currentBonus.x + 1) &&
            newHead.y in currentBonus.y..(currentBonus.y + 1)

        // Jeśli wąż nie rośnie w tym ticku, ostatni segment ogona zwalnia swoje pole
        val bodyToCheck = if (ateFood || ateBonus) state.snake else state.snake.dropLast(1)

        // Kolizje z przeszkodami lub własnym ciałem
        if (obstacles.contains(newHead) || bodyToCheck.contains(newHead)) {
            val currentTop = state.highScores
            val qualifiesForTop = state.score > 0 && (currentTop.size < 5 || state.score > currentTop.last().score)
            val isBestRecord = state.score > (currentTop.firstOrNull()?.score ?: 0)
            return TickResult(
                state = state.copy(
                    gameStatus = GameStatus.GAME_OVER,
                    pendingHighScore = if (qualifiesForTop) state.score else null,
                    isNewBestRecord = qualifiesForTop && isBestRecord,
                ),
                soundEvent = TickSoundEvent.GAME_OVER,
                vibrateMs = 150L,
                clearSavedGame = true,
            )
        }

        // Wejście w portal wyjścia z poziomu (tylko w trybie kampanii, po 20 punktach)
        if (state.gameMode == GameMode.CAMPAIGN && state.levelExit != null && newHead == state.levelExit) {
            if (state.campaignLevel >= 5) {
                val finalScore = state.score + 500
                val currentTop = state.highScores
                val qualifiesForTop = finalScore > 0 && (currentTop.size < 5 || finalScore > currentTop.last().score)
                val isBestRecord = finalScore > (currentTop.firstOrNull()?.score ?: 0)

                val newMaxLen = maxOf(state.maxSnakeLength, state.snake.size)
                val newCampStat = state.campaignsCompleted + 1

                return TickResult(
                    state = state.copy(
                        gameStatus = GameStatus.CAMPAIGN_COMPLETE,
                        campaignCompleted = true,
                        score = finalScore,
                        pendingHighScore = if (qualifiesForTop) finalScore else null,
                        isNewBestRecord = qualifiesForTop && isBestRecord,
                        levelExit = null,
                        bonusFood = null,
                        bonusTimer = 0,
                        maxSnakeLength = newMaxLen,
                        campaignsCompleted = newCampStat,
                    ),
                    soundEvent = TickSoundEvent.LEVEL_EXIT,
                    vibrateMs = 100L,
                    statsChanged = true,
                    clearSavedGame = true,
                    campaignJustCompleted = true,
                )
            } else {
                val nextLevel = state.campaignLevel + 1
                val nextMap = campaignMapForLevel(nextLevel)
                val newObs = nextMap.getObstacles(state.cols, state.rows)
                val newSnake = nextMap.getInitialSnake()
                val newFood = spawnFood(newSnake, state.cols, state.rows, newObs, random = random)
                return TickResult(
                    state = state.copy(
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
                        gameStatus = GameStatus.WAITING,
                    ),
                    soundEvent = TickSoundEvent.LEVEL_EXIT,
                    vibrateMs = 100L,
                )
            }
        }

        val newSnake = buildList(state.snake.size + 1) {
            add(newHead)
            if (ateFood || ateBonus) {
                addAll(state.snake)
            } else {
                addAll(state.snake.dropLast(1))
            }
        }

        var newFood = state.food
        var newBonus = currentBonus
        var newTimer = currentTimer
        var newExit = state.levelExit
        var eatenCount = state.foodEatenCount
        var newScore = state.score
        var soundEvent = TickSoundEvent.NONE
        var vibrateMs = 0L

        val occupiedForSpawns = buildList(newSnake.size + obstacles.size) {
            addAll(newSnake)
            addAll(obstacles)
        }

        if (ateFood) {
            soundEvent = TickSoundEvent.FOOD
            vibrateMs = 50L
            eatenCount++
            newScore += 10 * state.snakeSpeed.multiplier

            val foodExclude = bonusCells(newBonus) + listOfNotNull(newExit)
            newFood = spawnFood(occupiedForSpawns, state.cols, state.rows, emptyList(), foodExclude, random)

            // Co 5 zjedzonych punktów pojawia się duży bonus 2x2
            if (eatenCount > 0 && eatenCount % 5 == 0 && newBonus == null) {
                val bonusExclude = listOfNotNull(newFood, newExit)
                newBonus = spawnBonus2x2(occupiedForSpawns, state.cols, state.rows, bonusExclude, random)
                if (newBonus != null) {
                    newTimer = 50 // ticki zanim zniknie
                }
            }

            // Po 20 zjedzonych punktach pojawia się portal przejścia na kolejny poziom (tylko w kampanii)
            if (state.gameMode == GameMode.CAMPAIGN && eatenCount >= 20 && newExit == null) {
                val exitExclude = listOf(newFood) + bonusCells(newBonus)
                newExit = spawnFood(occupiedForSpawns, state.cols, state.rows, emptyList(), exitExclude, random)
            }
        }

        if (ateBonus) {
            soundEvent = TickSoundEvent.BONUS
            vibrateMs = 80L
            val bonusPoints = currentTimer * 5 * state.snakeSpeed.multiplier
            newScore += if (bonusPoints > 20) bonusPoints else 50
            newBonus = null
            newTimer = 0
        }

        val newMaxLen = maxOf(state.maxSnakeLength, newSnake.size)
        val newFoodStat = state.totalFoodEaten + if (ateFood) 1 else 0
        val newBonusStat = state.totalBonusCollected + if (ateBonus) 1 else 0
        val statsChanged = ateFood || ateBonus || newMaxLen != state.maxSnakeLength

        return TickResult(
            state = state.copy(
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
            ),
            soundEvent = soundEvent,
            vibrateMs = vibrateMs,
            statsChanged = statsChanged,
        )
    }

    fun bonusCells(bonus: Position?): List<Position> {
        if (bonus == null) return emptyList()
        return listOf(
            Position(bonus.x, bonus.y),
            Position(bonus.x + 1, bonus.y),
            Position(bonus.x, bonus.y + 1),
            Position(bonus.x + 1, bonus.y + 1),
        )
    }

    fun spawnFood(
        snake: List<Position>,
        cols: Int,
        rows: Int,
        obstacles: List<Position>,
        extraExclude: List<Position> = emptyList(),
        random: Random = Random.Default,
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
        return if (candidates.isEmpty()) Position(0, 0) else candidates[random.nextInt(candidates.size)]
    }

    fun spawnBonus2x2(
        occupied: List<Position>,
        cols: Int,
        rows: Int,
        extraExclude: List<Position> = emptyList(),
        random: Random = Random.Default,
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
        return if (candidates.isEmpty()) null else candidates[random.nextInt(candidates.size)]
    }
}
