package com.example.snakegame

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.snakegame.model.AppTheme
import com.example.snakegame.ui.screens.SnakeAppShell
import com.example.snakegame.ui.theme.SnakeGameTheme
import com.example.snakegame.viewmodel.SnakeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SnakeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsState()

            val isLightBars = state.appTheme == AppTheme.LIGHT || state.appTheme == AppTheme.NOKIA
            LaunchedEffect(isLightBars) {
                val barStyle = if (isLightBars) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            BackHandler(enabled = true) {
                viewModel.handleSystemBack()
            }

            SnakeGameTheme(appTheme = state.appTheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SnakeAppShell(
                        viewModel = viewModel,
                        onExit = { finish() },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseIfRunning()
    }
}
