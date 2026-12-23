package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true

    fun startAmbientMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val notes = listOf(110.0, 130.81, 146.83, 123.47, 98.0) // Dark A-minor obsidian motif
            var idx = 0
            while (isActive && musicEnabled) {
                playTone(notes[idx % notes.size], 1.6, 0.035, true)
                idx++
                delay(1800)
            }
        }
    }

    fun stopAmbientMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playSlash(heavy: Boolean = false) {
        if (!sfxEnabled) return
        scope.launch {
            val start = if (heavy) 210.0 else 440.0
            val end = if (heavy) 68.0 else 150.0
            playSweep(start, end, if (heavy) 0.16 else 0.11, 0.16)
        }
    }

    fun playCrit() {
        if (!sfxEnabled) return
        scope.launch {
            playSweep(880.0, 420.0, 0.18, 0.20)
            playTone(1318.5, 0.16, 0.10, false)
        }
    }

    fun playDodge() {
        if (!sfxEnabled) return
        scope.launch { playSweep(320.0, 140.0, 0.12, 0.10) }
    }

    fun playSkill() {
        if (!sfxEnabled) return
        scope.launch {
            playSweep(260.0, 680.0, 0.22, 0.16)
        }
    }

    fun playUltimate() {
        if (!sfxEnabled) return
        scope.launch {
            playSweep(110.0, 520.0, 0.45, 0.24)
            playTone(220.0, 0.55, 0.14, true)
        }
    }

    fun playBossRoar() {
        if (!sfxEnabled) return
        scope.launch {
            playSweep(140.0, 48.0, 0.65, 0.24)
        }
    }

    fun playVictory() {
        if (!sfxEnabled) return
        scope.launch {
            playTone(440.0, 0.16, 0.15, false)
            delay(130)
            playTone(554.37, 0.16, 0.15, false)
            delay(130)
            playTone(659.25, 0.35, 0.18, false)
        }
    }

    private fun playTone(freq: Double, durationSec: Double, volume: Double, pad: Boolean) {
        val sampleRate = 22050
        val numSamples = (durationSec * sampleRate).toInt().coerceAtLeast(1)
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = if (pad) {
                sin(PI * i / numSamples)
            } else {
                exp(-4.5 * t)
            }
            val wave = sin(2.0 * PI * freq * t) + (if (pad) 0.35 * sin(2.0 * PI * freq * 1.5 * t) else 0.0)
            buffer[i] = (wave * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(buffer, sampleRate)
    }

    private fun playSweep(startFreq: Double, endFreq: Double, durationSec: Double, volume: Double) {
        val sampleRate = 22050
        val numSamples = (durationSec * sampleRate).toInt().coerceAtLeast(1)
        val buffer = ShortArray(numSamples)
        var phase = 0.0
        for (i in 0 until numSamples) {
            val p = i.toDouble() / numSamples
            val freq = startFreq + (endFreq - startFreq) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - p) * (1.0 - p)
            val noise = (((i * 1103515245 + 12345) and 0x7fffffff).toDouble() / Int.MAX_VALUE - 0.5) * 0.28
            buffer[i] = ((sin(phase) + noise) * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(buffer, sampleRate)
    }

    private fun writePcm(samples: ShortArray, sampleRate: Int) {
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
        } catch (_: Exception) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
