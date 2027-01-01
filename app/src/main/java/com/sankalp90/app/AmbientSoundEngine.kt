kotlin
package com.sankalp90.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.random.Random

enum class SoundMode(val label: String) {
    OFF("Silent"),
    BROWN_NOISE("Deep Library (Brown)"),
    SOFT_RAIN("Soft Rain")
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
        audioThread = thread(start = true, name = "AmbientAudio") {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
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
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer)
                .build()

            val buffer = ShortArray(1024)
            var lastOut = 0.0
            track.play()

            while (playing) {
                for (i in buffer.indices) {
                    val white = Random.nextDouble(-1.0, 1.0)
                    val sample = if (mode == SoundMode.BROWN_NOISE) {
                        lastOut = (lastOut + (0.02 * white)) / 1.02
                        (lastOut * 3.5 * 3500).toInt()
                    } else {
                        lastOut = 0.85 * lastOut + 0.15 * white
                        (lastOut * 2200).toInt()
                    }
                    buffer[i] = sample.coerceIn(-32767, 32767).toShort()
                }
                track.write(buffer, 0, buffer.size)
            }
            track.stop()
            track.release()
        }
    }

    fun stop() {
        playing = false
        audioThread?.join(150)
        audioThread = null
        currentMode = SoundMode.OFF
    }
}
