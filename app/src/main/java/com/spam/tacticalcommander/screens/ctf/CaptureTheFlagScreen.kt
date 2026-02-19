package com.spam.tacticalcommander.screens.ctf


import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize

import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
@Composable
fun CtfGamePlayScreen(viewModel: CaptureTheFlagViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. TIMER ---
        Text("TIME REMAINING", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        CtfTimerDisplay(viewModel.timeLeftMillis)

        Spacer(modifier = Modifier.height(16.dp))

        // --- 2. TARGET SCORE (New) ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.wrapContentSize(),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("GOAL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "${viewModel.settings.pointsToWin} PTS",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- 3. SCOREBOARD with VS ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            // --- BLUE TEAM CARD ---
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Blue.copy(alpha = 0.1f)),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Color.Blue),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f) // Square look
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("BLUE", color = Color.Blue, fontWeight = FontWeight.Bold)
                        Text("${viewModel.blueScore}", fontSize = 50.sp, fontWeight = FontWeight.Bold, color = Color.Blue)
                    }
                }

                // Blue Cooldown
                Spacer(modifier = Modifier.height(4.dp))
                if (viewModel.blueCooldownMillis > 0) {
                    Text("${viewModel.blueCooldownMillis / 1000}s", color = Color.Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    LinearProgressIndicator(
                        progress = { viewModel.blueCooldownMillis.toFloat() / (viewModel.settings.recaptureDelaySeconds * 1000f) },
                        modifier = Modifier.fillMaxWidth(0.8f).height(4.dp),
                        color = Color.Blue
                    )
                }
            }

            // --- VS TEXT ---
            Text(
                text = "VS",
                style = MaterialTheme.typography.displaySmall,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                fontWeight = FontWeight.Black,
                color = Color.Gray.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // --- RED TEAM CARD ---
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.1f)),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Color.Red),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f) // Square look
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("RED", color = Color.Red, fontWeight = FontWeight.Bold)
                        Text("${viewModel.redScore}", fontSize = 50.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    }
                }

                // Red Cooldown
                Spacer(modifier = Modifier.height(4.dp))
                if (viewModel.redCooldownMillis > 0) {
                    Text("${viewModel.redCooldownMillis / 1000}s", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    LinearProgressIndicator(
                        progress = { viewModel.redCooldownMillis.toFloat() / (viewModel.settings.recaptureDelaySeconds * 1000f) },
                        modifier = Modifier.fillMaxWidth(0.8f).height(4.dp),
                        color = Color.Red
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // --- 4. EVENT LOG (Feedback) ---
        Text("GAME FEED", style = MaterialTheme.typography.titleMedium, color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().height(100.dp),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = viewModel.lastEventMessage,
                    style = MaterialTheme.typography.headlineSmall,
                    color = viewModel.lastEventColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text("Scan a flag to capture it!", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    }
}
@Composable
fun CtfResultScreen(viewModel: CaptureTheFlagViewModel, navController: NavController) {
    val winnerText = when {
        viewModel.blueScore > viewModel.redScore -> "BLUE TEAM WINS!"
        viewModel.redScore > viewModel.blueScore -> "RED TEAM WINS!"
        else -> "DRAW!"
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("GAME OVER", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            winnerText,
            color = if(viewModel.blueScore > viewModel.redScore) Color.Blue else if(viewModel.redScore > viewModel.blueScore) Color.Red else Color.Gray,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(48.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Text("BLUE: ${viewModel.blueScore}", color = Color.Blue, fontWeight = FontWeight.Bold)
            Text("RED: ${viewModel.redScore}", color = Color.Red, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = { viewModel.resetGame() },
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("PLAY AGAIN")
        }

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("MAIN MENU")
        }
    }
}

// --- OPTIMIZED TIMER COMPONENT ---
@Composable
fun CtfTimerDisplay(millis: Long) {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10

    val timeText = "%02d:%02d:%02d".format(m, s, ms)

    Text(
        text = timeText,
        fontSize = 50.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        color = if(millis < 30000) Color.Red else MaterialTheme.colorScheme.onBackground
    )
}