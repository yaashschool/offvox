# Third-Party Notices

OffVox (`com.yaash.offvox`) is licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)** — see [LICENSE](LICENSE).

This project includes or downloads the following third-party open-source components:

## TinyASR Runtime & Quantized Models
- **Source:** https://github.com/dkaraush/tinyasr
- **Models:** https://huggingface.co/TelegramMessenger/TinyASR
- **License:** **Apache License 2.0** (covers both the Rust/C library and the quantized INT4 model packs in `models/` including `*.tzf.gz` and `tinypar.tpar.gz`).
- Apache-2.0 is compatible with GPL-3.0-or-later. Redistributed copies retain the upstream Apache-2.0 `LICENSE` text.

## Training Dataset Attribution (TinyASR Models)
- TinyASR models were trained primarily on **[YODAS v3](https://huggingface.co/datasets/espnet/yodas3)** (ESPnet), licensed under **Creative Commons Attribution 3.0 (`CC BY 3.0`)**. See the upstream dataset card for per-source audio attribution.

## Silero VAD
- **Source:** https://github.com/snakers4/silero-vad
- **File:** `silero_vad.onnx` / `silero_vad.onnx.gz`
- **License:** **MIT License**.

## AndroidX & Kotlin Standard Libraries
- `androidx.core:core-ktx`, `androidx.appcompat:appcompat`, `org.jetbrains.kotlinx:kotlinx-coroutines-android` — **Apache License 2.0**.
