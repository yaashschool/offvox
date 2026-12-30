# Google Play Submission Checklist

## Automated Artifacts Built Locally
- [x] Signed release bundle: `app/build/outputs/bundle/release/app-release.aab` (with 16 KB ELF page alignment, `targetSdk 36`, `minSdk 26`, R8 shrinking enabled)
- [x] Debug APK tested on emulator: `app/build/outputs/apk/debug/app-debug.apk`
- [x] Upload keystore generated (gitignored): `keystore/offvox-upload.jks` + `keystore.properties`
  > **IMPORTANT:** Back up `keystore/offvox-upload.jks` and `keystore.properties` to a secure password manager right away. Never commit them to Git!

## Manual Steps Required in Google Play Console
1. **Create App:** Package name `com.yaash.offvox`, App name `OffVox`, Free, App (not Game).
2. **Host Privacy Policy:** Publish `play_store/PRIVACY_POLICY.md` at a public HTTPS URL (e.g. GitHub Pages or repo README/link) and paste the URL in Play Console → App content → Privacy policy.
3. **Upload Store Graphics:**
   - App icon: `512×512` PNG (32-bit, no alpha)
   - Feature graphic: `1024×500` PNG/JPEG
   - Phone screenshots: at least 2 (recommended: Setup screen, Language Manager, Settings, and IME Voice Pad in action — we can capture emulator screenshots!)
4. **App Content Declarations:**
   - **Data safety:** No data collected, no data shared (audio processed ephemerally on-device; internet strictly for optional user-initiated model download).
   - **Ads:** No, my app does not contain ads.
   - **Content rating:** Complete questionnaire (Everyone / PEGI 3).
   - **Target audience:** General / all ages (no children-targeted features).
   - **Microphone permission justification:** On-device offline speech-to-text dictation initiated explicitly by tapping the microphone button in the keyboard.
   - **Government / Health / Financial features:** None.
5. **Release Track:** Upload `app-release.aab` to **Internal testing** first, verify on a physical ARM64 device, then promote to **Closed / Production**.
