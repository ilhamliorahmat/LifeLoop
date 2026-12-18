package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.domain.engine.SoundCue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    fun play(cue: SoundCue, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            runCatching {
                val pcm = when (cue) {
                    SoundCue.TAP -> synthTone(520.0, 45, 0.18)
                    SoundCue.AGE_UP -> synthChord(listOf(440.0, 554.37), 130, 0.22)
                    SoundCue.MILESTONE -> synthArpeggio(listOf(523.25, 659.25, 783.99), 65, 0.24)
                    SoundCue.WARNING -> synthArpeggio(listOf(280.0, 210.0), 90, 0.25)
                    SoundCue.REWIND -> synthSweep(880.0, 320.0, 220, 0.24)
                    SoundCue.DIG -> synthTone(240.0, 55, 0.22)
                    SoundCue.CHEAT -> synthArpeggio(listOf(587.33, 739.99, 880.0, 1174.66), 55, 0.24)
                }
                playBuffer(pcm)
            }
        }
    }

    private fun playBuffer(samples: ShortArray) {
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)
        val byteSize = maxOf(samples.size * 2, minBytes)
        val track = AudioTrack.Builder()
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
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        try {
            track.play()
            track.write(samples, 0, samples.size)
            val durationMs = (samples.size * 1000L) / sampleRate + 40L
            Thread.sleep(durationMs)
            track.stop()
        } finally {
            runCatching { track.release() }
        }
    }

    private fun synthTone(freq: Double, ms: Int, gain: Double): ShortArray {
        val count = (sampleRate * ms) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-5.0 * i / count)
            (sin(2.0 * PI * freq * t) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthChord(freqs: List<Double>, ms: Int, gain: Double): ShortArray {
        val count = (sampleRate * ms) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-4.0 * i / count)
            val sum = freqs.sumOf { sin(2.0 * PI * it * t) } / freqs.size
            (sum * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthArpeggio(freqs: List<Double>, noteMs: Int, gain: Double): ShortArray {
        val noteSamples = (sampleRate * noteMs) / 1000
        val total = noteSamples * freqs.size
        return ShortArray(total) { i ->
            val idx = (i / noteSamples).coerceAtMost(freqs.lastIndex)
            val local = i % noteSamples
            val t = i.toDouble() / sampleRate
            val env = exp(-4.2 * local / noteSamples)
            (sin(2.0 * PI * freqs[idx] * t) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSweep(startFreq: Double, endFreq: Double, ms: Int, gain: Double): ShortArray {
        val count = (sampleRate * ms) / 1000
        var phase = 0.0
        return ShortArray(count) { i ->
            val frac = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-2.5 * frac)
            (sin(phase) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
