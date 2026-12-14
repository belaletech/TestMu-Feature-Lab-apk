package com.belaletech.testmufeaturelab

import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlin.random.Random

/**
 * A screen with FLAG_SECURE: Android blocks screenshots, screen recording and screen sharing,
 * so they come out black. Used to test the TestMu AI screenshot-block bypass.
 */
class SecureScreenActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSecure(true)
        setupFeature("Secure Screen",
            "This screen sets FLAG_SECURE, so screenshots, video and screen share are black. " +
                "TestMu AI capability: enableScreenshotUnblock: true (Android real devices, beta) lets them through.")
        val mode = row("secure_mode", "FLAG_SECURE", "ON")
        row("secure_card", "Demo card", "4242 4242 4242 4242")
        val otp = row("secure_otp", "One-time code", newOtp())

        extra.addView(TextView(this).apply {
            id = idOf("secure_banner")
            contentDescription = "secure_banner"
            text = "If you can see this colourful card in a screenshot or video, the bypass works."
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(getColor(R.color.white))
            setBackgroundResource(R.drawable.secure_bg)
            setPadding(dp(20), dp(40), dp(20), dp(40))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        val toggle = SwitchMaterial(this).apply {
            id = idOf("secure_toggle")
            contentDescription = "secure_toggle"
            text = "Block screenshots (FLAG_SECURE)"
            textSize = 16f
            setTextColor(getColor(R.color.text_primary))
            isChecked = true
            setOnCheckedChangeListener { _, on ->
                setSecure(on)
                mode.text = if (on) "ON" else "OFF"
                status(if (on) "Secure mode: ON" else "Secure mode: OFF", on)
            }
        }
        extra.addView(toggle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        button("btn_new_otp", "New one-time code") { otp.text = newOtp() }
        status("Secure mode: ON", true)
    }

    private fun setSecure(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    private fun newOtp() = String.format("%06d", Random.nextInt(1_000_000))
}
