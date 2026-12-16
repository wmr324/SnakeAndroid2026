package com.example.snakegame.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.Direction
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.MapType
import com.example.snakegame.model.Position
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.FigmaSnakePurple
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.ui.components.MenuContainer
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.ui.components.drawFigmaSnake
import com.example.snakegame.ui.theme.SnakeGameTheme
import com.example.snakegame.viewmodel.SnakeViewModel
import kotlin.math.min

@Composable
fun SnakeNormalMapSelectScreen(
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val isNokia = state.appTheme == AppTheme.NOKIA
    val selectedMap = state.selectedNormalMap
    val icons = listOf(
        Icons.Default.Map,
        Icons.Default.PlayArrow,
        Icons.AutoMirrored.Filled.ArrowBack,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                text = "Tryb Normalny",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Wybierz mapę i zobacz jej podgląd",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NormalMapPreviewCard(
                mapType = selectedMap,
                cols = state.cols,
                rows = state.rows,
                isNokia = isNokia,
                onPreviousMap = { viewModel.previousNormalMap() },
                onNextMap = { viewModel.nextNormalMap() },
                onSelectMap = { viewModel.selectNormalMap(it) },
            )

            MenuContainer(
                selectedIndex = state.selectedIndex,
                itemCount = state.currentMenuItems.size,
                showKeypad = state.showKeypad,
                showDpad = state.showDpad,
            ) {
                itemsIndexed(state.currentMenuItems) { index, title ->
                    MenuItem(
                        onClick = {
                            viewModel.onMenuItemSelected(index)
                            viewModel.handleSelection()
                        },
                        text = title,
                        icon = icons.getOrElse(index) { Icons.Default.Map },
                        isSelected = index == state.selectedIndex,
                    )
                }
            }
        }

        if (state.showDpad) {
            DpadControlView(
                onChoose = { viewModel.handleSelection() },
                onBack = { viewModel.navigateTo(GameScreen.NEW_GAME_MENU) },
                onUp = { viewModel.moveUp() },
                onDown = { viewModel.moveDown() },
                onLeft = { viewModel.previousNormalMap() },
                onRight = { viewModel.nextNormalMap() },
            )
        }

        if (state.showKeypad) {
            KeypadView(onKeyClick = { key -> viewModel.onActionClicked(key) })
        }
    }
}

@Composable
private fun NormalMapPreviewCard(
    mapType: MapType,
    cols: Int,
    rows: Int,
    isNokia: Boolean,
    onPreviousMap: () -> Unit,
    onNextMap: () -> Unit,
    onSelectMap: (MapType) -> Unit,
) {
    val tileColor1 = if (isNokia) Color(0xFF9EAB86) else MaterialTheme.colorScheme.surfaceVariant
    val tileColor2 = if (isNokia) Color(0xFF909E78) else MaterialTheme.colorScheme.surface
    val obstacleColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF78909C)
    val foodColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFE53935)
    val snakeColor = if (isNokia) Color(0xFF1F2E1F) else FigmaSnakePurple
    val eyeScleraColor = if (isNokia) Color(0xFF9EAB86) else Color.White
    val eyePupilColor = if (isNokia) Color(0xFF1F2E1F) else Color.Black

    val obstacles = remember(mapType, cols, rows) {
        mapType.getObstacles(cols, rows)
    }
    val previewSnake = remember(mapType) {
        mapType.getInitialSnake()
    }
    val previewFood = remember(mapType, cols, rows) {
        val blocked = (obstacles + previewSnake).toHashSet()
        listOf(
            Position(15, 4),
            Position(4, 4),
            Position(15, 20),
            Position(4, 20),
            Position(10, 4),
        ).firstOrNull { it !in blocked } ?: Position(2, 2)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(124.dp)
                        .aspectRatio(cols.toFloat() / rows.toFloat())
                        .clip(RoundedCornerShape(10.dp))
                        .background(tileColor2)
                        .padding(4.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellW = size.width / cols
                        val cellH = size.height / rows
                        val cellMin = min(cellW, cellH)

                        for (x in 0 until cols) {
                            for (y in 0 until rows) {
                                drawRect(
                                    color = if (((x + y) % 2) == 0) tileColor1 else tileColor2,
                                    topLeft = Offset(x * cellW, y * cellH),
                                    size = Size(cellW, cellH),
                                )
                            }
                        }

                        obstacles.forEach { obs ->
                            drawRect(
                                color = obstacleColor,
                                topLeft = Offset(obs.x * cellW, obs.y * cellH),
                                size = Size(cellW - 0.5f, cellH - 0.5f),
                            )
                        }

                        drawCircle(
                            color = foodColor,
                            radius = cellMin * if (isNokia) 0.35f else 0.44f,
                            center = Offset(
                                x = (previewFood.x + 0.5f) * cellW,
                                y = (previewFood.y + 0.5f) * cellH,
                            ),
                        )

                        drawFigmaSnake(
                            snake = previewSnake,
                            direction = Direction.UP,
                            foodPos = previewFood,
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

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "PODGLĄD MAPY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = mapType.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = mapType.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (obstacles.isEmpty()) "Przeszkody: brak" else "Przeszkody: ${obstacles.size} pól",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedIconButton(
                            onClick = onPreviousMap,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Poprzednia mapa",
                            )
                        }
                        Text(
                            text = "${mapType.ordinal + 1}/${MapType.entries.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedIconButton(
                            onClick = onNextMap,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Następna mapa",
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MapType.entries.chunked(3).forEach { rowMaps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowMaps.forEach { candidate ->
                            val isSelected = candidate == mapType
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectMap(candidate) },
                                label = {
                                    Text(
                                        text = candidate.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Normal Map Preview Card")
@Composable
private fun NormalMapPreviewCardPreview() {
    SnakeGameTheme(appTheme = AppTheme.DARK, dynamicColor = false) {
        NormalMapPreviewCard(
            mapType = MapType.APARTMENT,
            cols = 20,
            rows = 25,
            isNokia = false,
            onPreviousMap = {},
            onNextMap = {},
            onSelectMap = {},
        )
    }
}
