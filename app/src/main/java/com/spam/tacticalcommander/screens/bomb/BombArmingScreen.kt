package com.spam.tacticalcommander.screens.bomb

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.model.GameState
import com.spam.tacticalcommander.utils.SoundManager
import com.spam.tacticalcommander.viewmodel.BombGameViewModel
import kotlinx.coroutines.delay

// --- 1. ARMING SCREEN ---
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun BombArmingScreen(viewModel: BombGameViewModel) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact
    val buttonSize = if (isCompact) 240.dp else 300.dp

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var isTimerRunning by remember { mutableStateOf(false) }
    var timerSecondsLeft by remember { mutableIntStateOf(viewModel.settings.armTimeSeconds) }

    // ✅ LONG PRESS ARMING - Start/Stop sound based on press state
    LaunchedEffect(isPressed) {
        if (isPressed && viewModel.settings.armingType == ArmingType.LONG_PRESS) {
            // Start arming sound when press begins
            SoundManager.startArmingSound()

            val startTime = System.currentTimeMillis()
            val requiredTime = viewModel.settings.armTimeSeconds * 1000L
            while (viewModel.armingProgress < 1f) {
                val elapsed = System.currentTimeMillis() - startTime
                viewModel.armingProgress = (elapsed / requiredTime.toFloat()).coerceIn(0f, 1f)
                if (viewModel.armingProgress >= 1f) {
                    viewModel.gameState = GameState.ARMED
                    SoundManager.stopArmingSound()  // Stop when armed
                }
                delay(16)
            }
        } else {
            // Stop arming sound when press released
            if (viewModel.settings.armingType == ArmingType.LONG_PRESS) {
                SoundManager.stopArmingSound()
            }
            viewModel.armingProgress = 0f
        }
    }

    // ✅ TIMER ARMING - Start/Stop sound with timer
    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning && viewModel.settings.armingType == ArmingType.TIMER) {
            // Start arming sound when timer begins
            SoundManager.startArmingSound()

            val totalTime = viewModel.settings.armTimeSeconds
            viewModel.armingProgress = 0f
            while (timerSecondsLeft > 0) {
                delay(1000L)
                timerSecondsLeft--
                viewModel.armingProgress = 1f - (timerSecondsLeft.toFloat() / totalTime)
            }
            viewModel.gameState = GameState.ARMED

            // Stop arming sound when timer completes
            SoundManager.stopArmingSound()
        }
    }

    // ✅ CLEANUP - Stop arming sound if we leave this screen
    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopArmingSound()
        }
    }

    val buttonModifier = Modifier
        .size(buttonSize)
        .background(Color.Red.copy(alpha = 0.1f), RoundedCornerShape(buttonSize / 2))
        .then(
            when (viewModel.settings.armingType) {
                ArmingType.BUTTON -> Modifier.clickable {
                    // ✅ INSTANT ARMING - No sound for instant button
                    viewModel.gameState = GameState.ARMED
                }
                ArmingType.TIMER -> Modifier.clickable(enabled = !isTimerRunning) {
                    isTimerRunning = true
                }
                ArmingType.LONG_PRESS -> Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { }
            }
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 48.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "ARMING SEQUENCE",
            style = if (isCompact)
                MaterialTheme.typography.headlineLarge
            else
                MaterialTheme.typography.displaySmall,
            color = Color.Red,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text("Code to Defuse:", style = MaterialTheme.typography.titleMedium, color = Color.Gray)

        Spacer(modifier = Modifier.height(4.dp))

        // Hidden code display
        Text(
            text = "?".repeat(viewModel.correctCode.length),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = if (isCompact) 48.sp else 64.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 8.sp
            ),
            fontWeight = FontWeight.Bold,
            color = Color.Red.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Interactive Arm Button
        Box(contentAlignment = Alignment.Center, modifier = buttonModifier) {
            if (viewModel.settings.armingType != ArmingType.BUTTON) {
                CircularProgressIndicator(
                    progress = { viewModel.armingProgress },
                    modifier = Modifier.size(buttonSize),
                    strokeWidth = if (isCompact) 12.dp else 16.dp,
                    color = Color.Red,
                    trackColor = Color.Red.copy(alpha = 0.2f)
                )
            } else {
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.size(buttonSize),
                    strokeWidth = 4.dp,
                    color = Color.Red.copy(alpha = 0.5f),
                    trackColor = Color.Transparent
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (viewModel.settings.armingType) {
                    ArmingType.BUTTON -> {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Arm",
                            modifier = Modifier.size(if (isCompact) 64.dp else 80.dp), tint = Color.Red)
                        Text("TAP TO ARM", color = Color.Red, fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 16.sp else 20.sp)
                    }
                    ArmingType.TIMER -> {
                        if (isTimerRunning) {
                            Text(
                                "$timerSecondsLeft",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = if (isCompact) 64.sp else 80.sp
                                ),
                                color = Color.Red,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start",
                                modifier = Modifier.size(if (isCompact) 64.dp else 80.dp), tint = Color.Red)
                            Text("START TIMER", color = Color.Red, fontWeight = FontWeight.Bold,
                                fontSize = if (isCompact) 16.sp else 20.sp)
                        }
                    }
                    ArmingType.LONG_PRESS -> {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Hold",
                            modifier = Modifier.size(if (isCompact) 64.dp else 80.dp),
                            tint = if (isPressed) Color.Red else Color.Red.copy(alpha = 0.5f))
                        Text("HOLD TO ARM", color = Color.Red, fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 16.sp else 20.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = when (viewModel.settings.armingType) {
                ArmingType.BUTTON -> "Tap to arm and defend the bomb."
                ArmingType.TIMER -> "Start the arming countdown."
                ArmingType.LONG_PRESS -> "Hold to arm."
            },
            color = Color.Gray,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}
