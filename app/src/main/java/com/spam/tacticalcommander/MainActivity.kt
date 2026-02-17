package com.spam.tacticalcommander

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.IntentCompat
import androidx.navigation.compose.rememberNavController
import com.spam.tacticalcommander.navigation.AppNavigation
import com.spam.tacticalcommander.ui.theme.TacticalCommanderTheme
import com.spam.tacticalcommander.viewmodel.NfcViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {

    private val nfcViewModel: NfcViewModel by viewModels()
    private var nfcAdapter: NfcAdapter? = null

    // Debugging state flow for on-screen feedback
    companion object {
        private val _activityDebugMessage = MutableStateFlow("Activity: Waiting for NFC intent...")
        val activityDebugMessage = _activityDebugMessage.asStateFlow()
    }

    // Foreground dispatch components
    private lateinit var pendingIntent: PendingIntent
    private lateinit var intentFiltersArray: Array<IntentFilter>
    private lateinit var techListsArray: Array<Array<String>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize NFC adapter
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        // Check if NFC is available
        if (nfcAdapter == null) {
            Toast.makeText(this, "⚠️ NFC is not available on this device", Toast.LENGTH_LONG).show()
            _activityDebugMessage.value = "ERROR: No NFC hardware detected"
        } else if (nfcAdapter?.isEnabled == false) {
            Toast.makeText(
                this,
                "⚠️ NFC is disabled. Please enable it in Settings",
                Toast.LENGTH_LONG
            ).show()
            _activityDebugMessage.value = "WARNING: NFC is disabled"
        } else {
            _activityDebugMessage.value = "NFC is ready and enabled"
        }

        // Setup foreground dispatch system
        setupForegroundDispatch()

        setContent {
            TacticalCommanderTheme {
                // Your navigation composable
                AppNavigation()
            }
        }
    }

    /**
     * Configure foreground dispatch to intercept NFC intents
     */
    private fun setupForegroundDispatch() {
        // Create pending intent that will be used when NFC tag is discovered
        val intent = Intent(this, javaClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
        )

        // Create intent filters for different NFC discovery types
        val ndefFilter = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED).apply {
            try {
                addDataType("*/*")
            } catch (e: IntentFilter.MalformedMimeTypeException) {
                _activityDebugMessage.value = "MIME type setup failed: ${e.message}"
            }
        }

        val techFilter = IntentFilter(NfcAdapter.ACTION_TECH_DISCOVERED)
        val tagFilter = IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED)

        intentFiltersArray = arrayOf(ndefFilter, techFilter, tagFilter)

        // Define the technologies we want to handle
        techListsArray = arrayOf(
            arrayOf(Ndef::class.java.name),
            arrayOf(NdefFormatable::class.java.name)
        )
    }

    override fun onResume() {
        super.onResume()

        // Enable foreground dispatch when app is in foreground
        nfcAdapter?.enableForegroundDispatch(
            this,
            pendingIntent,
            intentFiltersArray,
            techListsArray
        )

        _activityDebugMessage.value = "Foreground dispatch enabled - ready for tags"
    }

    override fun onPause() {
        super.onPause()

        // Disable foreground dispatch when app goes to background
        nfcAdapter?.disableForegroundDispatch(this)

        _activityDebugMessage.value = "Foreground dispatch disabled"
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        val action = intent.action
        _activityDebugMessage.value = "Intent received!\nAction: $action"

        // Check if this is an NFC intent
        if (action == NfcAdapter.ACTION_NDEF_DISCOVERED ||
            action == NfcAdapter.ACTION_TECH_DISCOVERED ||
            action == NfcAdapter.ACTION_TAG_DISCOVERED
        ) {

            handleNfcIntent(intent)
        } else {
            _activityDebugMessage.value = "Non-NFC intent: $action"
        }
    }

    /**
     * Process NFC intent and extract Tag and NDEF data
     */
    private fun handleNfcIntent(intent: Intent) {
        // Extract Tag object using IntentCompat for safe API handling
        val tag = IntentCompat.getParcelableExtra(
            intent,
            NfcAdapter.EXTRA_TAG,
            Tag::class.java
        )

        if (tag == null) {
            _activityDebugMessage.value = "ERROR: Tag object is NULL"
            Toast.makeText(this, "Failed to read NFC tag", Toast.LENGTH_SHORT).show()
            return
        }

        // Extract NDEF messages (if any)
        val ndefMessages: Array<NdefMessage>? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayExtra(
                    NfcAdapter.EXTRA_NDEF_MESSAGES,
                    NdefMessage::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                    ?.map { it as NdefMessage }
                    ?.toTypedArray()
            }

        val firstMessage = ndefMessages?.firstOrNull()

        // Debug info
        val tagId = tag.id.joinToString("") { "%02x".format(it) }
        val hasNdef = firstMessage != null
        val techList = tag.techList.joinToString(", ") { it.substringAfterLast('.') }

        _activityDebugMessage.value = """
            Tag detected!
            ID: $tagId
            Has NDEF: $hasNdef
            Tech: $techList
        """.trimIndent()

        // Forward to ViewModel for processing
        nfcViewModel.onTagDiscovered(tag, firstMessage)

        // Provide haptic feedback
        Toast.makeText(this, "NFC Tag Scanned", Toast.LENGTH_SHORT).show()
    }

    /**
     * Optional: Handle deep links or sharing intents
     */
    private fun handleOtherIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                // Handle deep links if needed
            }

            Intent.ACTION_SEND -> {
                // Handle shared content if needed
            }
        }
    }
}