package com.spam.tacticalcommander.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import com.spam.tacticalcommander.R

/**
 * Centralized sound manager for all game modes.
 * Handles loading, playing, and managing all game sounds.
 *
 * Usage:
 * 1. Initialize in MainActivity.onCreate(): SoundManager.init(context)
 * 2. Play sounds: SoundManager.playKeypadPress()
 * 3. Release in onDestroy(): SoundManager.release()
 */
object SoundManager {

    private const val TAG = "SoundManager"

    private var soundPool: SoundPool? = null
    private var isInitialized = false
    private var isMuted = false

    // ✅ MediaPlayer for long sounds
    private var uplinkMediaPlayer: MediaPlayer? = null
    private var dataTransferMediaPlayer: MediaPlayer? = null  // ✅ Added for hacking stage
    private var appContext: Context? = null  // Need to store context for MediaPlayer

    // Sound IDs (loaded into memory)
    private var keypadPressSound: Int = 0
    private var keypadClearSound: Int = 0
    private var keypadBackSpace: Int = 0
    private var codePeaking: Int = 0

    private var timerTickSound: Int = 0
    private var timerWarningSound: Int = 0
    private var gameWonSound: Int = 0
    private var gameLostSound: Int = 0
    private var nfcTagSound: Int = 0
    private var doubleXpSound: Int = 0
    private var blueTeamSound: Int = 0
    private var redTeamSound: Int = 0
    private var flagCapturedSound: Int = 0
    private var redhillCapturedSound: Int = 0
    private var bluehillCapturedSound: Int = 0

    private var armingSound: Int = 0
    private var ScifiSound: Int = 0
    // Note: uplinkStartedSound is now played via MediaPlayer, not SoundPool


    // Track looping sound stream IDs
    private var armingSoundStreamId: Int = 0

    // Volume settings (0.0 to 1.0)
    private const val DEFAULT_VOLUME = 0.7f
    private const val TIMER_WARNING_VOLUME = 0.9f

    /**
     * Initialize the sound system.
     * Call this in MainActivity.onCreate()
     */
    fun init(context: Context) {
        if (isInitialized) {
            Log.w(TAG, "SoundManager already initialized")
            return
        }

        try {
            // Store application context for MediaPlayer
            appContext = context.applicationContext

            // Create SoundPool with AudioAttributes
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            soundPool = SoundPool.Builder()
                .setMaxStreams(5)  // Max simultaneous sounds
                .setAudioAttributes(audioAttributes)
                .build()

            // Load sounds from res/raw/
            loadSounds(context)

            isInitialized = true
            Log.d(TAG, "SoundManager initialized successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize SoundManager: ${e.message}", e)
        }
    }

    /**
     * Load all sound files into memory
     *
     * IMPORTANT: Make sure these files exist in res/raw/:
     */
    private fun loadSounds(context: Context) {
        soundPool?.let { pool ->
            try {
                // Keypad sounds
                keypadPressSound = loadSound(context, pool, R.raw.keypressedit)
                keypadClearSound = loadSound(context, pool, R.raw.clearandwrong)
                keypadBackSpace = loadSound(context, pool, R.raw.backspace)


                // button sounds
                codePeaking = loadSound(context, pool, R.raw.sirenburst)

                // team select sounds
                //voice
                redTeamSound = loadSound(context, pool, R.raw.redteam)
                blueTeamSound = loadSound(context, pool, R.raw.blueteam)
                //button sound
                ScifiSound = loadSound(context, pool, R.raw.scifibutton)



                // Timer sounds
                timerTickSound = loadSound(context, pool, R.raw.timerticktwo)
                timerWarningSound = loadSound(context, pool, R.raw.timerticktwo)

                // Game result sounds
                gameWonSound = loadSound(context, pool, R.raw.gamewon)
                gameLostSound = loadSound(context, pool, R.raw.bombexplosion)

                // NFC/CTF sounds
                nfcTagSound = loadSound(context, pool, R.raw.wirecutsound)

                //Flag sounds
                flagCapturedSound = loadSound(context, pool, R.raw.flagcap)
                redhillCapturedSound = loadSound(context, pool, R.raw.redteamhill)
                bluehillCapturedSound = loadSound(context, pool, R.raw.blueteamhill)

                // Double XP sound
                doubleXpSound = loadSound(context, pool, R.raw.doublexp)


                // Uplink sound - now loaded via MediaPlayer in playUplinkStarted()
                // No need to load into SoundPool



                // Arming sound
                armingSound = loadSound(context, pool, R.raw.arming)

                Log.d(TAG, "All sounds loaded successfully")

            } catch (e: Exception) {
                Log.e(TAG, "Error loading sounds: ${e.message}", e)
            }
        }
    }

