package com.example.snakegame.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.GameScreen
import com.example.snakegame.model.MainMenuState
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.viewmodel.SnakeViewModel

@Composable
fun SnakeAppShell(
    viewModel: SnakeViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val hasControls = state.showDpad || state.showKeypad

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isLandscape = maxWidth > maxHeight
        val controlsWidth = (maxWidth * 0.40f).coerceIn(220.dp, 320.dp)

        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    ActiveScreenContent(
                        screen = state.currentScreen,
                        viewModel = viewModel,
                        onExit = onExit,
                    )
                }

                if (hasControls) {
                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    Box(
                        modifier = Modifier
                            .width(controlsWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        UnifiedControlsPanel(
                            state = state,
                            viewModel = viewModel,
                            compact = true,
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    ActiveScreenContent(
                        screen = state.currentScreen,
                        viewModel = viewModel,
                        onExit = onExit,
                    )
                }

                if (hasControls) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        UnifiedControlsPanel(
                            state = state,
                            viewModel = viewModel,
                            compact = state.showDpad && state.showKeypad,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveScreenContent(
    screen: GameScreen,
    viewModel: SnakeViewModel,
    onExit: () -> Unit,
) {
    when (screen) {
        GameScreen.MAIN_MENU -> SnakeMainMenuScreen(viewModel = viewModel, onExit = onExit)
        GameScreen.NEW_GAME_MENU -> SnakeNewGameMenuScreen(viewModel = viewModel)
        GameScreen.NORMAL_MAP_SELECT -> SnakeNormalMapSelectScreen(viewModel = viewModel)
        GameScreen.HIGH_SCORES -> SnakeSubMenuScreen(title = "Najlepsze wyniki", viewModel = viewModel)
        GameScreen.SETTINGS -> SnakeSubMenuScreen(title = "Ustawienia", viewModel = viewModel)
        GameScreen.HELP -> SnakeSubMenuScreen(title = "Pomoc", viewModel = viewModel)
        GameScreen.GAME -> SnakeGameScreen(viewModel = viewModel)
    }
}

@Composable
private fun UnifiedControlsPanel(
    state: MainMenuState,
    viewModel: SnakeViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state.showDpad) {
            DpadControlView(
                onChoose = { viewModel.onActionClicked("Choose") },
                onBack = { viewModel.onActionClicked("Back") },
                onUp = { viewModel.onActionClicked("Up") },
                onDown = { viewModel.onActionClicked("Down") },
                onLeft = { viewModel.onActionClicked("Left") },
                onRight = { viewModel.onActionClicked("Right") },
                compact = compact,
            )
        }

        if (state.showKeypad) {
            KeypadView(
                onKeyClick = { key -> viewModel.onActionClicked(key) },
                compact = compact,
            )
        }
    }
}
