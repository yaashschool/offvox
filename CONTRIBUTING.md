# Contributing to OffVox

Thank you for helping make **OffVox** more accessible, accurate, and private for everyone!

## Ways to Contribute

1. **Accessibility Testing:** Test OffVox with TalkBack, Switch Access, Voice Access, high-contrast modes, and large font scales. Report tap-target, focus-order, or haptic issues.
2. **Voice Command Packs:** Add or refine command aliases in `config/voice_commands/<lang>.json` (for example: `en`, `hi`, `ta`, or new TinyASR languages).
3. **Correction Dictionaries:** Improve starter word-replacement presets in `config/dictionaries/<lang>.json`.
4. **Transcription Feedback:** Share anonymized notes on recognition quirks for English, Hindi, Tamil, and other South Asian languages.
5. **Android / Rust / JNI Engineering:** Improve latency, battery usage, CPU core pinning, F-Droid reproducibility, or test coverage.

## Development Workflow

1. Clone the repository and fetch `native/tinyasr`.
2. Ensure Android SDK (API 26+ min / API 35+ target), NDK, CMake, and Rust (`rustup`) with Android targets are installed.
3. Build TinyASR static libraries:
   - `aarch64-linux-android`
   - `armv7-linux-androideabi`
   - `x86_64-linux-android` (for emulator testing)
4. Run unit tests: `./gradlew testDebugUnitTest`.
5. Build debug APK: `./gradlew assembleDebug`.

## Pull Request Guidelines

* Keep changes focused and explain accessibility impact if modifying UI or layouts.
* Do **not** add telemetry, ads, analytics, or network calls outside explicit user-initiated language pack downloads.
* Ensure all new UI controls include meaningful TalkBack `contentDescription` labels and meet minimum **48dp** (ideally **64dp+** on the voice pad) touch targets.
* By contributing, you agree that your contributions are licensed under **GPL-3.0-or-later**.