    /**
     * Helper to load a single sound with error handling
     */
    private fun loadSound(context: Context, pool: SoundPool, resourceId: Int): Int {
        return try {
            pool.load(context, resourceId, 1)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load sound resource $resourceId: ${e.message}")
            0  // Return 0 if loading fails
        }
    }

    // ==================== PLAY SOUND FUNCTIONS ====================

    /**
     * Play keypad number button press sound (0-9)
     */
    fun playKeypadPress() {
        playSound(keypadPressSound, DEFAULT_VOLUME)
    }

    /**
     * Play keypad clear/delete button sound
     */
    fun playKeypadClear() {
        playSound(keypadClearSound, DEFAULT_VOLUME)
    }

    /**
     * Play timer tick sound (every second)
     */
    fun playTimerTick() {
        playSound(timerTickSound, DEFAULT_VOLUME * 0.1f)  // Quieter for ticking
    }

    /**
     * Play timer warning sound (when < 10 seconds remaining)
     */
    fun playTimerWarning() {
        playSound(timerWarningSound, TIMER_WARNING_VOLUME)
    }


    fun playKeypadBackSpace() {
        playSound(keypadBackSpace, DEFAULT_VOLUME)
    }

    fun playCodePeaking() {
        playSound(codePeaking, DEFAULT_VOLUME)
    }
    //Button sound for team pick
    fun playScifiButton() {
        playSound(ScifiSound, DEFAULT_VOLUME)
    }
    //voice for teams
    fun playRedTeam() {
        playSound(redTeamSound, DEFAULT_VOLUME)
    }
    fun playBlueTeam() {
        playSound(blueTeamSound, DEFAULT_VOLUME)
    }

