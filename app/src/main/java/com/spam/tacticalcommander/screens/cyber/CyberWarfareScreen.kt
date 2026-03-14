package com.spam.tacticalcommander.screens.cyber

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.ArrowDirection
import com.spam.tacticalcommander.model.CyberColor
import com.spam.tacticalcommander.model.CyberStage
import com.spam.tacticalcommander.model.TeamColor
import com.spam.tacticalcommander.viewmodel.CyberWarfareViewModel
import kotlinx.coroutines.delay

// --- MAIN ROUTER ---
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun CyberWarfareScreen(
    navController: NavController,
    viewModel: CyberWarfareViewModel = viewModel()
) {
    val view = LocalView.current

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            viewModel.tickTimer()
        }
    }

    val activity = view.context as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val isCompact = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Black
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = if (isCompact) 16.dp else 40.dp, vertical = 8.dp)
        ) {
            when (viewModel.stage) {
                CyberStage.TEAM_SELECTION -> TeamSelectionScreen(viewModel, isCompact)
                CyberStage.UPLINK -> Stage1Uplink(viewModel, isCompact)
                CyberStage.ARROWS -> Stage2Arrows(viewModel, isCompact)
                CyberStage.COLORS -> Stage3Colors(viewModel, isCompact)
                CyberStage.HACKING -> Stage4Hacking(viewModel, isCompact)
                CyberStage.GAME_OVER -> {}
                CyberStage.FINISHED -> FinalResultScreen(viewModel, navController, isCompact)
            }
        }
    }
}

