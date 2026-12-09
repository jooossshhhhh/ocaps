# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| `0.1.x` | Security & privacy fixes supported |

## Threat Model & Hardening Measures
- **Zero Network Surface**: Ocaps declares no `INTERNET` permission and bundles no network client libraries.
- **No Unintended Content Reading**: `OcapsAccessibilityService` sets `android:canRetrieveWindowContent="false"` and does not request keylogging or gesture capture capabilities.
- **Safe Bitmap Decoding**: `SafeBitmapDecoder` guards against `null`, recycled, oversized, or corrupted notification/album-art bitmaps (`<= 96px` downsample) to prevent OOM crashes in the system overlay process.
- **Touch Isolation**: The overlay window uses tight window bounds plus `FLAG_NOT_TOUCH_MODAL` so touches outside the capsule pass directly to underlying apps.
- **Local Data Protection**: `android:allowBackup="false"` is configured in `AndroidManifest.xml`, and private components (`OverlayForegroundService`, `ServiceWatchdogJobService`) are `android:exported="false"`.

## Reporting a Vulnerability
Please **do not open public GitHub issues** for security vulnerabilities (such as overlay clickjacking bypasses, PendingIntent spoofing, or privilege escalation).

Instead:
1. Use **GitHub Private Vulnerability Reporting** (`Security -> Advisories -> Report a vulnerability`) if enabled on this repository, or contact the maintainer privately.
2. Include steps to reproduce, device/ColorOS/Android version, and minimal PoC details.
3. We aim to acknowledge reports within 72 hours and coordinate a fix before public disclosure.

