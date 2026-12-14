package com.belaletech.testmufeaturelab

import android.app.Activity

/**
 * THE ONE PLACE TO ADD A NEW FEATURE.
 *
 * To add a feature:
 *   1. Create its screen. Easiest: extend BaseActivity and call setupFeature(...), then use
 *      status(), button() and row() (see LanguageActivity for a short example).
 *   2. Register the Activity in AndroidManifest.xml and add any new view names to res/values/ids.xml.
 *   3. Add one Feature(...) line below.
 * The home screen card, search and category filter pick it up automatically.
 * The card's content-desc is "tile_<id>", which the Appium tests use.
 */
enum class Category(val label: String, val color: Int) {
    BASICS("Basics", R.color.cat_basics),
    GESTURES("Gestures", R.color.cat_gestures),
    WEB("Web", R.color.cat_web),
    MEDIA("Injection", R.color.cat_media),
    REGION("Region", R.color.cat_region),
    NETWORK("Network", R.color.cat_network),
    SECURITY("Security", R.color.cat_security),
    DEVICE("Device", R.color.cat_device),
    SYSTEM("System", R.color.cat_system),
    INFO("Info", R.color.cat_info),
}

data class Feature(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: Category,
    val icon: Int,
    val screen: Class<out Activity>,
)

object FeatureRegistry {
    val all: List<Feature> = listOf(
        // Basics
        Feature("login", "Login", "Forms, typing, keyboard", Category.BASICS,
            android.R.drawable.ic_lock_idle_lock, LoginActivity::class.java),
        Feature("toast", "Toast", "Read a short popup message", Category.BASICS,
            android.R.drawable.ic_dialog_info, ToastActivity::class.java),
        Feature("alert", "Alert", "Accept or dismiss a dialog", Category.BASICS,
            android.R.drawable.ic_dialog_alert, AlertActivity::class.java),
        Feature("gestures", "Gestures", "Scroll, swipe, long press, drag", Category.GESTURES,
            android.R.drawable.ic_menu_sort_by_size, GesturesActivity::class.java),
        Feature("webview", "WebView", "Switch to web context", Category.WEB,
            android.R.drawable.ic_menu_compass, WebViewActivity::class.java),
        // Injection and media
        Feature("camera", "Image Injection", "Camera photo capture", Category.MEDIA,
            android.R.drawable.ic_menu_camera, CameraActivity::class.java),
        Feature("video_injection", "Video Injection", "Camera video record and play", Category.MEDIA,
            R.drawable.ic_film, VideoInjectionActivity::class.java),
        Feature("audio_injection", "Audio Injection", "Microphone level meter", Category.MEDIA,
            R.drawable.ic_mic, AudioInjectionActivity::class.java),
        Feature("files_media", "Files & Media", "See uploaded files on the device", Category.MEDIA,
            R.drawable.ic_folder, FilesMediaActivity::class.java),
        // Region
        Feature("language", "Language & Locale", "Device language, translated text", Category.REGION,
            R.drawable.ic_language, LanguageActivity::class.java),
        Feature("timezone", "Timezone", "Zone, UTC offset, live clock", Category.REGION,
            R.drawable.ic_clock, TimeZoneActivity::class.java),
        Feature("date_time", "Date & Time", "Custom date, time, 12/24 h", Category.REGION,
            android.R.drawable.ic_menu_today, DateTimeActivity::class.java),
        Feature("ip_geolocation", "IP Geolocation", "Country of the device's IP", Category.REGION,
            R.drawable.ic_globe, IpGeoActivity::class.java),
        Feature("geolocation", "GPS Location", "Mock GPS position", Category.REGION,
            android.R.drawable.ic_menu_mylocation, GeolocationActivity::class.java),
        // Network
        Feature("network", "Network", "Throttling and offline mode", Category.NETWORK,
            android.R.drawable.ic_menu_share, NetworkActivity::class.java),
        Feature("custom_headers", "Custom Headers", "Headers the server receives", Category.NETWORK,
            R.drawable.ic_headers, HeadersActivity::class.java),
        // Security
        Feature("biometric", "Biometric", "Fingerprint injection", Category.SECURITY,
            android.R.drawable.ic_secure, BiometricActivity::class.java),
        Feature("secure_screen", "Secure Screen", "Screenshot block bypass", Category.SECURITY,
            R.drawable.ic_shield, SecureScreenActivity::class.java),
        // Device
        Feature("device_info", "Device Info", "OS, model, rotation, locale", Category.DEVICE,
            android.R.drawable.ic_menu_manage, DeviceInfoActivity::class.java),
        Feature("dark_mode", "Dark Mode", "App follows system theme", Category.DEVICE,
            R.drawable.ic_moon, DarkModeActivity::class.java),
        Feature("performance", "App Performance", "FPS, CPU, memory, startup", Category.DEVICE,
            R.drawable.ic_bolt, PerformanceActivity::class.java),
        Feature("adb", "ADB Commands", "See what ADB changed", Category.DEVICE,
            R.drawable.ic_terminal, AdbActivity::class.java),
        // System
        Feature("clipboard", "Clipboard", "Set and read clipboard", Category.SYSTEM,
            android.R.drawable.ic_menu_edit, ClipboardActivity::class.java),
        Feature("notification", "Notification", "Post and open a notification", Category.SYSTEM,
            android.R.drawable.ic_popup_reminder, NotificationActivity::class.java),
        Feature("about", "About", "App and developer info", Category.INFO,
            android.R.drawable.ic_menu_info_details, AboutActivity::class.java),
    )
}
