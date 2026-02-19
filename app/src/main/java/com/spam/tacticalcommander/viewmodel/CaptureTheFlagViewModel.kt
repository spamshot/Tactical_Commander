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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CtfGameState { SETTINGS, PLAYING, FINISHED }

data class CtfSettings(
    val pointsToWin: Int = 5,
    val gameTimeMinutes: Int = 10,
    val recaptureDelaySeconds: Int = 10,
    val useSecureMatchCode: Boolean = false
)

class CaptureTheFlagViewModel : ViewModel() {

    // --- STATE ---
    var gameState by mutableStateOf(CtfGameState.SETTINGS)
    var settings by mutableStateOf(CtfSettings())

    // Counters
    var blueFlagsWritten by mutableIntStateOf(0)
    var redFlagsWritten by mutableIntStateOf(0)

    // Anti cheat  flag code
    var currentMatchCode by mutableStateOf(generateMatchCode())

    // Game Runtime
    var timeLeftMillis by mutableLongStateOf(0L)
    var blueScore by mutableIntStateOf(0)
    var redScore by mutableIntStateOf(0)

    // NEW: Independent Team Cooldowns
    var blueCooldownMillis by mutableLongStateOf(0L)
    var redCooldownMillis by mutableLongStateOf(0L)

    // Feedback
    var lastEventMessage by mutableStateOf("Waiting for scan...")
    var lastEventColor by mutableStateOf(Color.Gray)

    // Hardware Debounce (Short delay to prevent double-reads on the exact same tap)
    private var isHardwareDebounce by mutableStateOf(false)

    // --- ACTIONS ---


    //Anti cheat code maker
    fun generateMatchCode(): String {
        return Random.nextInt(100, 999).toString()
    }

    fun refreshMatchCode() {
        currentMatchCode = generateMatchCode()
    }

    fun incrementFlagCount(type: String) {
        if (type.startsWith("BLUE_FLAG")) blueFlagsWritten++
        if (type.startsWith("RED_FLAG")) redFlagsWritten++
    }
    fun resetFlagCounters() {
        blueFlagsWritten = 0
        redFlagsWritten = 0
    }

    fun startGame() {
        blueScore = 0
        redScore = 0
        blueCooldownMillis = 0L
        redCooldownMillis = 0L

        lastEventMessage = "GO! Scan Enemy Flags!"
        lastEventColor = Color.Black

        timeLeftMillis = settings.gameTimeMinutes * 60 * 1000L

        gameState = CtfGameState.PLAYING
    }

    fun resetGame() {
        gameState = CtfGameState.SETTINGS
    }

    fun resetSessionScores() {
        // Optional logic
    }

    // --- MAIN LOGIC ---
    fun onNfcTagDetected(rawTagContent: String) {
        if (gameState != CtfGameState.PLAYING) return
        if (isHardwareDebounce) return

        // 1. PARSE THE TAG
        // Format is either "BLUE_FLAG" (Legacy) or "BLUE_FLAG:123" (Secure)
        val parts = rawTagContent.split(":")
        val flagType = parts[0] // "BLUE_FLAG" or "RED_FLAG"
        val tagCode = if (parts.size > 1) parts[1] else null

        // 2. SECURITY CHECK
        if (settings.useSecureMatchCode) {
            if (tagCode != currentMatchCode) {
                lastEventMessage = "INVALID MATCH CODE!\nExpected: $currentMatchCode"
                lastEventColor = Color.Gray
                triggerHardwareDebounce()
                return
            }
        }

        // 3. GAMEPLAY LOGIC (Same as before)
        var pointScored = false
        var scoringTeam = ""

        if (flagType == "RED_FLAG") {
            // Blue capturing Red
            if (blueCooldownMillis > 0) {
                lastEventMessage = "BLUE COOLDOWN ACTIVE!"
                lastEventColor = Color.Blue.copy(alpha = 0.5f)
                triggerHardwareDebounce()
                return
            }

            blueScore++
            lastEventMessage = "BLUE CAPTURED RED FLAG!"
            lastEventColor = Color.Blue
            pointScored = true
            scoringTeam = "BLUE"
        }
        else if (flagType == "BLUE_FLAG") {
            // Red capturing Blue
            if (redCooldownMillis > 0) {
                lastEventMessage = "RED COOLDOWN ACTIVE!"
                lastEventColor = Color.Red.copy(alpha = 0.5f)
                triggerHardwareDebounce()
                return
            }

            redScore++
            lastEventMessage = "RED CAPTURED BLUE FLAG!"
            lastEventColor = Color.Red
            pointScored = true
            scoringTeam = "RED"
        }
        else {
            lastEventMessage = "Unknown Tag: $rawTagContent"
            lastEventColor = Color.Gray
        }

        if (pointScored) {
            checkWinCondition()
            triggerHardwareDebounce()

            if (scoringTeam == "BLUE") {
                blueCooldownMillis = settings.recaptureDelaySeconds * 1000L
            } else {
                redCooldownMillis = settings.recaptureDelaySeconds * 1000L
            }
        }
    }

    private fun triggerHardwareDebounce() {
        viewModelScope.launch {
            isHardwareDebounce = true
            delay(1500)
            isHardwareDebounce = false
        }
    }

    // --- TIMER LOOP ---
    fun tickTimer(deltaMillis: Long) {
        if (gameState != CtfGameState.PLAYING) return

        // 1. Game Timer
        if (timeLeftMillis > 0) {
            timeLeftMillis = (timeLeftMillis - deltaMillis).coerceAtLeast(0L)
            if (timeLeftMillis == 0L) {
                gameState = CtfGameState.FINISHED
            }
        }

        // 2. Cooldown Timers
        if (blueCooldownMillis > 0) {
            blueCooldownMillis = (blueCooldownMillis - deltaMillis).coerceAtLeast(0L)
        }
        if (redCooldownMillis > 0) {
            redCooldownMillis = (redCooldownMillis - deltaMillis).coerceAtLeast(0L)
        }
    }

    private fun checkWinCondition() {
        if (blueScore >= settings.pointsToWin || redScore >= settings.pointsToWin) {
            gameState = CtfGameState.FINISHED
        }
    }
}