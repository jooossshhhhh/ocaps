# Ocaps (OPPO Capsule)

Open-source, strictly offline Android overlay app (written in Kotlin & Jetpack Compose) built first for the **OPPO A76**, wrapping its top-left punch-hole front camera in a lightweight capsule notification pill.

> **Inspired by** modern camera-cutout capsule interfaces. See the [License & Trademark Disclaimer](#license--trademark-disclaimer) below.

---

## Download

Prebuilt APKs and release notes are published on [GitHub Releases](https://github.com/jooossshhhhh/ocaps/releases).

```bash
git clone https://github.com/jooossshhhhh/ocaps.git
```

---

## Screenshots & Demo

| Onboarding & ColorOS Guide | Top-Left Capsule (Compact) | Expanded Card & Media | Cutout Calibration |
| --- | --- | --- | --- |
| *(screenshot placeholder)* | *(GIF/screenshot placeholder)* | *(screenshot placeholder)* | *(screenshot placeholder)* |

---

## Supported Devices

- **Primary target**: **OPPO A76** (ColorOS 12 on Android 11/12, Snapdragon 680, 90Hz 720x1612 LCD, top-left punch-hole camera, 4/6 GB RAM).
- **Other Android 11+ (`minSdk 30`) devices**: Supported on a best-effort basis using system `DisplayCutout.boundingRects` plus interactive drag-and-resize cutout calibration.

---

## Features (v0.1.0)

- **Top-left punch-hole capsule geometry**: Left cap wraps concentrically around the camera hole and expands smoothly right and downward (unlike centered top-edge pills).
- **Dual overlay host architecture**: Uses `TYPE_ACCESSIBILITY_OVERLAY` (renders over the status bar) and automatically falls back to `TYPE_APPLICATION_OVERLAY` (`SYSTEM_ALERT_WINDOW`).
- **Interactive Cutout Calibration**: Drag + 1 px fine-nudge directional controls + radius slider persisted in DataStore Preferences (overrides broken OEM cutout bounds).
- **Clock handling modes**: Choose whether the capsule overlaps or shifts around the left status bar clock.
- **Notifications (`NotificationListenerService`)**: App icon, title, one-line preview; tap to open the original `PendingIntent`; swipe up to dismiss; ignores ongoing/silent/group summaries; respects Do Not Disturb.
- **Media controls (`MediaSessionManager`)**: Downscaled album art, title/artist, animated waveform, play/pause/next/previous actions, and Expanded progress bar.
- **Charging & battery alerts**: Plug-in animation, percentage, fast-charging/SuperVOOC detection, and once-per-discharge low-battery warning (`<= 15%`).
- **Timer & stopwatch**: Create countdowns or stopwatches inside Ocaps with live capsule updates and completion alerts.
- **Per-app rules**: Searchable allow-list / block-list and per-app notification priority adjustments.
- **Auto-hide & accessibility**: Auto-hides in landscape, fullscreen video, games, keyboard (`IME`), and lock screen (all configurable); honors system `Remove animations` (`ANIMATOR_DURATION_SCALE`).
- **ColorOS reliability**: Step-by-step onboarding, ColorOS battery & auto-start deep links with safe generic fallbacks, `BootReceiver`, and kill-detection recovery notification (`Ocaps stopped — tap to fix`).
- **90Hz LCD lightweight design**: No heavy blur, no custom fragment shaders, bounded bitmap decoding (`<= 96px`), non-blocking window flags (`FLAG_NOT_TOUCH_MODAL`).

---

## Permissions Explained

Ocaps is **100% offline** — it does **not** declare `android.permission.INTERNET`.

| Permission | Purpose | What Is NOT Collected |
| --- | --- | --- |
| Accessibility Service (`OcapsAccessibilityService`) | Renders the capsule overlay over the status bar (`TYPE_ACCESSIBILITY_OVERLAY`) and detects fullscreen/game/IME transitions | `canRetrieveWindowContent="false"` — never reads passwords, text inputs, or screen content |
| Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) | Fallback overlay window if Accessibility is disabled | Never intercepts touches outside the capsule frame |
| Notification Access (`NotificationListenerService`) | Reads active notifications, media sessions, and DND state to populate the capsule | Processed in memory only; never saved to disk or transmitted |
| Foreground Service (`FOREGROUND_SERVICE_SPECIAL_USE`) | Keeps the overlay responsive across screens | No background work when the overlay toggle is off |
| Post Notifications (`POST_NOTIFICATIONS`) | Shows the quiet ongoing service notification and kill-recovery alert | No ads, promos, or external push |
| Ignore Battery Optimizations + Boot Completed | Prevents ColorOS from killing the overlay service and restores after reboot | Never runs unnecessary wake locks |

---

## Build & Install Instructions

### Prerequisites
- JDK 21 or 24 (`CI` validates on Temurin JDK 21)
- Android SDK (`compileSdk 37`, Platform-Tools `adb`)

### Build & Run Tests
```bash
# Static analysis, unit tests (all modules + JUnit5/Kotest/Turbine/Robolectric), Android Lint, and Debug APK
./gradlew ktlintCheck detekt testDebugUnitTest :core-events:test lintDebug assembleDebug

# Compile instrumented smoke test APK
./gradlew assembleDebugAndroidTest

# R8 minified + shrunk Release APK (unsigned unless OCAPS_KEYSTORE_PATH env vars are set)
./gradlew assembleRelease
```

### Install on OPPO A76 via ADB
1. Download the latest `Ocaps-v*.apk` from [GitHub Releases](https://github.com/jooossshhhhh/ocaps/releases) or build it locally (`./gradlew assembleDebug`).
2. Install via ADB (or sideload directly on the phone):
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
3. Open **Ocaps** and follow the in-app **Setup Wizard** (grant Accessibility Overlay or Overlay fallback, Notification Access, Battery "No restrictions", ColorOS Auto-start, and lock Ocaps in Recents).

---

## Reproducible Builds & F-Droid Notes

Ocaps is designed to be friendly for F-Droid and independent reproducible verification:
- All plugin and library coordinates are strictly pinned in `gradle/libs.versions.toml` (zero dynamic `+` versions or snapshot repositories).
- `dependenciesInfo { includeInApk = false; includeInBundle = false }` disables encrypted Google dependency metadata blocks inside the APK.
- Zero proprietary Google Play Services SDKs, zero Firebase/analytics/crash-reporting libraries, and zero network permissions (verified automatically in CI).
- Apache-2.0 licensed throughout with original/Material Symbols vector assets.

---

## Architecture

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the module dependency table, Mermaid event pipeline and state machine diagrams, priority table, and cutout math details. Also review [PRIVACY.md](PRIVACY.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and [CHANGELOG.md](CHANGELOG.md).

---

## Roadmap (v0.2+)

Planned (not yet implemented in `v0.1.0`):
- **Active phone calls** via `InCallService` (live call timer, caller name, speaker/mute/end actions; highest `CALL = 1000` priority)
- **Turn-by-turn navigation progress** (`NAVIGATION = 700`) with compact maneuver distance & lane cards
- **Bluetooth earbud / accessory battery popups** on audio connect
- **Microphone / camera privacy indicator pills** aligned next to the hardware hole
- **Screen-recording & personal hotspot status pills**
- **Custom capsule widgets** (quick toggles, weather-free offline counters, battery stats)

---

## License & Trademark Disclaimer

Licensed under the **Apache License, Version 2.0** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

*OPPO* and *ColorOS* are trademarks of Guangdong OPPO Mobile Telecommunications Corp., Ltd.
Ocaps was inspired by punch-hole capsule UI concepts and is an independent open-source project not affiliated with, endorsed by, or sponsored by OPPO or Apple Inc.

