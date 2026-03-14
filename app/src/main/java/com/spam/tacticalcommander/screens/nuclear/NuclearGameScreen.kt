package com.spam.tacticalcommander.screens.nuclear

import android.app.Activity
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.NuclearGameState
import com.spam.tacticalcommander.model.NuclearTeam
import com.spam.tacticalcommander.utils.SoundManager
import com.spam.tacticalcommander.viewmodel.NuclearViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// --- ROUTER ---
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun NuclearGameScreen(
    navController: NavController,
    viewModel: NuclearViewModel = viewModel()
) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    LaunchedEffect(viewModel.gameState) {
        val isRunning = viewModel.gameState != NuclearGameState.SETTINGS &&
                viewModel.gameState != NuclearGameState.EXPLODED &&
                viewModel.gameState != NuclearGameState.DEFUSED
        if (isRunning) {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                withFrameMillis { }
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now
                viewModel.tickTimer(delta)
            }
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (viewModel.gameState) {
                NuclearGameState.SETTINGS -> NuclearSettingsScreen(viewModel, isCompact)
                NuclearGameState.TEAM_HUB -> NuclearTeamHubScreen(viewModel, isCompact)
                NuclearGameState.AUTHENTICATION -> NuclearAuthScreen(viewModel, isCompact)
                NuclearGameState.DISARMING -> NuclearDisarmScreen(viewModel, isCompact)
                NuclearGameState.EXPLODED -> NuclearResultScreen(false, viewModel, navController, isCompact)
                NuclearGameState.DEFUSED -> NuclearResultScreen(true, viewModel, navController, isCompact)
            }
        }
    }
}

@Composable
fun NuclearTimerDisplay(
    viewModel: NuclearViewModel,
    fontSize: TextUnit = 50.sp,
    color: Color? = null
) {
    val timeMillis = viewModel.currentTime
    val displayColor = color ?: if (timeMillis < 30000) Color.Red else MaterialTheme.colorScheme.onBackground
    Text(
        text = formatDetailedTime(timeMillis),
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        color = displayColor
    )
}

// --- 1. SETTINGS SCREEN ---
@Composable
fun NuclearSettingsScreen(viewModel: NuclearViewModel, isCompact: Boolean) {
    var settings by remember { mutableStateOf(viewModel.settings) }
    var isTimerInMinutes by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "☢️ Nuclear Protocol",
            style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider()

        // --- DETONATION TIMER ---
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
                        Text("Detonation Timer", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        Text(
                            if (isTimerInMinutes) "${settings.timerSeconds / 60} Minutes"
                            else "${settings.timerSeconds} Seconds",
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
                                    val minutes = (settings.timerSeconds / 60).coerceAtLeast(1)
                                    settings = settings.copy(timerSeconds = minutes * 60)
                                }
                            }
                        )
                    }
                }
                if (isTimerInMinutes) {
                    Slider(
                        value = (settings.timerSeconds / 60).toFloat(),
                        onValueChange = { settings = settings.copy(timerSeconds = it.toInt() * 60) },
                        valueRange = 1f..60f,
                        steps = 59
                    )
                } else {
                    Slider(
                        value = settings.timerSeconds.toFloat(),
                        onValueChange = { settings = settings.copy(timerSeconds = it.toInt()) },
                        valueRange = 60f..600f
                    )
                }
            }
        }

        // --- PENALTY & CODE LENGTH ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Penalty
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Penalty Time", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text("-${settings.penaltySeconds}s", color = Color.Red, fontWeight = FontWeight.Bold,
                        fontSize = 18.sp)
                }
                Slider(
                    value = settings.penaltySeconds.toFloat(),
                    onValueChange = { settings = settings.copy(penaltySeconds = it.toInt()) },
                    valueRange = 5f..200f,
                    steps = 23
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                // Code Length
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Disarm Code Length", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text("${settings.disarmCodeLength} digits", color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Slider(
                    value = settings.disarmCodeLength.toFloat(),
                    onValueChange = { settings = settings.copy(disarmCodeLength = it.toInt()) },
                    valueRange = 3f..10f,
                    steps = 7
                )
            }
        }

        // --- CHAOS MODE ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chaos Mode", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        Text("Code resets periodically", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.chaosMode,
                        onCheckedChange = { settings = settings.copy(chaosMode = it) }
                    )
                }
                if (settings.chaosMode) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFA000).copy(alpha = 0.1f)),
                        border = BorderStroke(1.dp, Color(0xFFFFA000).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Reset Interval", color = Color(0xFFFFA000), fontWeight = FontWeight.Bold)
                                Text("${settings.chaosIntervalSeconds}s", color = Color(0xFFFFA000),
                                    fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = settings.chaosIntervalSeconds.toFloat(),
                                onValueChange = { settings = settings.copy(chaosIntervalSeconds = it.toInt()) },
                                valueRange = 5f..30f,
                                steps = 25
                            )
                        }
                    }
                }
            }
        }

        // --- SCOREBOARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Session Score", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BLUE", color = NuclearTeam.BLUE.color, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge)
                        Text(
                            "${viewModel.blueWins}",
                            fontSize = if (isCompact) 40.sp else 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = NuclearTeam.BLUE.color,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(56.dp)
                        .background(Color.Gray.copy(alpha = 0.4f)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RED", color = NuclearTeam.RED.color, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge)
                        Text(
                            "${viewModel.redWins}",
                            fontSize = if (isCompact) 40.sp else 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = NuclearTeam.RED.color,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.resetScores() },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Text("CLEAR SCORES", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                viewModel.settings = settings
                viewModel.startGame()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("INITIALIZE SEQUENCE",
                fontSize = if (isCompact) 18.sp else 22.sp,
                fontWeight = FontWeight.Bold)
        }
    }
}

