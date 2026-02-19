package com.spam.tacticalcommander.screens.bomb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.viewmodel.BombGameViewModel

@Composable
fun BombSetupScreen(viewModel: BombGameViewModel) {
    // Local state for settings before applying them to the ViewModel
    var settings by remember { mutableStateOf(viewModel.settings) }

    // Toggle state: true = Slider controls Minutes, false = Slider controls Seconds
    var isTimerInMinutes by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- HEADER ---
        Text(
            text = "Bomb Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Divider()

        // --- 1. EXPLOSION TIMER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Explosion Timer", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (isTimerInMinutes)
                        "${settings.timerDurationSeconds / 60} Minutes"
                    else
                        "${settings.timerDurationSeconds} Seconds",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Switch for Minutes/Seconds
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Use Mins", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isTimerInMinutes,
                    onCheckedChange = { isMinutes ->
                        isTimerInMinutes = isMinutes
                        if (isMinutes) {
                            // Snap to nearest minute when switching to minutes mode
                            val minutes = (settings.timerDurationSeconds / 60).coerceAtLeast(1)
                            settings = settings.copy(timerDurationSeconds = minutes * 60)
                        }
                    }
                )
            }
        }

        if (isTimerInMinutes) {
            // Minutes Slider: 1 to 60 minutes
            Slider(
                value = (settings.timerDurationSeconds / 60).toFloat(),
                onValueChange = {
                    val minutes = it.toInt()
                    settings = settings.copy(timerDurationSeconds = minutes * 60)
                },
                valueRange = 1f..60f,
                steps = 59
            )
        } else {
            // Seconds Slider: 10 to 300 seconds
            Slider(
                value = settings.timerDurationSeconds.toFloat(),
                onValueChange = {
                    settings = settings.copy(timerDurationSeconds = it.toInt())
                },
                valueRange = 10f..300f
            )
        }

        Divider()

        // --- 2. CODE LENGTH ---
        Text("Code Length", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "${settings.codeLength} Digits",
            color = MaterialTheme.colorScheme.primary
        )
        Slider(
            value = settings.codeLength.toFloat(),
            onValueChange = { settings = settings.copy(codeLength = it.toInt()) },
            valueRange = 2f..10f,
            steps = 8
        )

        Divider()

        // --- 3. MISTAKE PENALTY ---
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mistake Penalty", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "-${settings.penaltySeconds}s",
                color = Color.Red,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "(Applied on Wrong Code, Clear, or Backspace)",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )
        Slider(
            value = settings.penaltySeconds.toFloat(),
            onValueChange = { settings = settings.copy(penaltySeconds = it.toInt()) },
            valueRange = 0f..120f,
            steps = 23
        )

        Divider()

        // --- 4. ARMING METHOD ---
        Text("Arming Method", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArmingType.values().forEach { type ->
                FilterChip(
                    selected = settings.armingType == type,
                    onClick = { settings = settings.copy(armingType = type) },
                    label = { Text(type.name.replace("_", " ")) }
                )
            }
        }

        //Arming Method Delay Time
        if (settings.armingType != ArmingType.BUTTON) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Arming Hold/Delay Time: ${settings.armTimeSeconds}s")
            Slider(
                value = settings.armTimeSeconds.toFloat(),
                onValueChange = { settings = settings.copy(armTimeSeconds = it.toInt()) },
                valueRange = 1f..20f
            )
        }

        Divider()

        // --- 5. SCOREBOARD ---
        Text("Current Session Score", style = MaterialTheme.typography.titleMedium)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Defused Score (Green)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Defused",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "DEFUSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = "${viewModel.defusedScore}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                }

                // Vertical Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(50.dp)
                        .background(Color.Gray.copy(alpha = 0.5f))
                )

                // Exploded Score (Red)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Exploded",
                        tint = Color(0xFFF44336),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "EXPLODED",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF44336)
                    )
                    Text(
                        text = "${viewModel.explodedScore}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF44336)
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                TextButton(onClick = { viewModel.resetScores() }) {
                    Text("RESET SCORES")
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // --- START BUTTON ---
        Button(
            onClick = {
                viewModel.settings = settings
                viewModel.startGame()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("START GAME", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}
