package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.model.BombSettings
import com.spam.tacticalcommander.model.GameState
import kotlin.random.Random

class BombGameViewModel : ViewModel() {

    // --- State ---
    var gameState by mutableStateOf(GameState.SETUP)
    var settings by mutableStateOf(BombSettings())

    // Game Play State
    var currentTime by mutableLongStateOf(0L)
    var correctCode by mutableStateOf("")
    var inputCode by mutableStateOf("")
    var armingProgress by mutableFloatStateOf(0f)
    var keypadNumbers by mutableStateOf(listOf<String>())

    // Score State
    var defusedScore by mutableIntStateOf(0)
    var explodedScore by mutableIntStateOf(0)

    // --- Actions ---

    fun startGame() {
        // Generate Code
        correctCode = (1..settings.codeLength)
            .map { Random.nextInt(0, 10).toString() }
            .joinToString("")

        inputCode = ""
        // CHANGED: Convert seconds setting to milliseconds
        currentTime = settings.timerDurationSeconds * 1000L
        armingProgress = 0f

        shuffleKeypad() // Initial shuffle

        gameState = GameState.ARMING
    }

    fun newCodePenalty(){
        correctCode = (1..settings.codeLength)
            .map { Random.nextInt(0, 10).toString() }
            .joinToString("")
    }

    fun tickTimer(deltaMillis: Long) {
        if (gameState == GameState.ARMED && currentTime > 0) {
            currentTime = (currentTime - deltaMillis).coerceAtLeast(0L)

            if (currentTime == 0L) {
                finishGame(false)
            }
        }
    }
    fun enterDigit(digit: String) {
        if (gameState != GameState.ARMED) return

        if (inputCode.length < settings.codeLength) {
            inputCode += digit
        }

        shuffleKeypad() // Shuffle on start??

        // Auto-Submit Logic
        if (inputCode.length == settings.codeLength) {
            if (inputCode == correctCode) {
                finishGame(true)
            } else {
                newCodePenalty() // Code penalty
                inputCode = "" // Clear input
                applyPenalty() // Time penalty

            }
        }
    }

    fun clearInput() {
        if (inputCode.isNotEmpty()) {
            inputCode = ""
            shuffleKeypad()
            applyPenalty() // Time penalty
            newCodePenalty() // Code penalty
        }
    }

    fun backspace() {
        if (inputCode.isNotEmpty()) {
            inputCode = inputCode.dropLast(1)
            shuffleKeypad()
            applyPenalty()
        }
    }

    private fun applyPenalty() {
        if (gameState != GameState.ARMED) return

        // CHANGED: Penalty is in milliseconds now
        val penaltyMillis = settings.penaltySeconds * 1000L
        val newTime = currentTime - penaltyMillis

        if (newTime <= 0) {
            currentTime = 0
            finishGame(false)
        } else {
            currentTime = newTime
        }
    }

    private fun shuffleKeypad() {
        keypadNumbers = (0..9).map { it.toString() }.shuffled()
    }

    private fun finishGame(win: Boolean) {
        if (gameState == GameState.DEFUSED || gameState == GameState.EXPLODED) return

        if (win) {
            gameState = GameState.DEFUSED
            defusedScore++
        } else {
            gameState = GameState.EXPLODED
            explodedScore++
        }
    }

    fun resetGame() {
        gameState = GameState.SETUP
    }

    fun resetScores() {
        defusedScore = 0
        explodedScore = 0
    }
}