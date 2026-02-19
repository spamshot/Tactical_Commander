package com.spam.tacticalcommander.model

enum class NfcBombGameState { SETTINGS, PLAYING, DEFUSED, EXPLODED }

data class NfcBombSettings(
    val timerSeconds: Int = 300,
    val penaltySeconds: Int = 30,

    // Code Lengths
    val shortCodeLength: Int = 4, // With Kit (3-8)
    val longCodeLength: Int = 12, // Without Kit (8-20)

    // Security
    val useSecureMatchCode: Boolean = false,
    val armingType: ArmingType = ArmingType.BUTTON // Reuse existing enum
)