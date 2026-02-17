package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.spam.tacticalcommander.model.NuclearGameState
import com.spam.tacticalcommander.model.NuclearSettings
import com.spam.tacticalcommander.model.NuclearTeam
import kotlin.random.Random

class NuclearViewModel : ViewModel() {

    // --- STATE ---
    var gameState by mutableStateOf(NuclearGameState.SETTINGS)
    var settings by mutableStateOf(NuclearSettings())

    // Runtime State
    var currentTime by mutableLongStateOf(0L)
    var activeTeam by mutableStateOf<NuclearTeam?>(null)

    // Scores
    var blueWins by mutableIntStateOf(0)
    var redWins by mutableIntStateOf(0)

    // Codes
    var blueAccessCode by mutableStateOf("")
    var redAccessCode by mutableStateOf("")
    var finalDisarmCode by mutableStateOf("")

    //hard core mode
    var chaosTimerMillis by mutableLongStateOf(0L)

    // Input State
    var inputCode by mutableStateOf("")
    var keypadNumbers by mutableStateOf(listOf<String>()) // For shuffling keypad

    // --- ACTIONS ---

    fun startGame() {
        blueAccessCode = (1..4).map { Random.nextInt(0, 10).toString() }.joinToString("")
        redAccessCode = (1..4).map { Random.nextInt(0, 10).toString() }.joinToString("")

        finalDisarmCode = (1..settings.disarmCodeLength)
            .map { Random.nextInt(0, 10).toString() }
            .joinToString("")

        generateDisarmCode()
        // CHANGED: Convert seconds setting to milliseconds
        currentTime = settings.timerSeconds * 1000L

        if (settings.chaosMode) {
            chaosTimerMillis = settings.chaosIntervalSeconds * 1000L
        }

        inputCode = ""

        gameState = NuclearGameState.TEAM_HUB
    }


    // Helper to generate a new code
    private fun generateDisarmCode() {
        finalDisarmCode = (1..settings.disarmCodeLength)
            .map { Random.nextInt(0, 10).toString() }
            .joinToString("")
    }
    // Called when user clicks "Peek" on the Hub screen
    fun peekCode() {
        applyPenalty()
    }

    // Select a team to try and enter the panel
    fun selectTeamForAuth(team: NuclearTeam) {
        activeTeam = team
        inputCode = ""
        gameState = NuclearGameState.AUTHENTICATION
    }

    // Cancel Auth and go back to Hub
    fun cancelAuth() {
        activeTeam = null
        inputCode = ""
        gameState = NuclearGameState.TEAM_HUB
//        applyPenalty()  don't know if we need it here, they have to peek to see it already so its just double tapping the penalty button
    }

    // --- AUTHENTICATION LOGIC (Static Keypad) ---
    fun enterAuthDigit(digit: String) {
        if (gameState != NuclearGameState.AUTHENTICATION) return

        if (inputCode.length < 4) {
            inputCode += digit
        }

        if (inputCode.length == 4) {
            val targetCode = if (activeTeam == NuclearTeam.BLUE) blueAccessCode else redAccessCode

            if (inputCode == targetCode) {
                // Success: Go to Disarm
                inputCode = ""
                shuffleKeypad() // Prepare shuffling keypad
                gameState = NuclearGameState.DISARMING
            } else {
                // Wrong Access Code
                inputCode = ""
                applyPenalty()
                shuffleKeypad()
                generateDisarmCode()
            }
        }
    }

    // --- DISARM LOGIC (Shuffling Keypad) ---
    fun enterDisarmDigit(digit: String) {
        if (gameState != NuclearGameState.DISARMING) return

        if (inputCode.length < settings.disarmCodeLength) {
            inputCode += digit
        }

        shuffleKeypad() // Shuffle every press

        if (inputCode.length == settings.disarmCodeLength) {
            if (inputCode == finalDisarmCode) {
                // SUCCESS: Award point to the active team
                if (activeTeam == NuclearTeam.BLUE) {
                    blueWins++
                } else if (activeTeam == NuclearTeam.RED) {
                    redWins++
                }
                gameState = NuclearGameState.DEFUSED
            } else {
                inputCode = ""
                applyPenalty()
                generateDisarmCode()
            }
        }
    }

    fun clearInput() {
        if (inputCode.isNotEmpty()) {
            inputCode = ""
            if (gameState == NuclearGameState.DISARMING) {
                shuffleKeypad()
                applyPenalty()
                generateDisarmCode()
            }
        }
    }

    fun backspace() {
        if (inputCode.isNotEmpty()) {
            inputCode = inputCode.dropLast(1)
            if (gameState == NuclearGameState.DISARMING) {
                shuffleKeypad()
                applyPenalty()

            }
        }
    }

    // --- SCORE ACTIONS ---
    fun resetScores() {
        blueWins = 0
        redWins = 0
    }



    // --- HELPERS ---

    fun tickTimer(deltaMillis: Long) {
        if (gameState == NuclearGameState.EXPLODED ||
            gameState == NuclearGameState.DEFUSED ||
            gameState == NuclearGameState.SETTINGS) return

        // 1. Main Bomb Timer
        if (currentTime > 0) {
            currentTime = (currentTime - deltaMillis).coerceAtLeast(0L)
            if (currentTime == 0L) {
                gameState = NuclearGameState.EXPLODED
            }
        }

        // 2. Chaos Timer (Only runs during DISARMING)
        if (gameState == NuclearGameState.DISARMING && settings.chaosMode) {
            chaosTimerMillis -= deltaMillis

            if (chaosTimerMillis <= 0) {
                // RESET!
                generateDisarmCode()
                // Reset timer
                chaosTimerMillis = settings.chaosIntervalSeconds * 1000L
                // Optional: Clear input or leave it?
                // Usually harder if we leave input that is now likely wrong,
                // but let's clear it to be "fair" so they don't get an accidental penalty.
                inputCode = ""
            }
        }
    }

    private fun applyPenalty() {
        // CHANGED: Convert penalty seconds to milliseconds
        val newTime = currentTime - (settings.penaltySeconds * 1000L)
        if (newTime <= 0) {
            currentTime = 0
            gameState = NuclearGameState.EXPLODED
        } else {
            currentTime = newTime
        }
    }

    private fun shuffleKeypad() {
        keypadNumbers = (0..9).map { it.toString() }.shuffled()
    }

    fun resetToSettings() {
        gameState = NuclearGameState.SETTINGS
    }
}