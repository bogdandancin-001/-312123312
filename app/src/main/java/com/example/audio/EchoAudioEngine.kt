package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.VoiceType
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Procedural stereo polyphonic synthesizer with built-in ping-pong cosmic echo.
 * Runs exclusively on a dedicated daemon thread with zero external audio assets.
 */
class EchoAudioEngine {

    private companion object {
        const val SAMPLE_RATE = 44100
        const val MAX_VOICES = 16
        const val TWO_PI = 2.0 * PI
        const val DELAY_LEFT_SAMPLES = 13671   // ~310 ms
        const val DELAY_RIGHT_SAMPLES = 18963  // ~430 ms
        const val SCOPE_SIZE = 64
        const val CHUNK_FRAMES = 512
    }

    private class SynthVoice {
        var active = false
        var ageSeconds = 0.0
        var durationSeconds = 1.6
        var frequency = 440.0
        var phase = 0.0
        var modPhase = 0.0
        var velocity = 0.5f
        var panLeft = 0.7f
        var panRight = 0.7f
        var voiceType: VoiceType = VoiceType.BELL
        var isString = false
    }

    private val voices = Array(MAX_VOICES) { SynthVoice() }
    private val voiceLock = Any()

    @Volatile
    private var running = false

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    var masterVolume: Float = 0.78f

    @Volatile
    var echoMix: Float = 0.56f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    private val delayLeft = FloatArray(DELAY_LEFT_SAMPLES)
    private val delayRight = FloatArray(DELAY_RIGHT_SAMPLES)
    private var delayIdxL = 0
    private var delayIdxR = 0
    private var lpLeft = 0f
    private var lpRight = 0f

    private val waveformLock = Any()
    private val waveformSnapshot = FloatArray(SCOPE_SIZE)

