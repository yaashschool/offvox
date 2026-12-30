# OffVox Privacy Policy

**Effective Date:** December 30, 2026  
**Developer:** YAASH (`com.yaash.offvox`)

OffVox is a 100% offline, open-source voice-typing keyboard for Android.

## 1. Audio & Voice Data
- When you tap the microphone button, OffVox captures audio solely to transcribe speech into text **directly on your device's CPU** using TinyASR.
- Audio is processed strictly in transient RAM and is **never recorded to disk, stored, logged, or transmitted over the network**.

## 2. Text You Dictate
- Transcribed text is committed directly to the Android text field you selected via `InputConnection`.
- OffVox does **not** collect, transmit, or store your typed or dictated text, except for a temporary in-memory undo stack used while the keyboard is active.

## 3. Internet Access
- OffVox requests `android.permission.INTERNET` **strictly** so you can optionally download TinyASR speech model packs from OffVox's own GitHub release (`https://github.com/yaashschool/offvox/releases/tag/models-v1`).
- Each download is verified with a pinned SHA-256 checksum.
- No audio, text, identifiers, diagnostics, or analytics are ever sent during or after setup.

## 4. Local Files & Custom Replacements
- Downloaded or sideloaded language packs are stored privately in app internal storage (`filesDir/models/`).
- Optional custom word-replacement rules and accessibility preferences are stored locally in app `SharedPreferences` with Android cloud backup disabled (`android:allowBackup="false"`).

## 5. Third-Party SDKs, Ads & Analytics
- OffVox contains **zero** ads, **zero** analytics SDKs, **zero** crash reporters, and **zero** tracking libraries.

## 6. Children's Privacy
- Because OffVox collects no personal data, it is safe for users of all ages.

## 7. Contact
- For privacy questions or security reports, open an issue or security advisory on the official OffVox GitHub repository (`https://github.com/yaashschool/offvox`).
