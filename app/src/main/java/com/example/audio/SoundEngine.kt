package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 16-bit 44.1kHz PCM sound synthesis engine using Android AudioTrack.
 * Generates zero-asset laser blasts, thruster booms, explosions, shield pulses, and rescue chimes.
 */
class SoundEngine {
    private val sampleRate = 44100
    private val executor = Executors.newFixedThreadPool(3)
    @Volatile
    var isEnabled: Boolean = true
    @Volatile
    private var released = false

    private val laserSamples: ShortArray by lazy { synthesizeLaser() }
    private val hitSamples: ShortArray by lazy { synthesizeHit() }
    private val explosionSamples: ShortArray by lazy { synthesizeExplosion(durationSec = 0.36f, lowBass = 75.0) }
    private val bossExplosionSamples: ShortArray by lazy { synthesizeExplosion(durationSec = 0.72f, lowBass = 48.0) }
    private val rescueSamples: ShortArray by lazy { synthesizeRescueChime() }
    private val shieldSamples: ShortArray by lazy { synthesizeShieldPulse() }
    private val missileSamples: ShortArray by lazy { synthesizeMissileLaunch() }
    private val powerUpSamples: ShortArray by lazy { synthesizePowerUp() }
    private val railgunSamples: ShortArray by lazy { synthesizeRailgun() }
    private val teslaSamples: ShortArray by lazy { synthesizeTeslaZap() }

    private var lastLaserTimeMs = 0L

    fun playLaser() {
        val now = System.currentTimeMillis()
        if (!isEnabled || released || now - lastLaserTimeMs < 65L) return
        lastLaserTimeMs = now
        playBuffer(laserSamples, 0.24f)
    }

    fun playEnemyHit() {
        if (!isEnabled || released) return
        playBuffer(hitSamples, 0.28f)
    }

    fun playExplosion(isBoss: Boolean = false) {
        if (!isEnabled || released) return
        if (isBoss) {
            playBuffer(bossExplosionSamples, 0.72f)
        } else {
            playBuffer(explosionSamples, 0.48f)
        }
    }

    fun playRescueChime() {
        if (!isEnabled || released) return
        playBuffer(rescueSamples, 0.50f)
    }

    fun playShieldPulse() {
        if (!isEnabled || released) return
        playBuffer(shieldSamples, 0.45f)
    }

    fun playOverdriveMissile() {
        if (!isEnabled || released) return
        playBuffer(missileSamples, 0.55f)
    }

    fun playPowerUp() {
        if (!isEnabled || released) return
        playBuffer(powerUpSamples, 0.45f)
    }

    fun playRailgun() {
        val now = System.currentTimeMillis()
        if (!isEnabled || released || now - lastLaserTimeMs < 85L) return
        lastLaserTimeMs = now
        playBuffer(railgunSamples, 0.34f)
    }

    fun playTeslaZap() {
        val now = System.currentTimeMillis()
        if (!isEnabled || released || now - lastLaserTimeMs < 75L) return
        lastLaserTimeMs = now
        playBuffer(teslaSamples, 0.32f)
    }

