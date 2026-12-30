import os
from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaFileUpload

PKG = "com.yaash.offvox"
KEY_PATH = os.environ["PLAY_SERVICE_ACCOUNT_JSON"]
AAB_PATH = "app/build/outputs/bundle/release/app-release.aab"
GRAPHICS_DIR = "play_store/graphics"

TITLE = "OffVox Voice Keyboard"
SHORT_DESC = "100% offline voice-typing keyboard for English, Hindi & Tamil. Zero ads."
FULL_DESC = """OffVox is a 100% offline, open-source voice-typing keyboard for Android built by YAASH for universal accessibility. Powered by TinyASR, it runs fast, private speech recognition entirely on your device's CPU — no cloud servers, no API keys, no ads, and no telemetry.

KEY FEATURES
• 100% Offline After Setup: Download compact ~31–38 MiB language packs once and dictate completely offline — even in airplane mode.
• Compact, Accessible Voice Pad: Leaves more room to read on screen, with one-tap Undo, Delete, Newline, Send/Done, direct language pills, an All Languages drawer, and instant QWERTY handoff.
• Multilingual Launch: Support for English, Hindi (हिन्दी), and Tamil (தமிழ்), plus additional South Asian and international TinyASR packs.
• Zero-Internet Sideloading: Import .tzf, .gz, or .onnx pack files directly from local storage or SD card — ideal for schools, clinics, and offline devices.
• Hands-Free Voice Commands: Speak "undo", "delete", "new line", or "send" in English, Hindi, or Tamil (toggleable in Settings).
• Built for Accessibility: High-contrast dark and light themes, adjustable button sizing, haptic feedback, TalkBack descriptions, optional paragraph breaks (tinypar), battery-saver mode, and custom word replacements.

PRIVACY FIRST
Audio is processed strictly in transient device RAM on CPU and never recorded, stored, or uploaded. Internet access is used only when you explicitly download a language pack (verified with pinned SHA-256 checksums).

OPEN SOURCE
OffVox is free and open-source software licensed under GPL-3.0-or-later. Uses TinyASR (Apache-2.0) and Silero VAD (MIT)."""

assert len(TITLE) <= 30, f"Title too long: {len(TITLE)}"
assert len(SHORT_DESC) <= 80, f"Short desc too long: {len(SHORT_DESC)}"
assert len(FULL_DESC) <= 4000, f"Full desc too long: {len(FULL_DESC)}"

creds = service_account.Credentials.from_service_account_file(
    KEY_PATH,
    scopes=["https://www.googleapis.com/auth/androidpublisher"],
)
svc = build("androidpublisher", "v3", credentials=creds, cache_discovery=False)

edit = svc.edits().insert(packageName=PKG, body={}).execute()
edit_id = edit["id"]
print(f"Opened edit: {edit_id}")

# 1. Update en-US listing
svc.edits().listings().update(
    packageName=PKG,
    editId=edit_id,
    language="en-US",
    body={
        "language": "en-US",
        "title": TITLE,
        "shortDescription": SHORT_DESC,
        "fullDescription": FULL_DESC,
    },
).execute()
print("Updated en-US listing")

# 2. Upload icon (512x512)
svc.edits().images().deleteall(packageName=PKG, editId=edit_id, language="en-US", imageType="icon").execute()
svc.edits().images().upload(
    packageName=PKG,
    editId=edit_id,
    language="en-US",
    imageType="icon",
    media_body=MediaFileUpload(os.path.join(GRAPHICS_DIR, "icon_512.png"), mimetype="image/png"),
).execute()
print("Uploaded icon_512.png")

# 3. Upload feature graphic (1024x500)
svc.edits().images().deleteall(packageName=PKG, editId=edit_id, language="en-US", imageType="featureGraphic").execute()
svc.edits().images().upload(
    packageName=PKG,
    editId=edit_id,
    language="en-US",
    imageType="featureGraphic",
    media_body=MediaFileUpload(os.path.join(GRAPHICS_DIR, "feature_graphic_1024x500.png"), mimetype="image/png"),
).execute()
print("Uploaded feature_graphic_1024x500.png")

# 4. Upload phone screenshots
svc.edits().images().deleteall(packageName=PKG, editId=edit_id, language="en-US", imageType="phoneScreenshots").execute()
for shot in [
    "promo_01_setup.png",
    "promo_02_voice_pad.png",
    "promo_03_languages.png",
    "promo_04_settings.png",
]:
    path = os.path.join(GRAPHICS_DIR, shot)
    svc.edits().images().upload(
        packageName=PKG,
        editId=edit_id,
        language="en-US",
        imageType="phoneScreenshots",
        media_body=MediaFileUpload(path, mimetype="image/png"),
    ).execute()
    print(f"Uploaded {shot}")

# 5. Upload signed AAB
bundle = svc.edits().bundles().upload(
    packageName=PKG,
    editId=edit_id,
    media_body=MediaFileUpload(AAB_PATH, mimetype="application/octet-stream", resumable=True),
).execute()
version_code = bundle["versionCode"]
print(f"Uploaded AAB versionCode={version_code}")

# 6. Assign to internal testing track (try draft first if unreviewed)
release_body = {
    "releases": [
        {
            "name": "0.1.0",
            "versionCodes": [str(version_code)],
            "status": "draft",
            "releaseNotes": [
                {
                    "language": "en-US",
                    "text": "Initial OffVox release: 100% offline voice-typing keyboard powered by TinyASR for English, Hindi, and Tamil with hands-free voice commands, high-contrast themes, and local pack import.",
                }
            ],
        }
    ]
}
svc.edits().tracks().update(
    packageName=PKG,
    editId=edit_id,
    track="internal",
    body=release_body,
).execute()
print("Assigned to internal track (draft)")

# 7. Commit edit!
committed = svc.edits().commit(packageName=PKG, editId=edit_id).execute()
print(f"COMMITTED_SUCCESS edit_id={committed['id']}")
