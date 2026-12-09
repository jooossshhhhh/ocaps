# Contributing to Ocaps

Thank you for helping improve **Ocaps** (OPPO Capsule)!

## Development Environment
- **JDK**: 21 or 24 (CI builds with Temurin JDK 21)
- **Android SDK**: `compileSdk 37`, Build Tools, Platform-Tools (`adb`)
- **Gradle**: Use the included `./gradlew` wrapper (`Gradle 9.6.0` — never commit unpinned dynamic dependency versions).

## Verification Before Opening a PR
Run all static analysis, unit tests, lint, and APK checks locally:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest :core-events:test lintDebug assembleDebug assembleRelease
```

Also verify the merged manifest has no network access:
```bash
grep -n "android.permission.INTERNET" app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml && exit 1 || echo "OK: no INTERNET"
```

## Architecture & Style Rules
- **Multi-module isolation**: Feature modules (`feature-*`) must never touch Compose overlay UI directly; always emit immutable `IslandEvent`s into `IslandStateMachine` (`:core-events`).
- **Offline privacy invariant**: Never add `INTERNET`, proprietary blobs, analytics SDKs, or non-FOSS dependencies (keep F-Droid reproducible-build compatibility).
- **Performance for 90Hz LCD**: Avoid heavy blurs, custom fragment shaders, unnecessary recompositions, or blocking calls on the main thread.
- **Naming & Legal**: Never use trademarked third-party feature names (such as Apple's "Dynamic Island") in package names, identifiers, XML strings, or comments. Use original Material Symbols / self-drawn vector icons only.
- **OEM Intent Safety**: Wrap OEM-specific intents (`com.coloros.*`, `com.oplus.*`) cleanly with fallbacks (`ActivityNotFoundException` / `SecurityException`).

## Commit Convention
Follow Conventional Commits:
- `feat(scope): ...`
- `fix(scope): ...`
- `docs(scope): ...`
- `test(scope): ...`
- `chore(scope): ...`

