# chippu-android

Lightweight native Kotlin + Jetpack Compose Android version of **chippu** — matching the desktop Pomodoro experience with the octopus mascot, speech-bubble focus input, eye-blink animation, 22 buddies, todo list, session log viewer, and Markdown / Obsidian logging.

## Features
- Pixel-art octopus mascot + 21 transparent pixel buddies (`FilterQuality.None`) with natural eye-blink animation (no bobbing)
- Top speech-bubble task input (`"Name your focus"`) and coral-accent circular pit timer (`#c38a42` clockwise elapsed wedge)
- Workspace sheet (`•••`) with Todo list (`Focus` quick-start), searchable & date-filtered Markdown log viewer, `25m Focus` / `5m Break` presets, buddy picker, size slider, `End chime` toggle, and `Keep screen on`
- Wall-clock accurate background `ForegroundService` + ongoing notification
- 880 Hz square-wave `AudioTrack` alarm + vibration + 220 ms pit flash
- Storage Access Framework (SAF) logging to your Obsidian vault folder or any `.md` file

## Build APK
Built automatically on every push via GitHub Actions (`.github/workflows/build-apk.yml`), or open in Android Studio and run `./gradlew assembleRelease`.
