package com.spam.tacticalcommander.viewmodel

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.charset.Charset

// Helper function to make the Tag ID readable
fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }

class NfcViewModel : ViewModel() {

    enum class Team { NONE, BLUE, RED }

    private val _currentOwner = MutableStateFlow(Team.NONE)
    val currentOwner = _currentOwner.asStateFlow()

    private val _statusMessage = MutableStateFlow("Tap a tag to capture the point!")
    val statusMessage = _statusMessage.asStateFlow()

    // --- NEW DEBUGGING STATE ---
    // This will show live info on the UI.
    private val _debugMessage = MutableStateFlow("Waiting for any Tag Scan...")
    val debugMessage = _debugMessage.asStateFlow()
    // --- END DEBUGGING STATE ---

    private var pendingTag: Tag? = null

    fun onTagDiscovered(tag: Tag, ndefMessage: NdefMessage?) {
        // --- UPDATE DEBUG INFO IMMEDIATELY ---
        // This is the FIRST thing we do, so you can see the event happen.
        val tagId = tag.id.toHexString()
        val hasNdef = ndefMessage != null
        _debugMessage.value = "Tag Seen!\nID: $tagId\nHas NDEF Data: $hasNdef"
        // --- END DEBUG UPDATE ---

        pendingTag = tag // Save reference for the write buttons

        val text = parseText(ndefMessage)
        when {
            text.contains("Blue Team", ignoreCase = true) -> {
                _currentOwner.value = Team.BLUE
                _statusMessage.value = "BLUE TEAM CAPTURED!"
            }
            text.contains("Red Team", ignoreCase = true) -> {
                _currentOwner.value = Team.RED
                _statusMessage.value = "RED TEAM STOLE THE POINT!"
            }
            else -> {
                _currentOwner.value = Team.NONE
                _statusMessage.value = "Tag scanned! HOLD IT STILL and press a button below to program it."
            }
        }
    }

    fun writeTeamTag(team: Team) {
        val tag = pendingTag
        if (tag == null) {
            _statusMessage.value = "No tag in range. Tap the phone with a tag first."
            // Also update debug message for clarity
            _debugMessage.value = "Write button pressed, but pendingTag was null."
            return
        }

        viewModelScope.launch {
            _debugMessage.value = "Attempting to write '${team.name}'..."
            try {
                // ... (rest of the write logic is the same)
                val ndef = Ndef.get(tag)
                if (ndef == null) {
                    _statusMessage.value = "Error: Tag is not NDEF-compatible."
                    _debugMessage.value = "Write failed: Ndef.get(tag) returned null."
                    return@launch
                }
                ndef.connect()
                val payload = if (team == Team.BLUE) "Blue Team" else "Red Team"
                val mimeRecord = NdefRecord.createMime("application/com.example.bombgame.ctf", payload.toByteArray(Charset.forName("UTF-8")))
                ndef.writeNdefMessage(NdefMessage(arrayOf(mimeRecord)))
                ndef.close()
                _statusMessage.value = "Success! Created ${team.name} Flag."
                _debugMessage.value = "Write successful for Tag ID: ${tag.id.toHexString()}"
            } catch (e: IOException) {
                _statusMessage.value = "Write Failed. You moved the tag. Hold it still and try again."
                _debugMessage.value = "Write failed with IOException: ${e.message}"
            } catch (e: Exception) {
                _statusMessage.value = "Write Failed: ${e.message}"
                _debugMessage.value = "Write failed with Exception: ${e.message}"
            }
        }
    }

    private fun parseText(message: NdefMessage?): String {
        // ... (this function remains the same)
        if (message == null || message.records.isEmpty()) return ""
        return try {
            String(message.records[0].payload, Charset.forName("UTF-8")).trim()
        } catch (e: Exception) { "" }
    }
}