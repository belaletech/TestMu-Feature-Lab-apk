package com.belaletech.testmufeaturelab

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Listens to the microphone and shows a live level meter. With TestMu AI audio injection the
 * injected MP3/WAV is what the mic "hears", so the meter moves and "Sound detected" appears.
 * You can also record 5 seconds and play it back.
 */
class AudioInjectionActivity : BaseActivity() {
    @Volatile private var listening = false
    private var peak = 0
    private var recorded: ShortArray? = null
    private lateinit var meter: ProgressBar
    private lateinit var level: android.widget.TextView
    private lateinit var peakRow: android.widget.TextView
    private lateinit var heard: android.widget.TextView
    private lateinit var clip: android.widget.TextView
    private lateinit var pitch: android.widget.TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Audio Injection",
            "TestMu AI capability: enableAudioInjection: true, then hooks lambda-audio-injection=<lt:// media url>, " +
                "lambda-audio-start and lambda-audio-stop (real devices only, MP3/WAV). Tap Start listening first.",
            "Microphone idle")
        meter = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            id = idOf("audio_meter"); contentDescription = "audio_meter"; max = 100
        }
        extra.addView(meter, LinearLayout.LayoutParams(-1, dp(24)).apply { topMargin = dp(12) })
        level = row("audio_level", "Level now", "-")
        peakRow = row("audio_peak", "Loudest so far", "-")
        heard = row("audio_detected", "Sound heard", "No")
        pitch = row("audio_frequency", "Pitch", "-")
        clip = row("audio_recorded", "Recording", "none yet")

        button("btn_listen", "Start listening") { b ->
            if (listening) { listening = false; b.text = "Start listening" }
            else if (hasMic()) { startListening(); b.text = "Stop listening" }
        }
        button("btn_record_audio", "Record 5 s") { if (hasMic()) recordClip() }
        button("btn_play_audio", "Play recording") { playClip() }
    }

    private fun hasMic(): Boolean {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) return true
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 9)
        status("Allow the microphone, then tap again", false)
        return false
    }

    @SuppressLint("MissingPermission")
    private fun open(): Pair<AudioRecord, Int> {
        val size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT, maxOf(size, RATE / 5 * 2))
        return rec to maxOf(size / 2, RATE / 10)
    }

    private fun startListening() {
        listening = true
        status("Listening...")
        Thread {
            val (rec, n) = open()
            val buf = ShortArray(n)
            rec.startRecording()
            while (listening) {
                val read = rec.read(buf, 0, n)
                if (read > 0) report(buf, read)
            }
            rec.stop(); rec.release()
            runOnUiThread { status(if (peak > THRESHOLD) "Stopped (sound was detected)" else "Stopped (no sound)") }
        }.start()
    }

    private fun recordClip() {
        if (listening) { status("Stop listening first", false); return }
        status("Recording 5 s...")
        Thread {
            val (rec, n) = open()
            val out = ShortArray(RATE * 5)
            var pos = 0
            rec.startRecording()
            while (pos < out.size) {
                val read = rec.read(out, pos, minOf(n, out.size - pos))
                if (read <= 0) break
                report(out.copyOfRange(pos, pos + read), read)
                pos += read
            }
            rec.stop(); rec.release()
            recorded = out.copyOf(pos)
            runOnUiThread {
                clip.text = String.format(Locale.US, "%.1f s", pos.toDouble() / RATE)
                status("Recorded ${clip.text}", true)
            }
        }.start()
    }

    private fun report(buf: ShortArray, read: Int) {
        var sum = 0.0
        var max = 0
        for (i in 0 until read) { val v = abs(buf[i].toInt()); sum += v * v.toDouble(); if (v > max) max = v }
        val rms = sqrt(sum / read)
        val db = if (rms > 0) 20 * log10(rms / 32767.0) else -90.0
        if (max > peak) peak = max
        // Pitch from zero crossings (good enough for a test tone such as 1000 Hz).
        var crossings = 0
        for (i in 1 until read) if ((buf[i - 1] < 0) != (buf[i] < 0)) crossings++
        val hz = crossings / 2.0 * RATE / read
        runOnUiThread {
            meter.progress = ((db + 90) / 90 * 100).toInt().coerceIn(0, 100)
            level.text = String.format(Locale.US, "%.0f dBFS", db)
            peakRow.text = peak.toString()
            if (max > THRESHOLD) pitch.text = String.format(Locale.US, "about %.0f Hz", hz)
            if (peak > THRESHOLD) {
                heard.text = "Yes"
                status("Sound detected", true)
            }
        }
    }

    private fun playClip() {
        val data = recorded ?: run { status("Record first", false); return }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, data.size)
        track.play()
        status("Playing recording", true)
    }

    override fun onPause() { super.onPause(); listening = false }

    companion object {
        const val RATE = 16000
        const val THRESHOLD = 1500   // peak amplitude that counts as "sound" (silence is far below)
    }
}
