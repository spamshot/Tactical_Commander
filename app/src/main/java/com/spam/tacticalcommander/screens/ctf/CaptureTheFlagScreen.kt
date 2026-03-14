package com.spam.tacticalcommander.screens.ctf

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.viewmodel.CaptureTheFlagViewModel
import com.spam.tacticalcommander.viewmodel.CtfGameState
import com.spam.tacticalcommander.viewmodel.NfcViewModel
import kotlinx.coroutines.isActive

@Composable
fun CaptureTheFlagScreen(
    navController: NavController,
    nfcViewModel: NfcViewModel,
    ctfViewModel: CaptureTheFlagViewModel = viewModel()
) {

    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        // true  = dark icons (for light/white backgrounds)
        // false = light icons (for dark/black backgrounds)
    }

    val gameState = ctfViewModel.gameState

    // 1. NFC Listener
    val latestTag by nfcViewModel.nfcTagState.collectAsState()

    LaunchedEffect(latestTag) {
        latestTag?.let { tagId ->
            // No longer need to pass "My Team". The tag determines the point.
            ctfViewModel.onNfcTagDetected(tagId)
        }
    }

    // 2. Timer Loop
    LaunchedEffect(gameState) {
        if (gameState == CtfGameState.PLAYING) {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                withFrameMillis { }
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now
                ctfViewModel.tickTimer(delta)
            }
        }
    }

    // 3. UI Switcher
    when (gameState) {
        CtfGameState.SETTINGS -> CtfSettingsScreen(ctfViewModel, nfcViewModel)
        CtfGameState.PLAYING -> CtfGamePlayScreen(ctfViewModel)
        CtfGameState.FINISHED -> CtfResultScreen(ctfViewModel, navController)
    }
}