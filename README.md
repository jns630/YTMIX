# MixRadio YT (Nokia MixRadio–style Android App)

A personal Android app built in Kotlin + Jetpack Compose inspired by Nokia MixRadio:
- Pick **3 seed artists** to generate an algorithmic mix.
- Refine your personal taste with **Thumbs Up (More)**, **Love (Heart)**, **Thumbs Down (Never)**, and **Skip**.
- Saves your mixes and learned artist/genre/mood weights locally on your device.
- Plays via **YouTube Music deep-links** out of the box, and supports **live YouTube search + inline YouTube player** if you add a free YouTube Data API v3 key in Settings.

## Option 1: Build the APK automatically with GitHub Actions (no Android Studio needed)
1. Create a new (private) repository on GitHub.
2. Upload the contents of this zip (make sure `.github/workflows/build-apk.yml` is included).
3. Go to the **Actions** tab → **Build Android APK** → click the completed run.
4. Download **MixRadioYT-debug-apk** and install `app-debug.apk` on your Android phone.

## Option 2: Build locally in Android Studio
1. Open the `MixRadioYT` folder in Android Studio (Koala or newer).
2. Let Gradle sync.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Install `app/build/outputs/apk/debug/app-debug.apk` on your phone.

## Enabling live YouTube Music track discovery (optional)
1. In Google Cloud Console, enable **YouTube Data API v3** and create a restricted API key.
2. Open the app → tap the **Settings** gear → paste your key → **Save Key**.
