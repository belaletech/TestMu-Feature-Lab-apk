# TestMu Feature Lab (Android app)

An Android app for testing **TestMu AI (formerly LambdaTest)** device features with Appium.
Each feature has its own screen, and each screen **shows on the UI whether the feature worked**: the camera shows the
injected image, the timezone screen shows the new zone, the files screen lists the uploaded files, and so on.
Every element has a clear `resource-id` and `content-desc`, so tests are easy to write.

**Author:** Belal Ahmad (belaletech) · Built for TestMu AI (formerly LambdaTest) Appium version regression

- App code (this repo): <https://github.com/belaletech/-TestMu-Feature-Lab-apk>
- Appium tests that use this app: <https://github.com/belaletech/Testmuai-appium-real-device-version-regression>

<p>
  <img src="docs/screenshots/splash.png" width="160" alt="Splash">
  <img src="docs/screenshots/home.png" width="160" alt="Home">
  <img src="docs/screenshots/language.png" width="160" alt="Language">
  <img src="docs/screenshots/video_injection.png" width="160" alt="Video injection">
  <img src="docs/screenshots/dark_mode.png" width="160" alt="Dark mode">
</p>

## Features (25 screens)

Every feature screen has the same parts:
- the title (`screen_title`);
- a short hint on how to turn the feature on in TestMu AI (`screen_hint`);
- one result line (`feature_status`);
- buttons (`btn_...`);
- value rows.

| Card (content-desc) | What the screen shows | How TestMu AI turns it on (from the TestMu AI docs) |
|---|---|---|
| `tile_login` | Login form. User `admin`, password `admin123` | - |
| `tile_toast` | A toast message | - |
| `tile_alert` | Accept or dismiss a dialog | - |
| `tile_gestures` | Scroll to "Item 80", swipe, long press, drag and drop | - |
| `tile_webview` | WebView context (local HTML page) | - |
| `tile_camera` | **Image injection:** camera preview, take a photo, see the photo and its main colour (`camera_color`) | `enableImageInjection: true` + `lambda-image-injection=<lt://MEDIA..>` |
| `tile_video_injection` | **Video injection:** camera preview, "Restart camera" (`btn_restart_camera`), "What does the camera see?" colour (`video_preview_color`), record 5 s, see a frame, its colour and play it | `enableVideoInjection: true` + `lambda-video-injection=<lt://..>` (MP4) |
| `tile_audio_injection` | **Audio injection:** live mic level meter, "Sound heard: Yes", pitch (`audio_frequency`, e.g. about 1000 Hz), record and play | `enableAudioInjection: true` + `lambda-audio-injection=<lt://..>`, `lambda-audio-start` / `lambda-audio-stop` (real devices only) |
| `tile_files_media` | **Files & media:** "Newest files" names (`files_newest`), every image, video, audio and file on the device with a thumbnail; tap to open it (image, video, audio, PDF page, text) | `uploadMedia: ["lt://..", ...]` (media goes to the Gallery, other files to Download) |
| `tile_language` | Language, country, locale tag, a translated greeting, number and date format | `language: "fr"`, `locale: "CA"` |
| `tile_timezone` | Zone id, UTC offset, daylight saving, live device time and UTC time | `timezone: "UTC+05:30"` |
| `tile_date_time` | Live date and time, 12/24-hour, automatic time on/off | `lambda_executor` → `updateDeviceSettings` (customDate, customTime, twelveHourTime, setAutomatically) |
| `tile_ip_geolocation` | Public IP, country with flag, region, city, network (asks a public IP service) | `geoLocation: "FR"` |
| `tile_geolocation` | GPS position | `location: {lat, long}` or Appium set location |
| `tile_network` | Online or offline, and a test request | `network: true`, `networkProfile`, `updateNetworkProfile=offline` |
| `tile_custom_headers` | Every header an echo server received (from the app and from a WebView); ★ marks headers the app did not send | `customHeaders: {...}` |
| `tile_biometric` | Fingerprint prompt result | `enableBiometricsAuthentication: true` + `lambda-biometric-injection=pass` |
| `tile_secure_screen` | A **FLAG_SECURE** screen: screenshots, video and screen share come out **black**. A switch turns it off | `enableScreenshotUnblock: true` (Android real devices, beta) |
| `tile_device_info` | Android version, model, rotation, timezone, locale | - |
| `tile_dark_mode` | "Dark mode: ON/OFF". The **whole app** follows the system theme | Device Control dark mode toggle, or ADB `cmd uimode night yes` |
| `tile_performance` | Live FPS, CPU, memory, threads, startup time; buttons for CPU load, +50 MB memory, a 1 s UI freeze | `appProfiling: true` |
| `tile_adb` | What ADB changed: typed text, last key, animation scales, stay awake, airplane mode, a custom setting, a system property, last `am start` and broadcast | `lambda-adb` (input-text, keyevent, shell ...) |
| `tile_clipboard` | Set and read the clipboard | - |
| `tile_notification` | Post a notification and open the notification shade | - |
| `tile_about` | App, version and developer info | - |

