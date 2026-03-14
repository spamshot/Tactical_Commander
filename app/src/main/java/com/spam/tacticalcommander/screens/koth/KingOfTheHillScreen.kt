package com.spam.tacticalcommander.screens.koth

import android.app.Activity
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PanTool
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
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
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
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun KingOfTheHillScreen(
    navController: NavController,
    viewModel: KothViewModel = viewModel()
) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    LaunchedEffect(viewModel.gameState) {
        if (viewModel.gameState == KothGameState.PLAYING) {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                withFrameMillis { }
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now
                viewModel.tickTimer(delta)
            }
        }
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (viewModel.gameState) {
                KothGameState.SETTINGS -> KothSettingsScreen(viewModel, isCompact)
                KothGameState.PLAYING -> KothPlayScreen(viewModel, isCompact)
                KothGameState.FINISHED -> KothResultScreen(viewModel, navController, isCompact)
            }
        }
    }
}

// --- TIMER DISPLAY ---
@Composable
fun KothTimerDisplay(viewModel: KothViewModel, isCompact: Boolean) {
    val timeMillis = viewModel.timeLeftMillis
    Text(
        text = formatKothTime(timeMillis),
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = if (isCompact) 60.sp else 80.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        ),
        color = if (timeMillis <= 30000) Color.Red else MaterialTheme.colorScheme.onBackground
    )
}

// --- 1. SETTINGS SCREEN ---
@Composable
fun KothSettingsScreen(viewModel: KothViewModel, isCompact: Boolean) {
    var settings by remember { mutableStateOf(viewModel.settings) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 24.dp else 64.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Flag,
            contentDescription = null,
            modifier = Modifier.size(if (isCompact) 80.dp else 110.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "KING OF THE HILL",
            style = if (isCompact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Preset game mode. The most points at the end of the game wins. Double XP in the last 60 seconds", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(38.dp))


        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Game Length", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text(
                    "${settings.gameLengthMinutes} Minutes",
                    style = if (isCompact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = settings.gameLengthMinutes.toFloat(),
                    onValueChange = { settings = settings.copy(gameLengthMinutes = it.toInt()) },
                    valueRange = 1f..30f,
                    steps = 13
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = {
                viewModel.settings = settings
                viewModel.startGame()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 60.dp else 72.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("START MATCH",
                fontSize = if (isCompact) 20.sp else 24.sp,
                fontWeight = FontWeight.Bold)
        }
    }
}

// --- 2. PLAY SCREEN ---
@Composable
fun KothPlayScreen(viewModel: KothViewModel, isCompact: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "xp")
    val xpColor by infiniteTransition.animateColor(
        initialValue = Color(0xFFFFD700),
        targetValue = Color.Red,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ), label = "xp"
    )

    val stopButtonColor by animateColorAsState(
        targetValue = if (viewModel.activeTeam != KothTeam.NONE) Color(0xFFFF9800) else Color.Gray,
        label = "stopBtn"
    )

    val isContested = viewModel.activeTeam != KothTeam.NONE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KothTimerDisplay(viewModel, isCompact)

        if (viewModel.isDoubleXp) {
            Text(
                "⚡ DOUBLE XP ACTIVE (2x)",
                color = xpColor,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 18.sp else 22.sp
            )

        } else {
            Text("HILL CONTEST",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KothHubCard(
                teamName = "BLUE TEAM",
                score = viewModel.blueScore,
                color = Color(0xFF1565C0),
                isActive = viewModel.activeTeam == KothTeam.BLUE,
                isCompact = isCompact,
                modifier = Modifier.weight(1f),
                onCapture = { viewModel.setHillOwner(KothTeam.BLUE)

                }
            )
            KothHubCard(
                teamName = "RED TEAM",
                score = viewModel.redScore,
                color = Color(0xFFC62828),
                isActive = viewModel.activeTeam == KothTeam.RED,
                isCompact = isCompact,
                modifier = Modifier.weight(1f),
                onCapture = { viewModel.setHillOwner(KothTeam.RED)

                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.stopCapping() },
            colors = ButtonDefaults.buttonColors(containerColor = stopButtonColor),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 80.dp else 96.dp),
            border = if (isContested) BorderStroke(3.dp, Color.White) else null,
            elevation = ButtonDefaults.buttonElevation(if (isContested) 8.dp else 0.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PanTool,
                contentDescription = null,
                modifier = Modifier.size(if (isCompact) 36.dp else 44.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = if (isContested) "CONTESTED!" else "NO ONE CAPPING",
                    fontSize = if (isCompact) 22.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (isContested) "TAP TO NEUTRALIZE HILL" else "Waiting for capture...",
                    fontSize = if (isCompact) 13.sp else 16.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// --- KOTH HUB CARD ---
@Composable
fun KothHubCard(
    teamName: String,
    score: Int,
    color: Color,
    isActive: Boolean,
    isCompact: Boolean,
    modifier: Modifier,
    onCapture: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxHeight(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = BorderStroke(if (isActive) 4.dp else 2.dp, color),
        elevation = CardDefaults.cardElevation(if (isActive) 8.dp else 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(if (isCompact) 40.dp else 52.dp)
                )
                Text(teamName, color = color, fontWeight = FontWeight.Bold,
                    style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SCORE", fontSize = 11.sp, color = Color.Gray, letterSpacing = 2.sp)
                Text(
                    "$score",
                    fontSize = if (isCompact) 50.sp else 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    fontFamily = FontFamily.Monospace
                )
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
                            fontSize = 11.sp
                        )
                    }
                } else {
                    Text("WAITING", color = Color.Gray,
                        fontSize = if (isCompact) 13.sp else 15.sp,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }

            Button(
                onClick = onCapture,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 50.dp else 60.dp),
                shape = RoundedCornerShape(10.dp),
                enabled = !isActive
            ) {
                Text(
                    if (isActive) "OWNED" else "CAPTURE HILL",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 13.sp else 16.sp
                )
            }
        }
    }
}

// --- 3. RESULT SCREEN ---
@Composable
fun KothResultScreen(viewModel: KothViewModel, navController: NavController, isCompact: Boolean) {
    val blueWins = viewModel.blueScore > viewModel.redScore
    val redWins = viewModel.redScore > viewModel.blueScore
    val isDraw = !blueWins && !redWins

    val bgColor = when {
        blueWins -> Color(0xFF1565C0)
        redWins -> Color(0xFFC62828)
        else -> Color(0xFF424242)
    }

    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = if (isCompact) 24.dp else 64.dp, vertical = 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(if (isCompact) 80.dp else 110.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "GAME OVER",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.headlineSmall,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    blueWins -> "BLUE TEAM WINS!"
                    redWins -> "RED TEAM WINS!"
                    else -> "IT'S A DRAW!"
                },
                color = Color.White,
                fontSize = if (isCompact) 36.sp else 48.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BLUE", color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp)
                        Text(
                            "${viewModel.blueScore}",
                            color = Color.White,
                            fontSize = if (isCompact) 48.sp else 60.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text("—", color = Color.White.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.headlineLarge)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RED", color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp)
                        Text(
                            "${viewModel.redScore}",
                            color = Color.White,
                            fontSize = if (isCompact) 48.sp else 60.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = { viewModel.resetGame() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PLAY AGAIN", color = bgColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 18.sp else 22.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = { navController.popBackStack() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("MAIN MENU", fontSize = if (isCompact) 18.sp else 22.sp)
            }
        }
    }
}

fun formatKothTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10
    return "%02d:%02d:%02d".format(m, s, ms)
}