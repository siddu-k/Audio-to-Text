---
description: Project Rules for Audio to Text — Native Kotlin + Jetpack Compose, Neo-Brutalist UI & overlay fidelity, Firebase Analytics, AdMob safety, and CERTS & PASS backup
---

# Audio to Text — Project Rules (`com.animide.audiotext`)

1. **Native Kotlin & Jetpack Compose Only:**
   - Keep this project strictly native Android Kotlin (`build.gradle.kts`) with Jetpack Compose (Material 3). Never introduce React Native, Flutter, or XML screen layouts.
   - Keep `applicationId = "com.animide.audiotext"` and `namespace = "com.animide.audiototext"` (the compiled Rust JNI libraries in `app/src/main/jniLibs/` bind to `Java_com_animide_audiototext_asr_TinyAsrNative_*`).

2. **Exact Neo-Brutalist Design Consistency (Every Screen & Overlay):**
   - Preserve the Neo-Brutalist theme across all screens and overlays: off-white `#F2F2F5` / dark `#111117` backgrounds, crisp white/slate cards, bold black borders, hard solid offset shadows, `#4F46E5` purple accents, and `#E6E1FD` lavender highlights.
   - Always use `NeoDialog`, `NeoPopupMenu`, `NeoLanguagePickerDialog`, `NeoOptionRowCard`, `NeoTextField`, `NeoPlayPauseButton` (clean border, no black drop shadow), and `NeoAudioSlider` — never leave default Material `AlertDialog`, `DropdownMenu`, `OutlinedTextField`, or clipped M3 `Slider` components.
   - Keep bottom navigation to 3 tabs (**Home**, **Projects**, **Settings** — no separate Tools tab). Keep the Pro crown icon beside Settings on Home and inside Settings.

3. **Real Functionality Only (Zero Mocks):**
   - All transcription must run through real `TinyAsrNative` Rust JNI, real `MediaExtractor`/`MediaCodec` audio/video decoding, real `AudioRecord` mic capture, and real SQLite storage. Never ship fake progress, fake waveforms, or hardcoded sample transcripts.
   - Track language downloads, progress, install state, and deletion per individual language code (`langCode`).

4. **AdMob & Firebase Analytics:**
   - Keep debug builds on Google's official test banner unit ID (`ca-app-pub-3940256099942544/9214589741`) and release builds on production unit ID (`ca-app-pub-1743769829249884/1921094787`).
   - Show banners only on browsing screens (Home & Projects) with no `"AD"` header text above the banner.
   - Keep Firebase Analytics (`google-services.json`, `firebase-bom:35.3.0`, `firebase-analytics`) wired with privacy-safe events only (never log audio or transcript content).

5. **Play Store Screenshots & Cert Backup:**
   - Store Play Store graphics (`play-store/app-icon-512x512.png`, `play-store/feature-graphic-1024x500.png`, and `play-store/screenshots/01_*.png`..`06_*.png`) and generator scripts inside `play-store/`.
   - Store any signing keystores, `keystore.properties`, upload PEMs, `google-services.json`, and `app-release-info.md` (always including the exact signed `.aab` path plus inline Short Description and Full Description) in `C:\siddu\Androidapps\CERTS & PASS\Audio to Text\` and push to `https://github.com/siddu-k/Appkeys-dontdelete.git`.
