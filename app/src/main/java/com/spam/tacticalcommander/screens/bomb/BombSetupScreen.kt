package com.spam.tacticalcommander.screens.bomb

import android.app.Activity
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.viewmodel.BombGameViewModel

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun BombSetupScreen(viewModel: BombGameViewModel) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    var settings by remember { mutableStateOf(viewModel.settings) }
    var isTimerInMinutes by remember { mutableStateOf(false) }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact
    val horizontalPadding = if (isCompact) 16.dp else 32.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- HEADER ---
        Text(
            text = "💣 Bomb Settings",
            style = if (isCompact)
                MaterialTheme.typography.headlineMedium
            else
                MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider()

        // --- 1. EXPLOSION TIMER ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Explosion Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (isTimerInMinutes)
                                "${settings.timerDurationSeconds / 60} Minutes"
                            else
                                "${settings.timerDurationSeconds} Seconds",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Use Mins", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isTimerInMinutes,
                            onCheckedChange = { isMinutes ->
                                isTimerInMinutes = isMinutes
                                if (isMinutes) {
                                    val minutes = (settings.timerDurationSeconds / 60).coerceAtLeast(1)
                                    settings = settings.copy(timerDurationSeconds = minutes * 60)
                                }
                            }
                        )
                    }
                }

                if (isTimerInMinutes) {
                    Slider(
                        value = (settings.timerDurationSeconds / 60).toFloat(),
                        onValueChange = { settings = settings.copy(timerDurationSeconds = it.toInt() * 60) },
                        valueRange = 1f..60f,
                        steps = 59
                    )
                } else {
                    Slider(
                        value = settings.timerDurationSeconds.toFloat(),
                        onValueChange = { settings = settings.copy(timerDurationSeconds = it.toInt()) },
                        valueRange = 60f..300f
                    )
                }
            }
        }

        // --- 2. CODE LENGTH ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Code Length", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${settings.codeLength} Digits", color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = settings.codeLength.toFloat(),
                    onValueChange = { settings = settings.copy(codeLength = it.toInt()) },
                    valueRange = 2f..10f,
                    steps = 8
                )
            }
        }

        // --- 3. MISTAKE PENALTY ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mistake Penalty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "-${settings.penaltySeconds}s",
                        color = Color.Red,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Text(
                    "(Applied on Wrong Code, Clear, or Backspace)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.penaltySeconds.toFloat(),
                    onValueChange = { settings = settings.copy(penaltySeconds = it.toInt()) },
                    valueRange = 0f..120f,
                    steps = 23
                )
            }
        }

        // --- 4. ARMING METHOD ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Arming Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
                if (settings.armingType != ArmingType.BUTTON) {
                    Text(
                        "Arming Hold/Delay: ${settings.armTimeSeconds}s",
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = settings.armTimeSeconds.toFloat(),
                        onValueChange = { settings = settings.copy(armTimeSeconds = it.toInt()) },
                        valueRange = 1f..20f
                    )
                }
            }
        }

        // --- 5. SCOREBOARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Current Session Score",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Defused
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Defused",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(if (isCompact) 40.dp else 52.dp)
                        )
                        Text("DEFUSED", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                        Text(
                            "${viewModel.defusedScore}",
                            style = if (isCompact)
                                MaterialTheme.typography.headlineMedium
                            else
                                MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(60.dp)
                            .background(Color.Gray.copy(alpha = 0.4f))
                    )

                    // Exploded
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Exploded",
                            tint = Color(0xFFF44336),
                            modifier = Modifier.size(if (isCompact) 40.dp else 52.dp)
                        )
                        Text("EXPLODED", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF44336))
                        Text(
                            "${viewModel.explodedScore}",
                            style = if (isCompact)
                                MaterialTheme.typography.headlineMedium
                            else
                                MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF44336)
                        )
                    }
                }

                TextButton(onClick = { viewModel.resetScores() }) {
                    Text("RESET SCORES", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- START BUTTON ---
        Button(
            onClick = {
                viewModel.settings = settings
                viewModel.startGame()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 56.dp else 68.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(
                "START GAME",
                fontSize = if (isCompact) 18.sp else 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
