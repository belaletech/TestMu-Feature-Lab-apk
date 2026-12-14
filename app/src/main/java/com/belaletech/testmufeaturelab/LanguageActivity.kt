package com.belaletech.testmufeaturelab

import android.os.Bundle
import android.text.TextUtils
import android.view.View
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

/** Shows the device language and locale, and proves the app follows it (translated greeting, formats). */
class LanguageActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFeature("Language & Locale",
            "TestMu AI capabilities: language (e.g. \"fr\") and locale (country, e.g. \"CA\").\n" +
                "Values below come from the device, so they change when the capability works.")
        val code = row("lang_code", "Language code")
        val name = row("lang_name", "Language")
        val country = row("lang_country", "Country")
        val tag = row("lang_tag", "Locale tag")
        val greeting = row("lang_greeting", "App greeting")
        val dir = row("lang_direction", "Text direction")
        val number = row("lang_number", "Number")
        val date = row("lang_date", "Date")

        fun refresh() {
            val l: Locale = resources.configuration.locales[0]
            code.text = l.language
            name.text = "${l.getDisplayLanguage(l)} (${l.getDisplayLanguage(Locale.ENGLISH)})"
            country.text = if (l.country.isEmpty()) "not set" else "${l.country} (${l.getDisplayCountry(Locale.ENGLISH)})"
            tag.text = l.toLanguageTag()
            greeting.text = getString(R.string.greeting)
            dir.text = if (TextUtils.getLayoutDirectionFromLocale(l) == View.LAYOUT_DIRECTION_RTL) "Right to left" else "Left to right"
            number.text = NumberFormat.getInstance(l).format(1234567.89)
            date.text = DateFormat.getDateInstance(DateFormat.LONG, l).format(Date())
            status("Locale: ${l.toLanguageTag()}", true)
        }
        button("btn_refresh_language", "Refresh") { refresh() }
        refresh()
    }
}
