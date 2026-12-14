package com.belaletech.testmufeaturelab

import android.os.Bundle
import org.json.JSONObject

/** Asks public IP services where the device's internet traffic comes from (IP geolocation). */
class IpGeoActivity : BaseActivity() {
    private class Geo(val ip: String, val code: String, val country: String, val region: String,
                      val city: String, val isp: String, val zone: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("IP Geolocation",
            "TestMu AI capability: geoLocation (country code, e.g. \"FR\"). The app asks a public IP service " +
                "where the device's traffic comes from. GPS location is a different screen (Location).")
        val ip = row("ip_address", "Public IP")
        val country = row("ip_country", "Country")
        val region = row("ip_region", "Region")
        val city = row("ip_city", "City")
        val isp = row("ip_isp", "Network")
        val zone = row("ip_timezone", "IP timezone")
        val source = row("ip_source", "Looked up with")

        fun lookup() {
            status("Looking up public IP...")
            Thread {
                var result: Geo? = null
                var used = ""
                val errors = mutableListOf<String>()
                for ((name, parse) in services) {
                    try { result = parse(); used = name; break } catch (e: Exception) { errors += "$name: ${e.message}" }
                }
                runOnUiThread {
                    val g = result
                    if (g == null) {
                        status("Lookup failed", false); source.text = errors.joinToString("; ")
                    } else {
                        ip.text = g.ip
                        country.text = "${flag(g.code)} ${g.country} (${g.code})"
                        region.text = g.region; city.text = g.city; isp.text = g.isp; zone.text = g.zone
                        source.text = used
                        status("Country: ${g.code}", true)
                    }
                }
            }.start()
        }
        button("btn_check_ip", "Check my IP location") { lookup() }
        lookup()
    }

    private val services: List<Pair<String, () -> Geo>> = listOf(
        "ipwho.is" to {
            val j = JSONObject(Http.get("https://ipwho.is/"))
            if (!j.optBoolean("success", true)) throw IllegalStateException(j.optString("message"))
            Geo(j.getString("ip"), j.getString("country_code"), j.optString("country"), j.optString("region"),
                j.optString("city"), j.optJSONObject("connection")?.optString("isp") ?: "",
                j.optJSONObject("timezone")?.optString("id") ?: "")
        },
        "ipinfo.io" to {
            val j = JSONObject(Http.get("https://ipinfo.io/json"))
            val code = j.getString("country")
            Geo(j.getString("ip"), code, java.util.Locale("", code).getDisplayCountry(java.util.Locale.ENGLISH),
                j.optString("region"), j.optString("city"), j.optString("org"), j.optString("timezone"))
        },
        "ipapi.co" to {
            val j = JSONObject(Http.get("https://ipapi.co/json/"))
            Geo(j.getString("ip"), j.getString("country_code"), j.optString("country_name"), j.optString("region"),
                j.optString("city"), j.optString("org"), j.optString("timezone"))
        },
    )

    private fun flag(code: String): String =
        if (code.length != 2) "" else code.uppercase().map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}
