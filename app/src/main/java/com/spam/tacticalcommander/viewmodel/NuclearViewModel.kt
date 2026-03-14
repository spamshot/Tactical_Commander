package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.spam.tacticalcommander.model.NuclearGameState
import com.spam.tacticalcommander.model.NuclearSettings
import com.spam.tacticalcommander.model.NuclearTeam
import com.spam.tacticalcommander.utils.SoundManager
import kotlin.random.Random

class NuclearViewModel : ViewModel() {

    //crashlytics
    private val crashlytics = FirebaseCrashlytics.getInstance()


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


    // Track last time for warning sound (prevent spam)
    private var lastWarningTime = -1L
    private var isFirstTick = true
    private var lastTickTime = -1L

    // --- ACTIONS ---

    fun startGame() {

        crashlytics.setCustomKey("game_mode", "nuclear_bomb")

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

        // ✅ Reset sound tracking
        lastWarningTime = -1L
        isFirstTick = true
        lastTickTime = -1L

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
        // ✅ Play peek sound
        SoundManager.playCodePeaking()
    }

    // Select a team to try and enter the panel
    fun selectTeamForAuth(team: NuclearTeam) {
        // ✅ Play team selection sound
        if (team == NuclearTeam.BLUE) {
            SoundManager.playBlueTeam()
        } else {
            SoundManager.playRedTeam()
        }
        activeTeam = team
        inputCode = ""
        gameState = NuclearGameState.AUTHENTICATION
    }

    // Cancel Auth and go back to Hub
    fun cancelAuth() {
        // ✅ Play cancel sound
        SoundManager.playKeypadClear()
        activeTeam = null
        inputCode = ""
        gameState = NuclearGameState.TEAM_HUB
    }

    // --- AUTHENTICATION LOGIC (Static Keypad) ---
    fun enterAuthDigit(digit: String) {
        if (gameState != NuclearGameState.AUTHENTICATION) return
        if (inputCode.length < 4) {
            inputCode += digit
            // ✅ Play keypad press sound
            SoundManager.playKeypadPress()
        }

        if (inputCode.length == 4) {
            val targetCode = if (activeTeam == NuclearTeam.BLUE) blueAccessCode else redAccessCode
            if (inputCode == targetCode) {
                // Success: Go to Disarm
                // ✅ Play success sound for authentication
                SoundManager.playKeypadPress()
                inputCode = ""
                shuffleKeypad() // Prepare shuffling keypad
                gameState = NuclearGameState.DISARMING
            } else {
                // Wrong Access Code
                // ✅ Play wrong code sound
                SoundManager.playKeypadClear()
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
            // ✅ Play keypad press sound
            SoundManager.playKeypadPress()
        }

        shuffleKeypad() // Shuffle every press

        if (inputCode.length == settings.disarmCodeLength) {
            if (inputCode == finalDisarmCode) {
                // SUCCESS: Award point to the active team
                if (activeTeam == NuclearTeam.BLUE) {
                    blueWins++
                    // ✅ Play blue team wins sound
//                    SoundManager.playBlueFlagCaptured()
                } else if (activeTeam == NuclearTeam.RED) {
                    redWins++
                    // ✅ Play red team wins sound
//                    SoundManager.playRedFlagCaptured()
                }
                // ✅ Play bomb defused sound
                SoundManager.playGameWon()
                gameState = NuclearGameState.DEFUSED
            } else {
                // ✅ Play wrong code sound
                SoundManager.playKeypadClear()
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
                // ✅ Play clear sound
                SoundManager.playKeypadClear()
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
                // ✅ Play backspace sound
                SoundManager.playKeypadBackSpace()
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

            if (currentTime == 0L) {
                // ✅ Play explosion sound
                SoundManager.playGameLost()
                gameState = NuclearGameState.EXPLODED
            }
        }

        // 2. Chaos Timer (Only runs during DISARMING)
        if (gameState == NuclearGameState.DISARMING && settings.chaosMode) {
            chaosTimerMillis -= deltaMillis

            if (chaosTimerMillis <= 0) {
                // RESET!
                // ✅ Play chaos sound (code changed)
                // TODO: Add chaos mode sound if you want a special one
                SoundManager.playKeypadClear()

                generateDisarmCode()
                // Reset timer
                chaosTimerMillis = settings.chaosIntervalSeconds * 1000L
                // Clear input to be fair
                inputCode = ""
            }
        }
    }

    private fun applyPenalty() {
        // CHANGED: Convert penalty seconds to milliseconds
        val newTime = currentTime - (settings.penaltySeconds * 1000L)
        if (newTime <= 0) {
            currentTime = 0
            // ✅ Play explosion sound
            SoundManager.playGameLost()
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
        // ✅ Reset sound tracking
        lastWarningTime = -1L
        isFirstTick = true
        lastTickTime = -1L
    }
}