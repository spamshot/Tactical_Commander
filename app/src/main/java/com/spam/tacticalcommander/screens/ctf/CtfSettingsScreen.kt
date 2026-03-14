package com.spam.tacticalcommander.screens.ctf

import android.app.Activity
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat

import com.spam.tacticalcommander.viewmodel.CaptureTheFlagViewModel
import com.spam.tacticalcommander.viewmodel.NfcViewModel

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun CtfSettingsScreen(
    ctfViewModel: CaptureTheFlagViewModel,
    nfcViewModel: NfcViewModel
) {
    val view = LocalView.current
    val context = LocalContext.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact
    val horizontalPadding = if (isCompact) 16.dp else 32.dp

    var settings by remember { mutableStateOf(ctfViewModel.settings) }
    var showWriteDialog by remember { mutableStateOf(false) }
    var currentWriteTarget by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        nfcViewModel.writeStatus.collect { status ->
            if (status.contains("SUCCESS")) {
                Toast.makeText(context, "$currentWriteTarget Created Successfully!", Toast.LENGTH_SHORT).show()
                ctfViewModel.incrementFlagCount(currentWriteTarget)
                showWriteDialog = false
            } else {
                Toast.makeText(context, "Write Failed. Try again.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "🚩 CTF Configuration",
            style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider()

        // --- GAME SETTINGS ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Game Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Text("Points to Win", style = MaterialTheme.typography.bodyMedium)
                Text("${settings.pointsToWin} Points", color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = settings.pointsToWin.toFloat(),
                    onValueChange = { settings = settings.copy(pointsToWin = it.toInt()) },
                    valueRange = 1f..50f,
                    steps = 49
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                Text("Game Duration", style = MaterialTheme.typography.bodyMedium)
                Text("${settings.gameTimeMinutes} Minutes", color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = settings.gameTimeMinutes.toFloat(),
                    onValueChange = { settings = settings.copy(gameTimeMinutes = it.toInt()) },
                    valueRange = 1f..120f
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                Text("Recapture Delay", style = MaterialTheme.typography.bodyMedium)
                Text("${settings.recaptureDelaySeconds} Seconds", color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = settings.recaptureDelaySeconds.toFloat(),
                    onValueChange = { settings = settings.copy(recaptureDelaySeconds = it.toInt()) },
                    valueRange = 0f..60f
                )
            }
        }

        // --- FLAG CREATION & SECURITY ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Flag Creation & Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Secure Match Codes", style = MaterialTheme.typography.bodyMedium)
                        Text("Prevents reusing old flags", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.useSecureMatchCode,
                        onCheckedChange = { isSecure ->
                            settings = settings.copy(useSecureMatchCode = isSecure)
                            if (isSecure) ctfViewModel.refreshMatchCode()
                            ctfViewModel.resetFlagCounters()
                        }
                    )
                }

                if (settings.useSecureMatchCode) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFA000).copy(alpha = 0.1f)),
                        border = BorderStroke(1.dp, Color(0xFFFFA000)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("MATCH SECURITY CODE", color = Color(0xFFFFA000), fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                ctfViewModel.currentMatchCode,
                                fontSize = if (isCompact) 32.sp else 40.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFFFA000)
                            )
                            Text("Flags must have this code to count.",
                                style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                }

                // Write Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Blue
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = {
                                val codeSuffix = if (settings.useSecureMatchCode) ":${ctfViewModel.currentMatchCode}" else ""
                                val finalData = "BLUE_FLAG$codeSuffix"
                                currentWriteTarget = finalData
                                nfcViewModel.enableWriteMode(finalData)
                                showWriteDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("WRITE BLUE", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Created: ${ctfViewModel.blueFlagsWritten}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1565C0),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    // Red
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = {
                                val codeSuffix = if (settings.useSecureMatchCode) ":${ctfViewModel.currentMatchCode}" else ""
                                val finalData = "RED_FLAG$codeSuffix"
                                currentWriteTarget = finalData
                                nfcViewModel.enableWriteMode(finalData)
                                showWriteDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("WRITE RED", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Created: ${ctfViewModel.redFlagsWritten}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC62828),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // --- SESSION SCOREBOARD ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Session Score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Blue Wins
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Flag, "Blue Wins",
                            tint = Color(0xFF1565C0), modifier = Modifier.size(if (isCompact) 32.dp else 40.dp))
                        Text("BLUE WINS", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1565C0))
                        Text("${ctfViewModel.blueSessionWins}", fontSize = if (isCompact) 28.sp else 36.sp,
                            fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(60.dp)
                            .background(Color.Gray.copy(alpha = 0.4f))
                    )

                    // Red Wins
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Flag, "Red Wins",
                            tint = Color(0xFFC62828), modifier = Modifier.size(if (isCompact) 32.dp else 40.dp))
                        Text("RED WINS", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC62828))
                        Text("${ctfViewModel.redSessionWins}", fontSize = if (isCompact) 28.sp else 36.sp,
                            fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = { ctfViewModel.resetSessionScores() }) {
                    Text("RESET SCORES", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                ctfViewModel.settings = settings
                ctfViewModel.startGame()
            },
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 56.dp else 68.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
        ) {
            Text("START GAME", color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 18.sp else 22.sp)
        }
    }

    // --- WRITE DIALOG ---
    if (showWriteDialog) {
        val isBlue = currentWriteTarget.startsWith("BLUE")
        Dialog(onDismissRequest = {
            showWriteDialog = false
            nfcViewModel.cancelWriteMode()
        }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = if (isBlue) Color(0xFF1565C0) else Color(0xFFC62828))
                    Text("Ready to Write", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Hold phone to NFC tag...", color = Color.Gray)
                    HorizontalDivider()
                    Text("Writing:", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    Text(
                        currentWriteTarget,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (isBlue) Color(0xFF1565C0) else Color(0xFFC62828),
                        fontFamily = FontFamily.Monospace
                    )
                    OutlinedButton(
                        onClick = {
                            showWriteDialog = false
                            nfcViewModel.cancelWriteMode()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("CANCEL")
                    }
                }
            }
        }
    }
}