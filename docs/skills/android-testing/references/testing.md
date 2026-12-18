# Android testing

| Level | Use it for | Location |
| --- | --- | --- |
| JVM unit | Pure calculations, validation, mapping, and ViewModel logic with fakes. | `app/src/test` |
| Instrumented | Android SDK classes, Room transactions or migrations, and Compose interactions or semantics. | `app/src/androidTest` |
| Device or emulator flow | Navigation end to end, system pickers, permission prompts, keyboard, lifecycle transitions, and offline flows. | Android Studio or device |

- Choose coverage around the changed behavior. Use fakes at unrelated data or platform boundaries and deterministic dates or flows for time-dependent logic. Assert outcomes such as published state, displayed labels, preserved rows, or successful rollback.
- For trip dates, cover calendar boundaries and date display in the destination time zone. For Room or backup changes, verify compatibility with supported older data. On a device, verify downloaded data after a cold start in airplane mode and test recording with approximate location, the screen off, and an interrupted process.
- When command execution is authorized, use the smallest relevant Gradle task. `./gradlew :app:testDebugUnitTest` runs JVM tests, `./gradlew :app:assembleDebug` checks the Android debug build, and `./gradlew :app:connectedDebugAndroidTest` runs instrumented tests with a connected device or emulator. Filter to the affected test class when useful.
- Report which checks actually ran. Source inspection can verify wiring and references. Device flows still need Android runtime verification.
