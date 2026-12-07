# Retro-80s Calculator (RASIO-80*)

A vintage 1980s pocket hardware calculator for Android inspired by classic **RASIO-80* (SL-007)** calculators, built with **Kotlin** and **Jetpack Compose**.

## Features

- **Authentic 1980s Hardware Look & Feel**: Glowing VFD readout with `LAST:` expression recall, tactile key layout, and retro snap-open / snap-shut launch animations.
- **Standard & Scientific (`SCI`) Modes**: Full 4×5 everyday keypad plus a toggleable scientific keypad (`sin`, `cos`, `tan`, `2nd` functions, `DEG`/`RAD`, logs, powers, and constants).
- **80s/90s Retro Audio & CRT Pulse Display**: Rotating retro sound effects with a live oscilloscope visualizer and quick `BEEP: ON/OFF` toggle.
- **9-Category Unit & Tip Converter**: Built-in converter for everyday units and quick tip calculations.
- **Session History**: Review and reuse previous calculations anytime.
- **Adaptive Layout & Keyboard Support**: Responsive layout for phones, foldables, tablets, and hardware keyboards.

## Download & Install (Android)

1. Open the **Releases** section on the right side of this repository (or go to `app/src/Retro-80s-Calculator-debug.apk`).
2. Download the latest **`app-debug.apk`** onto your Android phone.
3. Tap the downloaded APK file to install *(enable "Install unknown apps" if prompted)*.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Min SDK:** Android 7.0 (API 24)
- **Target SDK:** Android 16 (API 36)
- **CI/CD:** GitHub Actions automatic debug APK build & GitHub Releases publishing

## Building from Source

```bash
./gradlew :app:assembleDebug
