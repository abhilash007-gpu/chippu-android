# chippu-android

Lightweight native Kotlin + Jetpack Compose Android version of **chippu** — the kawaii pixel-art Pomodoro timer with 22 buddies and Markdown / Obsidian logging.

## Features
- Crisp `Canvas` pixel-art avocado + 21 transparent pixel buddies (`FilterQuality.None`)
- Circular pit timer with clockwise growing tan wedge (`#c38a42`)
- Wall-clock accurate background `ForegroundService` + ongoing notification
- 880 Hz square-wave `AudioTrack` alarm + vibration + 220 ms pit flash
- Storage Access Framework (SAF) logging to your Obsidian vault folder or any `.md` file

## Build APK
Built automatically on every push via GitHub Actions (`.github/workflows/build-apk.yml`), or open in Android Studio and run `./gradlew assembleRelease`.