// --- 2. TEAM HUB SCREEN ---
@Composable
fun NuclearTeamHubScreen(viewModel: NuclearViewModel, isCompact: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NuclearTimerDisplay(
            viewModel = viewModel,
            fontSize = if (isCompact) 56.sp else 72.sp
        )
        Text("SYSTEM ARMED", color = Color.Red, fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp, style = MaterialTheme.typography.titleMedium)

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HubTeamCard(
                team = NuclearTeam.BLUE,
                accessCode = viewModel.blueAccessCode,
                penaltyTime = viewModel.settings.penaltySeconds,
                isCompact = isCompact,
                onPeek = { viewModel.peekCode() },
                onEnter = { viewModel.selectTeamForAuth(NuclearTeam.BLUE) },
                modifier = Modifier.weight(1f)
            )
            HubTeamCard(
                team = NuclearTeam.RED,
                accessCode = viewModel.redAccessCode,
                penaltyTime = viewModel.settings.penaltySeconds,
                isCompact = isCompact,
                onPeek = { viewModel.peekCode() },
                onEnter = { viewModel.selectTeamForAuth(NuclearTeam.RED) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun HubTeamCard(
    team: NuclearTeam,
    accessCode: String,
    penaltyTime: Int,
    isCompact: Boolean,
    onPeek: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier
) {
    var isPeeking by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxHeight(),
        colors = CardDefaults.cardColors(containerColor = team.color.copy(alpha = 0.1f)),
        border = BorderStroke(2.dp, team.color),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(team.title, color = team.color, fontWeight = FontWeight.Bold,
                style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ACCESS CODE", fontSize = 10.sp, color = Color.Gray, letterSpacing = 2.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    if (isPeeking) accessCode else "****",
                    fontSize = if (isCompact) 28.sp else 36.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = if (isPeeking) 4.sp else 8.sp,
                    color = if (isPeeking) team.color else MaterialTheme.colorScheme.onSurface
                )
            }

            // Peek Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 50.dp else 60.dp)
                    .background(Color.DarkGray, RoundedCornerShape(10.dp))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isPeeking = true
                                onPeek()
                                tryAwaitRelease()
                                isPeeking = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Visibility, contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (isCompact) 18.dp else 22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PEEK (-${penaltyTime}s)", color = Color.White,
                        fontSize = if (isCompact) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onEnter,
                colors = ButtonDefaults.buttonColors(containerColor = team.color),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 48.dp else 58.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("OPEN PANEL", fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 13.sp else 16.sp)

            }
        }
    }
}

// --- 3. AUTHENTICATION SCREEN ---
@Composable
fun NuclearAuthScreen(viewModel: NuclearViewModel, isCompact: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val team = viewModel.activeTeam ?: NuclearTeam.BLUE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.cancelAuth() }) {
                Icon(Icons.Default.Close, contentDescription = "Cancel",
                    tint = MaterialTheme.colorScheme.onBackground)
            }
            Spacer(modifier = Modifier.weight(1f))
            NuclearTimerDisplay(viewModel = viewModel,
                fontSize = if (isCompact) 24.sp else 32.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("SECURITY CHECK",
            style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp)
        Text("Enter ${team.title} Access Code", color = team.color,
            style = MaterialTheme.typography.titleMedium)

        Spacer(modifier = Modifier.height(32.dp))

        // Dot indicators
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) { index ->
                val filled = index < viewModel.inputCode.length
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 20.dp else 26.dp)
                        .background(
                            if (filled) team.color else Color.Gray.copy(alpha = 0.4f),
                            RoundedCornerShape(50)
                        )
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        SimpleKeypad(
            onDigit = { viewModel.enterAuthDigit(it) },
            isCompact = isCompact
        )
    }
}