// --- TEAM SELECTION ---
@Composable
fun TeamSelectionScreen(viewModel: CyberWarfareViewModel, isCompact: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "CYBER WARFARE",
            color = Color.Green,
            style = if (isCompact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text("SELECT TEAM TO HACK", color = Color.Gray, letterSpacing = 2.sp)

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TeamCard(
                team = TeamColor.BLUE,
                score = viewModel.blueTeamScore,
                isCompact = isCompact,
                modifier = Modifier.weight(1f)
            ) { viewModel.startRoundForTeam(TeamColor.BLUE) }

            TeamCard(
                team = TeamColor.RED,
                score = viewModel.redTeamScore,
                isCompact = isCompact,
                modifier = Modifier.weight(1f)
            ) { viewModel.startRoundForTeam(TeamColor.RED) }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.endGame() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
            border = BorderStroke(1.dp, Color.White),
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "END GAME & DECLARE WINNER",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 14.sp else 18.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun TeamCard(team: TeamColor, score: Long, isCompact: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        colors = CardDefaults.cardColors(containerColor = team.color.copy(alpha = 0.15f)),
        border = BorderStroke(3.dp, team.color),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Person,
                contentDescription = null,
                tint = team.color,
                modifier = Modifier.size(if (isCompact) 52.dp else 72.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                team.title,
                color = team.color,
                style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("DATA UPLOADED", color = Color.Gray, fontSize = 11.sp, letterSpacing = 1.sp)
            Text(
                "$score GB",
                color = Color.White,
                style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = team.color),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("START HACK", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --- STAGE 1: UPLINK ---
@Composable
fun Stage1Uplink(viewModel: CyberWarfareViewModel, isCompact: Boolean) {
    val progress by animateFloatAsState(
        targetValue = 1f - (viewModel.timeLeft / 20f),
        label = "uplink"
    )
    val circleSize = if (isCompact) 200.dp else 260.dp

    // ✅ Get team color for progress indicator
    val teamColor = viewModel.currentActiveTeam?.color ?: Color.Green

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        if (!viewModel.isUplinkActive) {
            Text(
                "READY TO CONNECT",
                color = Color.Green,
                style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { viewModel.activateUplink() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Green),
                modifier = Modifier.size(circleSize),
                shape = CircleShape
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null,
                        tint = Color.Black, modifier = Modifier.size(if (isCompact) 50.dp else 64.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("INITIALIZE\nUPLINK", color = Color.Black, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, fontSize = if (isCompact) 14.sp else 16.sp)
                }
            }
        } else {
            Text(
                "ESTABLISHING UPLINK...",
                color = Color.Green,
                style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(32.dp))
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(circleSize),
                    strokeWidth = if (isCompact) 12.dp else 16.dp,
                    color = teamColor,  // ✅ Use team color instead of green
                    trackColor = teamColor.copy(alpha = 0.2f)  // ✅ Team color for track too
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Share, contentDescription = null,
                        tint = teamColor,  // ✅ Team color for icon
                        modifier = Modifier.size(if (isCompact) 50.dp else 64.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${viewModel.timeLeft}s", color = Color.White,
                        fontSize = if (isCompact) 24.sp else 32.sp, fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace)
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        HorizontalDivider(
            color = if (viewModel.isUplinkActive) Color.Red.copy(alpha = 0.5f) else Color.Gray.copy(alpha = 0.3f)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "DEFENSE CONTROLS",
            color = if (viewModel.isUplinkActive) Color.Red else Color.Gray,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { viewModel.abortUplink() },
            enabled = true,  // ✅ Always enabled (was: viewModel.isUplinkActive)
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Red.copy(alpha = 0.2f),
                contentColor = Color.Red,
                disabledContainerColor = Color.DarkGray.copy(alpha = 0.2f),
                disabledContentColor = Color.Gray
            ),
            border = BorderStroke(2.dp, Color.Red),  // ✅ Always red (was conditional)
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                // ✅ Change text based on uplink state
                if (viewModel.isUplinkActive) "JAM SIGNAL (ABORT)" else "CANCEL",
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 14.sp else 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// --- STAGE 2: ARROWS ---
@Composable
fun Stage2Arrows(viewModel: CyberWarfareViewModel, isCompact: Boolean) {
    val buttonSize = if (isCompact) 80.dp else 100.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("DECRYPT SEQUENCE", color = Color.Red, fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 20.sp else 26.sp, letterSpacing = 2.sp)
        Text("${viewModel.timeLeft}s", color = Color.Red,
            fontSize = if (isCompact) 28.sp else 36.sp, fontFamily = FontFamily.Monospace)

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            viewModel.arrowSequence.forEachIndexed { index, arrow ->
                val isEntered = index < viewModel.inputSequence.size
                val icon = when (arrow) {
                    ArrowDirection.UP -> Icons.Default.KeyboardArrowUp
                    ArrowDirection.DOWN -> Icons.Default.KeyboardArrowDown
                    ArrowDirection.LEFT -> Icons.Default.KeyboardArrowLeft
                    ArrowDirection.RIGHT -> Icons.Default.KeyboardArrowRight
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isEntered) Color.Green else Color.Gray,
                    modifier = Modifier.size(if (isCompact) 60.dp else 72.dp).padding(4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ArrowButton(Icons.Default.KeyboardArrowUp, buttonSize) { viewModel.inputArrow(ArrowDirection.UP) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ArrowButton(Icons.Default.KeyboardArrowLeft, buttonSize) { viewModel.inputArrow(ArrowDirection.LEFT) }
                ArrowButton(Icons.Default.KeyboardArrowDown, buttonSize) { viewModel.inputArrow(ArrowDirection.DOWN) }
                ArrowButton(Icons.Default.KeyboardArrowRight, buttonSize) { viewModel.inputArrow(ArrowDirection.RIGHT) }
            }
        }
    }
}

@Composable
fun ArrowButton(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.size(size),
        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
    ) {
        Icon(icon, contentDescription = null,
            modifier = Modifier.size(size * 0.5f), tint = Color.White)
    }
}

// --- STAGE 3: COLORS ---
@Composable
fun Stage3Colors(viewModel: CyberWarfareViewModel, isCompact: Boolean) {
    val colorButtonSize = if (isCompact) 100.dp else 130.dp
    val colorSquareSize = if (isCompact) 40.dp else 52.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("BYPASS FIREWALL", color = Color.Cyan, fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 20.sp else 26.sp, letterSpacing = 2.sp)
        Text("${viewModel.timeLeft}s", color = Color.Cyan,
            fontSize = if (isCompact) 30.sp else 38.sp, fontFamily = FontFamily.Monospace)

        Spacer(modifier = Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            viewModel.colorSequence.forEachIndexed { index, colorEnum ->
                val isEntered = index < viewModel.inputSequence.size
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(colorSquareSize)
                        .background(
                            if (isEntered) colorEnum.color else Color.Gray.copy(alpha = 0.3f),
                            RoundedCornerShape(6.dp)
                        )
                        .border(2.dp, colorEnum.color, RoundedCornerShape(6.dp))
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        val colors = listOf(CyberColor.RED, CyberColor.BLUE, CyberColor.GREEN, CyberColor.YELLOW)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            colors.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { cyberColor ->
                        Button(
                            onClick = { viewModel.inputColor(cyberColor) },
                            colors = ButtonDefaults.buttonColors(containerColor = cyberColor.color),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(colorButtonSize)
                        ) {}
                    }
                }
            }
        }
    }
}

// --- STAGE 4: HACKING ---
@Composable
fun Stage4Hacking(viewModel: CyberWarfareViewModel, isCompact: Boolean) {
    val teamColor = viewModel.currentActiveTeam?.color ?: Color.Green

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            "SYSTEM BREACHED",
            color = teamColor,
            style = if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("DATA STOLEN", color = Color.Gray, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "${viewModel.hackPoints} GB",
            color = teamColor,
            fontSize = if (isCompact) 80.sp else 100.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = { viewModel.bankPointsAndReturn() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            modifier = Modifier.fillMaxWidth().height(if (isCompact) 80.dp else 96.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("STOP HACK",
                fontSize = if (isCompact) 28.sp else 34.sp,
                fontWeight = FontWeight.Bold)
        }
    }
}

// --- FINAL RESULT SCREEN ---
@Composable
fun FinalResultScreen(viewModel: CyberWarfareViewModel, navController: NavController, isCompact: Boolean) {
    val blueScore = viewModel.blueTeamScore
    val redScore = viewModel.redTeamScore

    val blueWins = blueScore > redScore
    val redWins = redScore > blueScore
    val isDraw = !blueWins && !redWins

    val bgColor = when {
        blueWins -> TeamColor.BLUE.color
        redWins -> TeamColor.RED.color
        else -> Color.DarkGray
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
                .padding(horizontal = if (isCompact) 24.dp else 64.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isDraw) Icons.Default.Remove else Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(if (isCompact) 72.dp else 96.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    blueWins -> "BLUE TEAM WINS!"
                    redWins -> "RED TEAM WINS!"
                    else -> "IT'S A DRAW!"
                },
                color = Color.White,
                fontSize = if (isCompact) 36.sp else 48.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Score card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BLUE", color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp)
                        Text(
                            "$blueScore GB",
                            color = Color.White,
                            fontSize = if (isCompact) 36.sp else 48.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text("—", color = Color.White.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.headlineLarge)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RED", color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp)
                        Text(
                            "$redScore GB",
                            color = Color.White,
                            fontSize = if (isCompact) 36.sp else 48.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = { viewModel.fullReset() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(if (isCompact) 60.dp else 72.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PLAY AGAIN", color = bgColor,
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