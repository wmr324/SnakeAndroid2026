package com.example.snakegame.ui.components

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.Position
import com.example.snakegame.ui.theme.SnakeGameTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private data class DemoFrame(
    val snake: List<Position>,
    val direction: Direction,
    val food: Position?,
    val bonus: Position?,
    val exit: Position?,
    val chapter: Int,
    val caption: String,
    val eventBadge: String? = null,
    val triggerGulp: Boolean = false,
)

private val demoObstacles = listOf(
    Position(4, 2),
    Position(4, 3),
)

private val demoFrames = listOf(
    DemoFrame(
        snake = listOf(Position(1, 4), Position(1, 5), Position(0, 5)),
        direction = Direction.UP,
        food = Position(2, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Steruj wężem i zbieraj czerwone punkty",
    ),
    DemoFrame(
        snake = listOf(Position(1, 3), Position(1, 4), Position(1, 5)),
        direction = Direction.UP,
        food = Position(2, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Steruj wężem i zbieraj czerwone punkty",
    ),
    DemoFrame(
        snake = listOf(Position(1, 2), Position(1, 3), Position(1, 4)),
        direction = Direction.UP,
        food = Position(2, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Steruj wężem i zbieraj czerwone punkty",
    ),
    DemoFrame(
        snake = listOf(Position(1, 1), Position(1, 2), Position(1, 3)),
        direction = Direction.UP,
        food = Position(2, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Steruj wężem i zbieraj czerwone punkty",
    ),
    DemoFrame(
        snake = listOf(Position(2, 1), Position(1, 1), Position(1, 2), Position(1, 3)),
        direction = Direction.RIGHT,
        food = Position(5, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Każdy punkt wydłuża węża",
        eventBadge = "+10 pkt",
        triggerGulp = true,
    ),
    DemoFrame(
        snake = listOf(Position(3, 1), Position(2, 1), Position(1, 1), Position(1, 2)),
        direction = Direction.RIGHT,
        food = Position(5, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Każdy punkt wydłuża węża",
    ),
    DemoFrame(
        snake = listOf(Position(4, 1), Position(3, 1), Position(2, 1), Position(1, 1)),
        direction = Direction.RIGHT,
        food = Position(5, 1),
        bonus = null,
        exit = null,
        chapter = 1,
        caption = "1/3 • Każdy punkt wydłuża węża",
    ),
    DemoFrame(
        snake = listOf(Position(5, 1), Position(4, 1), Position(3, 1), Position(2, 1), Position(1, 1)),
        direction = Direction.RIGHT,
        food = Position(1, 4),
        bonus = Position(6, 3),
        exit = null,
        chapter = 2,
        caption = "2/3 • Co 5 punktów pojawia się żółty bonus 2×2",
        eventBadge = "BONUS 2×2!",
        triggerGulp = true,
    ),
    DemoFrame(
        snake = listOf(Position(6, 1), Position(5, 1), Position(4, 1), Position(3, 1), Position(2, 1)),
        direction = Direction.RIGHT,
        food = Position(1, 4),
        bonus = Position(6, 3),
        exit = null,
        chapter = 2,
        caption = "2/3 • Zbierz duży bonus zanim zniknie!",
    ),
    DemoFrame(
        snake = listOf(Position(6, 2), Position(6, 1), Position(5, 1), Position(4, 1), Position(3, 1)),
        direction = Direction.DOWN,
        food = Position(1, 4),
        bonus = Position(6, 3),
        exit = null,
        chapter = 2,
        caption = "2/3 • Zbierz duży bonus zanim zniknie!",
    ),
    DemoFrame(
        snake = listOf(
            Position(6, 3),
            Position(6, 2),
            Position(6, 1),
            Position(5, 1),
            Position(4, 1),
            Position(3, 1),
        ),
        direction = Direction.DOWN,
        food = Position(1, 4),
        bonus = null,
        exit = Position(8, 4),
        chapter = 3,
        caption = "3/3 • Omijaj przeszkody i wejdź w portal kampanii",
        eventBadge = "+BONUS!",
        triggerGulp = true,
    ),
    DemoFrame(
        snake = listOf(
            Position(6, 4),
            Position(6, 3),
            Position(6, 2),
            Position(6, 1),
            Position(5, 1),
            Position(4, 1),
        ),
        direction = Direction.DOWN,
        food = Position(1, 4),
        bonus = null,
        exit = Position(8, 4),
        chapter = 3,
        caption = "3/3 • W Kampanii portal otwiera kolejny poziom",
    ),
    DemoFrame(
        snake = listOf(
            Position(7, 4),
            Position(6, 4),
            Position(6, 3),
            Position(6, 2),
            Position(6, 1),
            Position(5, 1),
        ),
        direction = Direction.RIGHT,
        food = Position(1, 4),
        bonus = null,
        exit = Position(8, 4),
        chapter = 3,
        caption = "3/3 • W Kampanii portal otwiera kolejny poziom",
    ),
    DemoFrame(
        snake = listOf(
            Position(8, 4),
            Position(7, 4),
            Position(6, 4),
            Position(6, 3),
            Position(6, 2),
            Position(6, 1),
        ),
        direction = Direction.RIGHT,
        food = Position(1, 4),
        bonus = null,
        exit = null,
        chapter = 3,
        caption = "3/3 • Następny poziom odblokowany!",
        eventBadge = "POZIOM +1",
    ),
)

@Composable
fun SnakeHelpGameplayDemo(
    isNokia: Boolean,
    modifier: Modifier = Modifier,
) {
    val tileColor1 = if (isNokia) Color(0xFF9EAB86) else MaterialTheme.colorScheme.surfaceVariant
    val tileColor2 = if (isNokia) Color(0xFF909E78) else MaterialTheme.colorScheme.surface
    val obstacleColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF78909C)
    val foodColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFE53935)
    val bonusColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFFFD700)
    val exitColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF00E5FF)
    val snakeColor = if (isNokia) Color(0xFF1F2E1F) else FigmaSnakePurple
    val eyeScleraColor = if (isNokia) Color(0xFF9EAB86) else Color.White
    val eyePupilColor = if (isNokia) Color(0xFF1F2E1F) else Color.Black

    var frameIndex by remember { mutableIntStateOf(0) }
    var prevFrameIndex by remember { mutableIntStateOf(0) }
    val moveProgress = remember { Animatable(1f) }
    val gulpProgress = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        while (true) {
            for (next in 1 until demoFrames.size) {
                prevFrameIndex = frameIndex
                frameIndex = next
                moveProgress.snapTo(0f)
                moveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = LinearEasing),
                )
                if (demoFrames[next].triggerGulp) {
                    gulpProgress.snapTo(0f)
                    gulpProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    )
                }
                delay(40L)
            }
            delay(850L)
            prevFrameIndex = 0
            frameIndex = 0
            moveProgress.snapTo(1f)
            gulpProgress.snapTo(1f)
            delay(450L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "helpDemoPulse")
    val wavePhase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "helpWave",
    )

    val currentFrame = demoFrames[frameIndex]
    val previousFrame = demoFrames[prevFrameIndex]

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PODGLĄD ROZGRYWKI",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    currentFrame.eventBadge?.let { badge ->
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    (1..3).forEach { step ->
                        Box(
                            modifier = Modifier
                                .size(if (currentFrame.chapter == step) 9.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (currentFrame.chapter == step) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                ),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(10f / 6f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tileColor2)
                    .padding(4.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 10
                    val rows = 6
                    val cellW = size.width / cols
                    val cellH = size.height / rows
                    val cellMin = min(cellW, cellH)

                    for (x in 0 until cols) {
                        for (y in 0 until rows) {
                            drawRect(
                                color = if ((x + y) % 2 == 0) tileColor1 else tileColor2,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW, cellH),
                            )
                        }
                    }

                    demoObstacles.forEach { obs ->
                        drawRect(
                            color = obstacleColor,
                            topLeft = Offset(obs.x * cellW, obs.y * cellH),
                            size = Size(cellW - 1f, cellH - 1f),
                        )
                    }

                    currentFrame.food?.let { food ->
                        drawCircle(
                            color = foodColor,
                            radius = cellMin * if (isNokia) 0.35f else 0.42f,
                            center = Offset((food.x + 0.5f) * cellW, (food.y + 0.5f) * cellH),
                        )
                    }

                    currentFrame.bonus?.let { bonus ->
                        val pulse = 1f + (0.06f * sin(wavePhase.value * 2f))
                        drawCircle(
                            color = bonusColor,
                            radius = cellMin * (if (isNokia) 0.85f else 0.92f) * pulse,
                            center = Offset((bonus.x + 1f) * cellW, (bonus.y + 1f) * cellH),
                        )
                    }

                    currentFrame.exit?.let { exit ->
                        val pad = if (isNokia) cellW * 0.15f else cellW * 0.08f
                        drawRect(
                            color = exitColor,
                            topLeft = Offset(exit.x * cellW + pad, exit.y * cellH + pad),
                            size = Size(cellW - (pad * 2f), cellH - (pad * 2f)),
                        )
                    }

                    drawFigmaSnake(
                        snake = currentFrame.snake,
                        prevSnake = previousFrame.snake,
                        direction = currentFrame.direction,
                        prevDirection = previousFrame.direction,
                        moveProgress = moveProgress.value,
                        wavePhase = wavePhase.value,
                        gulpProgress = gulpProgress.value,
                        foodPos = currentFrame.bonus ?: currentFrame.food,
                        cols = cols,
                        rows = rows,
                        cellWidth = cellW,
                        cellHeight = cellH,
                        snakeColor = snakeColor,
                        eyeScleraColor = eyeScleraColor,
                        eyePupilColor = eyePupilColor,
                    )
                }
            }

            Text(
                text = currentFrame.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(name = "Help Gameplay Demo")
@Composable
private fun SnakeHelpGameplayDemoPreview() {
    SnakeGameTheme(appTheme = AppTheme.DARK, dynamicColor = false) {
        SnakeHelpGameplayDemo(isNokia = false)
    }
}
