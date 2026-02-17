package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.spam.tacticalcommander.model.ArrowDirection
import com.spam.tacticalcommander.model.CyberColor
import com.spam.tacticalcommander.model.CyberStage
import com.spam.tacticalcommander.model.TeamColor

class CyberWarfareViewModel : ViewModel() {


    // --- STATE ---
    // Start at Team Selection
    var stage by mutableStateOf(CyberStage.TEAM_SELECTION)

    // Game State
    var timeLeft by mutableIntStateOf(20)
    var hackPoints by mutableIntStateOf(0)
    var isUplinkActive by mutableStateOf(false)

    // NEW: Team Logic
    var currentActiveTeam by mutableStateOf<TeamColor?>(null)
    var blueTeamScore by mutableLongStateOf(0L) // Long for massive data numbers
    var redTeamScore by mutableLongStateOf(0L)

    // Patterns
    var arrowSequence by mutableStateOf(listOf<ArrowDirection>())
    var colorSequence by mutableStateOf(listOf<CyberColor>())
    var inputSequence by mutableStateOf(listOf<Any>())

    val currentStageIndex: Int
        get() = when(stage) {
            CyberStage.UPLINK -> 1
            CyberStage.ARROWS -> 2
            CyberStage.COLORS -> 3
            CyberStage.HACKING -> 4
            else -> 0
        }

    // --- ACTIONS ---

    // NEW: Called when a team button is clicked on start screen
    fun startRoundForTeam(team: TeamColor) {
        currentActiveTeam = team
        startUplink()
    }

    private fun startUplink() {
        stage = CyberStage.UPLINK
        timeLeft = 20
        isUplinkActive = false
        inputSequence = emptyList()
    }

    fun activateUplink() {
        isUplinkActive = true
    }

    fun abortUplink() {
        // Abort -> Round Over -> Back to Scoreboard with 0 points added
        stage = CyberStage.TEAM_SELECTION
    }

    // NEW: Logic for finishing a round
    fun bankPointsAndReturn() {
        if (currentActiveTeam == TeamColor.BLUE) {
            blueTeamScore += hackPoints
        } else {
            redTeamScore += hackPoints
        }
        // Return to scoreboard loop
        stage = CyberStage.TEAM_SELECTION
    }

    // NEW: Logic for final game over
    fun endGame() {
        stage = CyberStage.FINISHED
    }

    fun tickTimer() {
        if (stage == CyberStage.TEAM_SELECTION || stage == CyberStage.FINISHED) return

        if (stage == CyberStage.HACKING) {
            hackPoints++ // Count up GB
        } else {
            // Countdown Logic
            if (stage == CyberStage.UPLINK && !isUplinkActive) return

            if (timeLeft > 0) {
                timeLeft--
                if (stage == CyberStage.UPLINK && timeLeft == 0) {
                    startArrowStage()
                }
            } else {
                // Time ran out -> Round Failed -> Back to Scoreboard
                stage = CyberStage.TEAM_SELECTION
            }
        }
    }

    // --- STAGE TRANSITIONS ---

    private fun startArrowStage() {
        stage = CyberStage.ARROWS
        timeLeft = 15
        arrowSequence = List(6) { ArrowDirection.values().random() }
        inputSequence = emptyList()
    }

    private fun startColorStage() {
        stage = CyberStage.COLORS
        timeLeft = 15
        colorSequence = List(6) { CyberColor.values().random() }
        inputSequence = emptyList()
    }

    private fun startHackingStage() {
        stage = CyberStage.HACKING
        timeLeft = 0
        hackPoints = 0
    }

    // --- INPUT HANDLING ---

    fun inputArrow(arrow: ArrowDirection) {
        if (stage != CyberStage.ARROWS) return
        val currentInput = inputSequence + arrow
        inputSequence = currentInput

        val index = currentInput.size - 1
        if (arrow != arrowSequence[index]) {
            inputSequence = emptyList()
        } else {
            if (currentInput.size == arrowSequence.size) {
                startColorStage()
            }
        }
    }

    fun inputColor(color: CyberColor) {
        if (stage != CyberStage.COLORS) return
        val currentInput = inputSequence + color
        inputSequence = currentInput

        val index = currentInput.size - 1
        if (color != colorSequence[index]) {
            inputSequence = emptyList()
        } else {
            if (currentInput.size == colorSequence.size) {
                startHackingStage()
            }
        }
    }

    // Used for the final "Play Again" button
    fun fullReset() {
        blueTeamScore = 0
        redTeamScore = 0
        currentActiveTeam = null
        stage = CyberStage.TEAM_SELECTION
    }
}