# Ocaps Architecture

Ocaps (**OPPO Capsule**) follows a multi-module, unidirectional-data-flow **MVVM** design built specifically for low overhead and 90Hz responsiveness on the OPPO A76.

## Module Layout

| Module | Type | Responsibility |
| --- | --- | --- |
| `:core-events` | Pure Kotlin JVM | `IslandEvent`, `IslandEventType` priority weights, `IslandStateMachine`, display/filter contracts (zero Android framework dependencies) |
| `:core-overlay` | Android Library | `OverlayHost` (`AccessibilityOverlayHost` + `WindowOverlayHost`), `CutoutDetector`, `PillGeometryCalculator`, `AutoHideMonitor`, Compose capsule renderer, calibration UI, `OverlayForegroundService`, boot/watchdog recovery |
| `:feature-notifications` | Android Library | `OcapsNotificationListenerService`, `NotificationFilter` (DND + allow/block + group-summary filtering), `SafeBitmapDecoder` (`<= 96px`), `PendingIntent` action launcher |
| `:feature-media` | Android Library | `MediaSessionMonitor`, transport controls, playback progress ticker, downscaled album art |
| `:feature-charging` | Android Library | `ChargingMonitor`, fast-charge / SuperVOOC heuristic parser, once-per-discharge low-battery alert |
| `:feature-timer` | Android Library | `TimerEngine` (countdown & stopwatch), `TIMER_RUNNING` live ticks, `TIMER_FINISHED` alerts |
| `:app` | Android Application | Hilt wiring, Material 3 UI tabs (Home, Timer, Apps, Settings), Onboarding, ColorOS Battery Guide, App Allow/Block picker |

Features **never** communicate with the Compose overlay UI directly. Every feature emits `IslandEvent`s into the singleton `IslandStateMachine`.

## Event Pipeline & State Machine

```mermaid
flowchart LR
    NL["NotificationListenerService<br/>(feature-notifications)"] -->|"IslandEvent + App Icon"| SM["IslandStateMachine<br/>(:core-events)"]
    MS["MediaSessionMonitor<br/>(feature-media)"] -->|"IslandEvent + Art"| SM
    CM["ChargingMonitor<br/>(feature-charging)"] -->|"Charging / Low Battery"| SM
    TE["TimerEngine<br/>(feature-timer)"] -->|"Countdown / Finished"| SM

    SM -->|"StateFlow&lt;IslandUiState&gt;"| BR["StateMachineOverlayBridge<br/>(:core-overlay)"]
    SM -->|"SharedFlow&lt;IslandActionCommand&gt;"| AH["TypedActionHandler Set<br/>(Feature Action Handlers)"]
    BR -->|"CapsuleRenderModel"| OC["OverlayController"]
    AHM["AutoHideMonitor<br/>(Landscape, Fullscreen, Game, IME, Keyguard)"] --> OC
    CD["CutoutDetector + PillGeometryCalculator"] --> OC
    OC -->|"WindowManager LayoutParams + ComposeView"| HOST{"OverlayHost"}
    HOST -->|"Preferred: draws over status bar"| ACC["AccessibilityOverlayHost<br/>(TYPE_ACCESSIBILITY_OVERLAY)"]
    HOST -->|"Fallback"| WIN["WindowOverlayHost<br/>(TYPE_APPLICATION_OVERLAY)"]
```

## Visual State Transitions

```mermaid
stateDiagram-v2
    [*] --> IDLE: Service started (optional ring around hole)
    IDLE --> COMPACT: Event submitted
    IDLE --> HIDDEN: Auto-hide trigger OR idle indicator disabled
    HIDDEN --> IDLE: Auto-hide cleared (if idle indicator enabled)
    HIDDEN --> COMPACT: Auto-hide cleared while event active

    COMPACT --> EXPANDED: Single tap (or opens PendingIntent if non-expandable notification card opens)
    COMPACT --> QUICK_ACTIONS: Long press
    COMPACT --> IDLE: Swipe up dismiss OR TTL expired (queue empty)
    COMPACT --> COMPACT: Preempted by higher-priority event / Next queued event promoted

    EXPANDED --> COMPACT: Tap outside actions / Secondary collapse
    EXPANDED --> QUICK_ACTIONS: Long press
    EXPANDED --> IDLE: Swipe up / Primary action dismiss

    QUICK_ACTIONS --> COMPACT: Action triggered / Long press
    QUICK_ACTIONS --> IDLE: Dismiss action
```

## Event Priority & Preemption Rules

Defined in `io.github.owner.ocaps.core.events.IslandEventType` (`core-events`):

| Rank | Type | Baseline Priority | Notes |
| --- | --- | --- | --- |
| 1 | `CALL` | `1000` | Reserved for v0.2+ `InCallService` |
| 2 | `TIMER_FINISHED` | `900` | Immediate completion alert |
| 3 | `LOW_BATTERY` | `750` | Once-per-discharge critical warning (`<= 15%`) |
| 4 | `NAVIGATION` | `700` | Reserved for v0.2+ turn-by-turn cards |
| 5 | `NOTIFICATION` | `600` | Adjustable by per-app priority bonus (`AppRulesScreen`) |
| 6 | `TIMER_RUNNING` | `500` | Live countdown or stopwatch |
| 7 | `MEDIA` | `400` | Active media session (`MediaController`) |
| 8 | `CHARGING` | `300` | Transient plug-in charging banner |

When a higher-priority event arrives:
- The currently active event is paused and placed back into the priority queue **if** it is persistent (`ttlMs == null`) or still within its remaining TTL window.
- Once the higher-priority event expires or is dismissed, the highest-priority unexpired queued event automatically resumes.

## Cutout Geometry & 90Hz Overlay Optimization

1. **Resolution Order (`CutoutDetector`)**:
   - Manual user calibration (`CutoutCalibration`, persisted in DataStore Preferences and rotated cleanly across `ROTATION_0`/`90`/`180`/`270`), if set.
   - System `WindowMetrics.windowInsets.displayCutout` / `Display.cutout` bounding rect (`selectPunchHoleRect`).
   - Density-scaled OPPO A76 fallback (`24dp` X, `21dp` Y, `12dp` radius for a `720x1612` display).
2. **Concentric Top-Left Geometry (`PillGeometryCalculator`)**:
   - Left cap circle shares the camera hole's center `(cx, cy)` with radius `holeRadius + pillPaddingDp`.
   - `COMPACT` expands rightward only to fit icon/waveform/label (`ClockHandlingMode.OVERLAP` vs `SHIFT`).
   - `EXPANDED` and `QUICK_ACTIONS` stay left-aligned beneath the top-left corner and expand right and downward.
3. **Lightweight 90Hz LCD Rendering**:
   - Hardware layer compositing, spring `Animatable` sized to system `ANIMATOR_DURATION_SCALE`, zero blur behind (`setBlurBehindRadius(0)` on API 31+), zero shaders, tight `WindowManager` window bounds, and `FLAG_NOT_TOUCH_MODAL` so touches outside the pill never block underlying apps.

