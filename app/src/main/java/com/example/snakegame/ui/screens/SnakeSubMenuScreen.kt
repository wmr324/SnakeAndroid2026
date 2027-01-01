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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.AppTheme
import com.example.snakegame.model.GameScreen
import com.example.snakegame.ui.components.MenuContainer
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.ui.components.SnakeHelpGameplayDemo
import com.example.snakegame.viewmodel.SnakeViewModel

@Composable
fun SnakeSubMenuScreen(
    title: String,
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val isNokia = state.appTheme == AppTheme.NOKIA

    if (state.showClearLeaderboardConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.setShowClearLeaderboardConfirmation(false) },
            title = { Text("Wyczyścić wyniki i statystyki?") },
            text = { Text("Czy na pewno chcesz wyczyścić tablicę wyników oraz statystyki? Tej operacji nie można cofnąć.") },
            confirmButton = {
                Button(onClick = { viewModel.confirmClearLeaderboard() }) {
                    Text("Tak, wyczyść")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowClearLeaderboardConfirmation(false) }) {
                    Text("Anuluj")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when (state.currentScreen) {
                    GameScreen.HIGH_SCORES -> "Najlepsze wyniki i statystyki gracza"
                    GameScreen.SETTINGS -> "Ustawienia gry (wybierz, aby przełączyć)"
                    GameScreen.HELP -> "Podgląd rozgrywki, zasady i sterowanie"
                    else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (state.currentScreen) {
            GameScreen.HIGH_SCORES -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "TABLICA WYNIKÓW (TOP 5)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            state.highScores.forEachIndexed { index, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${index + 1}. ${entry.name}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${entry.mode} • ${entry.speed}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${entry.score} pkt",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Statystyki i osiągnięcia
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "STATYSTYKI I OSIĄGNIĘCIA",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatRow("Najdłuższy wąż", "${state.maxSnakeLength} seg.")
                            StatRow("Zjedzone punkty", "${state.totalFoodEaten}")
                            StatRow("Zebrane bonusy 2x2", "${state.totalBonusCollected}")
                            StatRow("Ukończone kampanie", "${state.campaignsCompleted}")
                        }
                    }
                }
            }
            GameScreen.SETTINGS -> {
                Text(
                    text = "Tutaj możesz dostosować opcje gry oraz ukryć/pokazać klawiaturę lub D-Pad.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            GameScreen.HELP -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SnakeHelpGameplayDemo(isNokia = isNokia)

                    HelpLegendCard(isNokia = isNokia)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "STEROWANIE I TRYBY GRY",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Gesty: przesuń palcem po planszy w wybranym kierunku.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• D-Pad / Klawiatura: strzałki lub klawisze 2, 4, 6, 8 (środek / 5 = pauza).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• Tryb Normalny: wybór jednej z 6 map (od otwartej planszy po układy z przeszkodami).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• Kampania: 5 poziomów z przeszkodami — po 20 punktach pojawia się portal wyjścia.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            else -> {}
        }

        val menuModifier = if (state.currentScreen == GameScreen.SETTINGS) {
            Modifier.weight(1f, fill = false)
        } else {
            Modifier
        }

        MenuContainer(
            selectedIndex = state.selectedIndex,
            itemCount = state.currentMenuItems.size,
            showKeypad = state.showKeypad,
            showDpad = state.showDpad,
            modifier = menuModifier,
        ) {
            itemsIndexed(state.currentMenuItems) { index, titleText ->
                MenuItem(
                    onClick = {
                        viewModel.onMenuItemSelected(index)
                        viewModel.handleSelection()
                    },
                    text = titleText,
                    icon = subMenuIconFor(titleText = titleText, soundEnabled = state.soundEnabled),
                    isSelected = index == state.selectedIndex
                )
            }
        }
    }
}

private fun subMenuIconFor(titleText: String, soundEnabled: Boolean): ImageVector = when {
    titleText.startsWith("Dźwięk") -> if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff
    titleText.startsWith("Wibracje") -> Icons.Default.Vibration
    titleText.startsWith("Klawiatura") -> Icons.Default.Dialpad
    titleText.startsWith("D-Pad") -> Icons.Default.Gamepad
    titleText.startsWith("Szybkość") -> Icons.Default.Speed
    titleText.startsWith("Motyw") -> Icons.Default.Palette
    titleText.startsWith("Skórka") -> Icons.Default.Brush
    titleText.startsWith("Wyczyść") -> Icons.Default.Delete
    titleText.startsWith("Powrót") -> Icons.AutoMirrored.Filled.ArrowBack
    else -> Icons.Default.Settings
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

private enum class LegendShape {
    CIRCLE_SMALL,
    CIRCLE_LARGE,
    SQUARE_EXIT,
    SQUARE_OBSTACLE,
}

@Composable
private fun HelpLegendCard(isNokia: Boolean) {
    val foodColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFE53935)
    val bonusColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFFFFD700)
    val exitColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF00E5FF)
    val obstacleColor = if (isNokia) Color(0xFF1F2E1F) else Color(0xFF78909C)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ELEMENTY NA PLANSZY",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LegendRow(
                color = foodColor,
                shape = LegendShape.CIRCLE_SMALL,
                label = "Punkt (+10 pkt × mnożnik szybkości) i wzrost węża"
            )
            LegendRow(
                color = bonusColor,
                shape = LegendShape.CIRCLE_LARGE,
                label = "Bonus 2×2 (co 5 punktów) — tymczasowe ekstra punkty"
            )
            LegendRow(
                color = exitColor,
                shape = LegendShape.SQUARE_EXIT,
                label = "Portal poziomu (tylko w Kampanii po 20 punktach)"
            )
            LegendRow(
                color = obstacleColor,
                shape = LegendShape.SQUARE_OBSTACLE,
                label = "Przeszkoda — uderzenie kończy grę"
            )
        }
    }
}

@Composable
private fun LegendRow(
    color: Color,
    shape: LegendShape,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            when (shape) {
                LegendShape.CIRCLE_SMALL -> {
                    drawCircle(
                        color = color,
                        radius = size.minDimension * 0.28f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
                LegendShape.CIRCLE_LARGE -> {
                    drawCircle(
                        color = color,
                        radius = size.minDimension * 0.46f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
                LegendShape.SQUARE_EXIT -> {
                    val pad = size.minDimension * 0.16f
                    drawRect(
                        color = color,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - (pad * 2f), size.height - (pad * 2f))
                    )
                }
                LegendShape.SQUARE_OBSTACLE -> {
                    val pad = size.minDimension * 0.12f
                    drawRect(
                        color = color,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - (pad * 2f), size.height - (pad * 2f))
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
