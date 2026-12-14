package com.belaletech.testmufeaturelab

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Calls an echo server and lists every request header the server received.
 * Headers the app did not send itself are marked "added on the way" (for example by a TestMu AI custom header).
 */
class HeadersActivity : BaseActivity() {
    private lateinit var list: LinearLayout
    private var web: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Custom Headers",
            "TestMu AI capability: customHeaders (a map of header name to value). The echo server sends back the " +
                "headers it got; ★ marks headers the app did not send.")
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        button("btn_headers_native", "Send request from the app") { sendNative() }
        button("btn_headers_webview", "Send request from a WebView") { sendWebView() }
        extra.addView(list)
    }

    private fun sendNative() {
        status("Sending request...")
        Thread {
            val text = try {
                Result.success(Http.get(URLS[0]))
            } catch (e: Exception) {
                try { Result.success(Http.get(URLS[1])) } catch (e2: Exception) { Result.failure(e2) }
            }
            runOnUiThread {
                text.fold({ show(JSONObject(it).getJSONObject("headers"), "app") },
                    { status("Request failed: ${it.message}", false) })
            }
        }.start()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun sendWebView() {
        status("Loading in WebView...")
        val w = web ?: WebView(this).also {
            it.id = idOf("headers_webview")
            it.contentDescription = "headers_webview"
            it.settings.javaScriptEnabled = true
            extra.addView(it, 0, LinearLayout.LayoutParams(-1, dp(120)).apply { topMargin = dp(12) })
            web = it
        }
        w.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript("document.body.innerText") { raw ->
                    try {
                        val body = JSONTokener(raw).nextValue() as String
                        show(JSONObject(body).getJSONObject("headers"), "WebView")
                    } catch (e: Exception) {
                        status("WebView page was not JSON", false)
                    }
                }
            }
        }
        w.loadUrl(URLS[0])
    }

    private fun show(headers: JSONObject, from: String) {
        list.removeAllViews()
        var added = 0
        val names = headers.keys().asSequence().sortedBy { it.lowercase() }.toList()
        for (name in names) {
            val extraHeader = name.lowercase() !in SENT_BY_APP && !(from == "WebView" && name.lowercase() in SENT_BY_WEBVIEW)
            if (extraHeader) added++
            list.addView(TextView(this).apply {
                contentDescription = "header_" + name.lowercase()
                text = (if (extraHeader) "★ " else "") + "$name: ${headers.get(name)}"
                textSize = 13f
                typeface = Typeface.MONOSPACE
                setTextColor(getColor(if (extraHeader) R.color.brand_primary else R.color.text_primary))
                setBackgroundResource(R.drawable.card_bg)
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        status("Server got ${names.size} headers from the $from ($added added on the way)", true)
    }

    companion object {
        val URLS = listOf("https://httpbin.org/headers", "https://postman-echo.com/headers")
        val SENT_BY_APP = setOf("host", "connection", "accept", "accept-encoding", "user-agent",
            Http.APP_HEADER.lowercase())
        val SENT_BY_WEBVIEW = setOf("accept-language", "x-requested-with", "upgrade-insecure-requests",
            "sec-ch-ua", "sec-ch-ua-mobile", "sec-ch-ua-platform", "sec-fetch-site", "sec-fetch-mode",
            "sec-fetch-user", "sec-fetch-dest", "cache-control", "pragma", "priority")
    }
}
