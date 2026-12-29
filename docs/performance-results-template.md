# Startup and scrolling benchmark results

Follow the [benchmark runbook](performance-baseline.md). Use the `benchmark` variant and the same device, fixture, and settings in both runs.

| Setup | Value |
| --- | --- |
| Device, Android version, refresh rate | |
| Date and Android Studio version | |
| Fixture revision and display settings | |
| Airplane mode enabled and Wi-Fi off | |
| Before commit and APK identifier | |
| After commit and APK identifier | |
| App Baseline Profile revision and verification | |
| Trace folder or link | |

## Five runs per scenario

Enter startup time to first display in milliseconds. Enter scroll counts as janky frames / total frames. Label traces by scenario, phase, and run number so each value can be checked.

| Run | Startup before (ms) | Startup after (ms) | Active trips before | Active trips after | Trip journal before | Trip journal after |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | | | | | | |
| 2 | | | | | | |
| 3 | | | | | | |
| 4 | | | | | | |
| 5 | | | | | | |

## Comparison

For each scroll scenario and phase, divide the sum of janky frames by the sum of total frames and multiply by 100. Calculate each change as after minus before.

| Metric | Before | After | Change |
| --- | ---: | ---: | ---: |
| Median cold startup to Trips (ms) | | | ms |
| Active trips scroll jank (%) | | | percentage points |
| Trip journal scroll jank (%) | | | percentage points |

Record any deviations from the runbook or retried captures here.
