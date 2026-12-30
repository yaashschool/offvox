# Supported Languages & Model Packs

OffVox uses quantized INT4 Zipformer packs from [TelegramMessenger/TinyASR](https://huggingface.co/TelegramMessenger/TinyASR), mirrored in [our GitHub release](https://github.com/yaashschool/offvox/releases/tag/models-v1). The app downloads only from that mirror, so never replace or delete its files: publish a new tag instead. Each pack is **~31–38 MiB** compressed (`.tzf.gz`) and decompressed automatically into app-private storage (`filesDir/models/`) for fast disk-streamed loading via `tinyasr_load_file()`.

## Launch Packs

| Pack ID | Languages Included | Compressed Size | SHA-256 (compressed) |
| --- | --- | --- | --- |
| `en-es-it-pt` | English, Spanish, Italian, Portuguese | 30.7 MiB | `7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20` |
| `hi-mr-ur` | Hindi, Marathi, Urdu | 30.4 MiB | `e3e961db0dfb0fc7508b70015280a1e7aae97d5a458840ca08b7d475e59a94ed` |
| `ta-te-kn-ml` | Tamil, Telugu, Kannada, Malayalam | 37.0 MiB | `650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853` |

## Additional Pre-Configured Packs

| Pack ID | Languages Included | Compressed Size |
| --- | --- | --- |
| `gu-bn-pa-si-or-as` | Gujarati, Bengali, Punjabi, Sinhala, Odia, Assamese | 36.5 MiB |
| `en-ru-uk` | English, Russian, Ukrainian | 31.9 MiB |

## Shared Support Files

| File | Purpose | Required | Compressed Size |
| --- | --- | --- | --- |
| `silero_vad.onnx.gz` | Silero VAD (voice activity & end-of-turn detection) | Yes | 1.85 MiB |
| `tinypar.tpar.gz` | Automatic line/paragraph formatting | Optional | 0.68 MiB |
| `tinylid.bin.gz` | Spoken language identification (future auto-detect) | Optional | 3.70 MiB |

## Offline Sideloading

For offline devices, schools, or clinics:

1. Download the desired `.tzf.gz` (or uncompressed `.tzf`) and `silero_vad.onnx.gz` (or `silero_vad.onnx`) on any computer.
2. Copy them to the Android device or SD card.
3. Open **OffVox → Language Manager → Import Local File**.
4. Select the file; OffVox decompresses `.gz` automatically if needed, validates the pack filename/header, and stores it in app-private storage.

## Note on TinyASR Multi-Language Packs

TinyASR requires **exactly one language code** per recognition session (`tinyasr_session_new`). When a multi-language pack like `ta-te-kn-ml` is installed, users can switch among any language inside that pack (for example, `ta`, `te`, `kn`, `ml`) directly from the **Language** button on the voice pad without downloading a second pack.
