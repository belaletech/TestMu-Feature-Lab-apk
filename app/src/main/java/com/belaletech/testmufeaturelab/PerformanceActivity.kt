package com.belaletech.testmufeaturelab

import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.Choreographer
import android.widget.LinearLayout
import android.widget.ProgressBar
import java.util.Locale

/**
 * Live app performance numbers (FPS, CPU, memory, threads, startup) and buttons that create load,
 * so the TestMu AI app profiling graphs have something to show.
 */
class PerformanceActivity : BaseActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val hog = mutableListOf<ByteArray>()
    private var frames = 0
    private var running = false
    private var lastCpu = 0L
    private var lastWall = 0L
    private lateinit var tick: Runnable
    private val frameCb = object : Choreographer.FrameCallback {
        override fun doFrame(t: Long) { frames++; if (running) Choreographer.getInstance().postFrameCallback(this) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("App Performance",
            "TestMu AI capability: appProfiling: true (Android 9+) records CPU, memory, FPS, startup and ANRs. " +
                "The same kind of numbers update live below; the buttons create load on purpose.")
        val fps = row("perf_fps", "Frames / s")
        val cpu = row("perf_cpu", "CPU (app)")
        val mem = row("perf_memory", "Memory (PSS)")
        val heap = row("perf_heap", "Java heap")
        val threads = row("perf_threads", "Threads")
        val startup = row("perf_startup", "Startup")
        val load = row("perf_load", "Load", "none")

        // A spinner keeps frames drawing so FPS is real, not 0.
        extra.addView(ProgressBar(this).apply { isIndeterminate = true },
            LinearLayout.LayoutParams(-1, dp(36)).apply { topMargin = dp(12) })

        tick = Runnable {
            val cpuNow = Process.getElapsedCpuTime()
            val wallNow = SystemClock.elapsedRealtime()
            val cores = Runtime.getRuntime().availableProcessors()
            val pct = if (lastWall > 0) 100.0 * (cpuNow - lastCpu) / ((wallNow - lastWall) * cores) else 0.0
            lastCpu = cpuNow; lastWall = wallNow
            val pssMb = Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss / 1024
            val rt = Runtime.getRuntime()
            val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
            fps.text = frames.toString()
            cpu.text = String.format(Locale.US, "%.1f %% (%d cores)", pct, cores)
            mem.text = "$pssMb MB"
            heap.text = "$usedMb / ${rt.maxMemory() / (1024 * 1024)} MB"
            threads.text = Thread.getAllStackTraces().size.toString()
            startup.text = if (PerfStats.startupMs >= 0) "${PerfStats.startupMs} ms (process start to first screen)" else "not measured"
            status("FPS $frames · CPU ${String.format(Locale.US, "%.0f", pct)}% · $pssMb MB", true)
            frames = 0
            handler.postDelayed(tick, 1000)
        }

        button("btn_cpu_load", "CPU load for 10 s") {
            load.text = "CPU load running"
            val end = SystemClock.elapsedRealtime() + 10_000
            repeat(Runtime.getRuntime().availableProcessors()) {
                Thread { var x = 0.0; while (SystemClock.elapsedRealtime() < end) x += Math.sqrt(x + 1) }.start()
            }
            handler.postDelayed({ load.text = "CPU load finished" }, 10_000)
        }
        button("btn_alloc_memory", "Use 50 MB more memory") {
            repeat(5) { hog += ByteArray(10 * 1024 * 1024).also { a -> a.fill(1) } }
            load.text = "Holding ${hog.size * 10} MB"
        }
        button("btn_free_memory", "Free memory") {
            hog.clear(); System.gc(); load.text = "Memory freed"
        }
        button("btn_jank", "Freeze UI for 1 s (jank)") {
            Thread.sleep(1000); load.text = "UI was frozen for 1 s"
        }
    }

    override fun onResume() {
        super.onResume()
        running = true
        Choreographer.getInstance().postFrameCallback(frameCb)
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        running = false
        handler.removeCallbacks(tick)
    }
}
