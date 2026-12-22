package com.ace.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

object SoundFx {
    fun play(ctx: Context, kind: String) {
        try {
            Thread {
                try {
                    val notes: List<Pair<Double, Int>> = when (kind) {
                        "level" -> listOf(523.25 to 100, 659.25 to 100, 783.99 to 100, 1046.5 to 220)
                        "gate" -> listOf(392.0 to 130, 587.33 to 220)
                        else -> listOf(587.33 to 110, 880.0 to 200)
                    }
                    val rate = 22050
                    val samples = ArrayList<Short>()
                    for (note in notes) {
                        val freq = note.first
                        val n = rate * note.second / 1000
                        for (i in 0 until n) {
                            val env = kotlin.math.min(1.0, kotlin.math.min(i / 400.0, (n - i) / 400.0))
                            val v = kotlin.math.sin(2.0 * Math.PI * freq * i / rate)
                            samples.add((v * env * 7000).toInt().toShort())
                        }
                    }
                    val bytes = ByteArray(samples.size * 2)
                    for (i in samples.indices) {
                        val s = samples[i].toInt()
                        bytes[i * 2] = (s and 0xFF).toByte()
                        bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                    }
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
                                .setSampleRate(rate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(bytes.size)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(bytes, 0, bytes.size)
                    track.play()
                    val totalMs = notes.sumOf { it.second } + 250
                    Thread.sleep(totalMs.toLong())
                    try { track.stop() } catch (_: Throwable) {}
                    track.release()
                } catch (_: Throwable) {
                }
            }.start()
        } catch (_: Throwable) {
        }
    }
}
