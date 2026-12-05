package com.geekhub.peekscope.ui

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicBoolean

/** 实时麦克风音量表：只把振幅显示出来，不录音、不落盘、不上传。 */
class AudioMeter(private val ctx: Context, private val onLevel: (Int) -> Unit) {

    private val rate = 44100
    private val bufSize = AudioRecord.getMinBufferSize(
        rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(4096)

    private val running = AtomicBoolean(false)
    private var thread: Thread? = null

    val isRunning: Boolean get() = running.get()

    fun start(): Boolean {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!running.compareAndSet(false, true)) return true

        thread = Thread {
            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC, rate,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize
                )
                recorder.startRecording()
                val buf = ShortArray(bufSize / 2)
                while (running.get()) {
                    val n = recorder.read(buf, 0, buf.size)
                    if (n <= 0) continue
                    var max = 0
                    for (i in 0 until n) {
                        val a = kotlin.math.abs(buf[i].toInt())
                        if (a > max) max = a
                    }
                    val level = (max / 32768f * 100f).toInt().coerceIn(0, 100)
                    onLevel(level)
                    Thread.sleep(70)
                }
            } catch (_: Throwable) {
            } finally {
                try { recorder?.stop() } catch (_: Throwable) {}
                recorder?.release()
            }
        }.also { it.start() }
        return true
    }

    fun stop() {
        running.set(false)
        thread = null
        onLevel(0)
    }
}
