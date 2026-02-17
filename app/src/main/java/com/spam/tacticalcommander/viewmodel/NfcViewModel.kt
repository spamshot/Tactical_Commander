package com.spam.tacticalcommander.viewmodel

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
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

    private val _debugMessage = MutableStateFlow("Waiting for any Tag Scan...")
    val debugMessage = _debugMessage.asStateFlow()

    private var pendingTag: Tag? = null
    private var tagTimestamp: Long = 0L
    private val TAG_TIMEOUT_MS = 10_000L // 10 seconds - tag is "fresh" for 10 seconds

    /**
     * Called when a new NFC tag is discovered
     */
    fun onTagDiscovered(tag: Tag, ndefMessage: NdefMessage?) {
        val tagId = tag.id.toHexString()
        val hasNdef = ndefMessage != null

        // Save the tag reference and timestamp
        pendingTag = tag
        tagTimestamp = System.currentTimeMillis()

        _debugMessage.value = """
            Tag Detected! ✅
            ID: $tagId
            Has NDEF: $hasNdef
            Tech: ${tag.techList.joinToString { it.substringAfterLast('.') }}
            Status: Ready for write
        """.trimIndent()

        val text = parseNdefMessage(ndefMessage)

        when {
            text.contains("Blue Team", ignoreCase = true) -> {
                _currentOwner.value = Team.BLUE
                _statusMessage.value = "🔵 BLUE TEAM CAPTURED!"
            }
            text.contains("Red Team", ignoreCase = true) -> {
                _currentOwner.value = Team.RED
                _statusMessage.value = "🔴 RED TEAM CAPTURED!"
            }
            else -> {
                _currentOwner.value = Team.NONE
                if (text.isNotEmpty()) {
                    _statusMessage.value = "Unknown tag scanned. Content: $text"
                } else {
                    _statusMessage.value = "Empty tag detected! Press a button below within 10 seconds!"
                }
            }
        }

        // Auto-clear pending tag after timeout
        viewModelScope.launch {
            delay(TAG_TIMEOUT_MS)
            if (pendingTag?.id?.contentEquals(tag.id) == true) {
                pendingTag = null
                _debugMessage.value = "Tag timeout - tag left range or 10 seconds passed"
            }
        }
    }

    /**
     * Write team data to the pending NFC tag
     */
    fun writeTeamTag(team: Team) {
        val tag = pendingTag

        // Check if we have a tag
        if (tag == null) {
            _statusMessage.value = "❌ No tag detected! Place tag on phone first."
            _debugMessage.value = "Write failed: No pending tag. Tap a tag to your phone first."
            return
        }

        // Check if tag is still "fresh" (detected recently)
        val timeSinceDetection = System.currentTimeMillis() - tagTimestamp
        if (timeSinceDetection > TAG_TIMEOUT_MS) {
            _statusMessage.value = "❌ Tag timeout! Please tap the tag again."
            _debugMessage.value = "Write failed: Tag was detected ${timeSinceDetection/1000}s ago (timeout: ${TAG_TIMEOUT_MS/1000}s)"
            pendingTag = null
            return
        }

        viewModelScope.launch {
            val teamName = if (team == Team.BLUE) "Blue Team" else "Red Team"
            _debugMessage.value = "Attempting write: '$teamName'\nKeep tag on phone..."
            _statusMessage.value = "✍️ Writing... Keep tag steady!"

            try {
                val success = writeNdefToTag(tag, teamName)
                if (success) {
                    _statusMessage.value = "✅ Success! Created ${team.name} Flag."
                    _debugMessage.value = """
                        Write successful! ✅
                        Tag ID: ${tag.id.toHexString()}
                        Team: $teamName
                        Time: ${timeSinceDetection}ms after detection
                    """.trimIndent()
                    // Update the current owner immediately after successful write
                    _currentOwner.value = team

                    // Clear the pending tag after successful write
                    pendingTag = null
                } else {
                    _statusMessage.value = "❌ Write failed. Tag may not be writable."
                    _debugMessage.value = "Write failed: Tag not NDEF compatible or is read-only"
                }
            } catch (e: IOException) {
                _statusMessage.value = "❌ Connection lost! Tag moved away. Try again."
                _debugMessage.value = """
                    Write failed: IOException
                    ${e.message}
                    The tag likely moved away from the NFC antenna.
                """.trimIndent()
                // Don't clear pendingTag - user can try again if they put it back quickly
            } catch (e: Exception) {
                _statusMessage.value = "❌ Error: ${e.localizedMessage}"
                _debugMessage.value = """
                    Write failed: ${e.javaClass.simpleName}
                    ${e.message}
                """.trimIndent()
            }
        }
    }

    /**
     * Attempt to write NDEF data to a tag, handling both formatted and unformatted tags
     */
    private fun writeNdefToTag(tag: Tag, payload: String): Boolean {
        // Create the NDEF message
        val mimeRecord = NdefRecord.createMime(
            "application/vnd.com.spam.tacticalcommander.ctf",
            payload.toByteArray(Charset.forName("UTF-8"))
        )
        val message = NdefMessage(arrayOf(mimeRecord))

        // Try writing to already formatted tag
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.connect()

            // Check if tag is writable
            if (!ndef.isWritable) {
                ndef.close()
                _debugMessage.value += "\n❌ Tag is read-only!"
                return false
            }

            // Check if message fits
            val size = message.toByteArray().size
            if (ndef.maxSize < size) {
                ndef.close()
                _debugMessage.value += "\n❌ Message too large! (${size} > ${ndef.maxSize} bytes)"
                return false
            }

            ndef.writeNdefMessage(message)
            ndef.close()
            return true
        }

        // Try formatting unformatted tag
        val format = NdefFormatable.get(tag)
        if (format != null) {
            format.connect()
            format.format(message)
            format.close()
            _debugMessage.value += "\n✅ Tag was formatted first"
            return true
        }

        return false
    }

    /**
     * Parse NDEF message and extract text payload
     */
    private fun parseNdefMessage(message: NdefMessage?): String {
        if (message == null || message.records.isEmpty()) return ""

        return try {
            val record = message.records[0]

            // Handle different record types
            when {
                // MIME type record (what we write)
                record.tnf == NdefRecord.TNF_MIME_MEDIA -> {
                    String(record.payload, Charset.forName("UTF-8")).trim()
                }
                // Text record (RTD_TEXT)
                record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                        record.type.contentEquals(NdefRecord.RTD_TEXT) -> {
                    parseTextRecord(record)
                }
                // URI record
                record.tnf == NdefRecord.TNF_WELL_KNOWN &&
                        record.type.contentEquals(NdefRecord.RTD_URI) -> {
                    parseUriRecord(record)
                }
                else -> {
                    // Try to read as plain text
                    String(record.payload, Charset.forName("UTF-8")).trim()
                }
            }
        } catch (e: Exception) {
            _debugMessage.value += "\n⚠️ Parse error: ${e.message}"
            ""
        }
    }

    /**
     * Parse RTD_TEXT record (handles language code prefix)
     */
    private fun parseTextRecord(record: NdefRecord): String {
        val payload = record.payload
        if (payload.isEmpty()) return ""

        // First byte contains status (encoding + language code length)
        val languageCodeLength = payload[0].toInt() and 0x3F

        // Skip status byte and language code
        return String(
            payload,
            1 + languageCodeLength,
            payload.size - 1 - languageCodeLength,
            Charset.forName("UTF-8")
        ).trim()
    }

    /**
     * Parse RTD_URI record
     */
    private fun parseUriRecord(record: NdefRecord): String {
        return try {
            val uriPrefixes = arrayOf(
                "", "http://www.", "https://www.", "http://", "https://",
                "tel:", "mailto:", "ftp://anonymous:anonymous@", "ftp://ftp.",
                "ftps://", "sftp://", "smb://", "nfs://", "ftp://", "dav://",
                "news:", "telnet://", "imap:", "rtsp://", "urn:", "pop:",
                "sip:", "sips:", "tftp:", "btspp://", "btl2cap://", "btgoep://",
                "tcpobex://", "irdaobex://", "file://", "urn:epc:id:",
                "urn:epc:tag:", "urn:epc:pat:", "urn:epc:raw:", "urn:epc:",
                "urn:nfc:"
            )

            val payload = record.payload
            if (payload.isEmpty()) return ""

            val prefixIndex = payload[0].toInt() and 0xFF
            val prefix = if (prefixIndex < uriPrefixes.size) uriPrefixes[prefixIndex] else ""
            val uri = String(payload, 1, payload.size - 1, Charset.forName("UTF-8"))

            prefix + uri
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Clear the pending tag manually
     */
    fun clearPendingTag() {
        pendingTag = null
        tagTimestamp = 0L
        _debugMessage.value = "Pending tag cleared manually"
    }

    /**
     * Reset the game state
     */
    fun resetGame() {
        _currentOwner.value = Team.NONE
        _statusMessage.value = "Game reset! Tap a tag to capture the point!"
        _debugMessage.value = "Game state reset"
        pendingTag = null
        tagTimestamp = 0L
    }
}
