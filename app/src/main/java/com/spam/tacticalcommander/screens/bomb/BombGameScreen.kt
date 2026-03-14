package com.spam.tacticalcommander.screens.bomb

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.model.GameState
import com.spam.tacticalcommander.viewmodel.BombGameViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive


@Composable
fun BombGameScreen(
    navController: NavController,
    viewModel: BombGameViewModel = viewModel()
) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    // --- OPTIMIZED GAME LOOP ---
    LaunchedEffect(viewModel.gameState) {
        val isRunning = viewModel.gameState == GameState.ARMED

        if (isRunning) {
            var lastTime = System.currentTimeMillis()

            while (isActive) {
                // Sync with screen refresh rate
                withFrameMillis { }

                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now

                viewModel.tickTimer(delta)
            }
        }
    }

    // Render specific screen based on state
    when (viewModel.gameState) {
        GameState.SETUP -> BombSetupScreen(viewModel)
        GameState.ARMING -> BombArmingScreen(viewModel)
        GameState.ARMED -> BombPlayScreen(viewModel)
        GameState.DEFUSED -> GameResultScreen(true, viewModel, navController)
        GameState.EXPLODED -> GameResultScreen(false, viewModel, navController)
    }
}