    fun start() {
        if (running) return
        running = true

        audioThread = Thread({
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(CHUNK_FRAMES * 4)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                running = false
                return@Thread
            }

            audioTrack = track
            try {
                track.play()
            } catch (_: Throwable) {
                track.release()
                audioTrack = null
                running = false
                return@Thread
            }

            val pcm = ShortArray(CHUNK_FRAMES * 2)
            val localScope = FloatArray(SCOPE_SIZE)
            val invSr = 1.0 / SAMPLE_RATE

            while (running) {
                val vol = if (isMuted) 0f else masterVolume.coerceIn(0f, 1f)
                val echo = echoMix.coerceIn(0f, 0.92f)
                val feedback = 0.24f + echo * 0.42f
                val wetGain = echo * 0.62f

                var scopeIdx = 0
                val scopeStep = CHUNK_FRAMES / SCOPE_SIZE

                for (i in 0 until CHUNK_FRAMES) {
                    var mixL = 0f
                    var mixR = 0f

                    synchronized(voiceLock) {
                        for (v in voices) {
                            if (!v.active) continue

                            val t = v.ageSeconds
                            if (t >= v.durationSeconds) {
                                v.active = false
                                continue
                            }

                            val sample = synthesizeSample(v, t)
                            val scaled = sample * v.velocity * 0.26f
                            mixL += scaled * v.panLeft
                            mixR += scaled * v.panRight

                            v.phase += TWO_PI * v.frequency * invSr
                            if (v.phase > TWO_PI * 1024.0) v.phase -= TWO_PI * 1024.0

                            v.modPhase += TWO_PI * v.frequency * modRatio(v) * invSr
                            if (v.modPhase > TWO_PI * 1024.0) v.modPhase -= TWO_PI * 1024.0

                            v.ageSeconds = t + invSr
                        }
                    }

                    // Lush stereo ping-pong echo with gentle warm low-pass filtering
                    val dl = delayLeft[delayIdxL]
                    val dr = delayRight[delayIdxR]

                    lpLeft += 0.34f * (dl - lpLeft)
                    lpRight += 0.34f * (dr - lpRight)

                    delayLeft[delayIdxL] = (mixL + lpRight * feedback).coerceIn(-1.5f, 1.5f)
                    delayRight[delayIdxR] = (mixR + lpLeft * feedback).coerceIn(-1.5f, 1.5f)

                    delayIdxL = (delayIdxL + 1) % DELAY_LEFT_SAMPLES
                    delayIdxR = (delayIdxR + 1) % DELAY_RIGHT_SAMPLES

                    val outL = tanh(((mixL + lpLeft * wetGain) * vol * 1.15f).toDouble()).toFloat()
                    val outR = tanh(((mixR + lpRight * wetGain) * vol * 1.15f).toDouble()).toFloat()

                    val frameIdx = i * 2
                    pcm[frameIdx] = (outL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    pcm[frameIdx + 1] = (outR * 32767f).toInt().coerceIn(-32768, 32767).toShort()

                    if (i % scopeStep == 0 && scopeIdx < SCOPE_SIZE) {
                        localScope[scopeIdx++] = (outL + outR) * 0.5f
                    }
                }

                synchronized(waveformLock) {
                    System.arraycopy(localScope, 0, waveformSnapshot, 0, SCOPE_SIZE)
                }

                try {
                    track.write(pcm, 0, pcm.size)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                track.pause()
                track.flush()
                track.release()
            } catch (_: Throwable) {
                // Ignore cleanup exceptions
            }
            audioTrack = null
        }, "EchosphereAudioThread").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    private fun modRatio(v: SynthVoice): Double = when {
        v.isString -> 2.0
        v.voiceType == VoiceType.BELL -> 2.756
        v.voiceType == VoiceType.CRYSTAL -> 3.0
        v.voiceType == VoiceType.MARIMBA -> 4.0
        else -> 1.5
    }

    private fun synthesizeSample(v: SynthVoice, t: Double): Float {
        return when {
            v.isString -> {
                val attack = (t / 0.004).coerceIn(0.0, 1.0)
                val env = attack * exp(-t * 3.4)
                val shimmer = sin(v.phase) * 0.68 +
                    sin(v.phase * 2.0) * 0.24 * exp(-t * 5.0) +
                    sin(v.phase * 3.0) * 0.12 * exp(-t * 9.0)
                (shimmer * env).toFloat()
            }

            v.voiceType == VoiceType.BELL -> {
                val attack = (t / 0.005).coerceIn(0.0, 1.0)
                val bodyEnv = attack * exp(-t * 2.0)
                val overtoneEnv = exp(-t * 4.4)
                val s = sin(v.phase) * 0.65 * bodyEnv +
                    sin(v.modPhase) * 0.24 * overtoneEnv +
                    sin(v.phase * 2.0) * 0.14 * exp(-t * 3.2)
                s.toFloat()
            }

            v.voiceType == VoiceType.CRYSTAL -> {
                val attack = (t / 0.006).coerceIn(0.0, 1.0)
                val env = attack * exp(-t * 2.4)
                val fmIdx = 1.45 * exp(-t * 5.2)
                val fm = sin(v.phase + sin(v.modPhase) * fmIdx)
                val air = sin(v.phase * 2.0) * 0.18 * exp(-t * 3.8)
                ((fm * 0.72 + air) * env).toFloat()
            }

            v.voiceType == VoiceType.MARIMBA -> {
                val attack = (t / 0.003).coerceIn(0.0, 1.0)
                val bodyEnv = attack * exp(-t * 5.2)
                val knock = sin(v.modPhase) * 0.22 * exp(-t * 24.0)
                ((sin(v.phase) * 0.85 + knock) * bodyEnv).toFloat()
            }

            else -> { // BASS
                val attack = (t / 0.018).coerceIn(0.0, 1.0)
                val env = attack * exp(-t * 1.45)
                val sub = sin(v.phase) * 0.82
                val warmth = sin(v.phase * 2.0) * 0.20 * exp(-t * 2.8)
                val breath = sin(v.modPhase) * 0.08 * exp(-t * 4.0)
                ((sub + warmth + breath) * env).toFloat()
            }
        }
    }

    fun triggerNote(
        frequencyHz: Double,
        velocity: Float,
        pan: Float,
        voiceType: VoiceType,
        isString: Boolean = false
    ) {
        if (!running || isMuted) return

        val clampedFreq = frequencyHz.coerceIn(65.0, 2600.0)
        val clampedVel = velocity.coerceIn(0.12f, 1.0f)
        val normPan = ((pan.coerceIn(-1f, 1f) + 1f) * 0.5f)
        val angle = normPan * (PI * 0.5)
        val left = kotlin.math.cos(angle).toFloat()
        val right = sin(angle).toFloat()

        synchronized(voiceLock) {
            var chosen = voices.firstOrNull { !it.active }
            if (chosen == null) {
                chosen = voices.maxByOrNull { it.ageSeconds / it.durationSeconds } ?: voices[0]
            }
            chosen.active = true
            chosen.ageSeconds = 0.0
            chosen.frequency = clampedFreq
            chosen.phase = 0.0
            chosen.modPhase = 0.0
            chosen.velocity = clampedVel
            chosen.panLeft = left
            chosen.panRight = right
            chosen.voiceType = voiceType
            chosen.isString = isString
            chosen.durationSeconds = when {
                isString -> 1.5
                voiceType == VoiceType.BELL -> 2.3
                voiceType == VoiceType.CRYSTAL -> 1.9
                voiceType == VoiceType.MARIMBA -> 0.85
                else -> 2.6
            }
        }
    }

    fun readWaveform(dest: FloatArray) {
        val count = minOf(dest.size, SCOPE_SIZE)
        synchronized(waveformLock) {
            System.arraycopy(waveformSnapshot, 0, dest, 0, count)
        }
    }

    fun release() {
        running = false
        try {
            audioThread?.join(250)
        } catch (_: InterruptedException) {
            // Ignore interruption
        }
        audioThread = null
        audioTrack = null
    }
}
