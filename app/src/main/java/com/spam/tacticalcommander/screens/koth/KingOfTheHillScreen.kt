package com.spam.tacticalcommander.screens.koth

import android.app.Activity
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.spam.tacticalcommander.model.KothGameState
import com.spam.tacticalcommander.model.KothTeam
import com.spam.tacticalcommander.viewmodel.KothViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun KingOfTheHillScreen(
    navController: NavController,
    viewModel: KothViewModel = viewModel()
) {
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        // true  = dark icons (for light/white backgrounds)
        // false = light icons (for dark/black backgrounds)
    }

    // OPTIMIZED GAME LOOP
    LaunchedEffect(viewModel.gameState) {
        if (viewModel.gameState == KothGameState.PLAYING) {
            var lastTime = System.currentTimeMillis()

            while (isActive) {
                withFrameMillis { } // Sync with frame

                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now

                viewModel.tickTimer(delta)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
        ) {
            when (viewModel.gameState) {
                KothGameState.SETTINGS -> KothSettingsScreen(viewModel)
                KothGameState.PLAYING -> KothPlayScreen(viewModel)
                KothGameState.FINISHED -> KothResultScreen(viewModel, navController)
            }
        }
    }
}


// --- OPTIMIZED TIMER DISPLAY ---
@Composable
fun KothTimerDisplay(viewModel: KothViewModel) {
    val timeMillis = viewModel.timeLeftMillis

    Text(
        text = formatKothTime(timeMillis),
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = 60.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace // Monospace prevents jitter
        ),
        color = if(timeMillis <= 30000) Color.Red else MaterialTheme.colorScheme.onBackground
    )
}

// --- 1. SETTINGS SCREEN ---
@Composable
fun KothSettingsScreen(viewModel: KothViewModel) {
    var settings by remember { mutableStateOf(viewModel.settings) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .statusBarsPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Flag,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("KING OF THE HILL", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(48.dp))

        Text("Game Length", style = MaterialTheme.typography.titleMedium)
        Text(
            "${settings.gameLengthMinutes} Minutes",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary
        )

        Slider(
            value = settings.gameLengthMinutes.toFloat(),
            onValueChange = { settings = settings.copy(gameLengthMinutes = it.toInt()) },
            valueRange = 1f..15f,
            steps = 13,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = {
                viewModel.settings = settings
                viewModel.startGame()
            },
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("START MATCH", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// --- 2. PLAY SCREEN (UPDATED LAYOUT) ---
@Composable
fun KothPlayScreen(viewModel: KothViewModel) {
    // Animation for Double XP Text
    val infiniteTransition = rememberInfiniteTransition()
    val xpColor by infiniteTransition.animateColor(
        initialValue = Color(0xFFFFD700), // Gold
        targetValue = Color.Red,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ), label = "xp"
    )

    // Animation for STOP Button (Pulse when active)
    val stopButtonColor by animateColorAsState(
        targetValue = if (viewModel.activeTeam != KothTeam.NONE) Color(0xFFFF9800) else Color.Gray,
        label = "stopBtn"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- TOP: TIMER ---
        KothTimerDisplay(viewModel)

        // Double XP Indicator
        if (viewModel.isDoubleXp) {
            Text(
                "DOUBLE XP ACTIVE (2x)",
                color = xpColor,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        } else {
            Text("HILL CONTEST", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- MIDDLE: TEAM CARDS ---
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KothHubCard(
                teamName = "BLUE TEAM",
                score = viewModel.blueScore,
                color = Color(0xFF2196F3),
                isActive = viewModel.activeTeam == KothTeam.BLUE,
                modifier = Modifier.weight(1f),
                onCapture = { viewModel.setHillOwner(KothTeam.BLUE) }
            )

            KothHubCard(
                teamName = "RED TEAM",
                score = viewModel.redScore,
                color = Color(0xFFF44336),
                isActive = viewModel.activeTeam == KothTeam.RED,
                modifier = Modifier.weight(1f),
                onCapture = { viewModel.setHillOwner(KothTeam.RED) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- BOTTOM: STOP BUTTON (UPDATED) ---
        // If someone is capturing, this button becomes Orange/Warning color to stand out
        val isContested = viewModel.activeTeam != KothTeam.NONE

        Button(
            onClick = { viewModel.stopCapping() },
            colors = ButtonDefaults.buttonColors(containerColor = stopButtonColor),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp), // Made taller
            border = if (isContested) BorderStroke(3.dp, Color.White) else null,
            elevation = ButtonDefaults.buttonElevation(if(isContested) 8.dp else 0.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PanTool, // Hand/Stop icon
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = if(isContested) "CONTESTED!" else "NO ONE CAPPING",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if(isContested) "TAP TO NEUTRALIZE HILL" else "Waiting for capture...",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}


// --- NEW COMPONENT: KOTH HUB CARD ---
@Composable
fun KothHubCard(
    teamName: String,
    score: Int,
    color: Color,
    isActive: Boolean,
    modifier: Modifier,
    onCapture: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxHeight(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = BorderStroke(if(isActive) 4.dp else 2.dp, color),
        elevation = CardDefaults.cardElevation(if(isActive) 8.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(40.dp)
                )
                Text(teamName, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }

            // Score Display
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SCORE", fontSize = 12.sp, color = Color.Gray)
                Text(
                    "$score",
                    fontSize = 50.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )

                // Status Badge
                if (isActive) {
                    Surface(
                        color = color,
                        shape = RoundedCornerShape(100),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text(
                            "CAPTURING (+1)",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Text("WAITING", color = Color.Gray, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }

            // Capture Button
            Button(
                onClick = onCapture,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(8.dp),
                // If we are already active, we can disable or keep enabled (kept enabled for feel)
                enabled = !isActive
            ) {
                if (isActive) {
                    Text("OWNED", fontWeight = FontWeight.Bold)
                } else {
                    Text("CAPTURE HILL", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- 3. RESULT SCREEN ---
@Composable
fun KothResultScreen(viewModel: KothViewModel, navController: NavController) {
    val winnerText = when {
        viewModel.blueScore > viewModel.redScore -> "BLUE TEAM WINS!"
        viewModel.redScore > viewModel.blueScore -> "RED TEAM WINS!"
        else -> "IT'S A DRAW!"
    }
    val winnerColor = when {
        viewModel.blueScore > viewModel.redScore -> Color(0xFF2196F3)
        viewModel.redScore > viewModel.blueScore -> Color(0xFFF44336)
        else -> Color.Gray
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = winnerColor, modifier = Modifier.size(100.dp))
        Spacer(modifier = Modifier.height(16.dp))

        Text("GAME OVER", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Text(winnerText, color = winnerColor, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

        Spacer(modifier = Modifier.height(48.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("BLUE", color = Color(0xFF2196F3), fontWeight = FontWeight.Bold)
                Text("${viewModel.blueScore}", fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("RED", color = Color(0xFFF44336), fontWeight = FontWeight.Bold)
                Text("${viewModel.redScore}", fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(64.dp))

        Button(
            onClick = { viewModel.resetGame() },
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("PLAY AGAIN", fontSize = 18.sp)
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

// Helper
fun formatKothTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10 // First 2 digits
    return "%02d:%02d:%02d".format(m, s, ms)
}