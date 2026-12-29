package com.lilithivey.cozyvalley.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.lilithivey.cozyvalley.data.DayPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class CozySfx {
    FOOTSTEP,
    PLANT,
    WATER,
    HARVEST,
    CAST_BOBBER,
    FISH_BITE,
    FISH_CATCH,
    FURNITURE_PLACE,
    DOOR,
    COIN
}

/**
 * Procedural soothing ambient music & cozy foley SFX synthesizer.
 * Zero external audio assets or runtime permissions required.
 */
class CozyAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var musicEnabled = true
    @Volatile private var sfxEnabled = true
    @Volatile private var musicVolume = 0.45f
    @Volatile private var sfxVolume = 0.65f
    @Volatile private var currentPhase: DayPhase = DayPhase.DAY

    private var musicJob: Job? = null

    // Pentatonic gentle frequencies in Hz
    private val dayNotes = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25)
    private val duskNotes = doubleArrayOf(220.00, 261.63, 329.63, 392.00, 493.88, 523.25, 659.25)
    private val nightNotes = doubleArrayOf(196.00, 246.94, 293.66, 329.63, 392.00, 493.88, 587.33)

    private val dayChords = arrayOf(
        doubleArrayOf(130.81, 196.00, 246.94), // Cmaj7
        doubleArrayOf(174.61, 220.00, 261.63), // Fmaj7
        doubleArrayOf(146.83, 220.00, 261.63), // Dm7
        doubleArrayOf(196.00, 246.94, 293.66)  // G
    )

    private val nightChords = arrayOf(
        doubleArrayOf(110.00, 164.81, 196.00), // Am7
        doubleArrayOf(146.83, 196.00, 261.63), // Dm7
        doubleArrayOf(130.81, 164.81, 246.94), // Cmaj7
        doubleArrayOf(98.00, 146.83, 220.00)   // Gsus
    )

    fun updateSettings(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVolume: Float,
        sfxVolume: Float,
        phase: DayPhase
    ) {
        this.musicEnabled = musicEnabled
        this.sfxEnabled = sfxEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.currentPhase = phase
    }

    fun start() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            try {
                track.play()
                val chunkSamples = 2205 // 100ms chunks
                val buffer = ShortArray(chunkSamples)

                var sampleIndex = 0L
                val activeVoices = ArrayList<Voice>()
                var chordIdx = 0
                var nextChordSample = 0L
                var nextMelodySample = 4000L
                var nextCricketSample = 28000L
                val rng = Random(42)

                while (isActive) {
                    val enabled = musicEnabled
                    val vol = if (enabled) musicVolume * 0.28f else 0f
                    val phase = currentPhase
                    val isNightish = phase == DayPhase.NIGHT || phase == DayPhase.DUSK

                    for (i in 0 until chunkSamples) {
                        val tGlobal = sampleIndex.toDouble() / sampleRate

                        if (enabled && sampleIndex >= nextChordSample) {
                            val chordSet = if (isNightish) nightChords else dayChords
                            val chord = chordSet[chordIdx % chordSet.size]
                            chordIdx++
                            chord.forEach { freq ->
                                activeVoices.add(
                                    Voice(
                                        freq = freq,
                                        startSample = sampleIndex,
                                        durationSec = 4.6,
                                        amplitude = 0.20,
                                        decayRate = 0.65,
                                        attackSec = 0.45
                                    )
                                )
                            }
                            val barSeconds = if (isNightish) 5.0 else 4.2
                            nextChordSample = sampleIndex + (barSeconds * sampleRate).toLong()
                        }

                        if (enabled && sampleIndex >= nextMelodySample) {
                            val scale = when (phase) {
                                DayPhase.NIGHT -> nightNotes
                                DayPhase.DUSK, DayPhase.GOLDEN_HOUR -> duskNotes
                                else -> dayNotes
                            }
                            val note = scale[rng.nextInt(scale.size)]
                            val octaveBoost = if (isNightish && rng.nextBoolean()) 2.0 else 1.0
                            activeVoices.add(
                                Voice(
                                    freq = note * octaveBoost,
                                    startSample = sampleIndex,
                                    durationSec = if (isNightish) 2.2 else 1.6,
                                    amplitude = if (isNightish) 0.16 else 0.22,
                                    decayRate = if (isNightish) 2.1 else 2.6,
                                    attackSec = 0.025
                                )
                            )
                            val beatGap = if (isNightish) {
                                0.75 + rng.nextDouble() * 1.1
                            } else {
                                0.48 + rng.nextDouble() * 0.72
                            }
                            nextMelodySample = sampleIndex + (beatGap * sampleRate).toLong()
                        }

                        // Soft evening cricket chirp for cozy dusk/night atmosphere
                        if (enabled && isNightish && sampleIndex >= nextCricketSample) {
                            activeVoices.add(
                                Voice(
                                    freq = 3650.0 + rng.nextDouble() * 240.0,
                                    startSample = sampleIndex,
                                    durationSec = 0.14,
                                    amplitude = 0.028,
                                    decayRate = 18.0,
                                    attackSec = 0.015
                                )
                            )
                            nextCricketSample = sampleIndex + ((2.4 + rng.nextDouble() * 3.8) * sampleRate).toLong()
                        }

                        var mix = 0.0
                        val iter = activeVoices.iterator()
                        while (iter.hasNext()) {
                            val v = iter.next()
                            val elapsed = (sampleIndex - v.startSample).toDouble() / sampleRate
                            if (elapsed >= v.durationSec) {
                                iter.remove()
                            } else {
                                val env = if (elapsed < v.attackSec) {
                                    elapsed / v.attackSec
                                } else {
                                    exp(-v.decayRate * (elapsed - v.attackSec))
                                }
                                // Soft warm sine + gentle 2nd harmonic
                                val omega = 2.0 * PI * v.freq * elapsed
                                mix += (sin(omega) * 0.85 + sin(omega * 2.0) * 0.15) * env * v.amplitude
                            }
                        }

                        // Gentle breeze undertone
                        if (enabled && phase == DayPhase.NIGHT) {
                            mix += sin(2.0 * PI * 180.0 * tGlobal) * 0.006
                        }

                        val scaled = (mix * vol * 32767.0).toInt().coerceIn(-32767, 32767)
                        buffer[i] = scaled.toShort()
                        sampleIndex++
                    }

                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
                // Gracefully exit audio loop
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun playSfx(type: CozySfx) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        scope.launch {
            val samples = when (type) {
                CozySfx.FOOTSTEP -> synthTone(150.0, 95.0, 0.06, 0.25f)
                CozySfx.PLANT -> synthTone(280.0, 420.0, 0.10, 0.35f)
                CozySfx.WATER -> synthArpeggio(doubleArrayOf(520.0, 680.0, 760.0), 0.16, 0.28f)
                CozySfx.HARVEST -> synthArpeggio(doubleArrayOf(523.25, 659.25, 783.99), 0.26, 0.42f)
                CozySfx.CAST_BOBBER -> synthTone(360.0, 140.0, 0.18, 0.36f)
                CozySfx.FISH_BITE -> synthArpeggio(doubleArrayOf(880.0, 1174.66), 0.18, 0.48f)
                CozySfx.FISH_CATCH -> synthArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), 0.44, 0.48f)
                CozySfx.FURNITURE_PLACE -> synthTone(210.0, 115.0, 0.11, 0.38f)
                CozySfx.DOOR -> synthTone(260.0, 195.0, 0.16, 0.32f)
                CozySfx.COIN -> synthArpeggio(doubleArrayOf(987.77, 1318.51), 0.18, 0.35f)
            }
            playPcmOneShot(samples)
        }
    }

    private fun synthTone(startFreq: Double, endFreq: Double, durationSec: Double, gain: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        val vol = gain * sfxVolume * 0.42f
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * u
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(u * PI).coerceAtLeast(0.0) * exp(-2.5 * u)
            out[i] = (sin(phase) * env * vol * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthArpeggio(freqs: DoubleArray, durationSec: Double, gain: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val vol = gain * sfxVolume * 0.36f
        val step = count / freqs.size.coerceAtLeast(1)
        for (idx in freqs.indices) {
            val start = idx * step
            var phase = 0.0
            for (i in start until count) {
                val elapsed = (i - start).toDouble() / sampleRate
                phase += 2.0 * PI * freqs[idx] / sampleRate
                val env = exp(-8.0 * elapsed)
                val v = (sin(phase) * env * vol * 32767.0).toInt()
                out[i] = (out[i].toInt() + v).coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun playPcmOneShot(samples: ShortArray) {
        val track = try {
            AudioTrack.Builder()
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
        } catch (_: Exception) {
            return
        }
        try {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        musicJob?.cancel()
        scope.cancel()
    }

    private class Voice(
        val freq: Double,
        val startSample: Long,
        val durationSec: Double,
        val amplitude: Double,
        val decayRate: Double,
        val attackSec: Double
    )
}
