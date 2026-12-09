package com.example.clone.edit

import android.content.Context
import android.graphics.ColorMatrix
import android.net.Uri
import com.example.clone.model.ColorAdjustments
import com.example.clone.model.FilterPreset
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object EditorEffectsHelper {

    fun buildCombinedColorMatrix(
        filter: FilterPreset,
        adjustments: ColorAdjustments
    ): ColorMatrix {
        val result = ColorMatrix()

        // 1. Filter preset matrix interpolated by intensity
        if (filter.id != "none" && filter.intensity > 0f) {
            val presetMatrix = createPresetMatrix(filter.id)
            val blended = lerpColorMatrix(ColorMatrix(), presetMatrix, filter.intensity.coerceIn(0f, 1f))
            result.postConcat(blended)
        }

        // 2. Saturation (-100..100)
        if (adjustments.saturation != 0f) {
            val satMatrix = ColorMatrix()
            val sat = (1f + adjustments.saturation / 100f).coerceIn(0f, 2.5f)
            satMatrix.setSaturation(sat)
            result.postConcat(satMatrix)
        }

        // 3. Exposure (-100..100)
        if (adjustments.exposure != 0f) {
            val expScale = 2f.pow(adjustments.exposure / 100f).coerceIn(0.25f, 3.0f)
            val expMatrix = ColorMatrix(
                floatArrayOf(
                    expScale, 0f, 0f, 0f, 0f,
                    0f, expScale, 0f, 0f, 0f,
                    0f, 0f, expScale, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(expMatrix)
        }

        // 4. Contrast (-100..100) + subtle sharpen clarity boost (0..100)
        val combinedContrast = adjustments.contrast + (adjustments.sharpen * 0.2f)
        if (combinedContrast != 0f) {
            val scale = (1f + combinedContrast / 100f).coerceIn(0.1f, 2.5f)
            val translate = (-0.5f * scale + 0.5f) * 255f
            val contrastMatrix = ColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(contrastMatrix)
        }

        // 5. Brightness (-100..100)
        if (adjustments.brightness != 0f) {
            val shift = adjustments.brightness * 1.25f
            val brightMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, shift,
                    0f, 1f, 0f, 0f, shift,
                    0f, 0f, 1f, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(brightMatrix)
        }

        return result
    }

    private fun createPresetMatrix(filterId: String): ColorMatrix {
        return when (filterId) {
            "vivid" -> ColorMatrix().apply {
                setSaturation(1.45f)
                postConcat(contrastScaleMatrix(1.12f))
            }
            "vintage" -> ColorMatrix(
                floatArrayOf(
                    0.95f, 0.15f, 0.05f, 0f, 12f,
                    0.05f, 0.88f, 0.08f, 0f, 8f,
                    0.02f, 0.10f, 0.72f, 0f, 2f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply {
                val sat = ColorMatrix().apply { setSaturation(0.7f) }
                postConcat(sat)
            }
            "cinematic" -> ColorMatrix(
                floatArrayOf(
                    1.08f, 0f, 0f, 0f, -6f,
                    0f, 1.02f, 0.04f, 0f, -2f,
                    0f, 0.06f, 1.12f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply {
                postConcat(contrastScaleMatrix(1.15f))
            }
            "bw" -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(contrastScaleMatrix(1.15f))
            }
            "warm" -> ColorMatrix(
                floatArrayOf(
                    1.14f, 0f, 0f, 0f, 8f,
                    0f, 1.04f, 0f, 0f, 3f,
                    0f, 0f, 0.86f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            "cool" -> ColorMatrix(
                floatArrayOf(
                    0.88f, 0f, 0f, 0f, -4f,
                    0f, 1.02f, 0f, 0f, 2f,
                    0f, 0f, 1.16f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            "retro_film" -> ColorMatrix(
                floatArrayOf(
                    1.02f, 0.08f, 0f, 0f, 14f,
                    0.02f, 0.96f, 0.06f, 0f, 10f,
                    0f, 0.05f, 0.82f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply {
                val sat = ColorMatrix().apply { setSaturation(0.8f) }
                postConcat(sat)
            }
            "cyberpunk" -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0f, 0.08f, 0f, 4f,
                    0f, 0.86f, 0.06f, 0f, -4f,
                    0.08f, 0.04f, 1.24f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply {
                val sat = ColorMatrix().apply { setSaturation(1.3f) }
                postConcat(sat)
                postConcat(contrastScaleMatrix(1.16f))
            }
            else -> ColorMatrix()
        }
    }

    private fun contrastScaleMatrix(scale: Float): ColorMatrix {
        val translate = (-0.5f * scale + 0.5f) * 255f
        return ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private fun lerpColorMatrix(from: ColorMatrix, to: ColorMatrix, t: Float): ColorMatrix {
        val a = from.array
        val b = to.array
        val out = FloatArray(20) { i -> a[i] + (b[i] - a[i]) * t }
        return ColorMatrix(out)
    }
}

object PresetAudioGenerator {

    private const val SAMPLE_RATE = 22050
    private const val DURATION_SECONDS = 8

    fun ensurePresetAudioUri(context: Context, trackTitle: String): String {
        val safeName = trackTitle.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        val dir = File(context.cacheDir, "preset_music").apply { mkdirs() }
        val outFile = File(dir, "$safeName.wav")
        if (!outFile.exists() || outFile.length() < 1024) {
            val samples = generateLoopSamples(trackTitle)
            writeWavFile(outFile, samples)
        }
        return Uri.fromFile(outFile).toString()
    }

    private fun generateLoopSamples(trackTitle: String): ShortArray {
        val totalSamples = SAMPLE_RATE * DURATION_SECONDS
        val buffer = ShortArray(totalSamples)

        val patternType = when {
            trackTitle.contains("Pop", ignoreCase = true) -> 0
            trackTitle.contains("LoFi", ignoreCase = true) -> 1
            else -> 2
        }

        val chordFreqs = when (patternType) {
            0 -> arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00), // C
                doubleArrayOf(392.00, 493.88, 587.33), // G
                doubleArrayOf(220.00, 261.63, 329.63), // Am
                doubleArrayOf(349.23, 440.00, 523.25)  // F
            )
            1 -> arrayOf(
                doubleArrayOf(220.00, 261.63, 329.63, 392.00), // Am7
                doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
                doubleArrayOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 349.23)  // G7
            )
            else -> arrayOf(
                doubleArrayOf(293.66, 369.99, 440.00), // D
                doubleArrayOf(220.00, 277.18, 329.63), // A
                doubleArrayOf(246.94, 293.66, 369.99), // Bm
                doubleArrayOf(196.00, 246.94, 293.66)  // G
            )
        }

        val bpm = when (patternType) {
            0 -> 120.0
            1 -> 75.0
            else -> 90.0
        }
        val beatSec = 60.0 / bpm

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val chordIdx = ((t / 2.0).toInt()) % chordFreqs.size
            val chord = chordFreqs[chordIdx]
            val barBeat = ((t / beatSec).toInt()) % 4

            var sample = 0.0

            // Pad / chord layer
            val chordLocalT = t % 2.0
            val padEnv = (1.0 - exp(-chordLocalT * 8.0)) * exp(-chordLocalT * 0.4)
            for (freq in chord) {
                sample += sin(2.0 * PI * freq * t) * 0.14 * padEnv
            }

            // Pluck / arpeggio melody
            val stepSec = beatSec / 2.0
            val stepIdx = ((t / stepSec).toInt()) % chord.size
            val stepLocalT = t % stepSec
            val pluckFreq = chord[stepIdx] * 2.0
            val pluckEnv = exp(-stepLocalT * 9.0)
            sample += sin(2.0 * PI * pluckFreq * t) * 0.18 * pluckEnv

            // Soft kick on beats 0 & 2 for Pop / LoFi
            if (patternType != 2 && (barBeat == 0 || barBeat == 2)) {
                val kickT = t % beatSec
                if (kickT < 0.14) {
                    val kickFreq = 110.0 * exp(-kickT * 22.0) + 42.0
                    val kickEnv = exp(-kickT * 24.0)
                    sample += sin(2.0 * PI * kickFreq * kickT) * 0.35 * kickEnv
                }
            } else if (patternType == 0 && (barBeat == 1 || barBeat == 3)) {
                // Soft snare/tick on beats 1 & 3
                val tickT = t % beatSec
                if (tickT < 0.06) {
                    val env = exp(-tickT * 50.0)
                    val pseudoNoise = sin(2.0 * PI * 1850.0 * t) * sin(2.0 * PI * 3170.0 * t)
                    sample += pseudoNoise * 0.15 * env
                }
            }

            val clamped = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
            buffer[i] = clamped
        }
        return buffer
    }

    private fun writeWavFile(file: File, samples: ShortArray) {
        val sampleRate = SAMPLE_RATE
        val byteDataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + byteDataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(byteDataSize)
        }

        val pcmBytes = ByteBuffer.allocate(byteDataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcmBytes.putShort(s)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(pcmBytes.array())
        }
    }
}