// --- 4. DISARM SCREEN ---
@Composable
fun NuclearDisarmScreen(viewModel: NuclearViewModel, isCompact: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val timeMillis = viewModel.currentTime
    val isLowTime = timeMillis <= 15000
    val isChaosPanic = viewModel.settings.chaosMode && viewModel.chaosTimerMillis < 3000

    val bgColor by animateColorAsState(
        targetValue = if ((isLowTime || isChaosPanic) && (timeMillis / 250) % 2 == 0L)
            Color.Red.copy(alpha = 0.3f)
        else
            MaterialTheme.colorScheme.background,
        label = "bgColor"
    )

    val buttonHeight = if (isCompact) 70.dp else 86.dp
    val buttonFontSize = if (isCompact) 24.sp else 30.sp

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NuclearTimerDisplay(viewModel, color = Color.Red,
                fontSize = if (isCompact) 56.sp else 72.sp)

            // Chaos Indicator
            if (viewModel.settings.chaosMode) {
                Spacer(modifier = Modifier.height(8.dp))
                val maxTime = viewModel.settings.chaosIntervalSeconds * 1000f
                val progress = (viewModel.chaosTimerMillis / maxTime).coerceIn(0f, 1f)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CODE STABILITY", color = Color(0xFFFFA000),
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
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

            Spacer(modifier = Modifier.height(12.dp))

            Text("TARGET DISARM CODE", color = Color.Gray, fontSize = 12.sp, letterSpacing = 2.sp)
            Text(
                text = viewModel.finalDisarmCode,
                fontSize = if (isCompact) 48.sp else 60.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Input Display
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black, RoundedCornerShape(10.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                for (i in 0 until viewModel.settings.disarmCodeLength) {
                    val char = if (i < viewModel.inputCode.length) viewModel.inputCode[i] else '_'
                    Text(
                        text = char.toString(),
                        color = Color.Green,
                        fontSize = if (isCompact) 32.sp else 42.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            ShufflingKeypad(
                numbers = viewModel.keypadNumbers,
                onDigit = { viewModel.enterDisarmDigit(it) },
                onClear = { viewModel.clearInput() },
                onBack = { viewModel.backspace() },
                buttonHeight = buttonHeight,
                buttonFontSize = buttonFontSize
            )
        }
    }
}

// --- 5. RESULT SCREEN ---
@Composable
fun NuclearResultScreen(
    defused: Boolean,
    viewModel: NuclearViewModel,
    navController: NavController,
    isCompact: Boolean
) {
    val view = LocalView.current
    val bgColor = if (defused) Color(0xFF2E7D32) else Color(0xFFC62828)
    val activeTeam = viewModel.activeTeam

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = if (isCompact) 24.dp else 64.dp, vertical = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                if (defused) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(if (isCompact) 80.dp else 110.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                if (defused) "BOMB DEFUSED" else "DETONATION",
                fontSize = if (isCompact) 40.sp else 52.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp
            )

            if (defused && activeTeam != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "${activeTeam.title} WINS!",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = if (isCompact) 24.sp else 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(64.dp))

            Button(
                onClick = { viewModel.resetToSettings() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("RETURN TO SETTINGS", color = bgColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 18.sp else 22.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = { navController.popBackStack() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("MAIN MENU", fontSize = if (isCompact) 18.sp else 22.sp)
            }
        }
    }
}

// --- HELPER COMPONENTS ---
@Composable
fun SimpleKeypad(onDigit: (String) -> Unit, isCompact: Boolean) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "")
    val buttonHeight = if (isCompact) 70.dp else 86.dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    if (key.isNotEmpty()) {
                        Button(
                            onClick = { onDigit(key) },
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(key, fontSize = if (isCompact) 24.sp else 30.sp,
                                fontWeight = FontWeight.Bold)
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
    onBack: () -> Unit,
    buttonHeight: Dp,
    buttonFontSize: TextUnit
) {
    val gridNums = numbers.take(9)
    val bottomNum = numbers.lastOrNull() ?: "0"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        gridNums.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit ->
                    Button(
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(digit, fontSize = buttonFontSize, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onClear,
                modifier = Modifier.weight(1f).height(buttonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp)
            ) { Text("C", fontSize = buttonFontSize) }
            Button(
                onClick = { onDigit(bottomNum) },
                modifier = Modifier.weight(1f).height(buttonHeight),
                shape = RoundedCornerShape(10.dp)
            ) { Text(bottomNum, fontSize = buttonFontSize, fontWeight = FontWeight.Bold) }
            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f).height(buttonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                shape = RoundedCornerShape(10.dp)
            ) { Text("⌫", fontSize = buttonFontSize) }
        }
    }
}

fun formatDetailedTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10
    return "%02d:%02d:%02d".format(m, s, ms)
}