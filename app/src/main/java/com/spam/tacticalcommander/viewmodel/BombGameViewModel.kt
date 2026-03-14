package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.spam.tacticalcommander.model.ArmingType
import com.spam.tacticalcommander.model.BombSettings
import com.spam.tacticalcommander.model.GameState
import com.spam.tacticalcommander.utils.SoundManager
import kotlin.random.Random

class BombGameViewModel : ViewModel() {

    //crashlytics
    private val crashlytics = FirebaseCrashlytics.getInstance()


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

    // Track last time for warning sound (prevent spam)
    private var lastWarningTime = -1L
    private var isFirstTick = true
    private var lastTickTime = -1L

    // --- Actions ---

    fun startGame() {

        crashlytics.setCustomKey("game_mode", "bomb")

        // Generate Code
        correctCode = (1..settings.codeLength)
            .map { Random.nextInt(0, 10).toString() }
            .joinToString("")

        inputCode = ""
        // CHANGED: Convert seconds setting to milliseconds
        currentTime = settings.timerDurationSeconds * 1000L
        armingProgress = 0f
        lastWarningTime = -1L
        isFirstTick = true

        shuffleKeypad() // Initial shuffle

        gameState = GameState.ARMING
//        SoundManager.playArming()

    }

    fun newCodePenalty(){
        correctCode = (1..settings.codeLength)
            .map { Random.nextInt(0, 10).toString() }
            .joinToString("")
    }

    fun tickTimer(deltaMillis: Long) {
        if (gameState == GameState.ARMED && currentTime > 0) {
            currentTime = (currentTime - deltaMillis).coerceAtLeast(0L)

            // ✅ Play timer tick: immediately on first tick, then every 2 seconds
            val secondsRemaining = currentTime / 1000L

            if (isFirstTick) {
                // Play immediately when timer starts
                SoundManager.playTimerTick()
                lastTickTime = secondsRemaining
                isFirstTick = false
            } else if (lastTickTime - secondsRemaining >= 2) {
                // Play every 2 seconds after the first tick
                SoundManager.playTimerTick()
                lastTickTime = secondsRemaining
            }

            // ✅ Play warning sound when < 10 seconds (once)
            if (secondsRemaining <= 10 && secondsRemaining != lastWarningTime && secondsRemaining > 0) {
                SoundManager.playTimerWarning()
                lastWarningTime = secondsRemaining
            }

            // Time's up bomb exploded
            if (currentTime == 0L) {
                finishGame(false)
                SoundManager.playGameLost()
            }
        }
    }
    fun enterDigit(digit: String) {
        if (gameState != GameState.ARMED) return

        if (inputCode.length < settings.codeLength) {
            inputCode += digit
            SoundManager.playKeypadPress()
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
            SoundManager.playKeypadClear()
            shuffleKeypad()
            applyPenalty() // Time penalty
            newCodePenalty() // Code penalty
        }
    }

    fun backspace() {
        if (inputCode.isNotEmpty()) {
            inputCode = inputCode.dropLast(1)
            SoundManager.playKeypadBackSpace()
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
            SoundManager.playGameWon()
        } else {
            gameState = GameState.EXPLODED
            explodedScore++
            SoundManager.playGameLost()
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