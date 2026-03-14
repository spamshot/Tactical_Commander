package com.spam.tacticalcommander.screens.ctf


import android.app.Activity
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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

import androidx.navigation.NavController
import com.spam.tacticalcommander.viewmodel.CaptureTheFlagViewModel


@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun CtfResultScreen(viewModel: CaptureTheFlagViewModel, navController: NavController) {
    val view = LocalView.current

    val blueWins = viewModel.blueScore > viewModel.redScore
    val redWins = viewModel.redScore > viewModel.blueScore
    val isDraw = !blueWins && !redWins

    val bgColor = when {
        blueWins -> Color(0xFF1565C0)
        redWins -> Color(0xFFC62828)
        else -> Color(0xFF424242)
    }

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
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
                imageVector = if (isDraw) Icons.Default.Remove else Icons.Default.Flag,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(if (isCompact) 72.dp else 96.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "GAME OVER",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White.copy(alpha = 0.8f),
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    blueWins -> "BLUE TEAM WINS!"
                    redWins -> "RED TEAM WINS!"
                    else -> "IT'S A DRAW!"
                },
                fontSize = if (isCompact) 36.sp else 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Score summary
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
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
                            fontWeight = FontWeight.Bold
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
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = { viewModel.resetGame() },
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PLAY AGAIN", color = bgColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 18.sp else 22.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(2.dp, Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("MAIN MENU", fontSize = if (isCompact) 18.sp else 22.sp)
            }
        }
    }
}

@Composable
fun CtfTimerDisplay(millis: Long) {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10

    Text(
        text = "%02d:%02d:%02d".format(m, s, ms),
        fontSize = 50.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        color = if (millis < 30000) Color.Red else MaterialTheme.colorScheme.onBackground
    )
}