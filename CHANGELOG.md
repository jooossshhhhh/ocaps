# Changelog

All notable changes to **Ocaps** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]
### Planned (v0.2+ Roadmap)
- Live voice calls via `InCallService` (duration timer, mute/speaker, accept/decline actions)
- Turn-by-turn navigation compact & expanded cards
- Bluetooth audio accessory connection popups
- Microphone/camera privacy indicator integration
- Screen-recording and personal hotspot status pills
- Extensible custom user widgets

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
