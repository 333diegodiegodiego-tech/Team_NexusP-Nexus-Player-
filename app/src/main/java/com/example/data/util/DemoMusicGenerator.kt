package com.example.data.util

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

object DemoMusicGenerator {

    fun generateSynthWav(context: Context, fileName: String, type: Int): File {
        val dir = File(context.filesDir, "sample_music")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        if (file.exists() && file.length() > 0) return file

        val sampleRate = 22050
        val durationSeconds = 12
        val numSamples = sampleRate * durationSeconds
        val bitsPerSample = 16
        val byteRate = sampleRate * 1 * (bitsPerSample / 8)
        val blockAlign = 1 * (bitsPerSample / 8)
        val subChunk2Size = numSamples * 1 * (bitsPerSample / 8)
        val chunkSize = 36 + subChunk2Size

        FileOutputStream(file).use { out ->
            // RIFF header
            out.write("RIFF".toByteArray())
            out.write(intToByteArray(chunkSize))
            out.write("WAVE".toByteArray())
            
            // fmt chunk
            out.write("fmt ".toByteArray())
            out.write(intToByteArray(16)) // Subchunk1Size
            out.write(shortToByteArray(1)) // AudioFormat (1 = PCM)
            out.write(shortToByteArray(1)) // NumChannels (1 = Mono)
            out.write(intToByteArray(sampleRate))
            out.write(intToByteArray(byteRate))
            out.write(shortToByteArray(blockAlign.toShort()))
            out.write(shortToByteArray(bitsPerSample.toShort()))
            
            // data chunk
            out.write("data".toByteArray())
            out.write(intToByteArray(subChunk2Size))

            // Synthesize raw PCM data based on theme
            val buffer = ByteBuffer.allocate(subChunk2Size)
            buffer.order(ByteOrder.LITTLE_ENDIAN)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var sampleValue = 0.0

                when (type) {
                    1 -> { // Retro Arcade Chiptune
                        val beat = (t * 4).toInt() // 4 notes per second
                        val freq = when (beat % 4) {
                            0 -> 261.63 // C4
                            1 -> 329.63 // E4
                            2 -> 392.00 // G4
                            3 -> 523.25 // C5
                            else -> 261.63
                        }
                        // Modulated Square wave with decay envelope
                        val angle = 2.0 * Math.PI * freq * t
                        val square = if (sin(angle) >= 0.0) 0.25 else -0.25
                        val decay = (1.0 - (t % 0.25) / 0.25)
                        sampleValue = square * decay
                    }
                    2 -> { // Zen Ambient Pad
                        val freq1 = 220.0 + 8.0 * sin(2.0 * Math.PI * 0.2 * t)
                        val freq2 = 277.18 + 4.0 * sin(2.0 * Math.PI * 0.15 * t)
                        val freq3 = 329.63 + 2.0 * sin(2.0 * Math.PI * 0.1 * t)
                        val val1 = sin(2.0 * Math.PI * freq1 * t)
                        val val2 = sin(2.0 * Math.PI * freq2 * t)
                        val val3 = sin(2.0 * Math.PI * freq3 * t)
                        sampleValue = 0.15 * val1 + 0.1 * val2 + 0.1 * val3
                    }
                    3 -> { // Techno Pulse Beat
                        val freqBase = 60.0 // Low beat
                        val beatTime = t % 0.5
                        val kick = sin(2.0 * Math.PI * freqBase * t) * Math.exp(-12.0 * beatTime)
                        
                        // Hi-hat sizzle
                        val hatTime = (t + 0.25) % 0.5
                        val hatNoise = if (hatTime < 0.06) {
                            (Math.random() * 2.0 - 1.0) * Math.exp(-35.0 * hatTime) * 0.12
                        } else 0.0
                        
                        sampleValue = kick * 0.4 + hatNoise
                    }
                }

                val sValue = (sampleValue.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                buffer.putShort(sValue)
            }

            out.write(buffer.array())
        }
        return file
    }

    private fun intToByteArray(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte()
        )
    }

    private fun shortToByteArray(value: Short): ByteArray {
        return byteArrayOf(
            (value.toInt() and 0xFF).toByte(),
            ((value.toInt() shr 8) and 0xFF).toByte()
        )
    }
}
