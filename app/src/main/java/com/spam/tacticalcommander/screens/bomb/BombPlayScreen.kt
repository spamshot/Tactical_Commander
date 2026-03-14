package com.spam.tacticalcommander.screens.bomb

import android.app.Activity
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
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
import com.spam.tacticalcommander.viewmodel.BombGameViewModel
import kotlin.collections.chunked
import kotlin.collections.forEach



//@Composable
//fun BombTimerDisplay(viewModel: BombGameViewModel) {
//    val timeMillis = viewModel.currentTime
//    val textColor = if (timeMillis < 10000) Color.Red else MaterialTheme.colorScheme.onBackground
//
//    Text(
//        text = formatBombTime(timeMillis),
//        style = MaterialTheme.typography.displayLarge.copy(
//            fontSize = 72.sp,
//            fontFamily = FontFamily.Monospace,
//            fontWeight = FontWeight.Bold
//        ),
//        color = textColor
//    )
//}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun BombPlayScreen(viewModel: BombGameViewModel) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val timeMillis = viewModel.currentTime
    val bgColor by animateColorAsState(
        if (timeMillis <= 10000 && (timeMillis / 500) % 2 == 0L)
            Color.Red.copy(alpha = 0.3f)
        else
            MaterialTheme.colorScheme.background
    )

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    val timerFontSize = if (isCompact) 64.sp else 86.sp
    val codeFontSize = if (isCompact) 44.sp else 60.sp
    val inputFontSize = if (isCompact) 36.sp else 48.sp
    val buttonHeight = if (isCompact) 70.dp else 90.dp
    val buttonFontSize = if (isCompact) 24.sp else 30.sp
    val horizontalPadding = if (isCompact) 16.dp else 32.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = horizontalPadding, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Timer
            Text(
                text = formatBombTime(timeMillis),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = timerFontSize,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = if (timeMillis < 10000) Color.Red else MaterialTheme.colorScheme.onBackground
            )

            // Target Code
            Text("TARGET DISARM CODE", color = Color.Gray, fontSize = 13.sp, letterSpacing = 2.sp)
            Text(
                text = viewModel.correctCode,
                fontSize = codeFontSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                lineHeight = codeFontSize * 1.2f
            )

            // Input Display
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black, RoundedCornerShape(12.dp))
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                for (i in 0 until viewModel.settings.codeLength) {
                    val char = if (i < viewModel.inputCode.length) viewModel.inputCode[i] else '_'
                    Text(
                        text = char.toString(),
                        color = Color.Green,
                        fontSize = inputFontSize,
                        modifier = Modifier.padding(horizontal = 6.dp),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Keypad
            val numbers = viewModel.keypadNumbers
            val gridNumbers = numbers.take(9)
            val bottomNumber = numbers.lastOrNull() ?: "0"

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                gridNumbers.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { digit ->
                            Button(
                                onClick = { viewModel.enterDigit(digit) },
                                modifier = Modifier.weight(1f).height(buttonHeight),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(digit, fontSize = buttonFontSize, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.clearInput() },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("C", fontSize = buttonFontSize)
                    }
                    Button(
                        onClick = { viewModel.enterDigit(bottomNumber) },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(bottomNumber, fontSize = buttonFontSize, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.backspace() },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("⌫", fontSize = buttonFontSize)
                    }
                }
            }
        }
    }
}

fun formatBombTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10
    return "%02d:%02d:%02d".format(m, s, ms)
}