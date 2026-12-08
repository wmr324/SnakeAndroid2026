package com.example.snakegame.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameMode
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.GameStatus
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.viewmodel.SnakeViewModel
import kotlin.math.abs

@Composable
fun SnakeGameScreen(
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    val cols = state.cols // 20
    val rows = state.rows // 25

    val isNokia = state.appTheme == AppTheme.NOKIA

    // Kolory planszy zależne od motywu
    val tileColor1 = if (isNokia) Color(0xFF9EAB86) else MaterialTheme.colorScheme.surfaceVariant
    val tileColor2 = if (isNokia) Color(0xFF909E78) else MaterialTheme.colorScheme.surface
    val obstacleColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF78909C)
    val foodColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFE53935)
    val snakeHeadColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF43A047)
    val snakeBodyColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF66BB6A)

    // Przeszkody w zależności od typu mapy
    val obstacles = remember(state.mapType) {
        when (state.mapType) {
            MapType.OPEN -> emptyList()
            MapType.BOX -> {
                val list = mutableListOf<Position>()
                for (x in 6..13) {
                    list.add(Position(x, 8))
                    list.add(Position(x, 16))
                }
                for (y in 9..15) {
                    list.add(Position(6, y))
                    list.add(Position(13, y))
                }
                list
            }
            MapType.RAILS -> {
                val list = mutableListOf<Position>()
                for (x in 3..16) {
                    list.add(Position(x, 8))
                    list.add(Position(x, 16))
                }
                list
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Górny pasek: Wynik i przycisk Pauza / Menu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (state.gameMode == GameMode.NORMAL) "Tryb: Normalny" else "Kampania: Poziom ${state.campaignLevel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Wynik: ${state.score}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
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

        // Kwadratowa/prostokątna plansza 20x25 z szachownicą i gestami swipe
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .aspectRatio(20f / 25f)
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

                // Rysowanie szachownicy w tle planszy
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

                // Rysowanie przeszkód (dla map BOX i RAILS)
                obstacles.forEach { obs ->
                    drawRect(
                        color = obstacleColor,
                        topLeft = Offset(obs.x * cellWidth, obs.y * cellHeight),
                        size = Size(cellWidth - 1f, cellHeight - 1f)
                    )
                }

                // Rysowanie jedzenia (w trybie Nokia rysujemy mniejszy kwadracik dla odróżnienia)
                if (isNokia) {
                    val padding = cellWidth * 0.2f
                    drawRect(
                        color = foodColor,
                        topLeft = Offset(state.food.x * cellWidth + padding, state.food.y * cellHeight + padding),
                        size = Size(cellWidth - padding * 2, cellHeight - padding * 2)
                    )
                } else {
                    drawRect(
                        color = foodColor,
                        topLeft = Offset(state.food.x * cellWidth, state.food.y * cellHeight),
                        size = Size(cellWidth, cellHeight)
                    )
                }

                // Rysowanie węża
                state.snake.forEachIndexed { index, pos ->
                    val color = if (index == 0) snakeHeadColor else snakeBodyColor
                    drawRect(
                        color = color,
                        topLeft = Offset(pos.x * cellWidth, pos.y * cellHeight),
                        size = Size(cellWidth - 1f, cellHeight - 1f)
                    )
                }
            }

            // Ostrzeżenie oczekiwania na pierwszy ruch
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

            // Menu Pauzy w stylu Nokii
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

            // Ekran Koniec Gry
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
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // D-Pad i klawiatura sterująca w grze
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
