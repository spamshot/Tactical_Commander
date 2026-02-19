package com.spam.tacticalcommander.utils

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.nio.charset.Charset

object NfcUtils {
    private val HEX_CHARS = "0123456789ABCDEF".toCharArray()

    fun toHexString(bytes: ByteArray): String {
        val result = StringBuilder()
        for (i in bytes.indices) {
            val octet = bytes[i].toInt()
            val firstIndex = (octet and 0xF0).ushr(4)
            val secondIndex = octet and 0x0F
            result.append(HEX_CHARS[firstIndex])
            result.append(HEX_CHARS[secondIndex])
            if (i < bytes.size - 1) {
                result.append(":")
            }
        }
        return result.toString()
    }

    // --- NEW: Write Text to Tag ---
    fun writeNdefMessage(tag: Tag, messageText: String): Boolean {
        try {
            val record = NdefRecord.createTextRecord("en", messageText)
            val message = NdefMessage(arrayOf(record))

            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                if (!ndef.isWritable) return false
                ndef.writeNdefMessage(message)
                ndef.close()
                return true
            } else {
                val formatable = NdefFormatable.get(tag)
                if (formatable != null) {
                    formatable.connect()
                    formatable.format(message)
                    formatable.close()
                    return true
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    // --- NEW: Read Text from Tag ---
    fun readNdefMessage(tag: Tag): String? {
        try {
            val ndef = Ndef.get(tag) ?: return null
            ndef.connect()
            val message = ndef.ndefMessage
            ndef.close()

            message?.records?.firstOrNull()?.let { record ->
                val payload = record.payload
                // Get encoding
                val textEncoding = if ((payload[0].toInt() and 128) == 0) "UTF-8" else "UTF-16"
                val languageCodeLength = payload[0].toInt() and 63

                return String(
                    payload,
                    languageCodeLength + 1,
                    payload.size - languageCodeLength - 1,
                    Charset.forName(textEncoding)
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}