# OffVox Architecture

OffVox is a 100% offline Android voice-typing keyboard (`InputMethodService`) powered by [TinyASR](https://github.com/dkaraush/tinyasr).

## High-Level Data Flow

```text
Microphone (16 kHz mono PCM16)
        │
        ▼
AudioRecorder (audio/)  ─── converts to normalized float32 [-1.0, 1.0]
        │
        ▼
SpeechEngine / TinyAsrEngine (engine/)
        │
        ▼
JNI Bridge (native/jni/offvox_jni.cpp)
        │   • CPU big-core pinning (sched_setaffinity via cpu_capacity)
        │   • Calls tinyasr.h C API (libtinyasr.a)
        ▼
JSON Events (partial / commit / replace / eou)
        │
        ▼
VoiceCommandParser + WordReplacer + UndoStack (commands/)
        │   • Loads config/voice_commands/<lang>.json (via bundled assets)
        │   • Loads config/dictionaries/<lang>.json + user custom overrides
        ▼
InputConnection (ime/OffVoxInputMethodService.kt)
```

## Module Layout

| Package | Responsibility |
| --- | --- |
| `ime/` | `OffVoxInputMethodService`, giant-mic voice pad view binding, composing/commit text updates, haptics, quick QWERTY handoff (`InputMethodManager.showInputMethodPicker()`). |
| `audio/` | `AudioRecorder` wrapping `AudioRecord` at 16 kHz mono PCM16 → float32 frames with RMS level callback for live visual feedback. |
| `engine/` | `SpeechEngine` interface, `TinyAsrEngine` implementation, `TinyAsrNative` JNI declarations, JSON event parser. |
| `commands/` | `VoiceCommandParser` (decoupled alias matching per language), `DictionaryReplacer` (preset + user custom word replacements), `UndoStack` (tracks committed segments and deletions for reliable undo). |
| `models/` | `ModelManifest`, `ModelRepository` (app-private storage in `filesDir/models/`), `ModelDownloader` (streaming HTTPS + SHA-256 verification + GZIP decompression), `ModelImporter` (SAF document picker import of `.tzf`, `.tzf.gz`, `.onnx`, `.onnx.gz`, `.tpar`, `.tpar.gz`). |
| `prefs/` | `OffVoxPreferences` (`SharedPreferences` wrapper for active language, button scale, high-contrast theme, haptics, voice commands toggle, auto-punctuation, beam width, low-CPU mode). |
| `ui/` | `MainActivity` (setup wizard / status dashboard), `LanguagesActivity` (download / import / delete / select packs), `SettingsActivity` (accessibility, sizing, haptics, custom dictionary editor, privacy notice). |

## Native Build Architecture

- `native/tinyasr/` contains the zero-dependency Rust library compiled with `--release --features c-api`.
- Supported Android ABIs:
  - `arm64-v8a` (`aarch64-linux-android`, ARM NEON)
  - `armeabi-v7a` (`armv7-linux-androideabi`)
  - `x86_64` (`x86_64-linux-android`, emulator testing)
- `native/jni/CMakeLists.txt` compiles `offvox_jni.cpp` and links the prebuilt `libtinyasr.a` per ABI into `liboffvox_jni.so`.
- `tinyasr_load_file()` streams `.tzf` weights directly from disk paths so the raw model file is not duplicated in RAM.

## Threading & Lifecycle

- One dedicated inference worker thread (`HandlerThread` / single-thread `ExecutorService`) owns each `tinyasr_session` (since TinyASR sessions are not thread-safe per object).
- On model load, the worker thread pins itself to big CPU cores using `/sys/devices/system/cpu/cpu*/cpu_capacity` and passes the core count to `tinyasr_set_threads()`.
- Audio frames are read on a separate `AudioRecord` thread and queued to the inference worker.
- All `InputConnection` edits happen on the Android main thread.

## Config Decoupling (Future iOS Reuse)

Language voice commands (`config/voice_commands/*.json`), starter dictionaries (`config/dictionaries/*.json`), and model catalog (`config/models_manifest.json`) live at the repository root and are packaged into Android assets at build time so a future iOS keyboard extension can share the exact same files.
