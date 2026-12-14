package com.belaletech.testmufeaturelab

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Device timezone: id, name, UTC offset, DST and a live clock in device time and UTC. */
class TimeZoneActivity : BaseActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tick: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Timezone",
            "TestMu AI capability: timezone (UTC offset, e.g. \"UTC+05:30\"). Without it the device uses " +
                "the timezone of its physical location.")
        val id = row("tz_id", "Zone id")
        val name = row("tz_name", "Zone name")
        val offset = row("tz_offset", "UTC offset")
        val dst = row("tz_dst", "Daylight saving")
        val local = row("tz_local_time", "Device time")
        val utc = row("tz_utc_time", "UTC time")
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        val utcFmt = SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

        tick = Runnable {
            val tz = TimeZone.getDefault()
            val now = Date()
            fmt.timeZone = tz
            id.text = tz.id
            name.text = tz.getDisplayName(tz.inDaylightTime(now), TimeZone.LONG, Locale.US)
            offset.text = offsetText(tz.getOffset(now.time))
            dst.text = if (tz.inDaylightTime(now)) "Yes (active)" else if (tz.useDaylightTime()) "Yes (not now)" else "No"
            local.text = fmt.format(now)
            utc.text = utcFmt.format(now)
            status("Timezone: ${tz.id} (${offset.text})", true)
            handler.postDelayed(tick, 1000)
        }
    }

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }

    companion object {
        fun offsetText(ms: Int): String {
            val mins = Math.abs(ms) / 60000
            return String.format(Locale.US, "UTC%s%02d:%02d", if (ms < 0) "-" else "+", mins / 60, mins % 60)
        }
    }
}
