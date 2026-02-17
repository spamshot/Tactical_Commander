package com.spam.tacticalcommander.screens.nfc

import androidx.activity.ComponentActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.spam.tacticalcommander.viewmodel.NfcViewModel

@Composable
fun CaptureTheFlagScreen(
    navController: NavController,
    // We grab the ViewModel attached to the Activity so it receives the NFC events
    viewModel: NfcViewModel = viewModel()
) {
    val currentOwner by viewModel.currentOwner.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val debugMsg by viewModel.debugMessage.collectAsState()


    // Smooth color transition
    val backgroundColor by animateColorAsState(
        targetValue = when (currentOwner) {
            NfcViewModel.Team.BLUE -> Color(0xFF2196F3) // Blue
            NfcViewModel.Team.RED -> Color(0xFFF44336)  // Red
            else -> Color(0xFFE0E0E0) // Neutral Grey
        }, label = "ColorAnim"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Section: Exit
        Button(
            onClick = { navController.popBackStack() },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha=0.3f))
        ) { Text("Exit Mode") }

        // Middle Section: Status
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "CURRENT CONTROL:",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
            Text(
                text = when(currentOwner) {
                    NfcViewModel.Team.BLUE -> "BLUE TEAM"
                    NfcViewModel.Team.RED -> "RED TEAM"
                    else -> "NEUTRAL"
                },
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(20.dp))
            Card {
                Text(text = statusMsg, modifier = Modifier.padding(16.dp))
            }
        }

        // Bottom Section: Setup Tools
        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color.Gray)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "Debug Info (For Testing)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = debugMsg, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Setup Tools (Create Tags)", fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Button(onClick = { viewModel.writeTeamTag(NfcViewModel.Team.BLUE) }, colors = ButtonDefaults.buttonColors(containerColor = Color.Blue)) { Text("Write BLUE") }
                    Button(onClick = { viewModel.writeTeamTag(NfcViewModel.Team.RED) }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Write RED") }
                }
            }
        }
    }
}