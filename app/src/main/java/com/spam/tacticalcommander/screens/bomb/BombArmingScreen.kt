package com.spam.tacticalcommander.screens.bomb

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.model.GameState
import com.spam.tacticalcommander.viewmodel.BombGameViewModel
import kotlinx.coroutines.delay

// --- 1. ARMING SCREEN ---
@Composable
fun BombArmingScreen(viewModel: BombGameViewModel) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // --- TIMER STATE ---
    var isTimerRunning by remember { mutableStateOf(false) }
    var timerSecondsLeft by remember { mutableIntStateOf(viewModel.settings.armTimeSeconds) }

    // Logic: Long Press. If pressed, increase progress. If released, reset immediately.
    LaunchedEffect(isPressed) {
        if (isPressed) {
            val startTime = System.currentTimeMillis()
            val requiredTime = viewModel.settings.armTimeSeconds * 1000L

            while (viewModel.armingProgress < 1f) {
                val elapsed = System.currentTimeMillis() - startTime
                viewModel.armingProgress = (elapsed / requiredTime.toFloat()).coerceIn(0f, 1f)

                if (viewModel.armingProgress >= 1f) {
                    viewModel.gameState = GameState.ARMED
                }
                delay(16) // Frame delay
            }
        } else {
            // Reset progress if finger is lifted early
            viewModel.armingProgress = 0f
        }
    }

    // Logic: Timer Countdown (Triggered manually)
    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning && viewModel.settings.armingType == ArmingType.TIMER) {
            val totalTime = viewModel.settings.armTimeSeconds

            // Initial reset
            viewModel.armingProgress = 0f

            while (timerSecondsLeft > 0) {
                delay(1000L) // Wait 1 second
                timerSecondsLeft--
                // Update progress bar based on time left
                viewModel.armingProgress = 1f - (timerSecondsLeft.toFloat() / totalTime)
            }
            // Time is up
            viewModel.gameState = GameState.ARMED
        }
    }
    // --- DYNAMIC MODIFIER ---
    // We determine the click behavior based on the Arming Type
    val buttonModifier = Modifier
        .size(240.dp)
        .background(
            color = Color.Red.copy(alpha = 0.1f),
            shape = RoundedCornerShape(120.dp)
        )
        .then(
            when (viewModel.settings.armingType) {
                ArmingType.BUTTON -> {
                    // Simple Click: Fires on tap release
                    Modifier.clickable { viewModel.gameState = GameState.ARMED }
                }
                ArmingType.TIMER -> {
                    // Timer Click: Starts local timer logic
                    Modifier.clickable(enabled = !isTimerRunning) { isTimerRunning = true }
                }
                ArmingType.LONG_PRESS -> {
                    // Interaction Click: Tracks press state for the LaunchedEffect above
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { }
                }
            }
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(), // Keep safety padding
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ARMING SEQUENCE", style = MaterialTheme.typography.headlineLarge, color = Color.Red)
        Spacer(modifier = Modifier.height(20.dp))

        Text("Code to Defuse:", style = MaterialTheme.typography.titleMedium)

        // --- CODE DISPLAY ---
        val hideCode = viewModel.correctCode.length
        var resultString = ""
        repeat(1) {
            for (i in 0 until hideCode) {
                resultString += ("?")
            }
        }
        Text(resultString, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)

//        Text(viewModel.correctCode, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(40.dp))

        // --- INTERACTIVE BUTTON ---
        Box(
            contentAlignment = Alignment.Center,
            modifier = buttonModifier // Apply the specific modifier here
        ) {
            // A. Progress Ring (Only for Timer or Long Press)
            if (viewModel.settings.armingType != ArmingType.BUTTON) {
                CircularProgressIndicator(
                    progress = { viewModel.armingProgress },
                    modifier = Modifier.size(240.dp),
                    strokeWidth = 12.dp,
                    color = Color.Red,
                    trackColor = Color.Red.copy(alpha = 0.2f),
                )
            } else {
                // Static Ring for Button Mode (Purely visual decoration)
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.size(240.dp),
                    strokeWidth = 4.dp,
                    color = Color.Red.copy(alpha = 0.5f),
                    trackColor = Color.Transparent,
                )
            }

            // B. Center Icon / Text
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (viewModel.settings.armingType) {
                    ArmingType.BUTTON -> {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Arm",
                            modifier = Modifier.size(64.dp),
                            tint = Color.Red
                        )
                        Text("TAP TO ARM", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                    ArmingType.TIMER -> {
                        if (isTimerRunning) {
                            Text(
                                text = "$timerSecondsLeft",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.Red,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start", modifier = Modifier.size(64.dp), tint = Color.Red)
                            Text("START TIMER", color = Color.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                    ArmingType.LONG_PRESS -> {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Hold",
                            modifier = Modifier.size(64.dp),
                            tint = if (isPressed) Color.Red else Color.Red.copy(alpha = 0.5f)
                        )
                        Text("HOLD TO ARM", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        val helperText = when(viewModel.settings.armingType) {
            ArmingType.BUTTON -> "Tap to arm and defend the bomb."
            ArmingType.TIMER -> "Start the arming countdown."
            ArmingType.LONG_PRESS -> "Hold to arm."
        }
        Text(helperText, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
    }
}