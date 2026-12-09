package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SoundEffectsPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    private val crystalPcm: ShortArray by lazy {
        synthesizeSweep(startHz = 740.0, endHz = 1320.0, durationMs = 110, volume = 0.28f)
    }
    private val jumpPcm: ShortArray by lazy {
        synthesizeSweep(startHz = 260.0, endHz = 620.0, durationMs = 130, volume = 0.25f)
    }
    private val shieldPcm: ShortArray by lazy {
        synthesizeDualTone(freqA = 440.0, freqB = 660.0, durationMs = 200, volume = 0.28f)
    }
    private val boostPcm: ShortArray by lazy {
        synthesizeSweep(startHz = 320.0, endHz = 1480.0, durationMs = 260, volume = 0.30f)
    }
    private val shieldHitPcm: ShortArray by lazy {
        synthesizeSweep(startHz = 520.0, endHz = 140.0, durationMs = 190, volume = 0.34f)
    }
    private val crashPcm: ShortArray by lazy {
        synthesizeCrash(durationMs = 340, volume = 0.42f)
    }

    fun playCrystal() = playAsync(crystalPcm)
    fun playJump() = playAsync(jumpPcm)
    fun playShield() = playAsync(shieldPcm)
    fun playBoost() = playAsync(boostPcm)
    fun playShieldBreak() = playAsync(shieldHitPcm)
    fun playCrash() = playAsync(crashPcm)

    private fun playAsync(pcm: ShortArray) {
        if (!enabled) return
        scope.launch {
            runCatching {
                val byteSize = pcm.size * 2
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setNotificationMarkerPosition(pcm.size)
                track.setPlaybackPositionUpdateListener(
                    object : AudioTrack.OnPlaybackPositionUpdateListener {
                        override fun onMarkerReached(t: AudioTrack?) {
                            runCatching { t?.release() }
                        }

                        override fun onPeriodicNotification(t: AudioTrack?) = Unit
                    }
                )
                track.play()
            }
        }
    }

    private fun synthesizeSweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Float
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t) * (if (i < 160) i / 160.0 else 1.0)
            val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
            samples[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthesizeDualTone(
        freqA: Double,
        freqB: Double,
        durationMs: Int,
        volume: Float
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val sec = i.toDouble() / sampleRate
            val env = exp(-3.5 * t) * (if (i < 160) i / 160.0 else 1.0)
            val wave = 0.55 * sin(2.0 * PI * freqA * sec) + 0.45 * sin(2.0 * PI * freqB * sec)
            val sample = (wave * env * volume * Short.MAX_VALUE).toInt()
            samples[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthesizeCrash(durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var seed = 1337
        for (i in 0 until count) {
            val t = i.toDouble() / count
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val noise = ((seed / 2147483647.0) * 2.0 - 1.0)
            val bass = sin(2.0 * PI * (110.0 * (1.0 - t * 0.7)) * (i.toDouble() / sampleRate))
            val env = exp(-5.0 * t)
            val sample = ((noise * 0.55 + bass * 0.45) * env * volume * Short.MAX_VALUE).toInt()
            samples[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }
}
