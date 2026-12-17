package com.example.audio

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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val heartbeatPcm = synthHeartbeat()
    private val chimePcm = synthTone(freqStart = 880.0, freqEnd = 1046.0, durationSec = 0.14, gain = 0.45)
    private val greatDingPcm = synthTone(freqStart = 1174.0, freqEnd = 1568.0, durationSec = 0.22, gain = 0.55)
    private val explosionPcm = synthNoiseBurst(durationSec = 0.34, freqLow = 95.0, gain = 0.65)
    private val slashPcm = synthNoiseBurst(durationSec = 0.16, freqLow = 340.0, gain = 0.5)
    private val hitScreamPcm = synthTone(freqStart = 640.0, freqEnd = 240.0, durationSec = 0.28, gain = 0.6)
    private val palletSlamPcm = synthNoiseBurst(durationSec = 0.22, freqLow = 135.0, gain = 0.65)
    private val genDonePcm = synthChord(freqs = listOf(220.0, 330.0, 440.0, 660.0), durationSec = 0.55, gain = 0.5)
    private val hookClangPcm = synthTone(freqStart = 175.0, freqEnd = 90.0, durationSec = 0.36, gain = 0.65)
    private val bellPcm = synthChord(freqs = listOf(415.0, 622.0, 830.0), durationSec = 0.5, gain = 0.5)
    private val gateHornPcm = synthChord(freqs = listOf(110.0, 146.8, 220.0), durationSec = 0.65, gain = 0.55)

    fun playHeartbeat(intensity: Float) {
        if (soundEnabled) playPcm(heartbeatPcm, volume = (0.25f + intensity * 0.75f).coerceIn(0.2f, 1f))
        if (hapticsEnabled && intensity > 0.35f) {
            vibratePulse(durationMs = (28 + intensity * 26).toLong(), amplitude = (60 + intensity * 140).toInt())
        }
    }

    fun playSkillCheckWarning() {
        if (soundEnabled) playPcm(chimePcm, 0.75f)
    }

    fun playSkillCheckGreat() {
        if (soundEnabled) playPcm(greatDingPcm, 0.85f)
        if (hapticsEnabled) vibratePulse(25, 110)
    }

    fun playSkillCheckGood() {
        if (soundEnabled) playPcm(chimePcm, 0.55f)
    }

    fun playExplosion() {
        if (soundEnabled) playPcm(explosionPcm, 0.9f)
        if (hapticsEnabled) vibratePulse(90, 220)
    }

    fun playSlash() {
        if (soundEnabled) playPcm(slashPcm, 0.7f)
    }

    fun playHit() {
        if (soundEnabled) playPcm(hitScreamPcm, 0.9f)
        if (hapticsEnabled) vibratePulse(110, 240)
    }

    fun playPalletSlam() {
        if (soundEnabled) playPcm(palletSlamPcm, 0.85f)
        if (hapticsEnabled) vibratePulse(60, 180)
    }

    fun playGeneratorComplete() {
        if (soundEnabled) playPcm(genDonePcm, 0.85f)
        if (hapticsEnabled) vibratePulse(70, 160)
    }

    fun playHookClang() {
        if (soundEnabled) playPcm(hookClangPcm, 0.9f)
        if (hapticsEnabled) vibratePulse(120, 230)
    }

    fun playWailingBell() {
        if (soundEnabled) playPcm(bellPcm, 0.8f)
    }

    fun playGateHorn() {
        if (soundEnabled) playPcm(gateHornPcm, 0.9f)
    }

    private fun vibratePulse(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun playPcm(samples: ShortArray, volume: Float) {
        scope.launch {
            runCatching {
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()
                track.write(samples, 0, samples.size)
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                val sleepMs = (samples.size * 1000L / sampleRate) + 40L
                kotlinx.coroutines.delay(sleepMs)
                track.release()
            }
        }
    }

    private fun synthHeartbeat(): ShortArray {
        val len = (sampleRate * 0.28).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val beat1 = exp(-t * 36.0) * sin(2.0 * PI * 54.0 * t)
            val dt2 = (t - 0.12).coerceAtLeast(0.0)
            val beat2 = if (t >= 0.12) 0.72 * exp(-dt2 * 40.0) * sin(2.0 * PI * 48.0 * dt2) else 0.0
            out[i] = ((beat1 + beat2) * Short.MAX_VALUE * 0.85).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthTone(freqStart: Double, freqEnd: Double, durationSec: Double, gain: Double): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val out = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val progress = i.toDouble() / len
            val freq = freqStart + (freqEnd - freqStart) * progress
            val env = (1.0 - progress) * exp(-progress * 2.5)
            phase += 2.0 * PI * freq / sampleRate
            val s = sin(phase) * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthChord(freqs: List<Double>, durationSec: Double, gain: Double): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / len
            val env = exp(-progress * 3.2)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            val s = (sum / freqs.size) * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthNoiseBurst(durationSec: Double, freqLow: Double, gain: Double): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val out = ShortArray(len)
        val rng = Random(42)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / len
            val env = exp(-progress * 5.0)
            val thump = sin(2.0 * PI * freqLow * t)
            val noise = rng.nextDouble(-1.0, 1.0)
            val s = (thump * 0.6 + noise * 0.4) * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
