package com.example.snakegame.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.GameScreen
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.ui.components.MenuContainer
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.viewmodel.SnakeViewModel

@Composable
fun SnakeSubMenuScreen(
    title: String,
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when (state.currentScreen) {
                    GameScreen.HIGH_SCORES -> "Najlepsze wyniki gracza"
                    GameScreen.SETTINGS -> "Ustawienia gry (wybierz, aby przełączyć)"
                    GameScreen.HELP -> "Zasady i sterowanie"
                    else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (state.currentScreen) {
            GameScreen.HIGH_SCORES -> {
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
                        state.highScores.forEachIndexed { index, score ->
                            Row(
                                modifier = Modifier
                                           .fillMaxWidth()
                                           .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${index + 1}. Miejsce",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$score pkt",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            GameScreen.SETTINGS -> {
                Text("Tutaj możesz dostosować opcje gry oraz ukryć/pokazać klawiaturę lub D-Pad.", style = MaterialTheme.typography.bodyLarge)
            }
            GameScreen.HELP -> {
                Text("Steruj wężem za pomocą D-Pada, gestów lub klawiatury numerycznej. Zbieraj czerwone punkty i unikaj uderzania w ściany!", style = MaterialTheme.typography.bodyLarge)
            }
            else -> {}
        }

        MenuContainer(
            selectedIndex = state.selectedIndex,
            itemCount = state.currentMenuItems.size,
            showKeypad = state.showKeypad,
            showDpad = state.showDpad
        ) {
            itemsIndexed(state.currentMenuItems) { index, titleText ->
                MenuItem(
                    onClick = {
                        viewModel.onMenuItemSelected(index)
                        viewModel.handleSelection()
                    },
                    text = titleText,
                    icon = Icons.Default.Settings,
                    isSelected = index == state.selectedIndex
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (state.showDpad) {
            DpadControlView(
                onChoose = { viewModel.handleSelection() },
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                onUp = { viewModel.moveUp() },
                onDown = { viewModel.moveDown() }
            )
        }

        if (state.showKeypad) {
            KeypadView(onKeyClick = { key -> viewModel.onActionClicked(key) })
        }
    }
}
