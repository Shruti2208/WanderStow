# Milestone 11 emulator benchmark results

Android 16 Pixel 6 AVD, 1080 × 2400, portrait, airplane mode on, Wi-Fi off. Both APKs used the same benchmark fixture and were reset and compiled with `speed-profile` after profile installation. The after APK also included WanderStow’s generated Baseline Profile.

Startup uses `am start -W` TotalTime. Each scrolling run covers three swipes and reports janky frames / total frames from `gfxinfo`. These smoke measurements describe the emulator. Physical-device performance remains unmeasured.

| Run | Startup before (ms) | Startup after (ms) | Active trips before | Active trips after | Trip journal before | Trip journal after |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 202 | 160 | 12/144 | 12/145 | 21/134 | 22/133 |
| 2 | 210 | 234 | 9/148 | 14/143 | 24/135 | 26/134 |
| 3 | 224 | 192 | 8/145 | 18/137 | 24/134 | 24/135 |
| 4 | 197 | 250 | 13/141 | 23/132 | 22/134 | 23/132 |
| 5 | 153 | 208 | 16/140 | 20/135 | 23/133 | 25/132 |

| Metric | Before | After | Change |
| --- | ---: | ---: | ---: |
| Median cold startup | 202 ms | 208 ms | +6 ms |
| Active trips scroll jank | 8.1% | 12.6% | +4.5 percentage points |
| Trip journal scroll jank | 17.0% | 18.0% | +1.0 percentage points |
