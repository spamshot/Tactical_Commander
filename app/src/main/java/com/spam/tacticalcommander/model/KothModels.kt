package com.spam.tacticalcommander.model

enum class KothGameState {
    SETTINGS,
    PLAYING,
    FINISHED
}

enum class KothTeam {
    NONE, // Hill is empty or contested
    BLUE,
    RED
}

data class KothSettings(
    val gameLengthMinutes: Int = 5 // Default 5 minutes
)