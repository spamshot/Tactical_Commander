package com.spam.tacticalcommander.navigation

import androidx.activity.ComponentActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.spam.tacticalcommander.screens.bomb.BombGameScreen
import com.spam.tacticalcommander.screens.cyber.CyberWarfareScreen
import com.spam.tacticalcommander.screens.home.HomeScreen
import com.spam.tacticalcommander.screens.koth.KingOfTheHillScreen
import com.spam.tacticalcommander.screens.ctf.CaptureTheFlagScreen
import com.spam.tacticalcommander.screens.nfcBomb.NfcBombScreen
import com.spam.tacticalcommander.screens.nuclear.NuclearGameScreen
import com.spam.tacticalcommander.viewmodel.NfcViewModel

@Composable
fun AppNavigation(nfcViewModel: NfcViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home",
        enterTransition = { fadeIn(animationSpec = tween(150)) },
        exitTransition = { fadeOut(animationSpec = tween(150)) },
        popEnterTransition = { fadeIn(animationSpec = tween(150)) },
        popExitTransition = { fadeOut(animationSpec = tween(150)) }
    ) {

        // 1. Home Screen
        composable("home") {
            HomeScreen(navController)
        }

        // 2. Bomb Game
        composable("bomb_game") {
            // We do NOT pass a ViewModel here.
            // The BombGameScreen creates its own scoped to this screen.
            // This means if you go back to Home and re-enter, the game resets.
            BombGameScreen(navController)
        }

        composable("cyber_game") {
            CyberWarfareScreen(navController)
        }

        composable("nuclear_game") {
           NuclearGameScreen(navController)
        }

        composable("koth_game") {
           KingOfTheHillScreen(navController)
        }
        composable("ctf_game") {
            val nfcViewModel: NfcViewModel = viewModel(
                viewModelStoreOwner = LocalContext.current as ComponentActivity
            )
            CaptureTheFlagScreen(
                navController = navController,
                nfcViewModel = nfcViewModel
            )
        }
        composable("nfc_bomb") {
            // Pass the shared NFC VM, but let the screen create its own Game Logic VM
            NfcBombScreen(navController, nfcViewModel)
        }

        // 3. Future Game (Example)
        // composable("charades_game") { CharadesScreen(navController) }
    }
}