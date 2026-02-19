package com.spam.tacticalcommander.screens.cyber

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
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
@Composable
fun CyberWarfareScreen(
    navController: NavController,
    viewModel: CyberWarfareViewModel = viewModel()
) {
    // Timer Loop
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            viewModel.tickTimer()
        }
    }
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        // true  = dark icons (for light/white backgrounds)
        // false = light icons (for dark/black backgrounds)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Black
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {

            // Content Switcher
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                when (viewModel.stage) {
                    CyberStage.TEAM_SELECTION -> TeamSelectionScreen(viewModel)
                    CyberStage.UPLINK -> Stage1Uplink(viewModel)
                    CyberStage.ARROWS -> Stage2Arrows(viewModel)
                    CyberStage.COLORS -> Stage3Colors(viewModel)
                    CyberStage.HACKING -> Stage4Hacking(viewModel)
                    CyberStage.GAME_OVER -> {
                        // If round fails, briefly show fail then go to selection
                        // For now, we'll just redirect immediately in logic, or show a simple text
                        // Let's assume the VM handles the redirect to selection on failure
                    }
                    CyberStage.FINISHED -> FinalResultScreen(viewModel, navController)
                }
            }
        }
    }
}

// --- NEW: TEAM SELECTION / SCOREBOARD ---
@Composable
fun TeamSelectionScreen(viewModel: CyberWarfareViewModel) {
    Column(
        modifier = Modifier.fillMaxSize()
//            .statusBarsPadding()
        ,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("CYBER WARFARE", color = Color.Green, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
        Text("SELECT TEAM TO HACK", color = Color.Gray)

        Spacer(modifier = Modifier.height(32.dp))

        // --- TEAM BUTTONS ---
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // BLUE TEAM CARD
            TeamCard(
                team = TeamColor.BLUE,
                score = viewModel.blueTeamScore,
                modifier = Modifier.weight(1f)
            ) {
                viewModel.startRoundForTeam(TeamColor.BLUE)
            }

            // RED TEAM CARD
            TeamCard(
                team = TeamColor.RED,
                score = viewModel.redTeamScore,
                modifier = Modifier.weight(1f)
            ) {
                viewModel.startRoundForTeam(TeamColor.RED)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // --- END GAME BUTTON ---
        Button(
            onClick = { viewModel.endGame() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Text("END GAME & DECLARE WINNER", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TeamCard(team: TeamColor, score: Long, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        colors = CardDefaults.cardColors(containerColor = team.color.copy(alpha = 0.2f)),
        border = androidx.compose.foundation.BorderStroke(4.dp, team.color)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = team.color, modifier = Modifier.size(60.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(team.title, color = team.color, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))
            Text("DATA UPLOADED", color = Color.White, fontSize = 12.sp)
            Text("$score GB", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = team.color)
            ) {
                Text("START HACK")
            }
        }
    }
}

// --- STAGE 1: UPLINK (UPDATED) ---
@Composable
fun Stage1Uplink(viewModel: CyberWarfareViewModel) {
    val progress by animateFloatAsState(
        targetValue = 1f - (viewModel.timeLeft / 20f),
        label = "uplink"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {

        // --- TOP SECTION (Status) ---
        if (!viewModel.isUplinkActive) {
            // STATE A: Waiting
            Text("READY TO CONNECT", color = Color.Green, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { viewModel.activateUplink() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Green),
                modifier = Modifier.size(200.dp),
                shape = CircleShape
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color.Black, modifier = Modifier.size(50.dp))
                    Text("INITIALIZE\nUPLINK", color = Color.Black, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        } else {
            // STATE B: Active
            Text("ESTABLISHING UPLINK...", color = Color.Green, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(32.dp))

            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(200.dp),
                    strokeWidth = 12.dp,
                    color = Color.Green,
                    trackColor = Color.Green.copy(alpha = 0.2f)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.Green, modifier = Modifier.size(50.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${viewModel.timeLeft}s", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // --- BOTTOM SECTION (Defending Team) ---
        Divider(color = if(viewModel.isUplinkActive) Color.Red.copy(alpha = 0.5f) else Color.Gray.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "DEFENSE CONTROLS",
            color = if(viewModel.isUplinkActive) Color.Red else Color.Gray,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { viewModel.abortUplink() },
            // DISABLE if uplink hasn't started yet
            enabled = viewModel.isUplinkActive,

            // COLORS: Red if active, Gray if disabled
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Red.copy(alpha = 0.2f),
                contentColor = Color.Red,
                disabledContainerColor = Color.DarkGray.copy(alpha = 0.2f),
                disabledContentColor = Color.Gray
            ),
            border = androidx.compose.foundation.BorderStroke(
                2.dp,
                if(viewModel.isUplinkActive) Color.Red else Color.Gray
            ),
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("JAM SIGNAL (ABORT)", fontWeight = FontWeight.Bold)
        }
    }
}


// --- STAGE 2: ARROWS (Same as before) ---
@Composable
fun Stage2Arrows(viewModel: CyberWarfareViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("DECRYPT SEQUENCE", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("${viewModel.timeLeft}s", color = Color.Red, fontSize = 28.sp)

        Spacer(modifier = Modifier.height(24.dp))

        // Pattern Display
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            viewModel.arrowSequence.forEachIndexed { index, arrow ->
                val isEntered = index < viewModel.inputSequence.size
                val icon = when(arrow) {
                    ArrowDirection.UP -> Icons.Default.KeyboardArrowUp
                    ArrowDirection.DOWN -> Icons.Default.KeyboardArrowDown
                    ArrowDirection.LEFT -> Icons.Default.KeyboardArrowLeft
                    ArrowDirection.RIGHT -> Icons.Default.KeyboardArrowRight
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isEntered) Color.Green else Color.Gray,
                    modifier = Modifier.size(60.dp).padding(4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Input Grid
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ArrowButton(Icons.Default.KeyboardArrowUp) { viewModel.inputArrow(ArrowDirection.UP) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ArrowButton(Icons.Default.KeyboardArrowLeft) { viewModel.inputArrow(ArrowDirection.LEFT) }
                ArrowButton(Icons.Default.KeyboardArrowDown) { viewModel.inputArrow(ArrowDirection.DOWN) }
                ArrowButton(Icons.Default.KeyboardArrowRight) { viewModel.inputArrow(ArrowDirection.RIGHT) }
            }
        }
    }
}

@Composable
fun ArrowButton(icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.size(80.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = Color.White)
    }
}

// --- STAGE 3: COLORS (Same as before) ---
@Composable
fun Stage3Colors(viewModel: CyberWarfareViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("BYPASS FIREWALL", color = Color.Cyan, fontWeight = FontWeight.Bold)
        Text("${viewModel.timeLeft}s", color = Color.Cyan, fontSize = 30.sp)

        Spacer(modifier = Modifier.height(24.dp))

        // Pattern Display
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            viewModel.colorSequence.forEachIndexed { index, colorEnum ->
                val isEntered = index < viewModel.inputSequence.size
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(40.dp)
                        .background(
                            if (isEntered) colorEnum.color else Color.Gray.copy(alpha = 0.3f),
                            RoundedCornerShape(4.dp)
                        )
                        .border(2.dp, colorEnum.color, RoundedCornerShape(4.dp))
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        val colors = listOf(CyberColor.RED, CyberColor.BLUE, CyberColor.GREEN, CyberColor.YELLOW)
        val rows = colors.chunked(2)

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { cyberColor ->
                        Button(
                            onClick = { viewModel.inputColor(cyberColor) },
                            colors = ButtonDefaults.buttonColors(containerColor = cyberColor.color),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(100.dp)
                        ) {}
                    }
                }
            }
        }
    }
}

// --- STAGE 4: HACKING (Counter logic fixed in VM/Launcher) ---
@Composable
fun Stage4Hacking(viewModel: CyberWarfareViewModel) {
    val teamColor = viewModel.currentActiveTeam?.color ?: Color.Green

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Text("SYSTEM BREACHED", color = teamColor, style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Text("DATA STOLEN", color = Color.Gray)
        Text(
            "${viewModel.hackPoints} GB",
            color = teamColor,
            fontSize = 80.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(50.dp))

        Button(
            // ACTION: Bank points and go back to Scoreboard
            onClick = { viewModel.bankPointsAndReturn() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            modifier = Modifier.fillMaxWidth().height(80.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("STOP HACK", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// --- FINAL RESULT SCREEN ---
@Composable
fun FinalResultScreen(viewModel: CyberWarfareViewModel, navController: NavController) {
    val blueScore = viewModel.blueTeamScore
    val redScore = viewModel.redTeamScore

    val winnerText = when {
        blueScore > redScore -> "BLUE TEAM WINS!"
        redScore > blueScore -> "RED TEAM WINS!"
        else -> "DRAW!"
    }
    val winnerColor = when {
        blueScore > redScore -> TeamColor.BLUE.color
        redScore > blueScore -> TeamColor.RED.color
        else -> Color.White
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(winnerText, color = winnerColor, fontSize = 40.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(32.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("BLUE", color = TeamColor.BLUE.color, fontWeight = FontWeight.Bold)
                Text("$blueScore GB", color = Color.White, fontSize = 24.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("RED", color = TeamColor.RED.color, fontWeight = FontWeight.Bold)
                Text("$redScore GB", color = Color.White, fontSize = 24.sp)
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = { viewModel.fullReset() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("PLAY AGAIN", color = Color.White)
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Text("MAIN MENU")
        }
    }
}