package com.spam.tacticalcommander.model

import androidx.compose.ui.graphics.vector.ImageVector

enum class ArmingType {
    BUTTON,       // Arm immediately on click
    TIMER,        // Arm after a short countdown
    LONG_PRESS    // Arm by holding down a button
}

enum class GameState {
    SETUP, ARMING, ARMED, DEFUSED, EXPLODED
}

// --- Data Classes ---
data class BombSettings(
    val timerDurationSeconds: Int = 60,
    val codeLength: Int = 4,
    val armTimeSeconds: Int = 5,
    val armingType: ArmingType = ArmingType.BUTTON,
    val penaltySeconds: Int = 15 // Default penalty
)

data class GameCardModel(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val route: String
)