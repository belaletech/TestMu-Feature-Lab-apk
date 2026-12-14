package com.belaletech.testmufeaturelab

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Live device date and time plus the date/time settings that TestMu AI can change. */
class DateTimeActivity : BaseActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tick: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Date & Time",
            "TestMu AI hook: lambda_executor action updateDeviceSettings with customDate (\"MMM DD YYYY\"), " +
                "customTime (\"HH:MM\"), twelveHourTime and setAutomatically (Android 10+).")
        val date = row("dt_date", "Date")
        val day = row("dt_day", "Day")
        val time = row("dt_time", "Time")
        val format = row("dt_format", "Clock format")
        val auto = row("dt_auto_time", "Automatic time")
        val autoZone = row("dt_auto_zone", "Automatic zone")
        val epoch = row("dt_epoch", "Epoch seconds")
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEEE", Locale.US)

        tick = Runnable {
            val now = Date()
            val is24 = DateFormat.is24HourFormat(this)
            val timeText = SimpleDateFormat(if (is24) "HH:mm:ss" else "hh:mm:ss a", Locale.US).format(now)
            date.text = dateFmt.format(now)
            day.text = dayFmt.format(now)
            time.text = timeText
            format.text = if (is24) "24-hour" else "12-hour"
            auto.text = onOff(Settings.Global.AUTO_TIME)
            autoZone.text = onOff(Settings.Global.AUTO_TIME_ZONE)
            epoch.text = (now.time / 1000).toString()
            status("${dateFmt.format(now)}  $timeText", true)
            handler.postDelayed(tick, 1000)
        }
    }

    private fun onOff(key: String) =
        if (Settings.Global.getInt(contentResolver, key, -1) == 1) "On" else "Off"

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }
}
