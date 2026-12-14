package com.belaletech.testmufeaturelab

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.widget.EditText
import android.widget.LinearLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shows what ADB commands changed, so a lambda-adb call can be checked on screen:
 *   input-text / keyevent       -> the text box and "Last key" row
 *   shell settings put global   -> animation scales, stay awake, airplane mode
 *   shell settings put global featurelab_msg <v> -> "Custom setting" row
 *   shell setprop debug.featurelab.msg <v> -> "System property" row (newer Android may block apps reading it)
 *   shell am start -n <pkg>/.AdbActivity --es msg <v> -> "Last am start" row
 *   am broadcast -a <pkg>.ADB_PING --es msg <v>       -> "Last broadcast" row
 */
class AdbActivity : BaseActivity(), SharedPreferences.OnSharedPreferenceChangeListener {
    private val rows = mutableMapOf<String, android.widget.TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("ADB Commands",
            "TestMu AI hook: lambda-adb (input-text, keyevent, shell settings put global, setprop, am start, ...). " +
                "Run a command, then tap Refresh: the values below show the change.")
        saveIntent(intent)

        val input = EditText(this).apply {
            id = idOf("adb_input")
            contentDescription = "adb_input"
            hint = "Text typed by ADB appears here"
            setTextColor(getColor(R.color.text_primary))
            setHintTextColor(getColor(R.color.text_secondary))
            setBackgroundResource(R.drawable.card_bg)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        findViewById<LinearLayout>(R.id.feature_content).addView(input, 3,
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        listOf(
            "adb_typed" to "Typed text", "adb_last_key" to "Last key",
            "adb_animation" to "Animations", "adb_stay_on" to "Stay awake", "adb_airplane" to "Airplane mode",
            "adb_auto_rotate" to "Auto rotate", "adb_font_scale" to "Font scale", "adb_setting" to "Custom setting",
            "adb_prop" to "System property",
            "adb_last_start" to "Last am start", "adb_last_broadcast" to "Last broadcast",
        ).forEach { (k, label) -> rows[k] = row(k, label) }

        input.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { rows["adb_typed"]!!.text = s.toString().ifEmpty { "-" } }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        button("btn_adb_refresh", "Refresh") { refresh() }
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        saveIntent(intent)
        refresh()
    }

    private fun saveIntent(i: Intent?) {
        i?.getStringExtra("msg")?.let { save(this, "start", it) }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        rows["adb_last_key"]?.text = "${KeyEvent.keyCodeToString(keyCode)} ($keyCode)"
        return super.onKeyUp(keyCode, event)
    }

    private fun refresh() {
        val cr = contentResolver
        fun g(key: String) = Settings.Global.getString(cr, key) ?: "default"
        rows["adb_animation"]!!.text = "window ${g(Settings.Global.WINDOW_ANIMATION_SCALE)}, " +
            "transition ${g(Settings.Global.TRANSITION_ANIMATION_SCALE)}, animator ${g(Settings.Global.ANIMATOR_DURATION_SCALE)}"
        rows["adb_stay_on"]!!.text = if (Settings.Global.getInt(cr, Settings.Global.STAY_ON_WHILE_PLUGGED_IN, 0) != 0) "On" else "Off"
        rows["adb_airplane"]!!.text = if (Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1) "On" else "Off"
        rows["adb_auto_rotate"]!!.text = if (Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0) == 1) "On" else "Off"
        rows["adb_font_scale"]!!.text = resources.configuration.fontScale.toString()
        rows["adb_setting"]!!.text = "$SETTING = " + try {
            Settings.Global.getString(cr, SETTING) ?: "(not set)"
        } catch (e: SecurityException) { "(Android blocks reading it)" }
        rows["adb_prop"]!!.text = "$PROP = " + readProp(PROP).ifEmpty { "(not set or not readable)" }
        val p = prefs(this)
        rows["adb_last_start"]!!.text = p.getString("start", null) ?: "none yet"
        rows["adb_last_broadcast"]!!.text = p.getString("broadcast", null) ?: "none yet"
        status("ADB values read at ${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())}", true)
    }

    @SuppressLint("PrivateApi")
    private fun readProp(name: String): String = try {
        Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, name) as String
    } catch (e: Exception) { "" }

    override fun onResume() { super.onResume(); prefs(this).registerOnSharedPreferenceChangeListener(this) }
    override fun onPause() { super.onPause(); prefs(this).unregisterOnSharedPreferenceChangeListener(this) }
    override fun onSharedPreferenceChanged(p: SharedPreferences?, key: String?) { runOnUiThread { refresh() } }

    companion object {
        const val PROP = "debug.featurelab.msg"
        const val SETTING = "featurelab_msg"
        fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("adb", Context.MODE_PRIVATE)
        fun save(c: Context, key: String, msg: String) {
            val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            prefs(c).edit().putString(key, "$msg (at $time)").apply()
        }
    }
}
