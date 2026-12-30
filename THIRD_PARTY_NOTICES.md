# Third-Party Notices

OffVox (`com.yaash.offvox`) is licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)** — see [LICENSE](LICENSE).

This project includes or downloads the following third-party open-source components:

## TinyASR Runtime & Quantized Models
- **Source:** https://github.com/dkaraush/tinyasr
- **Models:** https://huggingface.co/TelegramMessenger/TinyASR
- **Mirror used by the app (unmodified files):** https://github.com/yaashschool/offvox/releases/tag/models-v1
- **License:** **Apache License 2.0** (covers both the Rust/C library and the quantized INT4 model packs in `models/` including `*.tzf.gz` and `tinypar.tpar.gz`).
- Apache-2.0 is compatible with GPL-3.0-or-later. Redistributed copies retain the upstream Apache-2.0 `LICENSE` text.

## Training Dataset Attribution (TinyASR Models)
- TinyASR models were trained primarily on **[YODAS v3](https://huggingface.co/datasets/espnet/yodas3)** (ESPnet), licensed under **Creative Commons Attribution 3.0 (`CC BY 3.0`)**. See the upstream dataset card for per-source audio attribution.

## Silero VAD
- **Source:** https://github.com/snakers4/silero-vad
- **File:** `silero_vad.onnx` / `silero_vad.onnx.gz`
- **License:** **MIT License**, full text below.

```text
MIT License

Copyright (c) 2020-present Silero Team

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## AndroidX & Kotlin Standard Libraries
- `androidx.core:core-ktx`, `androidx.appcompat:appcompat`, `org.jetbrains.kotlinx:kotlinx-coroutines-android` — **Apache License 2.0**.
