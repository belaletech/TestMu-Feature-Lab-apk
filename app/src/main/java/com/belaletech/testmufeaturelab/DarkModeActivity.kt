package com.belaletech.testmufeaturelab

import android.app.UiModeManager
import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate

/** Shows whether the app is drawn dark or light. The whole app follows the system theme. */
class DarkModeActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Dark Mode",
            "Turn dark mode on for the device (TestMu AI Device Control, or ADB \"cmd uimode night yes\"). " +
                "The app follows the system theme, so this screen and the colours change.")
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val system = when ((getSystemService(UI_MODE_SERVICE) as UiModeManager).nightMode) {
            UiModeManager.MODE_NIGHT_YES -> "Dark"
            UiModeManager.MODE_NIGHT_NO -> "Light"
            UiModeManager.MODE_NIGHT_AUTO -> "Auto"
            else -> "Custom"
        }
        val appMode = when (AppCompatDelegate.getDefaultNightMode()) {
            AppCompatDelegate.MODE_NIGHT_YES -> "Forced dark"
            AppCompatDelegate.MODE_NIGHT_NO -> "Forced light"
            else -> "Follows system"
        }
        status(if (dark) "Dark mode: ON" else "Dark mode: OFF", true)
        row("dm_app_theme", "App is drawn", if (dark) "Dark" else "Light")
        row("dm_system", "System setting", system)
        row("dm_app_mode", "App setting", appMode)

        extra.addView(TextView(this).apply {
            id = idOf("dm_preview")
            contentDescription = "dm_preview"
            text = if (dark) "🌙  Dark theme preview" else "☀️  Light theme preview"
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(getColor(R.color.text_primary))
            setBackgroundResource(R.drawable.card_bg)
            setPadding(dp(16), dp(32), dp(16), dp(32))
        }, android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        button("btn_theme_system", "Follow system") { AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) }
        button("btn_theme_light", "Force light (app only)") { AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO) }
        button("btn_theme_dark", "Force dark (app only)") { AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES) }
    }
}
