package com.spam.tacticalcommander.model

enum class NfcBombGameState {
    SETTINGS,
    ARMING,    // ✅ ADD THIS
    PLAYING,
    DEFUSED,
    EXPLODED
}

data class NfcBombSettings(
    val timerSeconds: Int = 300,
    val penaltySeconds: Int = 30,

    // Code Lengths
    val shortCodeLength: Int = 4, // With Kit (3-8)
    val longCodeLength: Int = 12, // Without Kit (8-20)

    // Security
    val useSecureMatchCode: Boolean = false,
    val armingType: ArmingType = ArmingType.BUTTON, // Reuse existing enum
    val armTimeSeconds: Int = 3  // ✅ ADD THIS - How long to hold/wait when arming
)