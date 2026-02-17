package com.spam.tacticalcommander

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Bundle
import android.util.Log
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
        private val _activityDebugMessage = MutableStateFlow("Activity Waiting for Intent...")
        val activityDebugMessage = _activityDebugMessage.asStateFlow()
    }

    // Foreground dispatch setup
    private lateinit var pendingIntent: PendingIntent
    private lateinit var intentFiltersArray: Array<IntentFilter>
    private lateinit var techListsArray: Array<Array<String>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        // Setup for a robust foreground dispatch
        val intent = Intent(this, javaClass).apply { addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP) }
        pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        )
        val ndef = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED).apply { try { addDataType("*/*") } catch (e: Exception) {} }
        intentFiltersArray = arrayOf(ndef, IntentFilter(NfcAdapter.ACTION_TECH_DISCOVERED), IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED))
        techListsArray = arrayOf(arrayOf(Ndef::class.java.name))

        setContent {
            TacticalCommanderTheme {
                AppNavigation()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableForegroundDispatch(this, pendingIntent, intentFiltersArray, techListsArray)
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        _activityDebugMessage.value = "onNewIntent Fired! Action: ${intent.action}"

        val action = intent.action
        if (action == NfcAdapter.ACTION_NDEF_DISCOVERED ||
            action == NfcAdapter.ACTION_TECH_DISCOVERED ||
            action == NfcAdapter.ACTION_TAG_DISCOVERED) {

            // <<< THE FIX IS HERE, using IntentCompat as you suggested.
            // This safely handles the OS version check internally.
            val tagFromIntent = IntentCompat.getParcelableExtra(intent, NfcAdapter.EXTRA_TAG, Tag::class.java)

            // For the array of messages, the if/else for Android 13 (Tiramisu) is still the standard, modern approach.
            val rawMsgs: Array<NdefMessage>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)?.map { it as NdefMessage }?.toTypedArray()
            }
            val ndefMsg = rawMsgs?.firstOrNull()

            if (tagFromIntent != null) {
                _activityDebugMessage.value = "Tag object extracted successfully! Forwarding to ViewModel."
                nfcViewModel.onTagDiscovered(tagFromIntent, ndefMsg)
            } else {
                _activityDebugMessage.value = "ERROR: Tag object was NULL after using IntentCompat."
            }
        }
    }
}