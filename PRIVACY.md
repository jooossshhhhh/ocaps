# Privacy Policy — Ocaps

Ocaps ("OPPO Capsule") is built with a strict offline-first, zero-collection design.

## 1. Zero Network Access
- Ocaps **does not declare `android.permission.INTERNET`**, `ACCESS_NETWORK_STATE`, or `ACCESS_WIFI_STATE` anywhere in its manifests.
- CI checks verify on every commit that the merged APK manifest contains zero network permissions.
- No analytics, telemetry, ads, A/B testing, or third-party crash-reporting SDKs are included.

## 2. Data Processed On-Device (In Memory Only)
- **Notifications (`NotificationListenerService`)**: Title, short preview text, and downscaled app icons (`<= 96px`) are held briefly in RAM solely to render the capsule pill while active. They are never written to disk, logged, or transmitted.
- **Media Sessions (`MediaSessionManager` / `MediaController`)**: Track title, artist, playback progress, and downscaled album artwork are read transiently in RAM while media plays.
- **Battery & Charging (`ACTION_BATTERY_CHANGED`)**: Charging status, plug type, current/voltage estimates, and battery level stay in memory to display charging pills and low-battery warnings.
- **Timers**: Countdown and stopwatch state run locally in memory.

## 3. Data Persisted Locally
- Your settings (capsule size, padding, calibrated camera hole coordinates, auto-hide toggles, per-app allow/block rules, theme, and onboarding completion flag) are stored locally inside Android Jetpack DataStore Preferences (`ocaps_settings`) and shared recovery flags (`ocaps_recovery_state`) with `android:allowBackup="false"`.
- Uninstalling Ocaps or clearing app storage removes all persisted preferences immediately.

## 4. Sensitive Permission Justification
| Permission | Why Needed | What It Never Does |
| --- | --- | --- |
| Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`) | Renders `TYPE_ACCESSIBILITY_OVERLAY` above the status bar around the top-left punch hole and detects fullscreen/IME transitions | Never logs keystrokes, passwords, notifications, or screen text; `canRetrieveWindowContent` is `false` |
| Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) | Fallback overlay window (`TYPE_APPLICATION_OVERLAY`) if Accessibility is disabled | Never intercepts touches outside the small capsule bounds (`FLAG_NOT_TOUCH_MODAL`) |
| Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Receives active alerts, respects Do Not Disturb, and cancels dismissed alerts | Never persists or uploads notification history |
| App Queries (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) | Populates the per-app filter list without `QUERY_ALL_PACKAGES` | Never transmits or profiles installed applications |
| Foreground Service (`FOREGROUND_SERVICE_SPECIAL_USE`) + Battery Exemption + Boot Completed | Keeps the capsule responsive and recovers after reboot or aggressive ColorOS background kills | Never runs background tasks when overlay is stopped |

