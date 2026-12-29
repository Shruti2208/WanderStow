# Startup and scrolling baseline

Select the release-derived, profileable `benchmark` variant in Android Studio for measurements. Its application ID is `com.shruti.wanderstow.benchmark`, so it has its own data. Use [Android Studio Profiler](https://developer.android.com/studio/profile/) to capture low-overhead system traces.

## Device run order

1. **Before measurements.** Use one Android 14 or newer device for the full sequence. Install the `benchmark` APK built before adding the app-generated profile. Restore `benchmark-backup.zip`, go offline, and save all five runs per scenario.
2. **Collect the profile.** Switch to the `profileGeneration` APK. It shares the benchmark app ID, so install it over `benchmark`. Restore `benchmark-backup.zip` again if the fixture is missing or changed. Collect the profile and copy the rules into the app.
3. **After measurements.** Rebuild `benchmark` with the collected rules and switch back to that APK. Confirm the same fixture is present, restoring it only if needed. Repeat the offline runs and record the comparison.
4. **Offline walkthroughs.** Once the measurements are saved, use a disposable `debug` installation as the source and the `benchmark` installation as the restore target. Go online to prepare the Grasmere trip with a photo, then go offline for the cold launch and export. Restore that newly exported ZIP into `benchmark` and verify it after relaunch. This replaces the benchmark fixture. Follow the [device checklist](offline-device-checklist.md).

Run the build commands from the repository root. APK paths are relative to that directory.

| Step | Gradle build command | APK output |
| --- | --- | --- |
| 1 and 3 · Benchmark app | `./gradlew :app:assembleBenchmark` | `app/build/outputs/apk/benchmark/app-benchmark.apk` |
| 2 · Profile generation app | `./gradlew :app:assembleProfileGeneration` | `app/build/outputs/apk/profileGeneration/app-profileGeneration.apk` |
| 2 · Profile generator test | `./gradlew :baselineprofile:assembleProfileGeneration` | `baselineprofile/build/outputs/apk/profileGeneration/baselineprofile-profileGeneration.apk` |
| 4 · Offline source app | `./gradlew :app:assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` |

Step 3 writes to the same path as step 1. Copy the before APK elsewhere first if you want to keep it.

## Restore the benchmark fixture

Copy [benchmark-backup.zip](fixtures/benchmark-backup.zip) to a physical device running Android 12 or newer. In the benchmark installation, go to **Settings → Local backup → Restore from backup**, select the ZIP, and confirm. Restore replaces the installation’s local data, so use the separate benchmark installation. The ZIP contains 12 active Grasmere trips for June 1–12, 2030, and 20 text-only journal notes on `Benchmark trip 01`. Use portrait orientation and the same ZIP for before-and-after runs.

Enable airplane mode, turn off Wi-Fi, and keep the device, display settings, and fixture fixed for the comparison.

## Capture five runs per scenario

| Scenario | Action | Record |
| --- | --- | --- |
| Cold startup to Trips | Force-stop WanderStow in system settings. Start a system trace from startup and launch the benchmark app. | Duration of the app-startup slice to first display. Confirm that Trips opens. |
| Active trips scrolling | Open Trips and return to the top before tracing. Swipe up three times through the list, allowing each gesture to settle. | Count janky frames and total frames during the gestures in the Frame Timeline. |
| Trip journal scrolling | Open **Journal → Benchmark trip 01** and return to the top before tracing. Swipe up three times with the same cadence. | Count janky frames and total frames during the gestures in the Frame Timeline. |

Save the traces with the commit, device model, Android version, and refresh rate. Record the five startup times and their median, plus the janky and total frame counts for the benchmark app per scroll run. Repeat with the same procedure when comparing a Baseline Profile. See [Android Studio's frame analysis guide](https://developer.android.com/studio/profile/jank-detection) for interpreting scroll traces.

Use the [results template](performance-results-template.md) to record both phases and their differences.

## Generate a Baseline Profile

Before collecting, confirm the fixture is present in `profileGeneration` and set the app language to English. This variant disables R8 so the collected rules can be applied to optimized builds.

Run `./gradlew :baselineprofile:connectedProfileGenerationAndroidTest` once the device is ready. The generator cold-launches the app and opens the populated trip journal. Copy the generated `*-baseline-prof.txt` from `baselineprofile/build/outputs/connected_android_test_additional_output/` to `app/src/main/baseline-prof.txt`. AGP [packages that source file as an ART profile](https://developer.android.com/topic/performance/baselineprofiles/manually-create-measure).

Build the `benchmark` variant again, verify the APK includes `assets/dexopt/baseline.prof`, and repeat the traces above. Save the earlier traces before installing this build.
