# ADR 0001 · Android SDK baseline and single-module setup

- **Status** Accepted
- **Date** 2026-12-18

## Context

WanderStow is a native Android app for offline trip planning and outdoor recording. The foundation contains one Compose activity. It needs a reproducible build, a realistic device support floor, and room for feature boundaries to emerge as trip planning, maps, and recording are built.

## Decision

| Setting | Value | Rationale |
| --- | --- | --- |
| `minSdk` | 26 | Android 8.0 is the installation floor. API 26 provides `java.time.LocalDate` for itinerary days without configuring core library desugaring for that API. [Android LocalDate reference](https://developer.android.com/reference/java/time/LocalDate) |
| `compileSdk` | 37.1 | Use the SDK required by the resolved Compose dependencies. The initial build at 37.0 failed Android library metadata validation because dependencies selected by Compose BOM `2026.12.00` require 37.1. [Compile SDK configuration](https://developer.android.com/reference/tools/gradle-api/9.5/com/android/build/api/dsl/CompileSdkSpec) |
| `targetSdk` | 36 | Adopt Android 16 target-gated behaviour as the foundation baseline. API 36 met the Google Play target requirement for new phone apps and updates when this decision was recorded. Evaluate Android 17 target-gated changes before raising this value. [Google Play target API requirements](https://developer.android.com/google/play/requirements/target-sdk) |

Keep `:app` as the only Gradle module. Organise code by feature as it grows, with clear responsibilities for UI, state, and data access. Keep dependencies directed from screen and state code towards repository contracts so features can move to separate modules when a concrete need appears.

The source of truth is [the app build file](../../app/build.gradle.kts), [Gradle settings](../../settings.gradle.kts), and [the version catalogue](../../gradle/libs.versions.toml).

## Alternatives and trade-offs

- **Support API 24 and 25.** This would let older devices install the app. Using the planned date APIs on those versions would require core library desugaring and older-device tests. The project accepts excluding those devices for the initial release.
- **Stay on compile SDK 37.0.** An older Compose dependency set could preserve 37.0 compatibility. The installed 37.1 SDK lets us keep the selected stable BOM. This raises the SDK required to build the project. Installation still depends on `minSdk`.
- **Target API 37 now.** This would adopt Android 17 target-gated behaviour earlier. Keeping 36 makes the target upgrade a separate, testable change. Platform changes that apply to all apps still need coverage on newer Android versions.
- **Create feature and core modules now.** Modules can enforce dependency boundaries and isolate reusable code. A single starter module avoids build configuration and public contracts before the first feature reveals where those boundaries belong. Code review must enforce package boundaries in the meantime.

## When to revisit

- Revisit the minimum SDK when device support needs or a required dependency change.
- Revisit the compile SDK when resolved dependencies require a higher level. Revisit the target SDK when Play policy changes or the Android 17 behaviour review is complete.
- Revisit module boundaries when multiple features need a stable shared component, a feature needs an enforced dependency boundary, or measured build cost supports a split.

## Verification

The starter debug build, local unit test, and Android lint completed successfully after the compile SDK change. The starter screen was also launched from Android Studio. Include a minimum-API emulator and a recent Android version in device checks as features and platform integrations are added.
