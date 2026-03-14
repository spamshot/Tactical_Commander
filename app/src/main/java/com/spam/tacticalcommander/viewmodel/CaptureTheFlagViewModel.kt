package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.spam.tacticalcommander.utils.SoundManager
import kotlinx.coroutines.delay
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


    // Crashlytics
    private val crashlytics = FirebaseCrashlytics.getInstance()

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

    // ✅ Session Win Tracking
    var blueSessionWins by mutableIntStateOf(0)
    var redSessionWins by mutableIntStateOf(0)

    // NEW: Independent Team Cooldowns
    var blueCooldownMillis by mutableLongStateOf(0L)
    var redCooldownMillis by mutableLongStateOf(0L)

    // Feedback
    var lastEventMessage by mutableStateOf("Waiting for scan...")
    var lastEventColor by mutableStateOf(Color.Gray)

    // Hardware Debounce (Short delay to prevent double-reads on the exact same tap)
    private var isHardwareDebounce by mutableStateOf(false)

    // Track last time for warning sound (prevent spam)
    private var lastWarningTime = -1L
    private var isFirstTick = true
    private var lastTickTime = -1L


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

        crashlytics.setCustomKey("game_mode", "capture_the_flag")

        blueScore = 0
        redScore = 0
        blueCooldownMillis = 0L
        redCooldownMillis = 0L

        lastEventMessage = "GO! Scan Enemy Flags!"
        lastEventColor = Color.Black

        timeLeftMillis = settings.gameTimeMinutes * 60 * 1000L

        gameState = CtfGameState.PLAYING

        lastWarningTime = -1L
        isFirstTick = true
    }

    fun resetGame() {
        gameState = CtfGameState.SETTINGS
    }

    fun resetSessionScores() {
        blueSessionWins = 0
        redSessionWins = 0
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
            // ✅ Play Blue team flag capture sound
            SoundManager.playBluehillCaptured()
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
            // ✅ Play Red team flag capture sound
            SoundManager.playRedhillCaptured()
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

            // ✅ Play timer tick: immediately on first tick, then every 2 seconds
            val secondsRemaining = timeLeftMillis / 1000L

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


            if (timeLeftMillis == 0L) {
                // ✅ Track session wins when game ends
                if (blueScore > redScore) {
                    blueSessionWins++
                } else if (redScore > blueScore) {
                    redSessionWins++
                }
                // If tie, no one gets a win

                gameState = CtfGameState.FINISHED
                // ✅ Play game over sound based on who won
                playGameOverSound()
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
            // ✅ Track session wins when point goal is reached
            if (blueScore >= settings.pointsToWin) {
                blueSessionWins++
            } else if (redScore >= settings.pointsToWin) {
                redSessionWins++
            }

            gameState = CtfGameState.FINISHED
            // ✅ Play game over sound
            playGameOverSound()
        }
    }

    private fun playGameOverSound() {
            SoundManager.playGameWon()

    }
}