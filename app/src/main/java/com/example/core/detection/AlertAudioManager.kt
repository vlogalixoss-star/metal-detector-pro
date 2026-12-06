package com.example.core.detection

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates clean, low-latency synthesized tones and haptic patterns tied to real AlertTiers.
 * Enforces cooldowns to avoid fatiguing audio spam.
 */
class AlertAudioManager(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastBeepTimeMs = 0L
    private var lastVibrateTimeMs = 0L

    fun triggerAlert(
        scope: CoroutineScope,
        tier: AlertTier,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        volume: Float,
        pattern: AlertPattern
    ) {
        if (tier == AlertTier.NONE) return
        val now = System.currentTimeMillis()
        val cooldownMs = when (tier) {
            AlertTier.HIGH -> 240L
            AlertTier.MEDIUM -> 420L
            AlertTier.LOW -> 720L
            AlertTier.NONE -> Long.MAX_VALUE
        }

        if (soundEnabled && now - lastBeepTimeMs >= cooldownMs) {
            lastBeepTimeMs = now
            val freqHz = when (tier) {
                AlertTier.LOW -> 440.0
                AlertTier.MEDIUM -> 680.0
                AlertTier.HIGH -> 980.0
                AlertTier.NONE -> 440.0
            }
            val durationMs = when (pattern) {
                AlertPattern.SONAR_PING -> 95
                AlertPattern.DOUBLE_PULSE -> 70
                AlertPattern.CONTINUOUS_TONE -> 150
                AlertPattern.TACTICAL_BEEP -> 60
            }
            playToneAsync(scope, freqHz, durationMs, volume.coerceIn(0f, 1f), pattern)
        }

        if (vibrationEnabled && now - lastVibrateTimeMs >= cooldownMs + 80L) {
            lastVibrateTimeMs = now
            vibrate(tier, pattern)
        }
    }

    fun playExternalConnectedChime(scope: CoroutineScope, soundEnabled: Boolean, volume: Float) {
        if (!soundEnabled) return
        playToneAsync(scope, 880.0, 110, volume.coerceIn(0f, 1f), AlertPattern.SONAR_PING)
    }

    fun previewPattern(scope: CoroutineScope, pattern: AlertPattern, volume: Float) {
        val frequency = when (pattern) {
            AlertPattern.SONAR_PING -> 720.0
            AlertPattern.DOUBLE_PULSE -> 620.0
            AlertPattern.CONTINUOUS_TONE -> 520.0
            AlertPattern.TACTICAL_BEEP -> 940.0
        }
        val duration = if (pattern == AlertPattern.CONTINUOUS_TONE) 420 else 240
        playToneAsync(scope, frequency, duration, volume.coerceIn(0f, 1f), pattern)
    }

    private fun playToneAsync(
        scope: CoroutineScope,
        freqHz: Double,
        durationMs: Int,
        volume: Float,
        pattern: AlertPattern
    ) {
        scope.launch(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val count = (sampleRate * durationMs) / 1000
                if (count <= 0) return@launch
                val samples = ShortArray(count)
                val envLen = (count * 0.12).toInt().coerceAtLeast(1)
                for (i in 0 until count) {
                    val progress = i.toDouble() / count
                    val pulseGap = pattern == AlertPattern.DOUBLE_PULSE && progress in 0.42..0.58
                    val envelope = when {
                        pulseGap -> 0.0
                        pattern == AlertPattern.SONAR_PING -> (1.0 - progress * 0.72).coerceAtLeast(0.18)
                        i < envLen -> i.toDouble() / envLen
                        i > count - envLen -> (count - i).toDouble() / envLen
                        else -> 1.0
                    }
                    val sweepFrequency = if (pattern == AlertPattern.SONAR_PING) freqHz * (1.0 - progress * 0.18) else freqHz
                    val angle = 2.0 * PI * i * sweepFrequency / sampleRate
                    samples[i] = (sin(angle) * Short.MAX_VALUE * 0.52 * volume * envelope).toInt().toShort()
                }
                val bufSize = count * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                val audioTrack = track ?: return@launch
                audioTrack.write(samples, 0, count)
                audioTrack.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 40L)
            } catch (_: Throwable) {
                // Audio hardware may be unavailable in emulators or headless tests.
            } finally {
                try {
                    track?.let { audioTrack ->
                        if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) audioTrack.stop()
                        audioTrack.release()
                    }
                } catch (_: Throwable) {
                    // Audio release must never crash detection.
                }
            }
        }
    }

    private fun vibrate(tier: AlertTier, pattern: AlertPattern) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            val ms = when (tier) {
                AlertTier.LOW -> 35L
                AlertTier.MEDIUM -> 65L
                AlertTier.HIGH -> 115L
                AlertTier.NONE -> 0L
            }
            if (ms <= 0L) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = when (tier) {
                    AlertTier.LOW -> 90
                    AlertTier.MEDIUM -> 170
                    AlertTier.HIGH -> 255
                    AlertTier.NONE -> 0
                }
                if (pattern == AlertPattern.DOUBLE_PULSE) {
                    vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, ms, 60, ms), intArrayOf(0, amp, 0, amp), -1))
                } else {
                    vib.vibrate(VibrationEffect.createOneShot(ms, amp))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }
}
