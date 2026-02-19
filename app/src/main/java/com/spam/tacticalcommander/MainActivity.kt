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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.IntentCompat
import androidx.navigation.compose.rememberNavController
import com.spam.tacticalcommander.navigation.AppNavigation
import com.spam.tacticalcommander.ui.theme.TacticalCommanderTheme
import com.spam.tacticalcommander.utils.NfcUtils
import com.spam.tacticalcommander.viewmodel.NfcViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {

    // 1. Initialize the Shared ViewModel
    // This instance will live as long as the Activity and be passed down
    private val nfcViewModel: NfcViewModel by viewModels()

    private var nfcAdapter: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Setup NFC Adapter
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        if (nfcAdapter == null) {
            Toast.makeText(this, "NFC is not available on this device.", Toast.LENGTH_LONG).show()
        }

        setContent {
            enableEdgeToEdge()
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {

                    // 2. Pass the ViewModel to your Navigation
                    AppNavigation(nfcViewModel = nfcViewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 3. Enable Reader Mode when app is visible
        // This gives this app priority over other apps when a tag is tapped
        if (nfcAdapter != null && nfcAdapter!!.isEnabled) {
            val options = Bundle()
            // This flag helps "debounce" the read by preventing the system sound/vibration
            // if you want to handle it yourself, or just standard reading.
            val flags = NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V or
                    NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS

            nfcAdapter?.enableReaderMode(
                this,
                this, // ReaderCallback (calls onTagDiscovered below)
                flags,
                options
            )
        }
    }

    override fun onPause() {
        super.onPause()
        // 4. Disable Reader Mode to allow other apps to use NFC
        nfcAdapter?.disableReaderMode(this)
    }

    // 5. Hardware Callback
    // This runs on a background thread when a tag is found
    override fun onTagDiscovered(tag: Tag?) {
        tag?.let {
            // 1. Check if we are in WRITE MODE
            val dataToWrite = nfcViewModel.pendingWriteData

            if (dataToWrite != null) {
                // WRITE LOGIC
                val success = NfcUtils.writeNdefMessage(it, dataToWrite)
                nfcViewModel.onWriteFinished(success)
            } else {
                // READ LOGIC
                // Try to read NDEF text (e.g., "RED_FLAG").
                // If empty, fallback to ID (legacy).
                val ndefContent = NfcUtils.readNdefMessage(it)
                val finalContent = if (!ndefContent.isNullOrEmpty()) ndefContent else NfcUtils.toHexString(it.id)

                Log.d("NFC", "Detected: $finalContent")
                nfcViewModel.onTagDiscovered(finalContent)
            }
        }
    }
}