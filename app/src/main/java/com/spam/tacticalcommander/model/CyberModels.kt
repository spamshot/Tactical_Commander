package com.spam.tacticalcommander.model

import androidx.compose.ui.graphics.Color

enum class CyberStage {
    TEAM_SELECTION, // NEW: The Main Menu / Scoreboard
    UPLINK,
    ARROWS,
    COLORS,
    HACKING,
    GAME_OVER,  // Round Failed (0 points)
    FINISHED    // NEW: Final Game Over (Declares Winner)
}

// NEW: Enum for the teams
enum class TeamColor(val color: Color, val title: String) {
    BLUE(Color(0xFF2196F3), "BLUE TEAM"),
    RED(Color(0xFFF44336), "RED TEAM")
}

enum class ArrowDirection { UP, DOWN, LEFT, RIGHT }

enum class CyberColor(val color: Color) {
    RED(Color(0xFFF44336)),
    BLUE(Color(0xFF2196F3)),
    GREEN(Color(0xFF4CAF50)),
    YELLOW(Color(0xFFFFEB3B))
}