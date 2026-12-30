# Accessibility Guide

OffVox is built specifically for users with **motor or mobility disabilities**, **low vision**, and **screen-reader users**, while remaining fast and comfortable for everyone.

## Design Principles

1. **Large, Forgiving Touch Targets:**
   - The primary **Speak / Stop** microphone button occupies the largest central zone of the voice pad (minimum **112dp** height, scalable up to **160dp**).
   - Secondary controls (**Undo**, **Delete**, **Newline**, **Send**, **Language**, **QWERTY**) are at least **56dp** tall (scalable in Settings).
2. **High-Contrast Visual Themes:**
   - Default **High-Contrast Dark** palette (`#000000` / `#121212` backgrounds, `#FFFFFF` text, `#FFD600` active listening indicator, `#00E676` send accent, `#FF5252` delete/stop accent).
   - Optional **High-Contrast Light** palette for bright outdoor use.
3. **TalkBack & Switch Access Support:**
   - Every button provides clear, concise `contentDescription` strings and updated state announcements (`"Start voice dictation"`, `"Listening. Tap to stop dictation"`, `"Switch language. Current: English"`).
   - Logical left-to-right, top-to-bottom focus traversal order.
   - Live status banner announces state transitions (`Listening`, `Processing`, `Model not loaded`, `Error`) using `accessibilityLiveRegion="polite"`.
4. **Clear Multi-Modal Feedback:**
   - Distinct **visual** (color + icon + animated pulse bar), **haptic** (optional vibration on start/stop/command/error), and **status text** cues so users never have to guess whether the mic is active.
5. **Single-Tap QWERTY Handoff:**
   - The **QWERTY** key invokes Android's system input-method picker so users can switch back to Gboard or another keyboard instantly without navigating Settings.
6. **Hands-Free Voice Editing:**
   - Configurable voice commands for **Undo**, **Delete**, **Newline**, **Send**, and **Clear All** in English, Hindi, and Tamil.
   - Users can disable voice commands in Settings if they prefer dictating those words literally.

## Testing Checklist

- [ ] Enable TalkBack and verify every control on Setup, Language Manager, Settings, and the IME voice pad is announced accurately.
- [ ] Verify Switch Access can reach Mic, Undo, Delete, Newline, Send, Language, and QWERTY in logical order.
- [ ] Verify font scaling at `1.3x` and `1.6x` does not clip labels or hide buttons.
- [ ] Verify touch targets remain ≥ 48dp (≥ 56dp for pad keys) across small and large screens.
