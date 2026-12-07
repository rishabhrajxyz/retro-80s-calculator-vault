# Retro-80s Calculator (RASIO-80*)

A vintage 1980s pocket hardware calculator for Android inspired by classic **RASIO-80* (SL-007)** calculators, built with **Kotlin** and **Jetpack Compose** — featuring switchable 80s display skins, tactile haptic controls, and an AES-256 encrypted hidden Vault inside.

## Features

- **Authentic 1980s Hardware Look & Feel**: Glowing VFD readout with `LAST:` expression recall, tactile 3D key layout, and retro snap-open / snap-shut launch animations.
- **Switchable 80s Display Themes (`DISP`)**: Cycle instantly between **80s Green VFD**, **Amber CRT**, **Cyber Cyan VFD**, and **Vintage Olive LCD** directly from the display bezel.
- **Tactile Haptic Control (`VIB: ON/OFF`)**: Hardware-style LED switch alongside `BEEP: ON/OFF` to turn button vibration feedback on or off anytime.
- **Standard & Scientific (`SCI`) Modes**: Full 4×5 everyday keypad plus a toggleable scientific keypad (`sin`, `cos`, `tan`, `2nd` functions, `DEG`/`RAD`, logs, powers, and constants).
- **80s/90s Retro Audio & CRT Pulse Display**: 7 rotating retro sound effects with a live oscilloscope visualizer and quick `BEEP: ON/OFF` toggle.
- **9-Category Unit & Tip Converter**: Built-in converter for everyday units and quick tip calculations.
- **Session History**: Review and reuse previous calculations anytime.
- **Hidden Encrypted Vault**:
  - Private AES-256-GCM encrypted storage for Photos, Videos, Documents, Audio, Notes, and custom sections with in-app viewers and encrypted `.rvault` backup export/import.
  - **Optional Fingerprint / Biometric Unlock**: Hardware-backed Android Keystore biometric unlock alongside your numeric passcode (configurable in Vault Settings).
  - **Flip / Shake Instant Lock**: Flipping the phone face-down or shaking it immediately locks the Vault back to the normal calculator (individually toggleable in Vault Settings).
  - **Recents Screen Protection**: Dynamically hides Vault screens from Android Recents and screenshots (`FLAG_SECURE`).
- **Adaptive Layout & Keyboard Support**: Responsive layout for phones, foldables, tablets, and hardware keyboards.

## Hidden Vault — First-Time Setup

1. **Open the Vault:** Type **`25 + 357 =`** on the calculator *(only `+` opens the Vault; other operators with `25` and `357` calculate normally)*.
2. **Default Password:** Enter **`007`** on the numeric keypad.
3. **Recommended First Steps:** After unlocking, open **Vault Settings** to:
   - Change the default passcode **`007`** to your own numeric passcode *(existing files stay safe and readable)*.
   - Optionally enable **Fingerprint / Biometric unlock** for fast hardware-backed unlocking.
   - Generate and save your one-time **Recovery Key** in case you forget your passcode.
   - Customize your secret trigger (`[Number A] [Operator] [Number B] =`), **Flip / Shake instant lock**, and auto-lock timer.

> **Security Tip:** Entering a wrong passcode silently returns to the normal calculator, and 5 failed attempts activate a progressive lockout timer.

## Special Tribute Easter Egg

- Type **`777777777777`** (twelve `7`s) to trigger the special **`Thala For A Reason #MSD7#`** tribute animation with background music *(press `AC` anytime to stop it early)*.

## Download & Install (Android)

1. Open the **Releases** section on the right side of this repository (or go to `app/src/Retro-80s-Calculator-debug.apk`).
2. Download the latest **`app-debug.apk`** onto your Android phone.
3. Tap the downloaded APK file to install *(enable "Install unknown apps" if prompted)*.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Security:** PBKDF2WithHmacSHA256, AES-256-GCM, Android Keystore Biometric `CryptoObject`, `FLAG_SECURE`
- **Min SDK:** Android 7.0 (API 24)
- **Target SDK:** Android 16 (API 36)
- **CI/CD:** GitHub Actions automatic debug APK build & GitHub Releases publishing

## Building from Source

```bash
./gradlew :app:assembleDebug
```

The debug APK will be generated at `app/build/outputs/apk/debug/app-debug.apk` (and mirrored to `app/src/Retro-80s-Calculator-debug.apk`).
