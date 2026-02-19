package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spam.tacticalcommander.model.NfcBombGameState
import com.spam.tacticalcommander.model.NfcBombSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class NfcBombViewModel : ViewModel() {

    // --- STATE ---
    var gameState by mutableStateOf(NfcBombGameState.SETTINGS)
    var settings by mutableStateOf(NfcBombSettings())

    var currentMatchCode by mutableStateOf(generateMatchCode())
    var kitCreationCount by mutableIntStateOf(0)

    var currentTime by mutableLongStateOf(0L)

    // Codes
    var activeLongCode by mutableStateOf("")
    var activeShortCode by mutableStateOf("")
    var inputCode by mutableStateOf("")

    // Kit State
    var isKitActive by mutableStateOf(false)
    var hackStatusMessage by mutableStateOf("MANUAL OVERRIDE REQUIRED")
    var hackStatusColor by mutableStateOf(Color.Red)

    var keypadNumbers by mutableStateOf(listOf<String>())
    var gamesWon by mutableIntStateOf(0)
    var gamesLost by mutableIntStateOf(0)

    private var isHardwareDebounce by mutableStateOf(false)

    // --- ACTIONS ---

    fun generateMatchCode(): String = Random.nextInt(100, 999).toString()

    fun refreshMatchCode() { currentMatchCode = generateMatchCode() }

    fun incrementKitCount() { kitCreationCount++ }

    // NEW: Reset Kit Counter
    fun resetKitCount() { kitCreationCount = 0 }

    fun startGame() {
        regenerateCodes() // Generate initial codes

        inputCode = ""
        isKitActive = false
        hackStatusMessage = "MANUAL OVERRIDE REQUIRED"
        hackStatusColor = Color.Red

        // Timer is stored as seconds in settings, converted to Long millis for game
        currentTime = settings.timerSeconds * 1000L
        shuffleKeypad()

        gameState = NfcBombGameState.PLAYING
    }

    private fun generateRandomCode(length: Int): String {
        return (1..length).map { Random.nextInt(0, 10).toString() }.joinToString("")
    }

    // NEW: Helper to refresh codes mid-game
    private fun regenerateCodes() {
        activeShortCode = generateRandomCode(settings.shortCodeLength)
        activeLongCode = generateRandomCode(settings.longCodeLength)
    }

    // --- NFC LOGIC ---
    fun onNfcTagDetected(rawTagContent: String) {
        if (gameState != NfcBombGameState.PLAYING) return
        if (isHardwareDebounce) return
        if (isKitActive) return

        val parts = rawTagContent.split(":")
        val type = parts[0]
        val code = if (parts.size > 1) parts[1] else null

        if (type == "DEFUSE_KIT") {
            if (settings.useSecureMatchCode && code != currentMatchCode) {
                hackStatusMessage = "INVALID KIT SIGNATURE!"
                triggerHardwareDebounce()
                return
            }

            isKitActive = true
            inputCode = ""
            hackStatusMessage = "KIT ACCEPTED // SYSTEM BYPASSED"
            hackStatusColor = Color.Green
            triggerHardwareDebounce()
        }
    }

    // --- GAMEPLAY LOGIC ---
    fun enterDigit(digit: String) {
        if (gameState != NfcBombGameState.PLAYING) return

        val targetCode = if (isKitActive) activeShortCode else activeLongCode
        val maxLength = targetCode.length

        if (inputCode.length < maxLength) {
            inputCode += digit
        }

        shuffleKeypad()

        // Check Code
        if (inputCode.length == maxLength) {
            if (inputCode == targetCode) {
                finishGame(true)
            } else {
                // WRONG CODE
                inputCode = ""
                applyPenalty()
                regenerateCodes() // NEW: Force new code on wrong guess
            }
        }
    }

    fun clearInput() {
        if (inputCode.isNotEmpty()) {
            inputCode = ""
            shuffleKeypad()
            applyPenalty() // Penalty for clearing
            regenerateCodes() // NEW: Force new code on clear
        }
    }

    fun backspace() {
        if (inputCode.isNotEmpty()) {
            inputCode = inputCode.dropLast(1)
            shuffleKeypad()
            // Optional: Do we regenerate on backspace?
            // Usually backspace is a "correction", clear is a "panic".
            // I'll leave regenerate OFF for backspace to be fair, but apply penalty logic same as before.
            applyPenalty()
        }
    }

    private fun applyPenalty() {
        val newTime = currentTime - (settings.penaltySeconds * 1000L)
        if (newTime <= 0) {
            currentTime = 0
            finishGame(false)
            return
        } else {
            currentTime = newTime
        }

        if (isKitActive) {
            isKitActive = false
            hackStatusMessage = "KIT REJECTED // RESCAN REQUIRED"
            hackStatusColor = Color.Red
        }
    }

    fun tickTimer(deltaMillis: Long) {
        if (gameState != NfcBombGameState.PLAYING) return
        if (currentTime > 0) {
            currentTime = (currentTime - deltaMillis).coerceAtLeast(0L)
            if (currentTime == 0L) finishGame(false)
        }
    }

    private fun finishGame(win: Boolean) {
        if (win) gamesWon++ else gamesLost++
        gameState = if (win) NfcBombGameState.DEFUSED else NfcBombGameState.EXPLODED
    }

    fun resetGame() { gameState = NfcBombGameState.SETTINGS }
    fun resetScores() { gamesWon = 0; gamesLost = 0 }

    private fun shuffleKeypad() {
        keypadNumbers = (0..9).map { it.toString() }.shuffled()
    }

    private fun triggerHardwareDebounce() {
        viewModelScope.launch {
            isHardwareDebounce = true
            delay(1500)
            isHardwareDebounce = false
        }
    }
}
