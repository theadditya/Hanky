package com.theadditya.hanky.service

import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileInputStream

/**
 * Single-source controller for notification & alarm sound + vibration playback.
 * Runs all MediaPlayer / Ringtone operations on Dispatchers.Main.immediate (guaranteed Looper),
 * strictly separates NOTIFICATION tones from ALARM tones, and falls back reliably when URIs or streams are restricted.
 */
object AlarmSoundController {

    private const val TAG = "AlarmSoundController"

    enum class ToneKind {
        NOTIFICATION,
        ALARM
    }

    enum class PlaybackMode {
        IDLE,
        TESTING_NOTIFICATION,
        TESTING_ALARM,
        ACTIVE_NOTIFICATION,
        ACTIVE_ALARM
    }

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackMode = MutableStateFlow(PlaybackMode.IDLE)
    val playbackMode: StateFlow<PlaybackMode> = _playbackMode.asStateFlow()

    private var activeMediaPlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    private var stopJob: Job? = null
    private var volumeRampJob: Job? = null
    private var activeFocusRequest: AudioFocusRequest? = null
    private var activeVibrator: Vibrator? = null
    private var activeCompletionSignal: CompletableDeferred<Unit>? = null
    private var playbackGeneration: Long = 0L

    fun isNotificationAudioMuted(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return am.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            am.getStreamVolume(AudioManager.STREAM_NOTIFICATION) == 0
    }

    fun isMediaAudioMuted(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    }

