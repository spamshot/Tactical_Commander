package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.spam.tacticalcommander.model.NfcBombGameState
import com.spam.tacticalcommander.model.NfcBombSettings
import com.spam.tacticalcommander.utils.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random


class NfcBombViewModel : ViewModel() {

    //crashlytics
    private val crashlytics = FirebaseCrashlytics.getInstance()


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

    // ✅ ADDED: Arming progress
    var armingProgress by mutableFloatStateOf(0f)

    private var isHardwareDebounce by mutableStateOf(false)

    // ✅ Sound tracking
    private var lastWarningTime = -1L
    private var isFirstTick = true
    private var lastTickTime = -1L

    // --- ACTIONS ---

    fun generateMatchCode(): String = Random.nextInt(100, 999).toString()

    fun refreshMatchCode() { currentMatchCode = generateMatchCode() }

    fun incrementKitCount() { kitCreationCount++ }

    fun resetKitCount() { kitCreationCount = 0 }

    fun startGame() {
        crashlytics.setCustomKey("game_mode", "nfc_bomb")
        regenerateCodes() // Generate initial codes

        inputCode = ""
        isKitActive = false
        hackStatusMessage = "MANUAL OVERRIDE REQUIRED"
        hackStatusColor = Color.Red

        // Timer is stored as seconds in settings, converted to Long millis for game
        currentTime = settings.timerSeconds * 1000L

        // ✅ ADDED: Reset arming progress and sound tracking
        armingProgress = 0f
        lastWarningTime = -1L
        lastTickTime = -1L
        isFirstTick = true

        shuffleKeypad()

        // ✅ CHANGED: Go to ARMING instead of PLAYING
        gameState = NfcBombGameState.ARMING
    }

    private fun generateRandomCode(length: Int): String {
        return (1..length).map { Random.nextInt(0, 10).toString() }.joinToString("")
    }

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
                // ✅ Play error sound for invalid kit
                SoundManager.playKeypadClear()
                triggerHardwareDebounce()
                return
            }

            isKitActive = true
            inputCode = ""
            hackStatusMessage = "KIT ACCEPTED // SYSTEM BYPASSED"
            hackStatusColor = Color.Green
            // ✅ Play NFC tag detected sound
            SoundManager.playNfcTag()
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
            // ✅ Play keypad press sound
            SoundManager.playKeypadPress()
        }

        shuffleKeypad()

        // Check Code
        if (inputCode.length == maxLength) {
            if (inputCode == targetCode) {
                finishGame(true)
            } else {
                // WRONG CODE
                // ✅ Play wrong code sound
                SoundManager.playKeypadClear()
                inputCode = ""
                applyPenalty()
                regenerateCodes()
            }
        }
    }

    fun clearInput() {
        if (inputCode.isNotEmpty()) {
            inputCode = ""
            // ✅ Play clear sound
            SoundManager.playKeypadClear()
            shuffleKeypad()
            applyPenalty()
            regenerateCodes()
        }
    }

    fun backspace() {
        if (inputCode.isNotEmpty()) {
            inputCode = inputCode.dropLast(1)
            // ✅ Play backspace sound
            SoundManager.playKeypadBackSpace()
            shuffleKeypad()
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
            // ✅ Play kit rejected sound
            SoundManager.playKeypadClear()
        }
    }

    fun tickTimer(deltaMillis: Long) {
        if (gameState != NfcBombGameState.PLAYING) return
        if (currentTime > 0) {
            currentTime = (currentTime - deltaMillis).coerceAtLeast(0L)

            // ✅ Play timer tick: immediately on first tick, then every 2 seconds
            val secondsRemaining = currentTime / 1000L

            if (isFirstTick) {
                SoundManager.playTimerTick()
                lastTickTime = secondsRemaining
                isFirstTick = false
            } else if (lastTickTime - secondsRemaining >= 2) {
                SoundManager.playTimerTick()
                lastTickTime = secondsRemaining
            }

            // ✅ Play warning sound when < 10 seconds (once)
            if (secondsRemaining <= 10 && secondsRemaining != lastWarningTime && secondsRemaining > 0) {
                SoundManager.playTimerWarning()
                lastWarningTime = secondsRemaining
            }

            if (currentTime == 0L) finishGame(false)
        }
    }

    private fun finishGame(win: Boolean) {
        if (win) {
            gamesWon++
            // ✅ Play victory sound
            SoundManager.playGameWon()
        } else {
            gamesLost++
            // ✅ Play explosion sound
            SoundManager.playGameLost()
        }

        gameState = if (win) NfcBombGameState.DEFUSED else NfcBombGameState.EXPLODED
    }

    fun resetGame() {
        gameState = NfcBombGameState.SETTINGS
        lastWarningTime = -1L
        lastTickTime = -1L
        isFirstTick = true
    }

    fun resetScores() {
        gamesWon = 0
        gamesLost = 0
    }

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