package com.spam.tacticalcommander.screens.nfcBomb

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.model.NfcBombGameState
import com.spam.tacticalcommander.utils.SoundManager
import com.spam.tacticalcommander.viewmodel.NfcBombViewModel
import com.spam.tacticalcommander.viewmodel.NfcViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun NfcBombScreen(
    navController: NavController,
    nfcViewModel: NfcViewModel,
    gameViewModel: NfcBombViewModel = viewModel()
) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    val latestTag by nfcViewModel.nfcTagState.collectAsState()
    LaunchedEffect(latestTag) {
        latestTag?.let { gameViewModel.onNfcTagDetected(it) }
    }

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

    when (gameViewModel.gameState) {
        NfcBombGameState.SETTINGS -> NfcBombSettingsScreen(gameViewModel, nfcViewModel, isCompact)
        NfcBombGameState.ARMING -> NfcBombArmingScreen(gameViewModel, isCompact)  // ✅ ADDED
        NfcBombGameState.PLAYING -> NfcBombPlayScreen(gameViewModel, isCompact)
        NfcBombGameState.DEFUSED -> NfcBombResultScreen(true, gameViewModel, navController, isCompact)
        NfcBombGameState.EXPLODED -> NfcBombResultScreen(false, gameViewModel, navController, isCompact)
    }
}

