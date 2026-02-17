package com.spam.tacticalcommander.utils

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import java.nio.charset.Charset

object NfcUtils {

    // Parse the tag data to a simple String
    fun parseText(message: NdefMessage?): String {
        if (message == null) return ""
        val record = message.records.firstOrNull() ?: return ""

        // Simple payload parsing for standard Text or MIME records
        val payload = record.payload
        // (Simplified parsing logic for robustness)
        return try {
            String(payload, Charset.forName("UTF-8"))
        } catch (e: Exception) {
            ""
        }
    }

    // Create a message to write to a tag (Setup Phase)
    fun createMessage(text: String): NdefMessage {
        val record = NdefRecord.createMime(
            "application/com.example.bombgame", // Custom MIME for your game
            text.toByteArray(Charset.forName("UTF-8"))
        )
        return NdefMessage(arrayOf(record))
    }
}