Notes:
- I could not find an Appium capability for dark mode in the docs, only a manual Device Control toggle. The ADB
  command works on any device.
- The `customHeaders` doc page reads like it is about browser tests, so check that it applies to app sessions.

### ADB commands the ADB screen understands

```text
adb shell input text hello                     → "Typed text: hello"
adb shell input keyevent 25                    → "Last key: KEYCODE_VOLUME_DOWN (25)"
adb shell settings put global featurelab_msg hi → "Custom setting: featurelab_msg = hi"
adb shell setprop debug.featurelab.msg hi      → "System property: debug.featurelab.msg = hi"
adb shell am start -n com.belaletech.testmufeaturelab/.AdbActivity --es msg hi   → "Last am start: hi"
adb shell am broadcast -a com.belaletech.testmufeaturelab.ADB_PING --es msg hi -n com.belaletech.testmufeaturelab/.AdbReceiver
                                               → "Last broadcast: hi"
```

Deep link: `featurelab://about` opens the About screen.

## App flow

```mermaid
flowchart TD
    S["Splash<br/>(1.2 s, also measures startup time)"] --> H["Home<br/>search + category chips + 25 feature cards"]
    H -->|"tap card tile_&lt;id&gt;"| F["Feature screen<br/>hint · feature_status · buttons · value rows"]
    F -->|"back"| H
    H -->|"bottom bar: About"| A["About"]
    D["Deep link<br/>featurelab://about"] --> A
    R["FeatureRegistry.kt<br/>one line per feature"] -.->|"builds the cards"| H
    T["TestMu AI capability / hook<br/>(timezone, geoLocation, injection, ...)"] -.->|"changes the device"| F
```

## Build (Windows PowerShell)

You need JDK 17 or newer and the Android SDK (Android Studio installs both).

```powershell
git clone https://github.com/belaletech/-TestMu-Feature-Lab-apk.git android-app
cd android-app
.\gradlew.bat assembleDebug
# APK: app\build\outputs\apk\debug\app-debug.apk
```

Install it on a connected device or emulator:

```powershell
adb install -r -g app\build\outputs\apk\debug\app-debug.apk
```

Tip: Appium does not reinstall an APK that has the same version. After a change, run `adb install -r` yourself or
raise `versionCode` in `app/build.gradle.kts`.

## Add a new feature (3 steps)

The home screen is built from **one list**:
`app/src/main/java/com/belaletech/testmufeaturelab/FeatureRegistry.kt`.
The card, search and category filter appear automatically.

1. **Make the screen.** Extend `BaseActivity` and use the shared layout. A whole screen can be this short:
   ```kotlin
   class MyFeatureActivity : BaseActivity() {
       override fun onCreate(savedInstanceState: Bundle?) {
           super.onCreate(savedInstanceState)
           setupFeature("My Feature", "TestMu AI capability: myCap: true")
           val value = row("my_value", "Value")                // resource-id + content-desc "my_value"
           button("btn_my_check", "Check") { value.text = "OK"; status("Works", true) }
       }
   }
   ```
2. **Register it.** Add `<activity android:name=".MyFeatureActivity" android:exported="false" />` to
   `AndroidManifest.xml`. Add the new names (`my_value`, `btn_my_check`) to `res/values/ids.xml` so they become
   real resource-ids.
3. **Add one line** to `FeatureRegistry.all`:
   ```kotlin
   Feature("my_feature", "My Feature", "Short description", Category.DEVICE,
       R.drawable.ic_bolt, MyFeatureActivity::class.java),
   ```
   The card gets content-desc `tile_my_feature`. Tests open it with `app.open_tile(driver, "my_feature")`.

Then add a test in the [tests repo](https://github.com/belaletech/Testmuai-appium-real-device-version-regression) (`appium-tests/tests/`), and a line under `features:` in `appium-tests/config/matrix.yaml` if the
feature is cloud-only or not supported on emulators.

## Locator rules

- Feature screens: `resource-id` = `com.belaletech.testmufeaturelab:id/<name>`, and `content-desc` = `<name>`.
- Shared on every new screen: `screen_title`, `screen_hint`, `feature_status`.
- Home cards: `content-desc` = `tile_<feature id>` (they share the resource-id `feature_card`).
- Category chips: `content-desc` = `chip_all`, `chip_basics`, `chip_media`, `chip_region`, `chip_network`, ...
- Lists made in code: `header_<name>` (Custom Headers), `file_item_<n>` and `file_name_<n>` (Files & Media).
- About rows (developer details only): `content-desc` = `about_developer`, `about_github`, `about_linkedin`.

## Tech

- Kotlin, Android Views and Material Components (the DayNight theme, so dark mode works).
- CameraX (photo and video), AudioRecord, MediaStore, PdfRenderer, AndroidX Biometric.
- `minSdk 24` (Android 7), `targetSdk 34`, `compileSdk 35`. `targetSdk 34` keeps the normal layout on Android 15+ (no forced edge-to-edge).
- Package `com.belaletech.testmufeaturelab`, version 2.1.1 (code 6).
- The language screen has translations for: fr, es, de, it, pt, hi, ar, ja, zh, ru, ko, nl, tr, id.
