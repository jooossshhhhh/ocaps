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
### Added
- **Multi-module Kotlin architecture**: `:app`, `:core-events`, `:core-overlay`, `:feature-notifications`, `:feature-media`, `:feature-charging`, `:feature-timer`.
- **Top-left camera capsule overlay**: `CutoutDetector` (`DisplayCutout.boundingRects` + OPPO A76 fallback), `PillGeometryCalculator` (concentric left wrap, adaptive right pill, `OVERLAP` / `SHIFT` status bar clock modes), `CutoutCalibrationScreen` (drag + 1px nudge + radius slider persisted in DataStore).
- **Dual overlay host**: `TYPE_ACCESSIBILITY_OVERLAY` primary host (`OcapsAccessibilityService`) with automatic fallback to `TYPE_APPLICATION_OVERLAY` (`WindowOverlayHost`), plus landscape/fullscreen/game/IME/keyguard auto-hide and reduced-motion (`ANIMATOR_DURATION_SCALE`) support.
- **Single-source `IslandStateMachine`**: Deterministic priority preemption, resume queueing, TTL expiry scheduling, and tap/long-press/swipe-up/action handling.
- **Core v0.1 features**:
  - Filtered `NotificationListenerService` with DND respect, safe icon downscaling, swipe-up dismiss, and PendingIntent launch
  - `MediaSessionManager` playback controller with animated waveform, transport controls, and progress bar
  - Charging / Fast-Charging / SuperVOOC indicator and once-per-discharge low-battery warning
  - Countdown timer & stopwatch engine with live capsule countdown and completion alert
  - Per-app allow/block list with search and priority boost
- **ColorOS reliability & onboarding**: Step-by-step setup wizard explaining permissions and zero-collection pledge, dedicated ColorOS battery & auto-start guide, `BootReceiver`, `ServiceWatchdogJobService`, and recovery alert notification.
- **Open-source & CI tooling**: Apache-2.0 `LICENSE` & `NOTICE`, `ktlint`, `detekt`, Android Lint, JUnit5/Kotest/Turbine/Robolectric tests, R8 minification, and GitHub Actions CI + tag release workflows.

