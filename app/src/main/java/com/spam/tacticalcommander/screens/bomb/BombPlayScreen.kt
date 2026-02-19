package com.spam.tacticalcommander.screens.bomb

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spam.tacticalcommander.viewmodel.BombGameViewModel
import kotlin.collections.chunked
import kotlin.collections.forEach



@Composable
fun BombTimerDisplay(viewModel: BombGameViewModel) {
    // Only this component reads 'currentTime' frequently
    val timeMillis = viewModel.currentTime

    // Text Color logic
    val textColor = if (timeMillis < 10000) Color.Red else MaterialTheme.colorScheme.onBackground

    Text(
        text = formatBombTime(timeMillis),
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = 72.sp,
            fontFamily = FontFamily.Monospace, // Monospace prevents jitter
            fontWeight = FontWeight.Bold
        ),
        color = textColor
    )
}
// --- 2. PLAY SCREEN (The Bomb) ---
@Composable
fun BombPlayScreen(viewModel: BombGameViewModel) {
    // Background Flash Logic (State read is minimal here)
    val timeMillis = viewModel.currentTime
    val bgColor by animateColorAsState(
        if (timeMillis <= 10000 && (timeMillis / 500) % 2 == 0L) Color.Red.copy(alpha = 0.3f) else MaterialTheme.colorScheme.background
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // REPLACED standard Text with Optimized Component
        BombTimerDisplay(viewModel)

        Spacer(modifier = Modifier.height(12.dp))
        Text("TARGET DISARM CODE", color = Color.Gray, fontSize = 14.sp)
        Text(
            text = viewModel.correctCode,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 8.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            lineHeight = 50.sp
        )

//        Text("TARGET: ${viewModel.correctCode}", style = MaterialTheme.typography.titleMedium, color = Color.Gray, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(10.dp))

        // Input Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black, RoundedCornerShape(8.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            for (i in 0 until viewModel.settings.codeLength) {
                val char = if (i < viewModel.inputCode.length) viewModel.inputCode[i] else '_'
                Text(
                    text = char.toString(),
                    color = Color.Green,
                    fontSize = 40.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Keypad Logic (This block is static unless buttons are pressed, so no lag!)
        val numbers = viewModel.keypadNumbers
        val gridNumbers = numbers.take(9)
        val bottomNumber = numbers.lastOrNull() ?: "0"

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = gridNumbers.chunked(3)
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { digit ->
                        Button(
                            onClick = { viewModel.enterDigit(digit) },
                            modifier = Modifier.weight(1f).height(70.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(digit, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Bottom Row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.clearInput() },
                    modifier = Modifier.weight(1f).height(70.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("C", fontSize = 24.sp)
                }

                Button(
                    onClick = { viewModel.enterDigit(bottomNumber) },
                    modifier = Modifier.weight(1f).height(70.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(bottomNumber, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.backspace() },
                    modifier = Modifier.weight(1f).height(70.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("<", fontSize = 24.sp)
                }
            }
        }
    }
}

fun formatBombTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10 // First 2 digits of MS
    return "%02d:%02d:%02d".format(m, s, ms)
}