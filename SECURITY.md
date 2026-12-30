# Security Policy

## Privacy & Threat Model

OffVox is designed to be **100% offline during dictation**:

* Audio captured by `RECORD_AUDIO` stays strictly in transient memory during inference and is never persisted to disk or transmitted over the network.
* `INTERNET` permission is used **only** when the user explicitly initiates a language pack download.
* Downloaded language packs are verified against their pinned **SHA-256 checksum** before decompression and installation into app-private storage.
* Locally imported model files (`.tzf`, `.tzf.gz`, `.onnx`, `.onnx.gz`, `.tpar`, `.tpar.gz`) are validated via TinyASR's loader before replacing any active pack.
* OffVox never includes analytics, crash-reporting SDKs, advertising SDKs, or cloud fallback APIs.

## Reporting a Vulnerability

If you discover a security or privacy issue (for example, an unsafe file import path, checksum bypass, unexpected network request, or buffer handling issue in `native/jni/`):

1. **Do not** disclose the issue publicly until it has been reviewed.
2. Open a private GitHub Security Advisory on the repository or email the YAASH security maintainers.
3. Include affected OffVox version, Android version/device ABI, steps to reproduce, and impact summary.

We aim to acknowledge reports within **72 hours** and ship fixes promptly for high-severity issues.
