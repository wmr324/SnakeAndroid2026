package com.example.snakegame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.snakegame.model.GameScreen
import com.example.snakegame.ui.screens.*
import com.example.snakegame.ui.theme.SnakeGameTheme
import com.example.snakegame.viewmodel.SnakeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SnakeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsState()
            SnakeGameTheme(appTheme = state.appTheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    when (state.currentScreen) {
                        GameScreen.MAIN_MENU -> SnakeMainMenuScreen(viewModel = viewModel, onExit = { finish() }, modifier = modifier)
                        GameScreen.NEW_GAME_MENU -> SnakeNewGameMenuScreen(viewModel = viewModel, modifier = modifier)
                        GameScreen.NORMAL_MAP_SELECT -> SnakeNormalMapSelectScreen(viewModel = viewModel, modifier = modifier)
                        GameScreen.HIGH_SCORES -> SnakeSubMenuScreen(title = "Najlepsze wyniki", viewModel = viewModel, modifier = modifier)
                        GameScreen.SETTINGS -> SnakeSubMenuScreen(title = "Ustawienia", viewModel = viewModel, modifier = modifier)
                        GameScreen.HELP -> SnakeSubMenuScreen(title = "Pomoc", viewModel = viewModel, modifier = modifier)
                        GameScreen.GAME -> SnakeGameScreen(viewModel = viewModel, modifier = modifier)
                    }
                }
            }
        }
    }
}
