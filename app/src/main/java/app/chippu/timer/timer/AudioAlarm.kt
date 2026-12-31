package app.chippu.timer.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AudioAlarm(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var activeTrack: AudioTrack? = null

    private val beepPcm: ShortArray by lazy { generateSquareBeep() }

    private val beepRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            playBeep()
            handler.postDelayed(this, BEEP_INTERVAL_MS)
        }
    }

    fun start(playSound: Boolean = true) {
        if (running) return
        running = true
        vibratePulse()
        if (playSound) {
            handler.post(beepRunnable)
        }
    }

    fun stop() {
        running = false
        handler.removeCallbacks(beepRunnable)
        releaseTrack()
    }

    private fun playBeep() {
        try {
            releaseTrack()
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val byteCount = beepPcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, byteCount))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(beepPcm, 0, beepPcm.size)
            track.play()
            activeTrack = track
        } catch (_: Throwable) {
            // Ignore if audio hardware is unavailable
        }
    }

    private fun releaseTrack() {
        try {
            activeTrack?.stop()
            activeTrack?.release()
        } catch (_: Throwable) {
        } finally {
            activeTrack = null
        }
    }

    private fun vibratePulse() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            val timings = longArrayOf(0, 180, 120, 180, 120, 180, 120, 220)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } catch (_: Throwable) {
        }
    }

    private fun generateSquareBeep(): ShortArray {
        val sampleCount = (SAMPLE_RATE * BEEP_DURATION_SEC).toInt()
        val samples = ShortArray(sampleCount)
        val period = SAMPLE_RATE.toDouble() / BEEP_FREQ_HZ
        val amp = (Short.MAX_VALUE * 0.22).toInt()
        for (i in 0 until sampleCount) {
            val phase = (i % period) / period
            val fade = if (i > sampleCount - 200) (sampleCount - i) / 200.0 else 1.0
            val raw = if (phase < 0.5) amp else -amp
            samples[i] = (raw * fade).toInt().toShort()
        }
        return samples
    }

    private companion object {
        const val SAMPLE_RATE = 22050
        const val BEEP_FREQ_HZ = 880.0
        const val BEEP_DURATION_SEC = 0.11
        const val BEEP_INTERVAL_MS = 500L
    }
}
