package com.spam.tacticalcommander.screens.ctf

import android.app.Activity
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Gray
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.spam.tacticalcommander.viewmodel.CaptureTheFlagViewModel


@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun CtfGamePlayScreen(viewModel: CaptureTheFlagViewModel) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Timer
        Text("TIME REMAINING", style = MaterialTheme.typography.labelSmall,
            color = Color.Gray, letterSpacing = 2.sp)
        CtfTimerDisplay(viewModel.timeLeftMillis)

        Spacer(modifier = Modifier.height(8.dp))

        // Goal Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("GOAL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp)
                Text(
                    "${viewModel.settings.pointsToWin} PTS",
                    style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Scoreboard
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Blue Team
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1565C0).copy(alpha = 0.1f)),
                    border = BorderStroke(2.dp, Color(0xFF1565C0)),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("BLUE", color = Color(0xFF1565C0), fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${viewModel.blueScore}",
                            fontSize = if (isCompact) 50.sp else 64.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1565C0)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (viewModel.blueCooldownMillis > 0) {
                    Text("${viewModel.blueCooldownMillis / 1000}s cooldown",
                        color = Color(0xFF1565C0), style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { viewModel.blueCooldownMillis.toFloat() / (viewModel.settings.recaptureDelaySeconds * 1000f) },
                        modifier = Modifier.fillMaxWidth(0.8f).height(4.dp),
                        color = Color(0xFF1565C0)
                    )
                }
            }

            Text(
                "VS",
                style = MaterialTheme.typography.displaySmall,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                color = Color.Gray.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Red Team
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFC62828).copy(alpha = 0.1f)),
                    border = BorderStroke(2.dp, Color(0xFFC62828)),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("RED", color = Color(0xFFC62828), fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${viewModel.redScore}",
                            fontSize = if (isCompact) 50.sp else 64.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC62828)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (viewModel.redCooldownMillis > 0) {
                    Text("${viewModel.redCooldownMillis / 1000}s cooldown",
                        color = Color(0xFFC62828), style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { viewModel.redCooldownMillis.toFloat() / (viewModel.settings.recaptureDelaySeconds * 1000f) },
                        modifier = Modifier.fillMaxWidth(0.8f).height(4.dp),
                        color = Color(0xFFC62828)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Event Feed
        Text("GAME FEED", style = MaterialTheme.typography.labelMedium,
            color = Color.Gray, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 90.dp else 110.dp),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = viewModel.lastEventMessage,
                    style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                    color = viewModel.lastEventColor,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text("Scan a flag to capture it!",
            style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    }
}