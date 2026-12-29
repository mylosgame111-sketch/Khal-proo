package com.gameboost.engine

import android.media.*
import kotlinx.coroutines.*
import kotlin.concurrent.thread

/**
 * Voice Changer Engine — Real-time pitch shift.
 *
 * ⚠️ सीमा: यो mic → process → speaker/headphone मा मात्र काम गर्छ।
 * गेमको voice chat (जस्तै PUBG/Free Fire) मा सिधै लागू गर्न
 * root + virtual audio driver चाहिन्छ। यो स्टान्डअलोन demo हो।
 *
 * प्रयोग: "Voice Test" बटन थिच्नुहोस्, कुरा गर्नुहोस्, headphone/speaker
 * मा pitch-shifted आवाज सुन्नुहोस्।
 */
object VoiceChangerEngine {
    private const val SR = 16000
    private const val CH = AudioFormat.CHANNEL_IN_MONO
    private const val ENC = AudioFormat.ENCODING_PCM_16BIT

    private var running = false
    private var thread: Thread? = null
    var pitch = 1.0f  // 0.5 = deep, 2.0 = chipmunk
    var isActive = false; private set

    fun start(): Boolean {
        if (isActive) return true
        val minBuf = AudioRecord.getMinBufferSize(SR, CH, ENC)
        val record = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, SR, CH, ENC, minBuf * 2)
        } catch (t: Throwable) { return false }

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(ENC)
                        .setSampleRate(SR)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (t: Throwable) { record.release(); return false }

        running = true
        isActive = true
        thread = thread(name = "VoiceChanger") {
            try {
                record.startRecording()
                track.play()
                val buf = ShortArray(minBuf)
                while (running) {
                    val n = record.read(buf, 0, buf.size)
                    if (n <= 0) continue
                    val out = pitchShift(buf.copyOf(n), pitch)
                    track.write(out, 0, out.size)
                }
            } catch (t: Throwable) { /* ignore */ }
            finally {
                try { record.stop(); record.release() } catch (_: Throwable) {}
                try { track.stop(); track.release() } catch (_: Throwable) {}
            }
        }
        return true
    }

    fun stop() {
        running = false
        isActive = false
        thread?.join(500)
        thread = null
    }

    /** Linear interpolation resampling — pitch shift */
    private fun pitchShift(input: ShortArray, p: Float): ShortArray {
        if (p == 1f || input.isEmpty()) return input
        val outSize = (input.size / p).toInt().coerceAtLeast(1)
        val out = ShortArray(outSize)
        for (i in 0 until outSize) {
            val src = i * p
            val i0 = src.toInt()
            val frac = src - i0
            val s0 = if (i0 < input.size) input[i0].toFloat() else 0f
            val s1 = if (i0 + 1 < input.size) input[i0 + 1].toFloat() else 0f
            out[i] = (s0 + (s1 - s0) * frac).toInt().coerceIn(-32768, 32767).toShort()
        }
        return out
    }
}
