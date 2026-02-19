package com.spam.tacticalcommander.screens.nfcBomb

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.NfcBombGameState
//import com.spam.tacticalcommander.screens.nuclear.NuclearTimerDisplay
import com.spam.tacticalcommander.viewmodel.NfcBombViewModel
import com.spam.tacticalcommander.viewmodel.NfcViewModel
import kotlinx.coroutines.isActive

@Composable
fun NfcBombScreen(
    navController: NavController,
    nfcViewModel: NfcViewModel,
    gameViewModel: NfcBombViewModel = viewModel()
) {

    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        // true  = dark icons (for light/white backgrounds)
        // false = light icons (for dark/black backgrounds)
    }

    // 1. NFC Listener
    val latestTag by nfcViewModel.nfcTagState.collectAsState()
    LaunchedEffect(latestTag) {
        latestTag?.let { gameViewModel.onNfcTagDetected(it) }
    }

    // 2. Timer Loop (Optimized)
    LaunchedEffect(gameViewModel.gameState) {
        if (gameViewModel.gameState == NfcBombGameState.PLAYING) {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                withFrameMillis { }
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now
                gameViewModel.tickTimer(delta)
            }
        }
    }

    // 3. Router
    when (gameViewModel.gameState) {
        NfcBombGameState.SETTINGS -> NfcBombSettingsScreen(gameViewModel, nfcViewModel)
        NfcBombGameState.PLAYING -> NfcBombPlayScreen(gameViewModel)
        NfcBombGameState.DEFUSED -> NfcBombResultScreen(true, gameViewModel, navController)
        NfcBombGameState.EXPLODED -> NfcBombResultScreen(false, gameViewModel, navController)
    }
}

