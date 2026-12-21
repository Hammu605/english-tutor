package com.hammu605.englishtutor.util

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.hammu605.englishtutor.data.VoiceProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Lightweight on-device acoustic voiceprint helper.
 * Records short PCM samples and computes a 6-dimension normalized acoustic signature:
 * [estimatedPitchNorm, zcrNorm, energyVariance, lowMidRatio, midHighRatio, voicedRatio]
 */
object VoicePrintManager {

    private const val SAMPLE_RATE = 16000
    private const val RECORD_DURATION_MS = 2200L

    sealed class MatchResult {
        data class KnownSpeaker(val profile: VoiceProfile, val similarity: Float) : MatchResult()
        data class UnknownOtherSpeaker(val similarity: Float) : MatchResult()
        object NoProfiles : MatchResult()
    }

    @SuppressLint("MissingPermission")
    suspend fun recordVoiceSample(outWavFile: File? = null): Result<List<Float>> = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            return@withContext Result.failure(IllegalStateException("Audio recording not supported on this device."))
        }
        val targetSamples = (SAMPLE_RATE * (RECORD_DURATION_MS / 1000.0)).toInt()
        val buffer = ShortArray(targetSamples)
        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuf * 2, 8192)
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                return@withContext Result.failure(IllegalStateException("Could not initialize microphone."))
            }
            recorder.startRecording()
            var readTotal = 0
            while (readTotal < targetSamples) {
                val read = recorder.read(buffer, readTotal, minOf(1024, targetSamples - readTotal))
                if (read > 0) readTotal += read else break
            }
            recorder.stop()
            val features = extractFeatures(buffer, readTotal)
            if (features == null) {
                Result.failure(IllegalStateException("Voice was too quiet. Please speak clearly closer to the mic."))
            } else {
                if (outWavFile != null && readTotal > 0) {
                    writeWavFile(outWavFile, buffer, readTotal, SAMPLE_RATE)
                }
                Result.success(features)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun averageFeatures(samples: List<List<Float>>): List<Float> {
        if (samples.isEmpty()) return emptyList()
        val dims = samples.first().size
        return List(dims) { d ->
            samples.map { it.getOrElse(d) { 0f } }.average().toFloat()
        }
    }

    fun matchVoice(
        sample: List<Float>,
        profiles: List<VoiceProfile>,
        threshold: Float = 0.86f
    ): MatchResult {
        if (profiles.isEmpty()) return MatchResult.NoProfiles
        var bestProfile: VoiceProfile? = null
        var bestSim = -1f
        for (p in profiles) {
            val sim = cosineSimilarity(sample, p.features)
            if (sim > bestSim) {
                bestSim = sim
                bestProfile = p
            }
        }
        return if (bestProfile != null && bestSim >= threshold) {
            MatchResult.KnownSpeaker(bestProfile, bestSim)
        } else {
            MatchResult.UnknownOtherSpeaker(bestSim.coerceAtLeast(0f))
        }
    }

    private fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom <= 1e-6f) 0f else (dot / denom).coerceIn(0f, 1f)
    }

    private fun extractFeatures(samples: ShortArray, count: Int): List<Float>? {
        if (count < 4000) return null
        val frameSize = 400
        val frames = count / frameSize
        val frameRms = FloatArray(frames)
        var zcrSum = 0f
        var lowSum = 0f
        var midSum = 0f
        var highSum = 0f
        var voicedCount = 0

        for (f in 0 until frames) {
            val start = f * frameSize
            var sq = 0.0
            var crossings = 0
            var prev = samples[start].toFloat()
            var d1Sum = 0f
            var d2Sum = 0f
            for (i in 1 until frameSize) {
                val cur = samples[start + i].toFloat()
                sq += (cur * cur).toDouble()
                if ((cur >= 0 && prev < 0) || (cur < 0 && prev >= 0)) crossings++
                val diff = abs(cur - prev)
                d1Sum += diff
                if (i >= 2) {
                    val prev2 = samples[start + i - 2].toFloat()
                    d2Sum += abs(cur - 2 * prev + prev2)
                }
                prev = cur
            }
            val rms = sqrt(sq / frameSize).toFloat() / 32768f
            frameRms[f] = rms
            if (rms > 0.015f) {
                voicedCount++
                zcrSum += crossings.toFloat() / frameSize
                lowSum += rms
                midSum += (d1Sum / frameSize) / 32768f
                highSum += (d2Sum / frameSize) / 32768f
            }
        }

        if (voicedCount < 5) return null

        val meanRms = frameRms.average().toFloat().coerceAtLeast(1e-5f)
        val varRms = frameRms.map { (it - meanRms) * (it - meanRms) }.average().toFloat()
        val zcrNorm = (zcrSum / voicedCount).coerceIn(0f, 0.5f) * 2f
        val voicedRatio = (voicedCount.toFloat() / frames).coerceIn(0f, 1f)
        val midLowRatio = (midSum / (lowSum + 1e-5f)).coerceIn(0f, 2f) / 2f
        val highMidRatio = (highSum / (midSum + 1e-5f)).coerceIn(0f, 2f) / 2f
        val pitchNorm = estimatePitchNormalized(samples, count)

        return listOf(
            pitchNorm,
            zcrNorm,
            (sqrt(varRms) / meanRms).coerceIn(0f, 2f) / 2f,
            midLowRatio,
            highMidRatio,
            voicedRatio
        )
    }

    private fun estimatePitchNormalized(samples: ShortArray, count: Int): Float {
        // Simple autocorrelation across human pitch range (80Hz..350Hz at 16kHz -> lag 45..200)
        val start = count / 4
        val win = minOf(2048, count - start - 220)
        if (win <= 256) return 0.5f
        var bestLag = 100
        var bestCorr = -1.0
        for (lag in 45..200 step 2) {
            var corr = 0.0
            for (i in 0 until win step 2) {
                corr += samples[start + i].toDouble() * samples[start + i + lag].toDouble()
            }
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }
        val hz = SAMPLE_RATE.toFloat() / bestLag
        return ((hz - 80f) / 270f).coerceIn(0f, 1f)
    }

    private fun writeWavFile(outFile: File, pcm: ShortArray, sampleCount: Int, sampleRate: Int) {
        try {
            outFile.parentFile?.mkdirs()
            val dataBytes = sampleCount * 2
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + dataBytes)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16)
                putShort(1) // PCM
                putShort(1) // Mono
                putInt(sampleRate)
                putInt(sampleRate * 2)
                putShort(2)
                putShort(16)
                put("data".toByteArray())
                putInt(dataBytes)
            }
            FileOutputStream(outFile).use { fos ->
                fos.write(header.array())
                val byteBuf = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until sampleCount) byteBuf.putShort(pcm[i])
                fos.write(byteBuf.array())
            }
        } catch (_: Exception) {
        }
    }
}
