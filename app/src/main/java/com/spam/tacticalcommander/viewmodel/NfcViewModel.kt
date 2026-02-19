package com.spam.tacticalcommander.viewmodel

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.charset.Charset


class NfcViewModel : ViewModel() {

    // --- READ STATE ---
    private val _nfcTagState = MutableStateFlow<String?>(null)
    val nfcTagState = _nfcTagState.asStateFlow()

    // --- WRITE STATE ---
    // If this is not null, the MainActivity will attempt to write this string to the next tag
    var pendingWriteData by mutableStateOf<String?>(null)

    // Feedback for the UI (Success/Fail)
    private val _writeStatus = MutableSharedFlow<String>()
    val writeStatus = _writeStatus.asSharedFlow()

    fun onTagDiscovered(tagContent: String) {
        viewModelScope.launch {
            _nfcTagState.emit(tagContent)
            // Auto-clear for re-scans
            kotlinx.coroutines.delay(100)
            _nfcTagState.emit(null)
        }
    }

    fun onWriteFinished(success: Boolean) {
        viewModelScope.launch {
            if (success) {
                _writeStatus.emit("SUCCESS: Tag Written")
            } else {
                _writeStatus.emit("ERROR: Write Failed")
            }
            // Clear pending write so we don't overwrite the next tag accidentally
            pendingWriteData = null
        }
    }

    // Call this from UI to start "Write Mode"
    fun enableWriteMode(text: String) {
        pendingWriteData = text
    }

    fun cancelWriteMode() {
        pendingWriteData = null
    }
}
