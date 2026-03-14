package com.spam.tacticalcommander.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.spam.tacticalcommander.model.ArrowDirection
import com.spam.tacticalcommander.model.CyberColor
import com.spam.tacticalcommander.model.CyberStage
import com.spam.tacticalcommander.model.TeamColor
import com.spam.tacticalcommander.utils.SoundManager

class CyberWarfareViewModel : ViewModel() {

    // Crashlytics
    private val crashlytics = FirebaseCrashlytics.getInstance()

    var stage by mutableStateOf(CyberStage.TEAM_SELECTION)
    var timeLeft by mutableIntStateOf(20)
    var hackPoints by mutableIntStateOf(0)
    var isUplinkActive by mutableStateOf(false)
    var currentActiveTeam by mutableStateOf<TeamColor?>(null)
    var blueTeamScore by mutableLongStateOf(0L)
    var redTeamScore by mutableLongStateOf(0L)
    var arrowSequence by mutableStateOf(listOf<ArrowDirection>())
    var colorSequence by mutableStateOf(listOf<CyberColor>())
    var inputSequence by mutableStateOf(listOf<Any>())
    private var lastWarningTime = -1

    val currentStageIndex: Int
        get() = when(stage) {
            CyberStage.UPLINK -> 1
            CyberStage.ARROWS -> 2
            CyberStage.COLORS -> 3
            CyberStage.HACKING -> 4
            else -> 0
        }

    fun startRoundForTeam(team: TeamColor) {
        crashlytics.setCustomKey("game_mode", "cyber_warfare")

        currentActiveTeam = team
        if (team == TeamColor.BLUE) {
            SoundManager.playBlueTeam()
        } else {
            SoundManager.playRedTeam()
        }
        startUplink()
    }

    private fun startUplink() {
        stage = CyberStage.UPLINK
        timeLeft = 20
        isUplinkActive = false
        inputSequence = emptyList()
        lastWarningTime = -1
    }

    fun activateUplink() {
        isUplinkActive = true
        SoundManager.playUplinkStarted()
    }

    fun abortUplink() {
        SoundManager.playScifiButton()

        SoundManager.stopUplinkSound()
        stage = CyberStage.TEAM_SELECTION
    }

    fun bankPointsAndReturn() {
        if (currentActiveTeam == TeamColor.BLUE) {
            blueTeamScore += hackPoints
        } else {
            redTeamScore += hackPoints
        }
        // ✅ Stop data transfer sound
        SoundManager.stopDataTransfer()
        SoundManager.playKeypadClear()

        stage = CyberStage.TEAM_SELECTION
    }

    fun endGame() {
        stage = CyberStage.FINISHED
        playGameOverSound()
    }

    fun tickTimer() {
        if (stage == CyberStage.TEAM_SELECTION || stage == CyberStage.FINISHED) return
        if (stage == CyberStage.HACKING) {
            hackPoints++ // Count up GB
            // Data transfer sound is already looping - no need for beeps
        } else {
            if (stage == CyberStage.UPLINK && !isUplinkActive) return
            if (timeLeft > 0) {
                timeLeft--
                if (stage != CyberStage.UPLINK && timeLeft <= 10 && timeLeft != lastWarningTime) {
                    SoundManager.playTimerWarning()
                    lastWarningTime = timeLeft
                }
                if (stage == CyberStage.UPLINK && timeLeft == 0) {
                    startArrowStage()
                }
            } else {
                SoundManager.playKeypadClear()
                stage = CyberStage.TEAM_SELECTION
            }
        }
    }

    private fun startArrowStage() {
        SoundManager.stopUplinkSound()
        stage = CyberStage.ARROWS
        timeLeft = 15
        arrowSequence = List(6) { ArrowDirection.values().random() }
        inputSequence = emptyList()
        lastWarningTime = -1
        SoundManager.playKeypadPress()
    }

    private fun startColorStage() {
        stage = CyberStage.COLORS
        timeLeft = 15
        colorSequence = List(6) { CyberColor.values().random() }
        inputSequence = emptyList()
        lastWarningTime = -1
        SoundManager.playKeypadPress()
    }

    private fun startHackingStage() {
        stage = CyberStage.HACKING
        timeLeft = 0
        hackPoints = 0
        // ✅ Start looping data transfer sound
        SoundManager.playDataTransfer()
    }

    fun inputArrow(arrow: ArrowDirection) {
        if (stage != CyberStage.ARROWS) return
        val currentInput = inputSequence + arrow
        inputSequence = currentInput
        val index = currentInput.size - 1
        if (arrow != arrowSequence[index]) {
            SoundManager.playKeypadClear()
            inputSequence = emptyList()
        } else {
            SoundManager.playKeypadPress()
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
            SoundManager.playKeypadClear()
            inputSequence = emptyList()
        } else {
            SoundManager.playKeypadPress()
            if (currentInput.size == colorSequence.size) {
                startHackingStage()
            }
        }
    }

    fun fullReset() {
        blueTeamScore = 0
        redTeamScore = 0
        currentActiveTeam = null
        stage = CyberStage.TEAM_SELECTION
    }

    private fun playGameOverSound() {
        SoundManager.playGameWon()//Game over sound

    }
}