    fun resolveDefaultUri(context: Context, kind: ToneKind): Uri? {
        return when (kind) {
            ToneKind.NOTIFICATION -> {
                RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
            ToneKind.ALARM -> {
                RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
        }
    }

    fun resolveToneUri(context: Context, kind: ToneKind, customUriStr: String?): Uri? {
        if (!customUriStr.isNullOrBlank()) {
            val parsed = runCatching { Uri.parse(customUriStr) }.getOrNull()
            if (parsed != null) {
                if (parsed.scheme == ContentResolver.SCHEME_FILE) {
                    val path = parsed.path
                    if (path != null && File(path).exists()) return parsed
                } else {
                    return parsed
                }
            }
        }
        return resolveDefaultUri(context, kind)
    }

    fun playTimed(
        context: Context,
        kind: ToneKind,
        mode: PlaybackMode,
        customUriStr: String?,
        durationMs: Long,
        vibrationPattern: LongArray? = null,
        repeatVibration: Boolean = false,
        gradualVolumeDurationMs: Long = 0L,
        onTimeout: (() -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val signal = CompletableDeferred<Unit>()
        activeCompletionSignal?.complete(Unit)
        activeCompletionSignal = signal
        _playbackMode.value = mode

        mainScope.launch {
            startOnMain(
                appContext = appContext,
                kind = kind,
                mode = mode,
                customUriStr = customUriStr,
                durationMs = durationMs,
                vibrationPattern = vibrationPattern,
                repeatVibration = repeatVibration,
                gradualVolumeDurationMs = gradualVolumeDurationMs,
                signal = signal,
                onTimeout = onTimeout
            )
        }
    }

    private fun startOnMain(
        appContext: Context,
        kind: ToneKind,
        mode: PlaybackMode,
        customUriStr: String?,
        durationMs: Long,
        vibrationPattern: LongArray?,
        repeatVibration: Boolean,
        gradualVolumeDurationMs: Long,
        signal: CompletableDeferred<Unit>,
        onTimeout: (() -> Unit)?
    ) {
        val generation = ++playbackGeneration
        releasePlayersOnly(appContext)

        // If user is explicitly testing a notification in Settings while device is Vibrate/Silent,
        // play the preview via USAGE_MEDIA so they can actually hear the tone they're selecting.
        val useMediaPreview = kind == ToneKind.NOTIFICATION &&
            mode == PlaybackMode.TESTING_NOTIFICATION &&
            isNotificationAudioMuted(appContext) &&
            !isMediaAudioMuted(appContext)

        val usage = when {
            kind == ToneKind.ALARM -> AudioAttributes.USAGE_ALARM
            useMediaPreview -> AudioAttributes.USAGE_MEDIA
            else -> AudioAttributes.USAGE_NOTIFICATION
        }

        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        requestAudioFocus(appContext, kind, attrs)

        val defaultUri = resolveDefaultUri(appContext, kind)
        val targetUri = resolveToneUri(appContext, kind, customUriStr)
        val loop = (kind == ToneKind.ALARM)
        val useGradual = kind == ToneKind.ALARM && gradualVolumeDurationMs > 0L
        val initialVolume = if (useGradual) 0.15f else 1.0f

        var started = false
        var usedRingtone = false

        if (targetUri != null) {
            if (targetUri.scheme == ContentResolver.SCHEME_FILE) {
                started = startMediaPlayerFromFile(appContext, targetUri, attrs, loop, initialVolume, generation)
            } else {
                // For system/provider URIs, prefer RingtoneManager (privileged IRingtonePlayer), then MediaPlayer
                usedRingtone = startRingtone(appContext, targetUri, attrs, loop, initialVolume)
                started = usedRingtone || startMediaPlayerFromUri(appContext, targetUri, attrs, loop, initialVolume, generation)
            }
        }

        if (!started && defaultUri != null && targetUri != defaultUri) {
            usedRingtone = startRingtone(appContext, defaultUri, attrs, loop, initialVolume)
            started = usedRingtone || startMediaPlayerFromUri(appContext, defaultUri, attrs, loop, initialVolume, generation)
        }

        if (!started) {
            playEmergencyBeep(usage)
        }

        if (useGradual && started) {
            startGradualVolumeRamp(gradualVolumeDurationMs, generation)
        }

        if (vibrationPattern != null) {
            vibratePattern(appContext, vibrationPattern, kind, repeatVibration)
        }

        stopJob = mainScope.launch {
            if (usedRingtone && !loop) {
                // Poll short notification ringtones so UI resets immediately when chime ends
                val stepMs = 250L
                var elapsed = 0L
                delay(600L)
                elapsed += 600L
                while (elapsed < durationMs && generation == playbackGeneration) {
                    val playing = runCatching { activeRingtone?.isPlaying == true }.getOrDefault(false)
                    if (!playing) break
                    delay(stepMs)
                    elapsed += stepMs
                }
            } else {
                delay(durationMs)
            }
            if (generation == playbackGeneration) {
                stopOnMain(appContext)
                onTimeout?.invoke()
            }
        }
    }

    suspend fun awaitPlaybackEnd(maxWaitMs: Long) {
        val signal = activeCompletionSignal ?: return
        withTimeoutOrNull(maxWaitMs) {
            signal.await()
        }
    }

    private fun startGradualVolumeRamp(rampDurationMs: Long, generation: Long) {
        volumeRampJob?.cancel()
        volumeRampJob = mainScope.launch {
            val steps = 20
            val stepDelay = (rampDurationMs / steps).coerceAtLeast(150L)
            for (i in 1..steps) {
                if (generation != playbackGeneration) return@launch
                delay(stepDelay)
                if (generation != playbackGeneration) return@launch
                val vol = (0.15f + (0.85f * (i.toFloat() / steps))).coerceIn(0.15f, 1.0f)
                runCatching { activeMediaPlayer?.setVolume(vol, vol) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching { activeRingtone?.volume = vol }
                }
            }
        }
    }

    private fun startMediaPlayerFromFile(
        context: Context,
        uri: Uri,
        attrs: AudioAttributes,
        loop: Boolean,
        initialVolume: Float,
        generation: Long
    ): Boolean {
        return try {
            val path = uri.path ?: return false
            val file = File(path)
            if (!file.exists()) return false
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                FileInputStream(file).use { fis ->
                    setDataSource(fis.fd)
                }
                isLooping = loop
                setVolume(initialVolume, initialVolume)
                setOnCompletionListener {
                    if (generation == playbackGeneration) stopOnMain(context)
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer file error: what=$what extra=$extra")
                    if (generation == playbackGeneration) stopOnMain(context)
                    true
                }
                prepare()
                start()
            }
            activeMediaPlayer = mp
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed file MediaPlayer for $uri", e)
            false
        }
    }

    private fun startMediaPlayerFromUri(
        context: Context,
        uri: Uri,
        attrs: AudioAttributes,
        loop: Boolean,
        initialVolume: Float,
        generation: Long
    ): Boolean {
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(context, uri)
                isLooping = loop
                setVolume(initialVolume, initialVolume)
                setOnCompletionListener {
                    if (generation == playbackGeneration) stopOnMain(context)
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer uri error: what=$what extra=$extra")
                    if (generation == playbackGeneration) stopOnMain(context)
                    true
                }
                prepare()
                start()
            }
            activeMediaPlayer = mp
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed uri MediaPlayer for $uri", e)
            false
        }
    }