    /**
     * Start playing uplink sound (loops continuously) using MediaPlayer
     * MediaPlayer is used because the sound is longer than 5 seconds
     */
    fun playUplinkStarted() {
        if (!isInitialized || isMuted) {
            Log.w(TAG, "Cannot start uplink sound")
            return
        }

        val context = appContext ?: run {
            Log.e(TAG, "Context not available for MediaPlayer")
            return
        }

        // Stop any existing uplink sound first
        stopUplinkSound()

        try {
            uplinkMediaPlayer = MediaPlayer.create(context, R.raw.scifiuplink)
            uplinkMediaPlayer?.apply {
                isLooping = true  // Loop the sound
                setVolume(DEFAULT_VOLUME * 0.8f, DEFAULT_VOLUME * 0.8f)
                start()
                Log.d(TAG, "Uplink sound started (MediaPlayer, looping)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting uplink sound: ${e.message}", e)
        }
    }

    /**
     * Stop the looping uplink sound
     */
    fun stopUplinkSound() {
        uplinkMediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
                uplinkMediaPlayer = null
                Log.d(TAG, "Uplink sound stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping uplink sound: ${e.message}", e)
            }
        }
    }

    /**
     * Start playing data transfer sound (loops continuously) using MediaPlayer
     * Used during HACKING stage
     */
    fun playDataTransfer() {
        if (!isInitialized || isMuted) {
            Log.w(TAG, "Cannot start data transfer sound")
            return
        }

        val context = appContext ?: run {
            Log.e(TAG, "Context not available for MediaPlayer")
            return
        }

        // Stop any existing data transfer sound first
        stopDataTransfer()

        try {
            dataTransferMediaPlayer = MediaPlayer.create(context, R.raw.datatransfer)
            dataTransferMediaPlayer?.apply {
                isLooping = true  // Loop the sound
                setVolume(DEFAULT_VOLUME * 0.6f, DEFAULT_VOLUME * 0.6f)  // Slightly quieter
                start()
                Log.d(TAG, "Data transfer sound started (MediaPlayer, looping)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting data transfer sound: ${e.message}", e)
        }
    }

    /**
     * Stop the looping data transfer sound
     */
    fun stopDataTransfer() {
        dataTransferMediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
                dataTransferMediaPlayer = null
                Log.d(TAG, "Data transfer sound stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping data transfer sound: ${e.message}", e)
            }
        }
    }




    /**
     * Play game won/success sound
     */
    fun playGameWon() {
        playSound(gameWonSound, DEFAULT_VOLUME)
    }

    /**
     * Play game lost/failed sound
     */
    fun playGameLost() {
        playSound(gameLostSound, DEFAULT_VOLUME)
    }

    /**
     * Play NFC tag detected sound
     */
    fun playNfcTag() {
        playSound(nfcTagSound, DEFAULT_VOLUME)
    }

    /**
     * Play flag captured sound (CTF mode)
     */
    fun playFlagCaptured() {
        playSound(flagCapturedSound, DEFAULT_VOLUME)
    }
    fun playRedhillCaptured() {
        playSound(redhillCapturedSound, TIMER_WARNING_VOLUME)
    }
    fun playBluehillCaptured() {
        playSound(bluehillCapturedSound, TIMER_WARNING_VOLUME)
    }
    fun playDoubleXp() {
        playSound(doubleXpSound, DEFAULT_VOLUME)
    }




    /**
     * Start playing arming sound (loops continuously)
     * Call this when arming phase begins
     */
    fun startArmingSound() {
        if (!isInitialized || isMuted || armingSound == 0) {
            Log.w(TAG, "Cannot start arming sound")
            return
        }

        // Stop any existing arming sound first
        stopArmingSound()

        try {
            // Play with loop = -1 (infinite loop)
            armingSoundStreamId = soundPool?.play(
                armingSound,
                DEFAULT_VOLUME * 0.8f,  // Slightly quieter since it loops
                DEFAULT_VOLUME * 0.8f,
                1,           // Priority
                -1,          // Loop infinitely
                1.0f         // Playback rate
            ) ?: 0

            Log.d(TAG, "Arming sound started (looping)")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting arming sound: ${e.message}")
        }
    }

    /**
     * Stop the looping arming sound
     * Call this when arming completes or is cancelled
     */
    fun stopArmingSound() {
        if (armingSoundStreamId != 0) {
            try {
                soundPool?.stop(armingSoundStreamId)
                armingSoundStreamId = 0
                Log.d(TAG, "Arming sound stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping arming sound: ${e.message}")
            }
        }
    }

    // ==================== INTERNAL FUNCTIONS ====================

    /**
     * Internal function to actually play a sound
     */
    private fun playSound(soundId: Int, volume: Float = DEFAULT_VOLUME) {
        if (!isInitialized) {
            Log.w(TAG, "SoundManager not initialized. Call init() first.")
            return
        }

        if (isMuted) {
            Log.d(TAG, "Sounds are muted, skipping playback")
            return
        }

        if (soundId == 0) {
            Log.w(TAG, "Invalid sound ID (0), sound file not loaded")
            return
        }

        try {
            soundPool?.play(
                soundId,
                volume,      // Left volume
                volume,      // Right volume
                1,           // Priority
                0,           // Loop (0 = no loop, -1 = loop forever)
                1.0f         // Playback rate (1.0 = normal speed)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error playing sound: ${e.message}")
        }
    }

    // ==================== SETTINGS ====================

    /**
     * Mute all sounds
     */
    fun mute() {
        isMuted = true
        stopUplinkSound()  // Stop MediaPlayer sounds when muting
        stopDataTransfer()  // ✅ Stop data transfer too
        Log.d(TAG, "Sounds muted")
    }

    /**
     * Unmute all sounds
     */
    fun unmute() {
        isMuted = false
        Log.d(TAG, "Sounds unmuted")
    }

    /**
     * Toggle mute on/off
     * Returns: true if now muted, false if now unmuted
     */
    fun toggleMute(): Boolean {
        isMuted = !isMuted
        if (isMuted) {
            stopUplinkSound()  // Stop MediaPlayer sounds when muting
            stopDataTransfer()  // ✅ Stop data transfer too
        }
        Log.d(TAG, "Sounds ${if (isMuted) "muted" else "unmuted"}")
        return isMuted
    }

    /**
     * Check if currently muted
     */
    fun isMuted(): Boolean = isMuted

    // ==================== LIFECYCLE ====================

    /**
     * Release all sound resources.
     * Call this in MainActivity.onDestroy()
     */
    fun release() {
        try {
            stopArmingSound()  // Stop any looping sounds first
            stopUplinkSound()  // Stop MediaPlayer
            stopDataTransfer()  // ✅ Stop data transfer
            soundPool?.release()
            soundPool = null
            appContext = null
            isInitialized = false
            Log.d(TAG, "SoundManager released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing SoundManager: ${e.message}", e)
        }
    }

    /**
     * Pause all currently playing sounds
     * Call in onPause() if needed
     */
    fun pauseAll() {
        soundPool?.autoPause()
        uplinkMediaPlayer?.pause()  // Pause MediaPlayer too
        dataTransferMediaPlayer?.pause()  // ✅ Pause data transfer too
    }

    /**
     * Resume paused sounds
     * Call in onResume() if needed
     */
    fun resumeAll() {
        soundPool?.autoResume()
        uplinkMediaPlayer?.let {
            if (!it.isPlaying && !isMuted) {
                it.start()
            }
        }
        dataTransferMediaPlayer?.let {
            if (!it.isPlaying && !isMuted) {
                it.start()
            }
        }
    }
}