    private fun playBuffer(samples: ShortArray, gain: Float) {
        if (released || executor.isShutdown) return
        executor.execute {
            if (released) return@execute
            var track: AudioTrack? = null
            try {
                val byteCount = samples.size * 2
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteCount)
                    .build()

                track.write(samples, 0, samples.size)
                track.setVolume(gain)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 40L
                Thread.sleep(durationMs)
            } catch (_: Throwable) {
                // Ignore audio hardware contention during rapid burst SFX
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun synthesizeLaser(): ShortArray {
        val count = (sampleRate * 0.09f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 1350.0 * exp(-3.4 * t) + 260.0
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-4.8 * t) * (1.0 - exp(-90.0 * t))
            val wave = sin(phase) * 0.75 + sin(phase * 2.0) * 0.25
            out[i] = (wave * env * Short.MAX_VALUE * 0.7).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeHit(): ShortArray {
        val count = (sampleRate * 0.06f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 520.0 - 280.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.35
            val env = exp(-8.0 * t)
            val sample = (sin(phase) * 0.65 + noise) * env
            out[i] = (sample * Short.MAX_VALUE * 0.65).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeExplosion(durationSec: Float, lowBass: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var filteredNoise = 0.0
        var bassPhase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val rawNoise = Random.nextDouble() * 2.0 - 1.0
            val cutoff = 0.24 * exp(-2.2 * t) + 0.03
            filteredNoise += cutoff * (rawNoise - filteredNoise)
            val bassFreq = lowBass * (1.4 - 0.7 * t)
            bassPhase += 2.0 * PI * bassFreq / sampleRate
            val env = exp(-3.8 * t) * (1.0 - exp(-120.0 * t))
            val sample = (filteredNoise * 0.75 + sin(bassPhase) * 0.45) * env
            out[i] = (sample * Short.MAX_VALUE * 0.9).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeRescueChime(): ShortArray {
        val notes = doubleArrayOf(587.33, 783.99, 987.77, 1174.66)
        val noteLen = (sampleRate * 0.075f).toInt()
        val total = noteLen * notes.size
        val out = ShortArray(total)
        for (n in notes.indices) {
            val freq = notes[n]
            for (i in 0 until noteLen) {
                val idx = n * noteLen + i
                val t = i.toDouble() / noteLen
                val env = exp(-3.5 * t) * (1.0 - exp(-60.0 * t))
                val wave = sin(2.0 * PI * freq * i / sampleRate) * 0.8 +
                    sin(4.0 * PI * freq * i / sampleRate) * 0.2
                out[idx] = (wave * env * Short.MAX_VALUE * 0.65).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun synthesizeShieldPulse(): ShortArray {
        val count = (sampleRate * 0.26f).toInt()
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val f1 = 220.0 + 380.0 * sin(PI * t)
            val f2 = f1 * 1.5
            p1 += 2.0 * PI * f1 / sampleRate
            p2 += 2.0 * PI * f2 / sampleRate
            val env = sin(PI * t) * 0.85
            val wave = (sin(p1) * 0.6 + sin(p2) * 0.4) * env
            out[i] = (wave * Short.MAX_VALUE * 0.65).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeMissileLaunch(): ShortArray {
        val count = (sampleRate * 0.28f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var filtered = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 180.0 + 520.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val raw = Random.nextDouble() * 2.0 - 1.0
            filtered += 0.14 * (raw - filtered)
            val env = (1.0 - exp(-30.0 * t)) * exp(-2.8 * t)
            val sample = (sin(phase) * 0.45 + filtered * 0.65) * env
            out[i] = (sample * Short.MAX_VALUE * 0.8).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizePowerUp(): ShortArray {
        val count = (sampleRate * 0.22f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 440.0 + 760.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-2.5 * t) * (1.0 - exp(-50.0 * t))
            out[i] = (sin(phase) * env * Short.MAX_VALUE * 0.6).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeRailgun(): ShortArray {
        val count = (sampleRate * 0.13f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 1850.0 * exp(-5.0 * t) + 190.0
            phase += 2.0 * PI * freq / sampleRate
            val punch = sin(phase) * 0.65 + (Random.nextDouble() * 2.0 - 1.0) * 0.30
            val env = exp(-4.2 * t) * (1.0 - exp(-110.0 * t))
            out[i] = (punch * env * Short.MAX_VALUE * 0.78).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeTeslaZap(): ShortArray {
        val count = (sampleRate * 0.10f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 960.0 + 480.0 * sin(40.0 * t)
            phase += 2.0 * PI * freq / sampleRate
            val crackle = if (sin(phase) >= 0.0) 0.7 else -0.7
            val env = exp(-5.0 * t)
            out[i] = ((crackle * 0.6 + (Random.nextDouble() - 0.5) * 0.4) * env * Short.MAX_VALUE * 0.65)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    fun release() {
        released = true
        executor.shutdownNow()
    }
}
