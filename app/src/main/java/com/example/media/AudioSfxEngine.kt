package com.example.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.data.model.SoundCueType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real Media3 AudioProcessor that scales PCM 16-bit audio amplitude during Transformer export,
 * so Master Volume and Sound Mix presets genuinely affect exported MP4 loudness.
 */
@UnstableApi
class GainAudioProcessor(initialGain: Float = 1f) : BaseAudioProcessor() {

    @Volatile
    var gain: Float = initialGain.coerceIn(0f, 1.8f)

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val g = gain
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short
            val scaled = (sample * g).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outputBuffer.putShort(scaled.toShort())
        }
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }
        outputBuffer.flip()
    }
}

/**
 * On-device cinematic SFX synthesizer so users can audition real generated sound cues
 * (Cinema Impact, Tension Riser, Whoosh SFX, Ambient Bed, Music Pulse, Soft Ducking Swell)
 * directly from the AI Sound Designer panel without relying on broken remote URLs.
 */
object AudioSfxEngine {

    private const val SAMPLE_RATE = 44100

    suspend fun previewCue(type: SoundCueType) = withContext(Dispatchers.Default) {
        val samples = synthesizeCue(type)
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val byteLen = samples.size * 2
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, byteLen))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return@withContext

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 80L
            Thread.sleep(sleepMs)
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeCue(type: SoundCueType): ShortArray {
        val durationSec = when (type) {
            SoundCueType.IMPACT -> 0.85f
            SoundCueType.RISER -> 1.15f
            SoundCueType.SFX -> 0.55f
            SoundCueType.AMBIENCE -> 1.2f
            SoundCueType.MUSIC -> 1.25f
            SoundCueType.DUCKING -> 0.9f
        }
        val total = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(total)
        val rng = Random(type.ordinal * 31 + 7)
        var phase = 0.0
        var lpState = 0.0

        for (i in 0 until total) {
            val t = i.toFloat() / SAMPLE_RATE
            val norm = i.toFloat() / total
            val sample: Double = when (type) {
                SoundCueType.IMPACT -> {
                    val freq = 115.0 * exp(-t * 3.8) + 36.0
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = exp(-t * 3.2)
                    val punch = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 28.0) * 0.45
                    (sin(phase) * 0.9 + punch) * env
                }
                SoundCueType.RISER -> {
                    val freq = 140.0 + norm * norm * 880.0
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = (norm * norm) * (1.0 - maxOf(0f, norm - 0.92f) / 0.08f)
                    val shimmer = sin(phase * 1.5) * 0.25
                    (sin(phase) * 0.65 + shimmer) * env
                }
                SoundCueType.SFX -> {
                    // Filtered noise whoosh sweep
                    val white = rng.nextDouble() * 2.0 - 1.0
                    val cutoff = 0.04 + sin(norm * PI) * 0.26
                    lpState += cutoff * (white - lpState)
                    val env = sin(norm * PI)
                    lpState * 2.2 * env
                }
                SoundCueType.AMBIENCE -> {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lpState += 0.018 * (white - lpState)
                    val pad = sin(2.0 * PI * 110.0 * t) * 0.22 + sin(2.0 * PI * 164.81 * t) * 0.14
                    val env = sin(norm * PI)
                    (lpState * 1.8 + pad) * env * 0.6
                }
                SoundCueType.MUSIC -> {
                    // Warm cinematic fifth chord arpeggio pulse (C - G - D - E)
                    val chord = when {
                        norm < 0.25f -> 261.63
                        norm < 0.50f -> 392.00
                        norm < 0.75f -> 329.63
                        else -> 523.25
                    }
                    val beatT = (t % 0.3125f)
                    val env = exp(-beatT * 6.5) * sin(norm * PI).coerceAtLeast(0.25)
                    (sin(2.0 * PI * chord * t) * 0.55 + sin(2.0 * PI * (chord * 0.5) * t) * 0.35) * env
                }
                SoundCueType.DUCKING -> {
                    val env = 0.85 - sin(norm * PI) * 0.65
                    (sin(2.0 * PI * 220.0 * t) * 0.4 + sin(2.0 * PI * 330.0 * t) * 0.25) * env * 0.65
                }
            }
            out[i] = (sample * 24000.0).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
