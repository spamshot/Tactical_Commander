package com.spam.tacticalcommander.screens.home

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarms
import androidx.compose.material.icons.filled.AllOut
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Snowmobile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.NavController
import com.spam.tacticalcommander.model.GameCardModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()

    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        // true  = dark icons (for light/white backgrounds)
        // false = light icons (for dark/black backgrounds)
    }

    val games = listOf(
        GameCardModel(
            "Bomb Defusal",
            "Team vs Team. Plant it, Defuse it.",
            Icons.Default.AccessAlarms, // Using Core icon
            "bomb_game"
        ),
        GameCardModel(
            "Cyber Warfare",
            "4 Stages. Hack the system.",
            Icons.Default.Share, // Or Icons.Default.Settings, or any techy icon
            "cyber_game"
        ),

        GameCardModel(
            "Nuclear Protocol",
            "Find codes. Disarm the core.",
            Icons.Default.Warning, // or Icons.Default.Lock
            "nuclear_game"
        ),

        GameCardModel(
            "King of the Hill",
            "Control the point. Double XP end game.",
            Icons.Default.Snowmobile, // Use a flag icon or similar
            "koth_game"
        ),
        GameCardModel(
            "Capture the Flag",
            "Team vs Team. Scan tags to capture.",
            Icons.Default.Flag,
            "ctf_game" // This route string is important for Navigation
        ),

        GameCardModel(
            "NFC Defusal",
            "Team vs Team. Scan tags to capture.",
            Icons.Default.AllOut,
            "nfc_bomb" // This route string is important for Navigation
        ),

        GameCardModel(
            "Coming Soon",
            "More games to be added.",
            Icons.Default.Lock,
            ""
        )
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("Tactical Commander Hub") }) }
    ) {
        padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
            modifier = Modifier.padding(padding)
        ) {
            items(games) { game ->
                Card(
                    onClick = { if (game.route.isNotEmpty()) navController.navigate(game.route) },
                    modifier = Modifier.padding(8.dp).aspectRatio(1f),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(game.icon, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(game.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(game.description, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}