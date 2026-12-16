package com.example.snakegame.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.Position
import com.example.snakegame.model.SnakeSkin
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.ui.components.drawFigmaSnake
import com.example.snakegame.viewmodel.SnakeViewModel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

class FloatingEffect(
    val id: Long,
    val text: String,
    var x: Float,
    var y: Float,
    var alpha: Float = 1.0f,
    var life: Float = 1.0f
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float = 1.0f,
    val color: Color
)

@Composable
fun SnakeGameScreen(
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    val cols = state.cols // 20
    val rows = state.rows // 25

    val isNokia = state.appTheme == AppTheme.NOKIA

    // Kolory planszy i węża zależne od motywu i wybranej skórki
    val tileColor1 = if (isNokia) Color(0xFF9EAB86) else MaterialTheme.colorScheme.surfaceVariant
    val tileColor2 = if (isNokia) Color(0xFF909E78) else MaterialTheme.colorScheme.surface
    val obstacleColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF78909C)
    val foodColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFE53935)
    val bonusColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFFFD700)
    val exitColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF00E5FF)

    val snakeColor = if (state.snakeSkin == SnakeSkin.GOLD && !state.campaignCompleted) {
        SnakeSkin.PURPLE.getBodyColor(isNokia)
    } else {
        state.snakeSkin.getBodyColor(isNokia)
    }

    val snakeEyeScleraColor = if (isNokia) Color(0xFF9EAB86) else Color.White
    val snakeEyePupilColor = if (isNokia) Color(0xFF1F2E1F) else Color.Black

    // Przeszkody pobierane bezpośrednio z MapType
    val obstacles = remember(state.mapType, cols, rows) {
        state.mapType.getObstacles(cols, rows)
    }

    // Stan animacji węża
    var previousSnake by remember { mutableStateOf(state.snake) }
    var currentSnake by remember { mutableStateOf(state.snake) }
    var previousDirection by remember { mutableStateOf(state.direction) }
    var currentDirection by remember { mutableStateOf(state.direction) }
    val moveProgress = remember { Animatable(1f) }

    // Efekty cząsteczek i latających tekstów punktów
    val floatingEffects = remember { mutableStateListOf<FloatingEffect>() }
    val particles = remember { mutableStateListOf<Particle>() }
    val lastScoreState = remember { mutableIntStateOf(state.score) }
    val effectIdCounter = remember { mutableLongStateOf(0L) }

    LaunchedEffect(floatingEffects.isNotEmpty() || particles.isNotEmpty()) {
        if (floatingEffects.isNotEmpty() || particles.isNotEmpty()) {
            while (floatingEffects.isNotEmpty() || particles.isNotEmpty()) {
                withFrameNanos { _ ->
                    val fxIter = floatingEffects.iterator()
                    while (fxIter.hasNext()) {
                        val fx = fxIter.next()
                        fx.y -= 1.2f
                        fx.life -= 0.025f
                        fx.alpha = fx.life.coerceIn(0f, 1f)
                        if (fx.life <= 0f) fxIter.remove()
                    }
                    val pIter = particles.iterator()
                    while (pIter.hasNext()) {
                        val p = pIter.next()
                        p.x += p.vx
                        p.y += p.vy
                        p.vy += 0.15f // gravity
                        p.alpha -= 0.04f
                        if (p.alpha <= 0f) pIter.remove()
                    }
                }
            }
        }
    }

    LaunchedEffect(state.snake) {
        val isReset = state.gameStatus == GameStatus.WAITING ||
            state.snake.size < 2 ||
            currentSnake.size < 2 ||
            state.snake[1] != currentSnake[0]
        if (isReset) {
            previousSnake = state.snake
            currentSnake = state.snake
            previousDirection = state.direction
            currentDirection = state.direction
            moveProgress.snapTo(1f)
        } else {
            previousSnake = currentSnake
            previousDirection = currentDirection
            currentSnake = state.snake
            currentDirection = state.direction
            moveProgress.snapTo(0f)
            moveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (state.snakeSpeed.delayMs * 0.92f).toInt().coerceAtLeast(35),
                    easing = LinearEasing,
                ),
            )
        }
    }

    LaunchedEffect(state.gameStatus) {
        if (state.gameStatus == GameStatus.WAITING) {
            previousSnake = state.snake
            currentSnake = state.snake
            previousDirection = state.direction
            currentDirection = state.direction
            moveProgress.snapTo(1f)
            lastScoreState.intValue = state.score
        }
    }

    val gulpProgress = remember { Animatable(1f) }
    var lastSnakeLength by remember { mutableIntStateOf(state.snake.size) }
    LaunchedEffect(state.snake.size) {
        if (state.snake.size > lastSnakeLength) {
            gulpProgress.snapTo(0f)
            gulpProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        } else if (state.snake.size < lastSnakeLength) {
            gulpProgress.snapTo(1f)
        }
        lastSnakeLength = state.snake.size
    }

    val infiniteTransition = rememberInfiniteTransition(label = "snakeIdle")
    val wavePhase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "snakeWave",
    )

    val eyeBlinkScaleY = remember { Animatable(1f) }
    LaunchedEffect(state.gameStatus) {
        if (state.gameStatus == GameStatus.GAME_OVER || state.gameStatus == GameStatus.CAMPAIGN_COMPLETE) {
            eyeBlinkScaleY.snapTo(1f)
            return@LaunchedEffect
        }
        while (true) {
            delay(3100L)
            eyeBlinkScaleY.animateTo(0.10f, animationSpec = tween(75, easing = FastOutSlowInEasing))
            eyeBlinkScaleY.animateTo(1f, animationSpec = tween(95, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // Landscape layout: Side by side (Left: Board, Right: Info & Controls)
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GameBoardBox(
                    state = state,
                    cols = cols,
                    rows = rows,
                    isNokia = isNokia,
                    tileColor1 = tileColor1,
                    tileColor2 = tileColor2,
                    obstacleColor = obstacleColor,
                    foodColor = foodColor,
                    bonusColor = bonusColor,
                    exitColor = exitColor,
                    snakeColor = snakeColor,
                    snakeEyeScleraColor = snakeEyeScleraColor,
                    snakeEyePupilColor = snakeEyePupilColor,
                    obstacles = obstacles,
                    currentSnake = currentSnake,
                    previousSnake = previousSnake,
                    currentDirection = currentDirection,
                    previousDirection = previousDirection,
                    moveProgress = moveProgress.value,
                    wavePhase = wavePhase.value,
                    eyeBlinkScaleY = eyeBlinkScaleY.value,
                    gulpProgress = gulpProgress.value,
                    floatingEffects = floatingEffects,
                    particles = particles,
                    lastScoreState = lastScoreState,
                    effectIdCounter = effectIdCounter,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxHeight(0.95f)
                        .aspectRatio(20f / 25f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (state.gameMode == GameMode.NORMAL) "Tryb: Normalny" else "Kampania: ${state.campaignLevel}/5",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Wynik: ${state.score}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (state.bonusFood != null) {
                                    Text(
                                        text = "Bonus: ${state.bonusTimer}s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bonusColor
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = { viewModel.togglePause() },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(if (state.gameStatus == GameStatus.PAUSED) "Wznów" else "Pauza")
                            }
                            Button(
                                onClick = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Menu")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (state.showDpad) {
                        DpadControlView(
                            onChoose = {
                                if (state.gameStatus == GameStatus.PAUSED) {
                                    viewModel.handleSelection()
                                } else {
                                    viewModel.togglePause()
                                }
                            },
                            onBack = { viewModel.togglePause() },
                            onUp = { viewModel.changeDirection(Direction.UP) },
                            onDown = { viewModel.changeDirection(Direction.DOWN) },
                            onLeft = { viewModel.changeDirection(Direction.LEFT) },
                            onRight = { viewModel.changeDirection(Direction.RIGHT) }
                        )
                    }

                    if (state.showKeypad) {
                        KeypadView(onKeyClick = { key ->
                            if (key == "5") {
                                viewModel.togglePause()
                            } else {
                                viewModel.onActionClicked(key)
                            }
                        })
                    }
                }
            }
        } else {
            // Portrait layout: Stacked vertically (scrollable for 16:9, 4:3, 1:1 and short screens)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (state.gameMode == GameMode.NORMAL) "Tryb: Normalny" else "Kampania: Poziom ${state.campaignLevel}/5",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Wynik: ${state.score}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.bonusFood != null) {
                                Text(
                                    text = "Bonus: ${state.bonusTimer}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = bonusColor
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.togglePause() },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (state.gameStatus == GameStatus.PAUSED) "Wznów" else "Pauza")
                        }
                        Button(
                            onClick = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Menu")
                        }
                    }
                }

                GameBoardBox(
                    state = state,
                    cols = cols,
                    rows = rows,
                    isNokia = isNokia,
                    tileColor1 = tileColor1,
                    tileColor2 = tileColor2,
                    obstacleColor = obstacleColor,
                    foodColor = foodColor,
                    bonusColor = bonusColor,
                    exitColor = exitColor,
                    snakeColor = snakeColor,
                    snakeEyeScleraColor = snakeEyeScleraColor,
                    snakeEyePupilColor = snakeEyePupilColor,
                    obstacles = obstacles,
                    currentSnake = currentSnake,
                    previousSnake = previousSnake,
                    currentDirection = currentDirection,
                    previousDirection = previousDirection,
                    moveProgress = moveProgress.value,
                    wavePhase = wavePhase.value,
                    eyeBlinkScaleY = eyeBlinkScaleY.value,
                    gulpProgress = gulpProgress.value,
                    floatingEffects = floatingEffects,
                    particles = particles,
                    lastScoreState = lastScoreState,
                    effectIdCounter = effectIdCounter,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(20f / 25f)
                )

                val pendingScore = state.pendingHighScore
                if ((state.gameStatus == GameStatus.GAME_OVER || state.gameStatus == GameStatus.CAMPAIGN_COMPLETE) && pendingScore != null) {
                    var playerName by remember(pendingScore) { mutableStateOf(state.lastPlayerName) }
                    AlertDialog(
                        onDismissRequest = { viewModel.dismissPendingHighScore() },
                        title = {
                            Text(
                                text = if (state.isNewBestRecord) "Nowy rekord!" else "Wynik w TOP 5!",
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Zdobyłeś $pendingScore pkt. Wpisz swoje imię na tablicę wyników:",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                OutlinedTextField(
                                    value = playerName,
                                    onValueChange = { if (it.length <= 16) playerName = it },
                                    label = { Text("Imię gracza") },
                                    placeholder = { Text("Gracz") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = { viewModel.submitHighScore(playerName) },
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        },
                        confirmButton = {
                            Button(onClick = { viewModel.submitHighScore(playerName) }) {
                                Text("Zapisz")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.dismissPendingHighScore() }) {
                                Text("Pomiń")
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.showDpad) {
                    DpadControlView(
                        onChoose = {
                            if (state.gameStatus == GameStatus.PAUSED) {
                                viewModel.handleSelection()
                            } else {
                                viewModel.togglePause()
                            }
                        },
                        onBack = { viewModel.togglePause() },
                        onUp = { viewModel.changeDirection(Direction.UP) },
                        onDown = { viewModel.changeDirection(Direction.DOWN) },
                        onLeft = { viewModel.changeDirection(Direction.LEFT) },
                        onRight = { viewModel.changeDirection(Direction.RIGHT) }
                    )
                }

                if (state.showKeypad) {
                    KeypadView(onKeyClick = { key ->
                        if (key == "5") {
                            viewModel.togglePause()
                        } else {
                            viewModel.onActionClicked(key)
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun GameBoardBox(
    state: com.example.snakegame.model.MainMenuState,
    cols: Int,
    rows: Int,
    isNokia: Boolean,
    tileColor1: Color,
    tileColor2: Color,
    obstacleColor: Color,
    foodColor: Color,
    bonusColor: Color,
    exitColor: Color,
    snakeColor: Color,
    snakeEyeScleraColor: Color,
    snakeEyePupilColor: Color,
    obstacles: List<Position>,
    currentSnake: List<Position>,
    previousSnake: List<Position>,
    currentDirection: Direction,
    previousDirection: Direction,
    moveProgress: Float,
    wavePhase: Float,
    eyeBlinkScaleY: Float,
    gulpProgress: Float,
    floatingEffects: MutableList<FloatingEffect>,
    particles: MutableList<Particle>,
    lastScoreState: MutableIntState,
    effectIdCounter: MutableLongState,
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val (x, y) = dragAmount
                    if (abs(x) > abs(y)) {
                        if (x > 0) viewModel.changeDirection(Direction.RIGHT)
                        else viewModel.changeDirection(Direction.LEFT)
                    } else {
                        if (y > 0) viewModel.changeDirection(Direction.DOWN)
                        else viewModel.changeDirection(Direction.UP)
                    }
                }
            }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellWidth = size.width / cols
            val cellHeight = size.height / rows

            if (state.score > lastScoreState.intValue && state.gameStatus == GameStatus.RUNNING) {
                val diff = state.score - lastScoreState.intValue
                lastScoreState.intValue = state.score
                val head = currentSnake.firstOrNull()
                if (head != null) {
                    val px = (head.x + 0.5f) * cellWidth
                    val py = (head.y + 0.5f) * cellHeight
                    floatingEffects.add(
                        FloatingEffect(
                            id = effectIdCounter.longValue++,
                            text = "+$diff",
                            x = px,
                            y = py,
                            alpha = 1.0f,
                            life = 1.0f
                        )
                    )
                    for (i in 0 until 12) {
                        val angle = (i * (Math.PI * 2 / 12)).toFloat()
                        val speed = 2f + (Math.random() * 3f).toFloat()
                        particles.add(
                            Particle(
                                x = px,
                                y = py,
                                vx = kotlin.math.cos(angle) * speed,
                                vy = kotlin.math.sin(angle) * speed,
                                alpha = 1.0f,
                                color = if (diff > 50) Color(0xFFFFD700) else Color(0xFFFF5722)
                            )
                        )
                    }
                }
            }

            for (x in 0 until cols) {
                for (y in 0 until rows) {
                    val color = if ((x + y) % 2 == 0) tileColor1 else tileColor2
                    drawRect(
                        color = color,
                        topLeft = Offset(x * cellWidth, y * cellHeight),
                        size = Size(cellWidth, cellHeight)
                    )
                }
            }

            obstacles.forEach { obs ->
                drawRect(
                    color = obstacleColor,
                    topLeft = Offset(obs.x * cellWidth, obs.y * cellHeight),
                    size = Size(cellWidth - 1f, cellHeight - 1f)
                )
            }

            val cellMin = min(cellWidth, cellHeight)

            val foodRadius = cellMin * if (isNokia) 0.35f else 0.44f
            drawCircle(
                color = foodColor,
                radius = foodRadius,
                center = Offset(
                    x = (state.food.x + 0.5f) * cellWidth,
                    y = (state.food.y + 0.5f) * cellHeight,
                ),
            )

            state.bonusFood?.let { bonus ->
                val shouldDraw = state.bonusTimer > 15 || (state.bonusTimer % 2 == 0)
                if (shouldDraw) {
                    val bonusRadius = cellMin * if (isNokia) 0.85f else 0.94f
                    drawCircle(
                        color = bonusColor,
                        radius = bonusRadius,
                        center = Offset(
                            x = (bonus.x + 1f) * cellWidth,
                            y = (bonus.y + 1f) * cellHeight,
                        ),
                    )
                }
            }

            if (state.gameMode == GameMode.CAMPAIGN) {
                state.levelExit?.let { exit ->
                    val padding = if (isNokia) cellWidth * 0.15f else 0f
                    drawRect(
                        color = exitColor,
                        topLeft = Offset(exit.x * cellWidth + padding, exit.y * cellHeight + padding),
                        size = Size(cellWidth - padding * 2, cellHeight - padding * 2),
                    )
                }
            }

            drawFigmaSnake(
                snake = currentSnake,
                prevSnake = previousSnake,
                direction = currentDirection,
                prevDirection = previousDirection,
                moveProgress = moveProgress,
                wavePhase = wavePhase,
                eyeBlinkScaleY = eyeBlinkScaleY,
                gulpProgress = gulpProgress,
                foodPos = state.food,
                isGameOver = state.gameStatus == GameStatus.GAME_OVER || state.gameStatus == GameStatus.CAMPAIGN_COMPLETE,
                cols = cols,
                rows = rows,
                cellWidth = cellWidth,
                cellHeight = cellHeight,
                snakeColor = snakeColor,
                eyeScleraColor = snakeEyeScleraColor,
                eyePupilColor = snakeEyePupilColor,
            )

            particles.forEach { p ->
                drawCircle(
                    color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                    radius = 3.dp.toPx(),
                    center = Offset(p.x, p.y)
                )
            }

            val nativeCanvas = drawContext.canvas.nativeCanvas
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.YELLOW
                textSize = 42f
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                setShadowLayer(6f, 1f, 1f, android.graphics.Color.BLACK)
            }
            floatingEffects.forEach { effect ->
                paint.alpha = (effect.alpha.coerceIn(0f, 1f) * 255).toInt()
                nativeCanvas.drawText(effect.text, effect.x, effect.y, paint)
            }
        }

        if (state.gameStatus == GameStatus.WAITING) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Wciśnij strzałkę lub przesuń palcem",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        if (state.gameStatus == GameStatus.PAUSED) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PAUZA",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    state.currentMenuItems.forEachIndexed { index, titleText ->
                        MenuItem(
                            onClick = {
                                viewModel.onMenuItemSelected(index)
                                viewModel.handleSelection()
                            },
                            text = titleText,
                            icon = Icons.Default.PlayArrow,
                            isSelected = index == state.selectedIndex
                        )
                    }
                }
            }
        }

        if (state.gameStatus == GameStatus.GAME_OVER) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Koniec Gry!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "Wynik: ${state.score}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(onClick = { viewModel.startGame() }) {
                        Text("Zagraj ponownie")
                    }
                    OutlinedButton(onClick = { viewModel.navigateTo(GameScreen.HIGH_SCORES) }) {
                        Text("Najlepsze wyniki")
                    }
                }
            }
        }

        if (state.gameStatus == GameStatus.CAMPAIGN_COMPLETE) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Gratulacje! Ukończyłeś Kampanię!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Wynik końcowy: ${state.score}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(onClick = { viewModel.startGame(resetLevel = true) }) {
                        Text("Zagraj ponownie")
                    }
                    OutlinedButton(onClick = { viewModel.navigateTo(GameScreen.MAIN_MENU) }) {
                        Text("Menu główne")
                    }
                }
            }
        }
    }
}
