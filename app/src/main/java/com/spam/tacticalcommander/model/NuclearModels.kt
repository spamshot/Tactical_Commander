package com.spam.tacticalcommander.model

enum class NuclearGameState {
    SETTINGS,
    TEAM_HUB,       // Shows timer, allows peeking codes, selecting team
    AUTHENTICATION, // Enter the 4-digit access code
    DISARMING,      // The actual shuffling keypad game
    EXPLODED,
    DEFUSED
}

enum class NuclearTeam(val title: String, val color: androidx.compose.ui.graphics.Color) {
    BLUE("BLUE TEAM", androidx.compose.ui.graphics.Color(0xFF2196F3)),
    RED("RED TEAM", androidx.compose.ui.graphics.Color(0xFFF44336))
}

data class NuclearSettings(
    val timerSeconds: Int = 300, // 5 minutes default
    val penaltySeconds: Int = 15,
    val disarmCodeLength: Int = 6,
    val armingTime: Int = 3, // Short delay before start
    val chaosMode: Boolean = false,
    val chaosIntervalSeconds: Int = 15
)