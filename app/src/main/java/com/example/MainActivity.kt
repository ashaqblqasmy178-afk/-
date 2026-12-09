package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.game.GameViewModel
import com.example.ui.NeonDriftScreen
import com.example.ui.theme.NeonDriftTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeonDriftTheme {
                NeonDriftScreen(viewModel = gameViewModel)
            }
        }
    }
}
