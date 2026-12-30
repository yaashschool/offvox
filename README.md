# OffVox

**100% offline, open-source voice-typing keyboard for Android — powered by [TinyASR](https://github.com/dkaraush/tinyasr).**

Built by **YAASH** for universal accessibility: fast, hands-free dictation designed for people with motor or mobility disabilities and useful for anyone who wants private, offline voice typing on the go.

## Features

* **100% Offline After Setup:** Speech recognition runs entirely on-device (CPU-only, no cloud servers, no API keys, no telemetry).
* **Voice-First Keyboard Pad:** Giant microphone button paired with large, high-contrast **Undo**, **Delete**, **Newline**, **Send**, **Language Switch**, and **QWERTY Switch** (hands off instantly to your system keyboard).
* **Multilingual Launch:** Out-of-the-box support for **English**, **Hindi**, and **Tamil**, with self-serve downloads for additional TinyASR language packs (~30–38 MiB each).
* **Zero-Internet Sideloading:** Import `.bin` / pack files directly from local storage or SD card—useful for offline devices, clinics, and schools.
* **Privacy by Design:** Audio never leaves your device. Network access is used strictly when you explicitly download a language pack.

## Why TinyASR?

* Tiny **30–38 MiB** INT4-quantized packs (~40–46 MB RAM loaded).
* Zero-dependency **Rust runtime with a C API** (ARM NEON/`dotprod`/`i8mm` SIMD).
* Two-pass decoding (fast live greedy output + full-context second pass) with automatic punctuation, capitalization, and word timestamps.
* Strong accuracy on **South Asian languages** (including Tamil and Hindi) compared to existing built-in offline dictation engines.

## Repository Structure

```text
offvox/
├── LICENSE                     # GNU GPL v3.0
├── README.md
├── CONTRIBUTING.md
├── SECURITY.md
├── config/                     # Decoupled JSON configs (reusable for future iOS port)
│   ├── voice_commands/         # Command aliases (undo, delete, newline, send) per language
│   └── dictionaries/           # Starter word-replacement / correction presets
├── native/
│   ├── tinyasr/                # TinyASR submodule or pinned source build
│   └── jni/                    # C/C++ JNI bridge wrapping tinyasr.h & tinylid.h
├── app/
│   └── src/main/
│       ├── kotlin/com/yaash/offvox/
│       │   ├── ime/            # InputMethodService, giant-mic pad UI, IME switcher
│       │   ├── audio/          # AudioRecord capture + optional Silero VAD
│       │   ├── engine/         # SpeechEngine interface + TinyAsrEngine implementation
│       │   ├── commands/       # Voice command parser & undo stack
│       │   ├── models/         # Language pack downloader, SHA-256 verifier, local importer
│       │   └── ui/             # Setup wizard, language manager, accessibility settings
│       └── res/                # High-contrast layouts, TalkBack content descriptions, strings
├── docs/
│   ├── ARCHITECTURE.md
│   ├── ACCESSIBILITY.md
│   └── LANGUAGES.md
└── .github/workflows/
    └── build.yml               # Android build & test CI
```

## Architecture Overview

1. **Audio Capture (`audio/`):** Captures 16 kHz mono PCM via `AudioRecord` inside the `InputMethodService` (direct mic access on Android; no background relay required).
2. **Inference (`native/jni/` + `engine/`):** Streams audio frames through the TinyASR C API on a dedicated background thread and delivers live partial hypotheses plus finalized punctuated text.
3. **Command Layer (`commands/`):** Intercepts configurable voice commands (`undo`, `delete`, `new line`, `send`) before committing text via `InputConnection`.
4. **Language Pack Manager (`models/`):** Stores user-selected TinyASR packs in app-private storage, verifies SHA-256 checksums on download, and supports manual file import.
5. **QWERTY Handoff (`ime/`):** Delegates directly to Android's input-method switcher so users can jump to Gboard or their preferred QWERTY keyboard in one tap.

## Permissions & Privacy

| Permission | Purpose |
| ----- | ----- |
| `RECORD_AUDIO` | On-device voice capture for speech-to-text. Audio is never saved or transmitted. |
| `INTERNET` *(optional/user-initiated)* | Downloading TinyASR language packs when requested by the user. |

* No ads, no analytics, no accounts, no cloud fallback.
* Works offline immediately after downloading or importing at least one language pack.

## Getting Started (Build from Source)

### Prerequisites

* Android Studio (latest stable) & Android SDK (API 26+ recommended)
* Android NDK & CMake
* Rust toolchain (`rustup`) with Android targets (`aarch64-linux-android`, `armv7-linux-androideabi`)

### Build Steps

```bash
git clone --recurse-submodules https://github.com/yaashschool/offvox.git
cd offvox

# 1. Build TinyASR static library with C API (adjust target for your device)
cd native/tinyasr
cargo build --release --features c-api --target aarch64-linux-android
cd ../..

# 2. Build debug APK
./gradlew assembleDebug
```

### Enable OffVox on Your Device

1. Open **OffVox** and complete setup (download or import **English**, **Hindi**, or **Tamil**).
2. Go to **Settings → System → Keyboard → On-screen keyboard** and enable **OffVox**.
3. Tap any text field, switch to **OffVox**, and press the giant mic button to start dictating.

## Distribution Targets

* **GitHub Releases** (direct APK)
* **F-Droid** (GPLv3-friendly reproducible builds)
* **Google Play** (`com.yaash.offvox`)

## Roadmap

* [ ] **v0.1 (MVP):** Android IME voice pad (Mic, Undo, Delete, Newline, Send, Language, QWERTY switch) + TinyASR for English, Hindi, and Tamil.
* [ ] **v0.2:** Local pack file import, SHA-256 manifest verification, custom word-replacement dictionary.
* [ ] **v0.3:** Hands-free voice commands in Hindi and Tamil, TalkBack tuning, adjustable button sizing/haptics.
* [ ] **v0.4:** F-Droid metadata and additional TinyASR language packs.
* [ ] **Future:** Revisit iOS using the decoupled `config/` command & dictionary layer.

## Contributing

Contributions are welcome—especially for **accessibility testing**, **new language command packs**, **Tamil/Hindi/English transcription feedback**, and **UI contrast/TalkBack improvements**. See `CONTRIBUTING.md` to get started.

## License

OffVox is free and open-source software licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)**—see [LICENSE](LICENSE) for full terms.

This project uses [TinyASR](https://github.com/dkaraush/tinyasr) (**Apache-2.0**, including its quantized models) and [Silero VAD](https://github.com/snakers4/silero-vad) (**MIT**). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for full attribution.
