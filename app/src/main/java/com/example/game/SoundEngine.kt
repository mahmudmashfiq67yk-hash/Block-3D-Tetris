package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset PCM synthesizer using Android AudioTrack.
 * Generates crisp arcade sound cues entirely offline.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var enabled: Boolean = true

    fun play(cue: SoundCue) {
        if (!enabled) return
        scope.launch {
            runCatching {
                val samples = synthesize(cue)
                playPcm(samples)
            }
        }
    }

    private fun synthesize(cue: SoundCue): ShortArray = when (cue) {
        SoundCue.MOVE -> tone(startHz = 360f, endHz = 410f, durationMs = 36, gain = 0.22f, wave = Wave.TRI)
        SoundCue.ROTATE -> tone(startHz = 480f, endHz = 690f, durationMs = 60, gain = 0.24f, wave = Wave.SINE)
        SoundCue.SOFT_DROP -> tone(startHz = 220f, endHz = 180f, durationMs = 30, gain = 0.16f, wave = Wave.TRI)
        SoundCue.HARD_DROP -> chord(
            freqs = floatArrayOf(180f, 120f, 90f),
            durationMs = 110,
            gain = 0.36f,
            decay = 14f,
        )
        SoundCue.LOCK -> tone(startHz = 190f, endHz = 140f, durationMs = 65, gain = 0.28f, wave = Wave.SQUARE_SOFT)
        SoundCue.HOLD -> arpeggio(floatArrayOf(392f, 523.25f), noteMs = 45, gain = 0.24f)
        SoundCue.LAYER_CLEAR -> arpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), noteMs = 65, gain = 0.34f)
        SoundCue.LEVEL_UP -> arpeggio(floatArrayOf(440f, 554.37f, 659.25f, 880f, 1108.73f), noteMs = 70, gain = 0.34f)
        SoundCue.GAME_OVER -> arpeggio(floatArrayOf(392f, 349.23f, 293.66f, 220f), noteMs = 120, gain = 0.32f)
    }

    private enum class Wave { SINE, TRI, SQUARE_SOFT }

    private fun tone(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        gain: Float,
        wave: Wave,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - t) * exp(-2.2f * t)
            val raw = when (wave) {
                Wave.SINE -> sin(phase).toFloat()
                Wave.TRI -> (2.0 / PI * kotlin.math.asin(sin(phase))).toFloat()
                Wave.SQUARE_SOFT -> sin(phase).toFloat() * 0.7f + sin(phase * 3.0).toFloat() * 0.2f
            }
            out[i] = (raw * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun chord(
        freqs: FloatArray,
        durationMs: Int,
        gain: Float,
        decay: Float,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val norm = 1f / freqs.size
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val sec = i.toDouble() / sampleRate
            var mix = 0.0
            for (f in freqs) {
                mix += sin(2.0 * PI * f * sec)
            }
            val env = exp(-decay * t).toDouble()
            out[i] = (mix * norm * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun arpeggio(freqs: FloatArray, noteMs: Int, gain: Float): ShortArray {
        val perNote = (sampleRate * noteMs) / 1000
        val out = ShortArray(perNote * freqs.size)
        for ((idx, f) in freqs.withIndex()) {
            val seg = tone(f, f * 1.015f, noteMs, gain, Wave.SINE)
            seg.copyInto(out, destinationOffset = idx * perNote)
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        val byteLen = samples.size * 2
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
            .setBufferSizeInBytes(byteLen.coerceAtLeast(AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        // Wait briefly then release so resources don't leak
        val waitMs = (samples.size * 1000L / sampleRate) + 40L
        Thread.sleep(waitMs)
        track.stop()
        track.release()
    }

    fun release() {
        scope.cancel()
    }
}
