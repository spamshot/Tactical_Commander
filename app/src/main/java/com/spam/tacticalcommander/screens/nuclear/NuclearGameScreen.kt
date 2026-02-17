package com.spam.tacticalcommander.screens.nuclear

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.NuclearGameState
import com.spam.tacticalcommander.model.NuclearTeam
import com.spam.tacticalcommander.viewmodel.NuclearViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// --- ROUTER ---
@Composable
fun NuclearGameScreen(
    navController: NavController,
    viewModel: NuclearViewModel = viewModel()
) {
    // --- OPTIMIZED GAME LOOP ---
    // We only restart this effect if the GameState changes (e.g., Pause/Play), NOT when time changes.
    LaunchedEffect(viewModel.gameState) {
        val isRunning = viewModel.gameState != NuclearGameState.SETTINGS &&
                viewModel.gameState != NuclearGameState.EXPLODED &&
                viewModel.gameState != NuclearGameState.DEFUSED

        if (isRunning) {
            var lastTime = System.currentTimeMillis()

            // while(isActive) keeps the loop running without restarting the Coroutine
            while (isActive) {
                // Wait for the next frame (approx 16ms or 8ms depending on device)
                // This prevents the loop from running too fast or "busy waiting"
                withFrameMillis { }

                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now

                // Update VM
                viewModel.tickTimer(delta)
            }
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
        ) {
            when (viewModel.gameState) {
                NuclearGameState.SETTINGS -> NuclearSettingsScreen(viewModel)
                NuclearGameState.TEAM_HUB -> NuclearTeamHubScreen(viewModel)
                NuclearGameState.AUTHENTICATION -> NuclearAuthScreen(viewModel)
                NuclearGameState.DISARMING -> NuclearDisarmScreen(viewModel)
                NuclearGameState.EXPLODED -> NuclearResultScreen(false, viewModel, navController)
                NuclearGameState.DEFUSED -> NuclearResultScreen(true, viewModel, navController)
            }
        }
    }
}

@Composable
fun NuclearTimerDisplay(
    viewModel: NuclearViewModel,
    fontSize: androidx.compose.ui.unit.TextUnit = 50.sp,
    color: Color? = null
) {
    // We read the state HERE.
    val timeMillis = viewModel.currentTime

    // Calculate display color
    val displayColor = color ?: if (timeMillis < 30000) Color.Red else MaterialTheme.colorScheme.onBackground

    Text(
        text = formatDetailedTime(timeMillis),
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace, // Monospace is CRITICAL to prevent jitter
        color = displayColor
    )
}


