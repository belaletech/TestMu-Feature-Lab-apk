package com.belaletech.testmufeaturelab

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.VideoView
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Locale

/**
 * Live camera preview + 5 second video recording. With TestMu AI video injection the camera
 * shows the injected MP4, and the recorded clip (frame + playback) proves it on screen.
 */
class VideoInjectionActivity : BaseActivity() {
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var starts = 0
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var file: File
    private lateinit var info: android.widget.TextView
    private lateinit var frame: ImageView
    private lateinit var player: VideoView
    private lateinit var previewColor: android.widget.TextView
    private lateinit var clipColor: android.widget.TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Video Injection",
            "TestMu AI capability: enableVideoInjection: true, then hook lambda-video-injection=<lt:// media url> " +
                "(MP4, up to 50 MB). The camera preview shows the injected video. Record a clip to check it.",
            "Starting camera...")
        file = File(cacheDir, "featurelab_clip.mp4")
        info = row("video_info", "Recorded clip", "none yet")
        previewColor = row("video_preview_color", "Camera sees", "-")
        clipColor = row("video_color", "Clip colour", "-")

        val preview = PreviewView(this).apply { id = idOf("video_preview"); contentDescription = "video_preview" }
        extra.addView(preview, 0, LinearLayout.LayoutParams(-1, dp(260)).apply { topMargin = dp(12) })
        frame = ImageView(this).apply {
            id = idOf("video_frame"); contentDescription = "video_frame"
            scaleType = ImageView.ScaleType.FIT_CENTER; visibility = View.GONE
        }
        extra.addView(frame, LinearLayout.LayoutParams(-1, dp(160)).apply { topMargin = dp(8) })
        player = VideoView(this).apply { id = idOf("video_player"); contentDescription = "video_player"; visibility = View.GONE }
        extra.addView(player, LinearLayout.LayoutParams(-1, dp(220)).apply { topMargin = dp(8) })

        button("btn_restart_camera", "Restart camera") {
            status("Restarting camera...")
            startCamera()
        }
        button("btn_check_preview", "What does the camera see?") {
            val bmp = findViewById<PreviewView>(idOf("video_preview")).bitmap
            previewColor.text = if (bmp == null) "no picture yet" else ColorCheck.describe(bmp)
        }
        button("btn_record_video", "Record 5 s clip") { record() }
        button("btn_play_video", "Play recorded clip") { play() }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera(preview)
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 7)
        }
    }

    private fun startCamera(preview: PreviewView = findViewById(idOf("video_preview"))) {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                val provider = future.get()
                val p = Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.fromOrderedList(listOf(Quality.HD, Quality.SD, Quality.LOWEST)))
                    .build()
                videoCapture = VideoCapture.withOutput(recorder)
                val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA))
                    CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, p, videoCapture)
                starts++
                status(if (starts == 1) "Camera ready" else "Camera ready (restarted $starts)", true)
            } catch (e: Exception) {
                status("Camera error: ${e.message}", false)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun record() {
        val vc = videoCapture ?: run { status("Camera not ready", false); return }
        if (recording != null) return
        file.delete()
        recording = vc.output.prepareRecording(this, FileOutputOptions.Builder(file).build())
            .start(ContextCompat.getMainExecutor(this)) { e ->
                when (e) {
                    is VideoRecordEvent.Start -> status("Recording...")
                    is VideoRecordEvent.Finalize -> {
                        recording = null
                        if (e.hasError() && !file.exists()) status("Recording failed (error ${e.error})", false)
                        else describe()
                    }
                }
            }
        handler.postDelayed({ recording?.stop() }, 5000)
    }

    private fun describe() {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(file.absolutePath)
            val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            r.getFrameAtTime(ms * 500)?.let {
                frame.setImageBitmap(it); frame.visibility = View.VISIBLE
                clipColor.text = ColorCheck.describe(it)
            }
            val text = String.format(Locale.US, "%.1f s, %sx%s, %d KB", ms / 1000.0, w, h, file.length() / 1024)
            info.text = text
            status("Video recorded: $text", true)
        } catch (e: Exception) {
            status("Could not read the clip: ${e.message}", false)
        } finally {
            r.release()
        }
    }

    private fun play() {
        if (!file.exists()) { status("Record a clip first", false); return }
        player.visibility = View.VISIBLE
        player.setVideoURI(Uri.fromFile(file))
        player.setOnCompletionListener { status("Playback finished", true) }
        player.start()
        status("Playing recorded clip", true)
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, grants: IntArray) {
        super.onRequestPermissionsResult(code, perms, grants)
        if (grants.firstOrNull() == PackageManager.PERMISSION_GRANTED) startCamera() else status("Camera permission denied", false)
    }
}
