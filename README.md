# Audio to Text — Offline Android Speech-to-Text Studio

Native **Kotlin + Jetpack Compose (Material 3)** Android application powered by **TinyASR** (on-device quantized INT4 Zipformer/Zapformer Rust engine via JNI) for 100% offline speech-to-text across **75+ languages**.

- **Play Store Package ID (`applicationId`):** `com.animide.audiotext`
- **Kotlin / JNI Namespace:** `com.animide.audiototext` *(kept intentionally so pre-built Rust JNI symbols `Java_com_animide_audiototext_asr_TinyAsrNative_*` remain stable)*
- **Min / Target / Compile SDK:** `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
- **Build Toolchain:** Gradle `9.4.1`, AGP `9.2.1`, Kotlin `2.3.21` (built-in AGP Kotlin + Compose Compiler plugin), JDK 21

---

## Architecture Overview

```text
app/src/main/java/com/animide/audiototext/
├── AudioToTextApp.kt            # App container, FirebaseAnalytics, AdMob init, TranscriptionService (transcribe & re-transcribe)
├── MainActivity.kt              # Edge-to-edge Compose host, UMP consent flow, 3-tab NavHost (Home, Projects, Settings)
├── asr/
│   ├── TinyAsrNative.kt         # JNI bridge to libtinyasr_jni.so (transcribe, TinyLID detectLanguage, cancel, word timestamps)
│   ├── TinyAsrCatalog.kt        # 75 real TelegramMessenger/TinyASR languages mapped to exact Hugging Face .tzf.gz packs
│   └── ModelDownloadManager.kt  # Per-language streaming HTTP + GZIP decompression, cancel, delete, Silero VAD & TinyLID management
├── audio/
│   ├── AudioDecoderEngine.kt    # Native MediaExtractor + MediaCodec decoder (audio/video -> 16kHz mono PCM, real RMS waveform, WAV, MediaStore export)
│   ├── LiveAudioRecorder.kt     # Real 16kHz AudioRecord mic capture with high-sensitivity dB/peak level + live waveform
│   └── AudioPlaybackController.kt # MediaPlayer controller with seek-before-play, mute, and 65ms ticker
├── data/
│   ├── ProjectDatabase.kt       # SQLiteOpenHelper repository (projects, transcripts, word timestamps JSON, rename, in-place re-transcription)
│   └── SettingsStore.kt         # SharedPreferences-backed settings (theme, default language, auto-detect, export format)
├── export/
│   └── TranscriptExporter.kt    # Real TXT, timestamped SRT, and multi-page Android PdfDocument exports + MediaStore/FileProvider share
└── ui/
    ├── theme/NeoTheme.kt        # Neo-Brutalist Light & Dark color tokens and typography
    ├── components/
    │   ├── NeoComponents.kt     # NeoCard, NeoFlatCard, NeoButton, NeoPlayPauseButton, NeoAudioSlider, RealWaveformView, HomeHeroIllustration, NeoBottomNavBar, TranscriptionCompleteDialog
    │   ├── NeoOverlays.kt       # NeoDialog, NeoPopupMenu, NeoLanguagePickerDialog, NeoOptionRowCard, NeoTextField (zero default Material popups)
    │   └── NeoAdBanner.kt       # Lifecycle-aware Anchored Adaptive AdMob banner inside Neo-Brutalist card
    └── screens/
        ├── HomeScreen.kt
        ├── ImportAudioScreen.kt
        ├── ImportVideoScreen.kt
        ├── LiveRecordingScreen.kt
        ├── DownloadLanguageScreen.kt
        ├── TranscriptionResultsScreen.kt
        ├── ProjectsScreen.kt
        └── SettingsScreen.kt

native-tinyasr/
├── tinyasr/                     # Vendored dkaraush/tinyasr Rust core (Apache-2.0; models/ ignored from git)
├── tinyasr-jni/                 # Rust cdylib JNI wrapper compiling to libtinyasr_jni.so
└── build-android-jni.ps1        # Cross-compiles arm64-v8a, armeabi-v7a (+neon), x86_64 with 16 KB page-size alignment

play-store/
├── PRIVACY_POLICY.md
├── STORE_LISTING.md
├── DATA_SAFETY_AND_RELEASE.md
└── screenshots/                 # Code-generated 1080x1920 Play Store screenshots (render.html + generate-screenshots.ps1)
```

---

## Key Features Implemented

- **Neo-Brutalist Design System (Light & Dark Themes):** Off-white canvas, pure white cards, crisp black borders, hard solid offset shadows, purple/indigo accents (`#4F46E5`), and 100% Neo-Brutalist custom dialogs, 3-dot menus, language pickers, audio slider, and text inputs.
- **3-Tab Streamlined Navigation:** `Home`, `Projects`, `Settings` (no separate Tools tab; Pro crown icon sits beside Settings on the Home header and inside Settings).
- **Offline TinyASR Transcription:** Streams Hugging Face `.tzf.gz` language packs + `silero_vad.onnx.gz` + optional `tinypar.tpar.gz` & `tinylid.bin.gz`, decompressing directly to disk. Downloads are tracked per individual language.
- **Import Audio & Import Video:** Real `MediaExtractor` + `MediaCodec` decoding, actual PCM waveform visualization, ExoPlayer video preview with optional Start/End trimming, and optional `Save Extracted Audio` to `Music/Audio to Text/`.
- **Live Recording:** High-sensitivity voice-reactive concentric mic animation + real-time PCM waveform, pause/resume/stop, and centered Language selector.
- **Transcription Results:** Auto-saved editable transcript, synchronized **Word Timestamps** (tap any word to jump audio playback), jitter-free `NeoAudioSlider`, one-tap **Save Audio** beside Rename, in-place **Language Re-transcribe** chip beside the audio slider, and **TXT / SRT / PDF** export & sharing.
- **Monetization & Analytics:**
  - **AdMob:** Production App ID in `AndroidManifest.xml`, production Banner Unit ID in `release` buildType, official Google Test Banner ID in `debug` buildType, UMP consent flow, banners only on Home & Projects.
  - **Firebase Analytics:** `google-services.json` (`androidapps-1`) + `com.google.gms.google-services:4.6.0` + `firebase-bom:35.3.0` + `firebase-analytics`.

---

## Build & Run Commands (Windows PowerShell)

### Build & Install Debug APK
```powershell
$env:JAVA_HOME = "C:\Users\srida\.jdks\jbr-21.0.13.1"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.animide.audiotext/com.animide.audiototext.MainActivity
```

### Rebuild TinyASR Native Rust JNI Libraries (Optional — pre-built `.so` files are already committed in `app/src/main/jniLibs/`)
Requires Rust (`rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android`) and Android NDK `28.2.13676358`:
```powershell
.\native-tinyasr\build-android-jni.ps1
```

### Build Signed Play Store App Bundle (`.aab`)
1. Copy `keystore.properties.example` → `keystore.properties` and place `release.keystore` in `app/` *(keep real keys backed up in `C:\siddu\Androidapps\CERTS & PASS\Audio to Text\` → private repo `Appkeys-dontdelete`)*.
2. Build bundle:
   ```powershell
   .\gradlew.bat :app:bundleRelease
   ```
3. Output: `app/build/outputs/bundle/release/app-release.aab`

### Re-generate Play Store Screenshots (`1080 × 1920 px`)
```powershell
.\play-store\screenshots\generate-screenshots.ps1
```

---

## Third-Party Licenses
- **TinyASR** (`TelegramMessenger/TinyASR` & `dkaraush/tinyasr`): Apache License 2.0
- **Silero VAD**: MIT License
