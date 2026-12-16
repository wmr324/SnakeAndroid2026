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
import com.example.snakegame.ui.components.DpadControlView
import com.example.snakegame.ui.components.KeypadView
import com.example.snakegame.ui.components.MenuContainer
import com.example.snakegame.ui.components.MenuItem
import com.example.snakegame.viewmodel.SnakeViewModel

@Composable
fun SnakeMainMenuScreen(
    viewModel: SnakeViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    if (state.showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.setShowExitConfirmation(false) },
            title = { Text("Zamknąć aplikację?") },
            text = { Text("Czy na pewno chcesz zamknąć aplikację?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.setShowExitConfirmation(false)
                    onExit()
                }) {
                    Text("Tak")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowExitConfirmation(false) }) {
                    Text("Nie")
                }
            }
        )
    }

    val icons = state.currentMenuItems.map { title ->
        when {
            title.contains("Kontynuuj") || title.contains("Nowa gra") -> Icons.Default.PlayArrow
            title.contains("Najlepsze wyniki") -> Icons.Default.Star
            title.contains("Ustawienia") -> Icons.Default.Settings
            title.contains("Pomoc") -> Icons.Default.Info
            else -> Icons.Default.Close
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Snake",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Menu główne",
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
                    icon = icons.getOrElse(index) { Icons.Default.Info },
                    isSelected = index == state.selectedIndex
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (state.showDpad) {
            DpadControlView(
                onChoose = { viewModel.handleSelection() },
                onBack = { viewModel.onActionClicked("Back") },
                onUp = { viewModel.moveUp() },
                onDown = { viewModel.moveDown() }
            )
        }

        if (state.showKeypad) {
            KeypadView(onKeyClick = { key -> viewModel.onActionClicked(key) })
        }
    }
}
