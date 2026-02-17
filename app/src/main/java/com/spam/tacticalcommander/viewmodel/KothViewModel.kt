package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.spam.tacticalcommander.model.KothGameState
import com.spam.tacticalcommander.model.KothSettings
import com.spam.tacticalcommander.model.KothTeam

class KothViewModel : ViewModel() {

    // --- STATE ---
    var gameState by mutableStateOf(KothGameState.SETTINGS)
    var settings by mutableStateOf(KothSettings())

    // CHANGED: Time is now Long (milliseconds)
    var timeLeftMillis by mutableLongStateOf(0L)

    var activeTeam by mutableStateOf(KothTeam.NONE)
    var blueScore by mutableIntStateOf(0)
    var redScore by mutableIntStateOf(0)

    // Internal tracker for sub-second scoring
    private var scoreAccumulatorMillis = 0L

    // Helper: Double XP in last 90 seconds (90,000 ms)
    val isDoubleXp: Boolean
        get() = timeLeftMillis <= 90000L && timeLeftMillis > 0L

    // --- ACTIONS ---

    fun startGame() {
        // Convert minutes to millis
        timeLeftMillis = settings.gameLengthMinutes * 60 * 1000L
        scoreAccumulatorMillis = 0L

        blueScore = 0
        redScore = 0
        activeTeam = KothTeam.NONE
        gameState = KothGameState.PLAYING
    }

    fun setHillOwner(team: KothTeam) {
        // Reset sub-second accumulator when ownership changes to be fair
        if (activeTeam != team) {
            scoreAccumulatorMillis = 0L
            activeTeam = team
        }
    }

    fun stopCapping() {
        activeTeam = KothTeam.NONE
        scoreAccumulatorMillis = 0L
    }

    // CHANGED: Tick logic accepts delta time
    fun tickTimer(deltaMillis: Long) {
        if (gameState != KothGameState.PLAYING) return

        if (timeLeftMillis > 0) {
            // 1. Decrement Game Timer
            timeLeftMillis = (timeLeftMillis - deltaMillis).coerceAtLeast(0L)

            // 2. Handle Scoring
            if (activeTeam != KothTeam.NONE) {
                scoreAccumulatorMillis += deltaMillis

                // Every 1000ms (1 second), award points
                if (scoreAccumulatorMillis >= 1000L) {
                    val pointsToAdd = if (isDoubleXp) 2 else 1

                    if (activeTeam == KothTeam.BLUE) {
                        blueScore += pointsToAdd
                    } else {
                        redScore += pointsToAdd
                    }

                    // Subtract 1000 to keep the remainder (precision)
                    scoreAccumulatorMillis -= 1000L
                }
            }

            if (timeLeftMillis == 0L) {
                gameState = KothGameState.FINISHED
            }
        }
    }

    fun resetGame() {
        gameState = KothGameState.SETTINGS
    }
}