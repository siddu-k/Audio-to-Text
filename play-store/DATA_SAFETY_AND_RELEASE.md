# Google Play Data Safety & Release Checklist — Audio to Text

## 1. Google Play Data Safety Form Answers
- **Does your app collect or share any of the required user data types?** Yes (via Google Mobile Ads SDK / AdMob and Firebase Analytics)
- **Is all of the user data collected by your app encrypted in transit?** Yes (HTTPS/TLS via Google SDKs)
- **Do you provide a way for users to request that their data is deleted?** No user accounts or developer-side servers exist; users can reset/delete their Android Advertising ID in Android Settings.

### Data Types Declared (AdMob + Firebase Analytics SDKs only)
1. **Device or other IDs (Advertising ID / App Instance ID)** — Collected & Shared — Purpose: Advertising or marketing, Analytics.
2. **Approximate location** — Collected & Shared — Purpose: Advertising or marketing, Analytics.
3. **App activity (App interactions)** — Collected — Purpose: Advertising or marketing, Analytics.
4. **App info and performance (Crash logs, Diagnostics)** — Collected — Purpose: App functionality, Analytics.

### Audio, Video & Transcript Declaration
- **Audio, Video & Transcripts:** Processed **100% locally on-device** using TinyASR. Never collected, never uploaded, never shared off-device.

---

## 2. AdMob & Firebase Configuration
- **Package Name:** `com.animide.audiotext`
- **AdMob App ID (`AndroidManifest.xml`):** `ca-app-pub-1743769829249884~6435054868`
- **Release Banner Ad Unit ID (`app/build.gradle.kts`):** `ca-app-pub-1743769829249884/1921094787`
- **Debug Safety:** Debug builds automatically use Google's official test banner ID (`ca-app-pub-3940256099942544/9214589741`).
- **Firebase Project:** `androidapps-1` (`app/google-services.json`, backed up in `CERTS & PASS/Audio to Text/`).

---

## 3. Building a Signed Release App Bundle (.aab)
1. Generate a release upload keystore:
   ```powershell
   & "C:\Users\srida\.jdks\jbr-21.0.13.1\bin\keytool.exe" -genkeypair -v -storetype PKCS12 -keystore "app\release.keystore" -alias audiotext -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Copy `keystore.properties.example` → `keystore.properties` and fill in your passwords.
3. Back up `release.keystore`, `keystore.properties`, and exported `upload_certificate.pem` into `C:\siddu\Androidapps\CERTS & PASS\Audio to Text\` and push to `https://github.com/siddu-k/Appkeys-dontdelete.git`.
4. Build the signed bundle:
   ```powershell
   $env:JAVA_HOME = "C:\Users\srida\.jdks\jbr-21.0.13.1"
   .\gradlew.bat :app:bundleRelease
   ```
5. Upload `app/build/outputs/bundle/release/app-release.aab` to Google Play Console.