// --- SETTINGS SCREEN ---
@Composable
fun NfcBombSettingsScreen(
    viewModel: NfcBombViewModel,
    nfcViewModel: NfcViewModel
) {
    var settings by remember { mutableStateOf(viewModel.settings) }
    var showWriteDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Write Listener
    LaunchedEffect(Unit) {
        nfcViewModel.writeStatus.collect { status ->
            if (status.contains("SUCCESS")) {
                Toast.makeText(context, "Defuse Kit Created!", Toast.LENGTH_SHORT).show()
                viewModel.incrementKitCount()
                showWriteDialog = false
            } else {
                Toast.makeText(context, "Write Failed", Toast.LENGTH_SHORT).show()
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
        Text("NFC DEFUSAL SETUP", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Divider()

        // 1. Timer (MINUTES ONLY)
        // We divide settings.timerSeconds by 60 for the display and slider value
        val minutes = settings.timerSeconds / 60
        Text("Bomb Timer: $minutes Minutes")
        Slider(
            value = minutes.toFloat(),
            onValueChange = {
                // Convert back to seconds for storage
                settings = settings.copy(timerSeconds = it.toInt() * 60)
            },
            valueRange = 1f..60f, // 1 min to 60 mins
            steps = 59
        )

        Divider()

        // 2. Code Lengths
        Text("Code Lengths", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("With Kit (Short): ${settings.shortCodeLength}", modifier = Modifier.width(120.dp))
            Slider(
                value = settings.shortCodeLength.toFloat(),
                onValueChange = { settings = settings.copy(shortCodeLength = it.toInt()) },
                valueRange = 3f..8f,
                steps = 4
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("No Kit (Long): ${settings.longCodeLength}", modifier = Modifier.width(120.dp))
            Slider(
                value = settings.longCodeLength.toFloat(),
                onValueChange = { settings = settings.copy(longCodeLength = it.toInt()) },
                valueRange = 8f..20f,
                steps = 11
            )
        }

        // 3. Penalty
        Text("Penalty: -${settings.penaltySeconds}s")
        Slider(
            value = settings.penaltySeconds.toFloat(),
            onValueChange = { settings = settings.copy(penaltySeconds = it.toInt()) },
            valueRange = 10f..120f
        )

        Divider()

        // 4. NFC Kit Creator
        Text("DEFUSE KIT WRITER", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Secure Kits", style = MaterialTheme.typography.titleMedium)
                Text("Lock kits to this match", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(
                checked = settings.useSecureMatchCode,
                onCheckedChange = { isSecure ->
                    settings = settings.copy(useSecureMatchCode = isSecure)
                    if(isSecure) {
                        viewModel.refreshMatchCode()
                    }
                    // NEW: Reset counter when switching
                    viewModel.resetKitCount()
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
                        viewModel.currentMatchCode,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Text("Flags must have this code to count.", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }

//        if (settings.useSecureMatchCode) {
//            Text("Match Code: ${viewModel.currentMatchCode}", color = Color.Gray, fontFamily = FontFamily.Monospace)
//        }

        Button(
            onClick = {
                val suffix = if(settings.useSecureMatchCode) ":${viewModel.currentMatchCode}" else ""
                nfcViewModel.enableWriteMode("DEFUSE_KIT$suffix")
                showWriteDialog = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Blue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("WRITE DEFUSE KIT TAG")
        }
        Text("Kits Created: ${viewModel.kitCreationCount}", modifier = Modifier.align(Alignment.CenterHorizontally))

        Divider()

        // 5. Scoreboard
        Text("SESSION SCORE", fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Text("DEFUSED: ${viewModel.gamesWon}", color = Color.Green, fontSize = 20.sp)
            Text("EXPLODED: ${viewModel.gamesLost}", color = Color.Red, fontSize = 20.sp)
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                viewModel.settings = settings
                viewModel.startGame()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("ARM BOMB", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }

    // (Write Dialog code remains the same as previous)
    if (showWriteDialog) {
        Dialog(onDismissRequest = { showWriteDialog = false; nfcViewModel.cancelWriteMode() }) {
            Card(modifier = Modifier.padding(16.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ready to Write", style = MaterialTheme.typography.headlineSmall)
                    Text("Scan tag now...")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { showWriteDialog = false; nfcViewModel.cancelWriteMode() }) { Text("CANCEL") }
                }
            }
        }
    }
}

// --- PLAY SCREEN ---
@Composable
fun NfcBombPlayScreen(viewModel: NfcBombViewModel) {
    // 1. Flash background on panic (Time low or recent penalty)
    val timeMillis = viewModel.currentTime
    val bgColor by animateColorAsState(
        if (timeMillis <= 30000 && (timeMillis / 250) % 2 == 0L)
            Color.Red.copy(alpha = 0.3f)
        else
            MaterialTheme.colorScheme.background
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- TIMER DISPLAY ---
        // Fixed: We implement the text directly here instead of using the Nuclear component
        Text(
            text = formatNfcTime(viewModel.currentTime),
            fontSize = 70.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace, // Monospace prevents jitter
            color = if(viewModel.currentTime < 30000) Color.Red else MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(20.dp))

        // --- HACK STATUS BOX ---
        // Shows Green if Kit is Active, Red if Manual
        Card(
            colors = CardDefaults.cardColors(containerColor = viewModel.hackStatusColor.copy(alpha = 0.1f)),
            border = BorderStroke(2.dp, viewModel.hackStatusColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = viewModel.hackStatusMessage,
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                color = viewModel.hackStatusColor
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- TARGET CODE ---
        // Logic: Shows SHORT code if Kit scanned, LONG code if not
        val targetCode = if (viewModel.isKitActive) viewModel.activeShortCode else viewModel.activeLongCode

        Text("REQUIRED SEQUENCE", color = Color.Gray, fontSize = 12.sp)
        Text(
            text = targetCode,
            // Adjust font size based on length so it fits
            fontSize = if (viewModel.isKitActive) 60.sp else 32.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 4.sp,
            lineHeight = 40.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // --- INPUT DISPLAY ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black, RoundedCornerShape(8.dp))
                .padding(16.dp)
                .height(80.dp), // Fixed height
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = viewModel.inputCode,
                color = Color.Green,
                fontSize = 40.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // --- SHUFFLING KEYPAD ---
        val numbers = viewModel.keypadNumbers
        val gridNumbers = numbers.take(9)
        val bottomNumber = numbers.lastOrNull() ?: "0"

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gridNumbers.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { digit ->
                        Button(
                            onClick = { viewModel.enterDigit(digit) },
                            modifier = Modifier.weight(1f).height(70.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text(digit, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Clear
                Button(
                    onClick = { viewModel.clearInput() },
                    modifier = Modifier.weight(1f).height(70.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("C", fontSize = 24.sp) }

                // 0
                Button(
                    onClick = { viewModel.enterDigit(bottomNumber) },
                    modifier = Modifier.weight(1f).height(70.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text(bottomNumber, fontSize = 24.sp, fontWeight = FontWeight.Bold) }

                // Backspace
                Button(
                    onClick = { viewModel.backspace() },
                    modifier = Modifier.weight(1f).height(70.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("<", fontSize = 24.sp) }
            }
        }
    }
}



// --- RESULT SCREEN ---
@Composable
fun NfcBombResultScreen(defused: Boolean, viewModel: NfcBombViewModel, navController: NavController) {
    val color = if (defused) Color.Green else Color.Red
    Column(
        modifier = Modifier.fillMaxSize().background(color).padding(16.dp).statusBarsPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (defused) "BOMB DEFUSED" else "DETONATION", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = { viewModel.resetGame() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("PLAY AGAIN", color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = { navController.popBackStack() },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(60.dp),
            border = BorderStroke(2.dp, Color.White)
        ) {
            Text("MAIN MENU")
        }
    }
}

fun formatNfcTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10 // First 2 digits of MS
    return "%02d:%02d:%02d".format(m, s, ms)
}