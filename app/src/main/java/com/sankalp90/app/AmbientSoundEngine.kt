package com.sankalp90.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoundMode(val label: String) {
    OFF("Silent"),
    DEEP_LIBRARY("Library Hum"),
    SOFT_RAIN(" Gentle Rain"),
    ALPHA_WAVES("40Hz Focus")
}

object AmbientSoundEngine {
    @Volatile
    private var playing = false
    private var audioThread: Thread? = null
    var currentMode: SoundMode = SoundMode.OFF
        private set

    fun setMode(mode: SoundMode) {
        stop()
        currentMode = mode
        if (mode != SoundMode.OFF) {
            start(mode)
        }
    }

    private fun start(mode: SoundMode) {
        playing = true
        audioThread = thread(start = true, name = "SankalpDSP") {
            val sampleRate = 44100
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer)
                .build()

            val frames = 1024
            val stereoBuffer = ShortArray(frames * 2)

            // Cascaded 4-pole low-pass filter states (eliminates harsh FM hiss!)
            var lp1 = 0.0
            var lp2 = 0.0
            var lp3 = 0.0
            var dropEnv = 0.0
            var dropFreq = 900.0
            var phaseL = 0.0
            var phaseR = 0.0
            var phaseSub = 0.0
            var fadeIn = 0.0

            track.play()

            while (playing) {
                for (i in 0 until frames) {
                    if (fadeIn < 1.0) fadeIn += 0.00005

                    var leftSample = 0.0
                    var rightSample = 0.0

                    when (mode) {
                        SoundMode.DEEP_LIBRARY -> {
                            // Ultra-warm AC/Library room rumble (4-stage low-pass < 180Hz)
                            val w = Random.nextDouble(-1.0, 1.0)
                            lp1 += 0.018 * (w - lp1)
                            lp2 += 0.018 * (lp1 - lp2)
                            lp3 += 0.018 * (lp2 - lp3)
                            phaseSub += (2.0 * PI * 65.0) / sampleRate
                            if (phaseSub > 2.0 * PI) phaseSub -= 2.0 * PI
                            val warmSub = sin(phaseSub) * 0.04
                            val out = (lp3 * 1.8 + warmSub) * fadeIn
                            leftSample = out
                            rightSample = out * 0.98
                        }

                        SoundMode.SOFT_RAIN -> {
                            // Warm Pink-Filtered Rain Bed + Occasional Soft Water Droplets
                            val w = Random.nextDouble(-1.0, 1.0)
                            lp1 += 0.065 * (w - lp1)
                            lp2 += 0.055 * (lp1 - lp2)
                            lp3 += 0.045 * (lp2 - lp3)

                            if (dropEnv < 0.001 && Random.nextDouble() < 0.00035) {
                                dropEnv = Random.nextDouble(0.04, 0.10)
                                dropFreq = Random.nextDouble(650.0, 1350.0)
                            }
                            phaseSub += (2.0 * PI * dropFreq) / sampleRate
                            if (phaseSub > 2.0 * PI) phaseSub -= 2.0 * PI
                            val droplet = sin(phaseSub) * dropEnv
                            dropEnv *= 0.9965

                            val bed = lp3 * 0.75
                            leftSample = (bed + droplet) * fadeIn
                            rightSample = (bed * 0.96 + droplet * 0.7) * fadeIn
                        }

                        SoundMode.ALPHA_WAVES -> {
                            // Pure Sine Binaural Focus Drone (200Hz Left, 210Hz Right = 10Hz Alpha Flow + 100Hz Warm Pad)
                            phaseL += (2.0 * PI * 200.0) / sampleRate
                            phaseR += (2.0 * PI * 210.0) / sampleRate
                            phaseSub += (2.0 * PI * 100.0) / sampleRate
                            if (phaseL > 2.0 * PI) phaseL -= 2.0 * PI
                            if (phaseR > 2.0 * PI) phaseR -= 2.0 * PI
                            if (phaseSub > 2.0 * PI) phaseSub -= 2.0 * PI

                            val sub = sin(phaseSub) * 0.09
                            leftSample = (sin(phaseL) * 0.13 + sub) * fadeIn
                            rightSample = (sin(phaseR) * 0.13 + sub) * fadeIn
                        }

                        SoundMode.OFF -> {}
                    }

                    val lInt = (leftSample * 14000).toInt().coerceIn(-32767, 32767)
                    val rInt = (rightSample * 14000).toInt().coerceIn(-32767, 32767)
                    stereoBuffer[i * 2] = lInt.toShort()
                    stereoBuffer[i * 2 + 1] = rInt.toShort()
                }
                track.write(stereoBuffer, 0, stereoBuffer.size)
            }

            try {
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }
    }

    fun stop() {
        playing = false
        audioThread?.join(180)
        audioThread = null
        currentMode = SoundMode.OFF
    }
}
