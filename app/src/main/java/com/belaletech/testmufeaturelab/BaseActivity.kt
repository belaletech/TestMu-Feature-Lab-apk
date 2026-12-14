package com.belaletech.testmufeaturelab

import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

/**
 * Base for every feature screen: gradient action bar with a back arrow.
 *
 * New screens use [setupFeature] and the small helpers below, so each screen is only its logic:
 *   - [status]  one big result line   (id / content-desc: feature_status)
 *   - [button]  a full width button    (id / content-desc: the name you pass, e.g. btn_check_ip)
 *   - [row]     a "label : value" line (id / content-desc: the name you pass, e.g. ip_country)
 *   - [extra]   a container for any other view (previews, lists)
 * Every name must also be listed in res/values/ids.xml so it becomes a real resource-id.
 */
open class BaseActivity : AppCompatActivity() {
    protected fun setupScreen(layout: Int, title: String) {
        setContentView(layout)
        supportActionBar?.title = title
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    protected fun setupFeature(title: String, hint: String, firstStatus: String = "Ready") {
        setupScreen(R.layout.activity_feature, title)
        findViewById<TextView>(R.id.screen_title).text = title
        findViewById<TextView>(R.id.screen_hint).text = hint
        status(firstStatus)
    }

    protected val extra: LinearLayout get() = findViewById(R.id.feature_extra)

    /** ok = true paints the line green, false red, null neutral. */
    protected fun status(text: String, ok: Boolean? = null) {
        findViewById<TextView>(R.id.feature_status).apply {
            this.text = text
            setTextColor(ContextCompat.getColor(this@BaseActivity, when (ok) {
                true -> R.color.ok; false -> R.color.bad; null -> R.color.text_primary
            }))
        }
    }

    protected fun button(name: String, label: String, onClick: (MaterialButton) -> Unit): MaterialButton {
        val actions = findViewById<LinearLayout>(R.id.feature_actions)
        val b = layoutInflater.inflate(R.layout.item_button, actions, false) as MaterialButton
        b.id = idOf(name)
        b.contentDescription = name
        b.text = label
        b.setOnClickListener { onClick(b) }
        actions.addView(b)
        return b
    }

    protected fun row(name: String, label: String, value: String = "-"): TextView {
        val rows = findViewById<LinearLayout>(R.id.feature_rows)
        rows.visibility = View.VISIBLE
        val line = layoutInflater.inflate(R.layout.item_kv_row, rows, false)
        line.findViewById<TextView>(R.id.kv_label).text = label
        val v = line.findViewById<TextView>(R.id.kv_value)
        v.id = idOf(name)
        v.contentDescription = name
        v.text = value
        rows.addView(line)
        return v
    }

    protected fun idOf(name: String): Int {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) id else View.generateViewId()
    }

    protected fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
