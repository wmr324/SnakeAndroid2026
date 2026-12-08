package com.example.snakegame.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.GameScreen
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.ui.components.MenuContainer
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.viewmodel.SnakeViewModel

@Composable
fun SnakeNewGameMenuScreen(
    viewModel: SnakeViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    val icons = listOf(
        Icons.Default.PlayArrow,
        Icons.Default.Star,
        Icons.Default.ArrowBack
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Nowa Gra",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Wybierz tryb rozgrywki",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        MenuContainer(
            selectedIndex = state.selectedIndex,
            itemCount = state.currentMenuItems.size,
            showKeypad = state.showKeypad,
            showDpad = state.showDpad
        ) {
            itemsIndexed(state.currentMenuItems) { index, title ->
                MenuItem(
                    onClick = {
                        viewModel.onMenuItemSelected(index)
                        viewModel.handleSelection()
                    },
                    text = title,
                    icon = icons.getOrElse(index) { Icons.Default.PlayArrow },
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
