package com.lumina.schedule.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes an iOS UIPickerView-style crisp mechanical "tick" sound in memory,
 * plays it with zero latency via SoundPool, and pairs it with subtle CLOCK_TICK haptics
 * while respecting the device's ringer/silent mode.
 */
object WheelTickFeedback {
    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var soundId: Int = 0

    @Volatile
    private var loaded: Boolean = false

    fun warmUp(context: Context) {
        if (soundPool != null) return
        synchronized(this) {
            if (soundPool != null) return
            val appCtx = context.applicationContext
            val wavFile = ensureTickWavFile(appCtx) ?: return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0 && sampleId == soundId) {
                    loaded = true
                }
            }
            soundId = pool.load(wavFile.absolutePath, 1)
            soundPool = pool
        }
    }

    fun playTick(context: Context, view: View) {
        warmUp(context)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        when (ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> {
                if (loaded && soundId != 0) {
                    soundPool?.play(soundId, 0.36f, 0.36f, 1, 0, 1.0f)
                }
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            AudioManager.RINGER_MODE_VIBRATE -> {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            AudioManager.RINGER_MODE_SILENT -> {
                // Respect silent mode completely
            }
        }
    }

    /**
     * Generates a crisp ~7ms damped wood/mechanical click (44.1kHz, 16-bit mono WAV).
     */
    private fun ensureTickWavFile(context: Context): File? {
        return runCatching {
            val file = File(context.cacheDir, "lumina_wheel_tick_v1.wav")
            if (file.exists() && file.length() > 44) return file

            val sampleRate = 44100
            val numSamples = 320 // ~7.2ms crisp impulse
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                // Sharp attack + fast exponential decay for crisp iOS-like mechanical tick
                val attack = (i / 10.0).coerceAtMost(1.0)
                val decay = exp(-t * 680.0)
                val tone = 0.65 * sin(2.0 * PI * 1950.0 * t) +
                    0.35 * sin(2.0 * PI * 3800.0 * t)
                val sample = (tone * attack * decay * Short.MAX_VALUE * 0.72).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }

            val dataSize = numSamples * 2
            val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
            buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
            buffer.putInt(36 + dataSize)
            buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
            buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
            buffer.putInt(16) // PCM chunk size
            buffer.putShort(1) // AudioFormat = PCM
            buffer.putShort(1) // NumChannels = Mono
            buffer.putInt(sampleRate)
            buffer.putInt(sampleRate * 2) // ByteRate
            buffer.putShort(2) // BlockAlign
            buffer.putShort(16) // BitsPerSample
            buffer.put("data".toByteArray(Charsets.US_ASCII))
            buffer.putInt(dataSize)
            for (s in pcm) {
                buffer.putShort(s)
            }

            FileOutputStream(file).use { it.write(buffer.array()) }
            file
        }.getOrNull()
    }
}
