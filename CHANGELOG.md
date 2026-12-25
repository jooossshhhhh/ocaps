# Changelog

All notable changes to **Ocaps** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]
### Planned
- Full `InCallService` dialer controls (mute/speaker/hold)
- Microphone/camera privacy indicator integration
- Personal hotspot status pill & custom capsule widgets

## [0.2.0] - 2026-12-26

Major UI, menu, and OPPO A76 punch-hole alignment overhaul — 100% clean-room Apache-2.0 and strictly offline (zero `INTERNET` permission).

### Added
- **OPPO A76 (CPH2375) 4-Tier Precision Punch-Hole Engine**:
  - Added API 31+ `DisplayCutout.cutoutPath` tight lens bounds extraction, Oplus/ColorOS `ro.oplus.display.screenhole.positon` hardware property parsing, bottom-aligned circular correction for `boundingRectTop` (`top == 0`), and a DPI-independent `720×1612` OPPO A76 fallback profile (`cx=70px, cy=48px, r=22px`).
  - Added **Position & Size Studio** with a live red alignment ring + crosshair directly over the top-left punch hole, `0.1 dp` steppers, one-tap **OPPO A76 Preset**, and **OPPO A76 Cutout Diagnostics** telemetry screen.
- **4-Tab Companion App UI Redesign**:
  - New floating pill bottom navigation bar (**Home**, **Features**, **Appearance**, **About**) with Material You Dynamic Color, Aurora Dark, AMOLED Black, and Clean Light themes, grouped rounded cards, colored category icon tiles, and global **Settings Search**.
  - Live interactive **OPPO A76 Top-Left Capsule Preview** pinned across Home and Appearance screens.
  - **Try It — Demo Lab** (12 one-tap live capsule demos including Direct Reply, Waves/Vinyl Music, Dual-Activity Bubble, SuperVOOC charging, Silent shake, Calls, Downloads, Navigation, Alarm, and Flashlight).
- **Redesigned Capsule Overlay, Dual-Activity Bubble & Gestures**:
  - Jitter-free two-window overlay architecture (full-width non-touchable draw band + synchronized touch window during Idle/Compact, tight interactive window for Expanded/Reply cards).
  - **Right-Side Secondary Activity Bubble** anchored cleanly to the right of the top-left OPPO A76 pill with tap-to-swap support.
  - **Waves & Classic Media Player** with optional spinning vinyl artwork, dominant album-art color extraction, interactive seekbar, and 30/60/90Hz animated equalizer.
  - **Expanded Idle Quick Panel** (clock, date, battery, quick 5m timer, stopwatch, flashlight toggle + Android 13+ brightness slider, sound mode cycle, DND toggle, and screen lock).
  - Configurable tap, double-tap, long-press, pull-down expand, swipe-up dismiss, horizontal swipe track skip, **"Cards Below Status Bar"** placement, Frosted Glass material, borders, halo glow, and active schedule hours.
- **Expanded Offline Features & Diagnostics**:
  - Inline **Direct Reply (`RemoteInput`)** and **Mark as Read** notification buttons, duplicate skipping, and **Notification Filter Log** ("Why Didn't It Show?").
  - Ongoing **Downloads** progress ring, **Navigation** turn-by-turn card, **Screen Recording** indicator, optional **Phone Call** state card, and offline **System Events** (Wi-Fi, Bluetooth headphones + battery %, Ring/Vibrate/Silent shake, DND, Airplane Mode, USB).

## [0.1.0] - 2026-12-09

Initial public release of **Ocaps (OPPO Capsule)** — a lightweight, strictly offline Kotlin & Jetpack Compose punch-hole capsule overlay engineered specifically for the **OPPO A76** (top-left camera hole, 90Hz LCD, ColorOS 12 / Android 11+).

### Added
- **Top-Left Punch-Hole Capsule Overlay**:
  - Concentric left wrap around the top-left camera hole expanding smoothly right and downward (`PillGeometryCalculator`).
  - Dual `OverlayHost` architecture (`TYPE_ACCESSIBILITY_OVERLAY` over the status bar, automatic fallback to `TYPE_APPLICATION_OVERLAY`).
  - Status bar clock handling modes (`OVERLAP` vs `SHIFT`) and spring-driven 90Hz animations respecting system `Remove animations` (`ANIMATOR_DURATION_SCALE`).
  - Auto-hide triggers in landscape, fullscreen video, games, keyboard (`IME`), and lock screen, plus non-blocking window bounds (`FLAG_NOT_TOUCH_MODAL`).
- **Interactive Camera Calibration**:
  - Drag + 1 px directional nudge controls + radius slider persisted offline in DataStore Preferences to correct OEM `DisplayCutout` offsets.
- **Unidirectional Event Pipeline & State Machine**:
  - Single-source `IslandStateMachine` (`CALL > TIMER_FINISHED > LOW_BATTERY > NAVIGATION > NOTIFICATION > TIMER_RUNNING > MEDIA > CHARGING`) with preemption resume queue and TTL expiry.
- **Core v0.1 Features**:
  - **Notifications**: Filtered `NotificationListenerService` respecting Do Not Disturb, ignoring ongoing/silent/group summaries, downscaling icons (`<= 96px`), tap-to-open `PendingIntent`, and swipe-up dismiss.
  - **Media Controls**: `MediaSessionManager` playback card with downscaled album art, animated waveform, play/pause/next/prev controls, and Expanded progress bar.
  - **Charging & Low Battery**: Plug-in animation, battery percentage, fast-charging/SuperVOOC detection, and once-per-discharge `<= 15%` low-battery alert.
  - **Timer & Stopwatch**: Built-in countdown and stopwatch with live capsule updates and completion alert.
  - **Per-App Rules**: Searchable allow-list / block-list and per-app notification priority boost.
- **Onboarding, ColorOS Setup & Reliability**:
  - Step-by-step setup wizard explaining every permission and zero data collection, ColorOS battery/auto-start deep links with safe fallbacks, `BootReceiver`, `ServiceWatchdogJobService`, and *"Ocaps stopped — tap to fix"* recovery alerts.
- **Privacy & Open-Source Tooling**:
  - Strictly zero `INTERNET` permission (enforced in CI and release workflows), Apache-2.0 licensed, `ktlint`, `detekt`, Android Lint, R8 minification, and `dependenciesInfo` disabled for reproducible builds.
