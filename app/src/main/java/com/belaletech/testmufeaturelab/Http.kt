package com.belaletech.testmufeaturelab

import java.net.HttpURLConnection
import java.net.URL

/** Tiny HTTP GET helper used by the network screens. Run it off the main thread. */
object Http {
    const val APP_HEADER = "X-FeatureLab-App"

    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 10000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "TestMuFeatureLab/${BuildConfig.VERSION_NAME}")
        c.setRequestProperty(APP_HEADER, "1")
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