// --- 1. SETTINGS SCREEN ---
@Composable
fun NuclearSettingsScreen(viewModel: NuclearViewModel) {
    var settings by remember { mutableStateOf(viewModel.settings) }

    // State to toggle between Minutes and Seconds for the slider
    var isTimerInMinutes by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp) // Tighter spacing to fit everything
    ) {
        Text("NUCLEAR PROTOCOL", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Divider()

        // --- 1. DETONATION TIMER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Detonation Timer", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (isTimerInMinutes)
                        "${settings.timerSeconds / 60} Minutes"
                    else
                        "${settings.timerSeconds} Seconds",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // The Switch
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Use Mins", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isTimerInMinutes,
                    onCheckedChange = { isMinutes ->
                        isTimerInMinutes = isMinutes
                        if (isMinutes) {
                            // Snap to nearest minute when switching to minutes mode
                            val minutes = (settings.timerSeconds / 60).coerceAtLeast(1)
                            settings = settings.copy(timerSeconds = minutes * 60)
                        }
                    }
                )
            }
        }

        if (isTimerInMinutes) {
            // MINUTES SLIDER (1 to 60 mins)
            Slider(
                value = (settings.timerSeconds / 60).toFloat(),
                onValueChange = {
                    val minutes = it.toInt()
                    settings = settings.copy(timerSeconds = minutes * 60)
                },
                valueRange = 1f..60f,
                steps = 59
            )
        } else {
            // SECONDS SLIDER (30 to 600 seconds)
            Slider(
                value = settings.timerSeconds.toFloat(),
                onValueChange = {
                    settings = settings.copy(timerSeconds = it.toInt())
                },
                valueRange = 30f..600f
            )
        }

        Divider()

        // --- 2. PENALTY TIME ---
        Text("Penalty Time", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("-${settings.penaltySeconds}s", color = Color.Red, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(8.dp))
            Slider(
                value = settings.penaltySeconds.toFloat(),
                onValueChange = { settings = settings.copy(penaltySeconds = it.toInt()) },
                valueRange = 5f..120f,
                steps = 23,
                modifier = Modifier.weight(1f)
            )
        }

        Divider()

        // --- 3. CODE LENGTH ---
        Text("Disarm Code Length", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${settings.disarmCodeLength} Digits", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(8.dp))
            Slider(
                value = settings.disarmCodeLength.toFloat(),
                onValueChange = { settings = settings.copy(disarmCodeLength = it.toInt()) },
                valueRange = 3f..10f,
                steps = 7,
                modifier = Modifier.weight(1f)
            )
        }

        Divider()

        // --- 4. CHAOS MODE ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Chaos Mode", style = MaterialTheme.typography.titleMedium)
                Text("Code resets periodically", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(
                checked = settings.chaosMode,
                onCheckedChange = { settings = settings.copy(chaosMode = it) }
            )
        }

        if (settings.chaosMode) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFA000).copy(alpha = 0.1f)),
                border = BorderStroke(1.dp, Color(0xFFFFA000).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Reset Interval: ${settings.chaosIntervalSeconds}s",
                        color = Color(0xFFFFA000),
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = settings.chaosIntervalSeconds.toFloat(),
                        onValueChange = { settings = settings.copy(chaosIntervalSeconds = it.toInt()) },
                        valueRange = 5f..30f,
                        steps = 25
                    )
                }
            }
        }

        Divider()

        // --- 5. SCOREBOARD ---
        Text("SESSION SCORE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    // Blue Team Score
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BLUE", color = NuclearTeam.BLUE.color, fontWeight = FontWeight.Bold)
                        Text(
                            "${viewModel.blueWins}",
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = NuclearTeam.BLUE.color
                        )
                    }

                    // Vertical Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(50.dp)
                            .background(Color.Gray.copy(alpha = 0.5f))
                    )

                    // Red Team Score
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RED", color = NuclearTeam.RED.color, fontWeight = FontWeight.Bold)
                        Text(
                            "${viewModel.redWins}",
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = NuclearTeam.RED.color
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Clear Score Button
                OutlinedButton(
                    onClick = { viewModel.resetScores() },
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Text("CLEAR SCORES")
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
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("INITIALIZE SEQUENCE", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// --- 2. TEAM HUB SCREEN ---
@Composable
fun NuclearTeamHubScreen(viewModel: NuclearViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // REPLACED Text() with NuclearTimerDisplay()
        NuclearTimerDisplay(viewModel = viewModel)

        Text("SYSTEM ARMED", color = Color.Red, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(24.dp))

        // The rest of this screen will NOT redraw every 30ms anymore!
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HubTeamCard(
                team = NuclearTeam.BLUE,
                accessCode = viewModel.blueAccessCode,
                penaltyTime = viewModel.settings.penaltySeconds,
                onPeek = { viewModel.peekCode() },
                onEnter = { viewModel.selectTeamForAuth(NuclearTeam.BLUE) },
                modifier = Modifier.weight(1f)
            )
            HubTeamCard(
                team = NuclearTeam.RED,
                accessCode = viewModel.redAccessCode,
                penaltyTime = viewModel.settings.penaltySeconds,
                onPeek = { viewModel.peekCode() },
                onEnter = { viewModel.selectTeamForAuth(NuclearTeam.RED) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun HubTeamCard(
    team: NuclearTeam,
    accessCode: String,
    penaltyTime: Int,
    onPeek: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier
) {
    var isPeeking by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxHeight(),
        colors = CardDefaults.cardColors(containerColor = team.color.copy(alpha = 0.1f)),
        border = androidx.compose.foundation.BorderStroke(2.dp, team.color)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(team.title, color = team.color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

            // Hidden Code Section
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ACCESS CODE", fontSize = 10.sp, color = Color.Gray)

                if (isPeeking) {
                    Text(accessCode, fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                } else {
                    Text("****", fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                }
            }

            // Peek Button (Hold to peek)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(Color.DarkGray, RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isPeeking = true
                                onPeek() // Apply penalty ONCE per press
                                tryAwaitRelease()
                                isPeeking = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PEEK (-${penaltyTime}s)", color = Color.White, fontSize = 12.sp)
                }
            }

            // Enter Panel Button
            Button(
                onClick = onEnter,
                colors = ButtonDefaults.buttonColors(containerColor = team.color),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("OPEN PANEL")
            }
        }
    }
}

// --- 3. AUTHENTICATION SCREEN ---
@Composable
fun NuclearAuthScreen(viewModel: NuclearViewModel) {
    val team = viewModel.activeTeam ?: NuclearTeam.BLUE

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.cancelAuth() }) {
                Icon(Icons.Default.Close, contentDescription = "Cancel")
            }
            Spacer(modifier = Modifier.weight(1f))

            // REPLACED Text() with NuclearTimerDisplay()
            NuclearTimerDisplay(viewModel = viewModel, fontSize = 24.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("SECURITY CHECK", style = MaterialTheme.typography.headlineMedium)
        Text("Enter ${team.title} Access Code", color = team.color)

        // ... (Rest of Auth Screen - Keypad etc) ...
        Spacer(modifier = Modifier.height(30.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { index ->
                val filled = index < viewModel.inputCode.length
                Box(modifier = Modifier.size(20.dp).background(if(filled) team.color else Color.Gray, RoundedCornerShape(10.dp)))
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        SimpleKeypad(onDigit = { viewModel.enterAuthDigit(it) })
    }
}

// --- 4. DISARM SCREEN ---
@Composable
fun NuclearDisarmScreen(viewModel: NuclearViewModel) {
    val timeMillis = viewModel.currentTime

    // Panic Logic: Flash red if time is low OR chaos timer is about to trigger
    val isLowTime = timeMillis <= 15000
    val isChaosPanic = viewModel.settings.chaosMode && viewModel.chaosTimerMillis < 3000

    // Animate Background Color
    val bgColor by animateColorAsState(
        targetValue = if ((isLowTime || isChaosPanic) && (timeMillis / 250) % 2 == 0L)
            Color.Red.copy(alpha = 0.3f)
        else
            MaterialTheme.colorScheme.background,
        label = "bgColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Optimized Timer
        NuclearTimerDisplay(viewModel, color = Color.Red)

        // 2. Chaos Mode Indicator
        if (viewModel.settings.chaosMode) {
            Spacer(modifier = Modifier.height(8.dp))
            // Calculate progress (0.0 to 1.0)
            val maxTime = viewModel.settings.chaosIntervalSeconds * 1000f
            val progress = (viewModel.chaosTimerMillis / maxTime).coerceIn(0f, 1f)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "CODE STABILITY",
                    color = Color(0xFFFFA000), // Amber
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFFFA000),
                    trackColor = Color.DarkGray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Target Code
        Text("TARGET DISARM CODE", color = Color.Gray, fontSize = 14.sp)
        Text(
            text = viewModel.finalDisarmCode,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 8.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            lineHeight = 50.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 4. Input Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black, RoundedCornerShape(8.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            for (i in 0 until viewModel.settings.disarmCodeLength) {
                val char = if (i < viewModel.inputCode.length) viewModel.inputCode[i] else '_'
                Text(
                    text = char.toString(),
                    color = Color.Green,
                    fontSize = 32.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 5. Shuffling Keypad
        ShufflingKeypad(
            numbers = viewModel.keypadNumbers,
            onDigit = { viewModel.enterDisarmDigit(it) },
            onClear = { viewModel.clearInput() },
            onBack = { viewModel.backspace() }
        )
    }
}

// --- 5. RESULT SCREEN ---
@Composable
fun NuclearResultScreen(defused: Boolean, viewModel: NuclearViewModel, navController: NavController) {
    val color = if (defused) Color(0xFF4CAF50) else Color(0xFFF44336)
    val activeTeam = viewModel.activeTeam

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            if (defused) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(100.dp)
        )
        Text(
            if (defused) "BOMB DEFUSED" else "DETONATION",
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        if (defused && activeTeam != null) {
            Text("${activeTeam.title} WINS!", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = { viewModel.resetToSettings() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("RETURN TO SETTINGS", color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("MAIN MENU")
        }
    }
}

// --- HELPER COMPONENTS ---

@Composable
fun SimpleKeypad(onDigit: (String) -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "")
    val rows = keys.chunked(3)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    if (key.isNotEmpty()) {
                        Button(
                            onClick = { onDigit(key) },
                            modifier = Modifier.weight(1f).height(70.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(key, fontSize = 24.sp)
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun ShufflingKeypad(
    numbers: List<String>,
    onDigit: (String) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    // Expect 10 numbers (0-9)
    val gridNums = numbers.take(9)
    val bottomNum = numbers.lastOrNull() ?: "0"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        gridNums.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit ->
                    Button(
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f).height(70.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) { Text(digit, fontSize = 24.sp) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onClear,
                modifier = Modifier.weight(1f).height(70.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                shape = RoundedCornerShape(8.dp)
            ) { Text("C", fontSize = 24.sp) }

            Button(
                onClick = { onDigit(bottomNum) },
                modifier = Modifier.weight(1f).height(70.dp),
                shape = RoundedCornerShape(8.dp)
            ) { Text(bottomNum, fontSize = 24.sp) }

            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f).height(70.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                shape = RoundedCornerShape(8.dp)
            ) { Text("<", fontSize = 24.sp) }
        }
    }
}

fun formatDetailedTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    // Get the first 2 digits of the milliseconds (0-99)
    val ms = (millis % 1000) / 10

    return "%02d:%02d:%02d".format(m, s, ms)
}