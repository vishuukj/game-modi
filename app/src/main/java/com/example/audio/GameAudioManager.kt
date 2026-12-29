package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.GameSoundEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained synthesized PCM audio engine using Android AudioTrack.
 * Zero missing external audio files, zero crashes, full volume/toggle support, plus haptics.
 */
class GameAudioManager(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.45f
    @Volatile var hapticsEnabled: Boolean = true

    private var musicJob: Job? = null
    private val sampleRate = 22050

    fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            // Driving dark stadium bass pulse (non-blocking ambient loop)
            val notes = floatArrayOf(55f, 55f, 65.4f, 55f, 73.4f, 65.4f, 49f, 55f)
            var step = 0
            while (isActive) {
                if (musicEnabled && musicVolume > 0.02f) {
                    val freq = notes[step % notes.size]
                    playPcm(synthBassPulse(freq, 0.34f), musicVolume * 0.28f)
                    if (step % 2 == 0) {
                        playPcm(synthDrumKick(0.18f), musicVolume * 0.22f)
                    }
                    step++
                }
                delay(420L)
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun play(event: GameSoundEvent) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        scope.launch {
            val samples = when (event) {
                GameSoundEvent.PUNCH -> synthImpact(150f, 0.14f, 0.55f)
                GameSoundEvent.KICK -> synthImpact(115f, 0.18f, 0.72f)
                GameSoundEvent.HEAVY_IMPACT -> synthImpact(78f, 0.30f, 1.0f)
                GameSoundEvent.BLOCK -> synthTone(390f, 180f, 0.10f, 0.5f)
                GameSoundEvent.DODGE -> synthNoiseSweep(0.16f, 0.42f)
                GameSoundEvent.JUMP -> synthTone(210f, 440f, 0.14f, 0.42f)
                GameSoundEvent.SPECIAL -> synthEnergyChord(0.55f)
                GameSoundEvent.COUNTDOWN_TICK -> synthTone(660f, 620f, 0.14f, 0.65f)
                GameSoundEvent.FIGHT_BELL -> synthBell(0.45f)
                GameSoundEvent.CROWD_CHEER -> synthNoiseSweep(0.75f, 0.48f)
                GameSoundEvent.KO -> synthImpact(56f, 0.62f, 1.0f)
                GameSoundEvent.VICTORY -> synthFanfare(true)
                GameSoundEvent.DEFEAT -> synthFanfare(false)
                GameSoundEvent.MENU_TAP -> synthTone(520f, 680f, 0.055f, 0.32f)
            }
            playPcm(samples, sfxVolume)
        }
    }

    fun vibrate(heavy: Boolean) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(if (heavy) 55L else 22L, if (heavy) 210 else 110))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(if (heavy) 55L else 22L)
        }
    }

    private fun synthImpact(baseFreq: Float, durSec: Float, amp: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 15f)
            val body = sin(2.0 * PI * (baseFreq * exp(-t * 5f)) * t).toFloat()
            val crack = (Random.nextFloat() * 2f - 1f) * exp(-t * 28f)
            out[i] = ((body * 0.72f + crack * 0.45f) * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthTone(startHz: Float, endHz: Float, durSec: Float, amp: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val f = i.toFloat() / n
            val hz = startHz + (endHz - startHz) * f
            phase += 2.0 * PI * hz / sampleRate
            val env = (1f - f).coerceAtLeast(0f)
            out[i] = (sin(phase) * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthNoiseSweep(durSec: Float, amp: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        var prev = 0f
        for (i in 0 until n) {
            val f = i.toFloat() / n
            val env = sin(f * PI).toFloat()
            val raw = Random.nextFloat() * 2f - 1f
            prev = prev * 0.72f + raw * 0.28f
            out[i] = (prev * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthEnergyChord(durSec: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val f = i.toFloat() / n
            val env = sin(f * PI).toFloat()
            val s = (sin(2 * PI * (220 + 260 * f) * t) +
                0.6 * sin(2 * PI * (330 + 380 * f) * t) +
                0.4 * sin(2 * PI * (440 + 520 * f) * t)).toFloat() / 2f
            out[i] = (s * env * 0.78f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBell(durSec: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 6.5f)
            val s = (sin(2 * PI * 880 * t) + 0.5 * sin(2 * PI * 1320 * t) + 0.3 * sin(2 * PI * 1760 * t)).toFloat() / 1.8f
            out[i] = (s * env * 0.8f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthFanfare(victory: Boolean): ShortArray {
        val notes = if (victory) floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f) else floatArrayOf(392f, 349.2f, 311.1f, 261.6f)
        val perNote = (sampleRate * 0.14f).toInt()
        val out = ShortArray(perNote * notes.size)
        for (idx in notes.indices) {
            val hz = notes[idx]
            for (i in 0 until perNote) {
                val t = i.toFloat() / sampleRate
                val env = (1f - i.toFloat() / perNote).coerceAtLeast(0.1f)
                val s = sin(2 * PI * hz * t).toFloat() * env * 0.6f
                out[idx * perNote + i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun synthBassPulse(hz: Float, durSec: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 5.2f)
            val s = sin(2 * PI * hz * t).toFloat() * 0.7f + sin(2 * PI * hz * 2 * t).toFloat() * 0.3f
            out[i] = (s * env * 0.65f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthDrumKick(durSec: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 22f)
            val freq = 120f * exp(-t * 14f) + 38f
            val s = sin(2 * PI * freq * t).toFloat()
            out[i] = (s * env * 0.75f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray, volume: Float) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.setVolume(volume.coerceIn(0f, 1f))
            track.play()
            scope.launch {
                val ms = (samples.size * 1000L / sampleRate) + 80L
                delay(ms)
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
            // Safe fallback if audio device unavailable in container
        }
    }
}