    private fun startRingtone(
        context: Context,
        uri: Uri,
        attrs: AudioAttributes,
        loop: Boolean,
        initialVolume: Float
    ): Boolean {
        return try {
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return false
            ringtone.audioAttributes = attrs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.isLooping = loop
                ringtone.volume = initialVolume
            }
            ringtone.play()
            activeRingtone = ringtone
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed Ringtone for $uri", e)
            false
        }
    }

    private fun playEmergencyBeep(usage: Int) {
        try {
            val stream = when (usage) {
                AudioAttributes.USAGE_ALARM -> AudioManager.STREAM_ALARM
                AudioAttributes.USAGE_MEDIA -> AudioManager.STREAM_MUSIC
                else -> AudioManager.STREAM_NOTIFICATION
            }
            ToneGenerator(stream, 85).startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
        } catch (e: Exception) {
            Log.w(TAG, "Emergency ToneGenerator failed", e)
        }
    }

    /**
     * Silences active audio & vibration (e.g. hardware Volume-Silence or incoming phone call)
     * while preserving any pending ring-timeout job.
     */
    fun silenceCurrentPlayback(context: Context? = null) {
        val appCtx = context?.applicationContext
        mainScope.launch {
            releaseAudioAndVibratorOnly(appCtx)
        }
    }

    fun stop(context: Context? = null) {
        playbackGeneration++
        activeCompletionSignal?.complete(Unit)
        activeCompletionSignal = null
        _playbackMode.value = PlaybackMode.IDLE

        val appCtx = context?.applicationContext
        mainScope.launch {
            releasePlayersOnly(appCtx)
        }
    }

    private fun stopOnMain(appContext: Context?) {
        playbackGeneration++
        releasePlayersOnly(appContext)
        activeCompletionSignal?.complete(Unit)
        activeCompletionSignal = null
        _playbackMode.value = PlaybackMode.IDLE
    }

    private fun releasePlayersOnly(appContext: Context?) {
        stopJob?.cancel()
        stopJob = null
        releaseAudioAndVibratorOnly(appContext)
    }

    private fun releaseAudioAndVibratorOnly(appContext: Context?) {
        volumeRampJob?.cancel()
        volumeRampJob = null

        try {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            activeMediaPlayer = null
        }

        try {
            if (activeRingtone?.isPlaying == true) {
                activeRingtone?.stop()
            }
        } catch (_: Exception) {
        } finally {
            activeRingtone = null
        }

        try {
            activeVibrator?.cancel()
        } catch (_: Exception) {
        } finally {
            activeVibrator = null
        }

        if (appContext != null) {
            abandonAudioFocus(appContext)
        }
    }

    private fun vibratePattern(
        context: Context,
        pattern: LongArray,
        kind: ToneKind,
        repeat: Boolean
    ) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            activeVibrator = vibrator
            val effect = VibrationEffect.createWaveform(pattern, if (repeat) 0 else -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && kind == ToneKind.ALARM) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator?.vibrate(effect, attrs)
            } else {
                vibrator?.vibrate(effect)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibration failed", e)
        }
    }

    private fun requestAudioFocus(context: Context, kind: ToneKind, attrs: AudioAttributes) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val focusGain = if (kind == ToneKind.ALARM) {
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            } else {
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            }
            val req = AudioFocusRequest.Builder(focusGain)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .build()
            audioManager.requestAudioFocus(req)
            activeFocusRequest = req
        } catch (_: Exception) {}
    }

    private fun abandonAudioFocus(context: Context) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            activeFocusRequest = null
        } catch (_: Exception) {}
    }
}
