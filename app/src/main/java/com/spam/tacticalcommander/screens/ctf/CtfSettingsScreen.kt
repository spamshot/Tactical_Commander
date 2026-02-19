package com.spam.tacticalcommander.screens.ctf

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import com.spam.tacticalcommander.viewmodel.CaptureTheFlagViewModel
import com.spam.tacticalcommander.viewmodel.NfcViewModel

@Composable
fun CtfSettingsScreen(
    ctfViewModel: CaptureTheFlagViewModel,
    nfcViewModel: NfcViewModel
) {
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        // true  = dark icons (for light/white backgrounds)
        // false = light icons (for dark/black backgrounds)
    }


    val context = LocalContext.current
    var settings by remember { mutableStateOf(ctfViewModel.settings) }

    // Dialog State
    var showWriteDialog by remember { mutableStateOf(false) }
    var currentWriteTarget by remember { mutableStateOf("") }

    // Listen for Write Success
    LaunchedEffect(Unit) {
        nfcViewModel.writeStatus.collect { status ->
            if (status.contains("SUCCESS")) {
                // 1. Show Feedback
                Toast.makeText(context, "$currentWriteTarget Created Successfully!", Toast.LENGTH_SHORT).show()
                // 2. Update Counters
                ctfViewModel.incrementFlagCount(currentWriteTarget)
                // 3. Close Dialog
                showWriteDialog = false
            } else {
                Toast.makeText(context, "Write Failed. Try again.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("CTF CONFIGURATION", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Divider()

        // --- GAME SETTINGS ---
        // ... (Keep Points/Time Sliders) ...
        Text("Points to Win", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.pointsToWin.toFloat(),
            onValueChange = { settings = settings.copy(pointsToWin = it.toInt()) },
            valueRange = 1f..50f,
            steps = 49
        )
        Text("${settings.pointsToWin} Points")

        Text("Game Duration", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.gameTimeMinutes.toFloat(),
            onValueChange = { settings = settings.copy(gameTimeMinutes = it.toInt()) },
            valueRange = 1f..60f
        )
        Text("${settings.gameTimeMinutes} Minutes")

        Text("Recapture Delay", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = settings.recaptureDelaySeconds.toFloat(),
            onValueChange = { settings = settings.copy(recaptureDelaySeconds = it.toInt()) },
            valueRange = 0f..60f
        )
        Text("${settings.recaptureDelaySeconds} Seconds")

        Divider()

        // --- FLAG CREATION & SECURITY ---
        Text("FLAG CREATION", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // --- NEW: SECURE SWITCH ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Secure Match Codes", style = MaterialTheme.typography.titleMedium)
                Text("Prevents reusing old flags", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(
                checked = settings.useSecureMatchCode,
                onCheckedChange = { isSecure ->
                    // Update Settings
                    settings = settings.copy(useSecureMatchCode = isSecure)

                    // Logic: If turning ON, generate new code.
                    // ALWAYS reset counters because "Old" flags don't count for "New" mode context visually.
                    if (isSecure) {
                        ctfViewModel.refreshMatchCode()
                    }
                    ctfViewModel.resetFlagCounters() // FIX 2: Reset counters
                }
            )
        }

        // --- NEW: MATCH CODE DISPLAY ---
        if (settings.useSecureMatchCode) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFA000).copy(alpha = 0.1f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFA000))
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MATCH SECURITY CODE", color = Color(0xFFFFA000), fontWeight = FontWeight.Bold)
                    Text(
                        ctfViewModel.currentMatchCode,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Text("Flags must have this code to count.", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            // Blue Button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = {
                        // Determine Data String
                        val codeSuffix = if (settings.useSecureMatchCode) ":${ctfViewModel.currentMatchCode}" else ""
                        val finalData = "BLUE_FLAG$codeSuffix"

                        currentWriteTarget = finalData
                        nfcViewModel.enableWriteMode(finalData)
                        showWriteDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Blue)
                ) {
                    Text("WRITE BLUE")
                }
                Text("Created: ${ctfViewModel.blueFlagsWritten}", fontWeight = FontWeight.Bold)
            }

            // Red Button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = {
                        val codeSuffix = if (settings.useSecureMatchCode) ":${ctfViewModel.currentMatchCode}" else ""
                        val finalData = "RED_FLAG$codeSuffix"

                        currentWriteTarget = finalData
                        nfcViewModel.enableWriteMode(finalData)
                        showWriteDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("WRITE RED")
                }
                Text("Created: ${ctfViewModel.redFlagsWritten}", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // --- START ---
        Button(
            onClick = {
                ctfViewModel.settings = settings
                ctfViewModel.startGame()
            },
            modifier = Modifier.fillMaxWidth().height(60.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Green)
        ) {
            Text("START GAME", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }

    // --- WRITE DIALOG ---
    if (showWriteDialog) {
        Dialog(onDismissRequest = {
            showWriteDialog = false
            nfcViewModel.cancelWriteMode()
        }) {
            Card(
                modifier = Modifier.padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Ready to Write", style = MaterialTheme.typography.titleLarge, color = Color.Black)
                    Text("Hold phone to tag...", color = Color.Gray)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Show what we are writing
                    Text("Writing:", color = Color.Gray)
                    Text(
                        currentWriteTarget,
                        fontWeight = FontWeight.Bold,
                        color = if(currentWriteTarget.startsWith("BLUE")) Color.Blue else Color.Red
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = {
                        showWriteDialog = false
                        nfcViewModel.cancelWriteMode()
                    }) {
                        Text("CANCEL")
                    }
                }
            }
        }
    }
}