// --- SETTINGS SCREEN ---
@Composable
fun NfcBombSettingsScreen(
    viewModel: NfcBombViewModel,
    nfcViewModel: NfcViewModel,
    isCompact: Boolean
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(viewModel.settings) }
    var showWriteDialog by remember { mutableStateOf(false) }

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
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "💣 NFC Defusal Setup",
            style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider()

        // --- TIMER ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bomb Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val minutes = settings.timerSeconds / 60
                Text("$minutes Minutes", color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { settings = settings.copy(timerSeconds = it.toInt() * 60) },
                    valueRange = 1f..120f,
                    steps = 59
                )
            }
        }

        // --- CODE LENGTHS ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Code Lengths", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("With Kit (Short)", style = MaterialTheme.typography.bodyMedium)
                        Text("${settings.shortCodeLength} digits", color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = settings.shortCodeLength.toFloat(),
                        onValueChange = { settings = settings.copy(shortCodeLength = it.toInt()) },
                        valueRange = 3f..8f,
                        steps = 4
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("No Kit (Long)", style = MaterialTheme.typography.bodyMedium)
                        Text("${settings.longCodeLength} digits", color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = settings.longCodeLength.toFloat(),
                        onValueChange = { settings = settings.copy(longCodeLength = it.toInt()) },
                        valueRange = 8f..20f,
                        steps = 11
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Mistake Penalty", style = MaterialTheme.typography.bodyMedium)
                        Text("-${settings.penaltySeconds}s", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = settings.penaltySeconds.toFloat(),
                        onValueChange = { settings = settings.copy(penaltySeconds = it.toInt()) },
                        valueRange = 10f..120f
                    )
                }
            }
        }

        // ✅ --- ARMING METHOD (NEW CARD) ---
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

        // --- NFC KIT CREATOR ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Defuse Kit Writer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Secure Kits", style = MaterialTheme.typography.bodyMedium)
                        Text("Lock kits to this match", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.useSecureMatchCode,
                        onCheckedChange = { isSecure ->
                            settings = settings.copy(useSecureMatchCode = isSecure)
                            if (isSecure) viewModel.refreshMatchCode()
                            viewModel.resetKitCount()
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
                            Text("MATCH SECURITY CODE", color = Color(0xFFFFA000),
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                viewModel.currentMatchCode,
                                fontSize = if (isCompact) 32.sp else 40.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFFFA000)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Kits must include this code to be valid",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                HorizontalDivider()

                Button(
                    onClick = { showWriteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !showWriteDialog
                ) {
                    Text("CREATE DEFUSE KIT (${viewModel.kitCreationCount} created)")
                }

                if (showWriteDialog) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("TAP NFC TAG NOW...", fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                    }

                    LaunchedEffect(Unit) {
                        val tagData = if (settings.useSecureMatchCode) {
                            "DEFUSE_KIT:${viewModel.currentMatchCode}"
                        } else {
                            "DEFUSE_KIT"
                        }
                        nfcViewModel.enableWriteMode(tagData)
                    }
                }
            }
        }

        // --- SCOREBOARD ---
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CheckCircle, "Defused",
                            tint = Color(0xFF4CAF50), modifier = Modifier.size(if (isCompact) 32.dp else 40.dp))
                        Text("DEFUSED", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                        Text("${viewModel.gamesWon}", fontSize = if (isCompact) 28.sp else 36.sp,
                            fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Warning, "Exploded",
                            tint = Color(0xFFF44336), modifier = Modifier.size(if (isCompact) 32.dp else 40.dp))
                        Text("EXPLODED", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF44336))
                        Text("${viewModel.gamesLost}", fontSize = if (isCompact) 28.sp else 36.sp,
                            fontWeight = FontWeight.Bold, color = Color(0xFFF44336))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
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
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 56.dp else 68.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("START GAME", fontSize = if (isCompact) 18.sp else 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ✅ --- ARMING SCREEN (NEW) ---
@Composable
fun NfcBombArmingScreen(viewModel: NfcBombViewModel, isCompact: Boolean) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val buttonSize = if (isCompact) 240.dp else 300.dp

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var isTimerRunning by remember { mutableStateOf(false) }
    var timerSecondsLeft by remember { mutableIntStateOf(viewModel.settings.armTimeSeconds) }

    // LONG PRESS ARMING
    LaunchedEffect(isPressed) {
        if (isPressed && viewModel.settings.armingType == ArmingType.LONG_PRESS) {
            SoundManager.startArmingSound()

            val startTime = System.currentTimeMillis()
            val requiredTime = viewModel.settings.armTimeSeconds * 1000L
            while (viewModel.armingProgress < 1f) {
                val elapsed = System.currentTimeMillis() - startTime
                viewModel.armingProgress = (elapsed / requiredTime.toFloat()).coerceIn(0f, 1f)
                if (viewModel.armingProgress >= 1f) {
                    viewModel.gameState = NfcBombGameState.PLAYING
                    SoundManager.stopArmingSound()
                }
                delay(16)
            }
        } else {
            if (viewModel.settings.armingType == ArmingType.LONG_PRESS) {
                SoundManager.stopArmingSound()
            }
            viewModel.armingProgress = 0f
        }
    }

    // TIMER ARMING
    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning && viewModel.settings.armingType == ArmingType.TIMER) {
            SoundManager.startArmingSound()

            val totalTime = viewModel.settings.armTimeSeconds
            viewModel.armingProgress = 0f
            while (timerSecondsLeft > 0) {
                delay(1000L)
                timerSecondsLeft--
                viewModel.armingProgress = 1f - (timerSecondsLeft.toFloat() / totalTime)
            }
            viewModel.gameState = NfcBombGameState.PLAYING
            SoundManager.stopArmingSound()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopArmingSound()
        }
    }

    val buttonModifier = Modifier
        .size(buttonSize)
        .background(Color.Red.copy(alpha = 0.1f), RoundedCornerShape(buttonSize / 2))
        .then(
            when (viewModel.settings.armingType) {
                ArmingType.BUTTON -> Modifier.clickable {
                    viewModel.gameState = NfcBombGameState.PLAYING
                }
                ArmingType.TIMER -> Modifier.clickable(enabled = !isTimerRunning) {
                    isTimerRunning = true
                }
                ArmingType.LONG_PRESS -> Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { }
            }
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = if (isCompact) 16.dp else 48.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "ARMING SEQUENCE",
            style = if (isCompact)
                MaterialTheme.typography.headlineLarge
            else
                MaterialTheme.typography.displaySmall,
            color = Color.Red,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (viewModel.settings.useSecureMatchCode) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Secure Match Code:", style = MaterialTheme.typography.titleMedium, color = Color.Gray)
                Text(
                    text = viewModel.currentMatchCode,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = if (isCompact) 56.sp else 72.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 12.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Text("Codes to Defuse:", style = MaterialTheme.typography.titleMedium, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "?".repeat(viewModel.settings.shortCodeLength) + " / " + "?".repeat(viewModel.settings.longCodeLength),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (isCompact) 36.sp else 48.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 6.sp
                ),
                fontWeight = FontWeight.Bold,
                color = Color.Red.copy(alpha = 0.6f)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Box(contentAlignment = Alignment.Center, modifier = buttonModifier) {
            if (viewModel.settings.armingType != ArmingType.BUTTON) {
                CircularProgressIndicator(
                    progress = { viewModel.armingProgress },
                    modifier = Modifier.size(buttonSize),
                    strokeWidth = if (isCompact) 12.dp else 16.dp,
                    color = Color.Red,
                    trackColor = Color.Red.copy(alpha = 0.2f)
                )
            } else {
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.size(buttonSize),
                    strokeWidth = 4.dp,
                    color = Color.Red.copy(alpha = 0.5f),
                    trackColor = Color.Transparent
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (viewModel.settings.armingType) {
                    ArmingType.BUTTON -> {
                        Icon(Icons.Default.PlayArrow, "Arm",
                            modifier = Modifier.size(if (isCompact) 64.dp else 80.dp), tint = Color.Red)
                        Text("TAP TO ARM", color = Color.Red, fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 16.sp else 20.sp)
                    }
                    ArmingType.TIMER -> {
                        if (isTimerRunning) {
                            Text(
                                "$timerSecondsLeft",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = if (isCompact) 64.sp else 80.sp
                                ),
                                color = Color.Red,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Default.PlayArrow, "Start",
                                modifier = Modifier.size(if (isCompact) 64.dp else 80.dp), tint = Color.Red)
                            Text("START TIMER", color = Color.Red, fontWeight = FontWeight.Bold,
                                fontSize = if (isCompact) 16.sp else 20.sp)
                        }
                    }
                    ArmingType.LONG_PRESS -> {
                        Icon(Icons.Default.PlayArrow, "Hold",
                            modifier = Modifier.size(if (isCompact) 64.dp else 80.dp),
                            tint = if (isPressed) Color.Red else Color.Red.copy(alpha = 0.5f))
                        Text("HOLD TO ARM", color = Color.Red, fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 16.sp else 20.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = when (viewModel.settings.armingType) {
                ArmingType.BUTTON -> "Tap to arm and defend the bomb."
                ArmingType.TIMER -> "Start the arming countdown."
                ArmingType.LONG_PRESS -> "Hold to arm."
            },
            color = Color.Gray,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}

// --- PLAY SCREEN ---
@Composable
fun NfcBombPlayScreen(viewModel: NfcBombViewModel, isCompact: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    val timeMillis = viewModel.currentTime
    val bgColor by animateColorAsState(
        if (timeMillis <= 30000 && (timeMillis / 250) % 2 == 0L)
            Color.Red.copy(alpha = 0.3f)
        else
            MaterialTheme.colorScheme.background,
        label = "bgFlash"
    )

    val buttonHeight = if (isCompact) 70.dp else 86.dp
    val buttonFontSize = if (isCompact) 24.sp else 30.sp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = if (isCompact) 16.dp else 32.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Timer
            Text(
                text = formatNfcTime(timeMillis),
                fontSize = if (isCompact) 70.sp else 90.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = if (timeMillis < 30000) Color.Red else MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Hack Status
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = viewModel.hackStatusColor.copy(alpha = 0.1f)),
                border = BorderStroke(2.dp, viewModel.hackStatusColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = viewModel.hackStatusMessage,
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 14.sp else 18.sp,
                    color = viewModel.hackStatusColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Target Code
            val targetCode = if (viewModel.isKitActive) viewModel.activeShortCode else viewModel.activeLongCode
            Text("REQUIRED SEQUENCE", color = Color.Gray, fontSize = 12.sp, letterSpacing = 2.sp)
            Text(
                text = targetCode,
                fontSize = if (viewModel.isKitActive) {
                    if (isCompact) 56.sp else 70.sp
                } else {
                    if (isCompact) 30.sp else 38.sp
                },
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Input Display
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black, RoundedCornerShape(10.dp))
                    .padding(16.dp)
                    .height(if (isCompact) 64.dp else 80.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = viewModel.inputCode.ifEmpty { "_" },
                    color = Color.Green,
                    fontSize = if (isCompact) 36.sp else 48.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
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
                            ) { Text(digit, fontSize = buttonFontSize, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.clearInput() },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("C", fontSize = buttonFontSize) }
                    Button(
                        onClick = { viewModel.enterDigit(bottomNumber) },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(bottomNumber, fontSize = buttonFontSize, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { viewModel.backspace() },
                        modifier = Modifier.weight(1f).height(buttonHeight),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("⌫", fontSize = buttonFontSize) }
                }
            }
        }
    }
}


// --- RESULT SCREEN ---
@Composable
fun NfcBombResultScreen(
    defused: Boolean,
    viewModel: NfcBombViewModel,
    navController: NavController,
    isCompact: Boolean
) {
    val view = LocalView.current
    val bgColor = if (defused) Color(0xFF2E7D32) else Color(0xFFC62828)

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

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
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (defused) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(if (isCompact) 80.dp else 110.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (defused) "BOMB DEFUSED" else "DETONATION",
                fontSize = if (isCompact) 40.sp else 52.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (defused) "Defenders Win!" else "Attackers Win!",
                style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                color = Color.White.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(64.dp))

            Button(
                onClick = { viewModel.resetGame() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PLAY AGAIN", color = bgColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 20.sp else 24.sp)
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


fun formatNfcTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    val ms = (millis % 1000) / 10
    return "%02d:%02d:%02d".format(m, s, ms)
}