---
name: android-ui-demo
description: Add Android UI regression coverage and maintain the scripted WanderStow demo that GitHub Actions records and publishes to Pages.
---

# Android UI changes and demo

1. Add or extend a Compose UI test in `app/src/androidTest` for each changed user-visible behavior. Use the [Android testing guide](../android-testing/references/testing.md) to pick the smallest instrumentation target. Assert the observable result and run the affected test classes on an emulator.
2. If the change alters a screen or control used in the demo, update the matching chapter in [walkthrough.py](../../../scripts/demo/walkthrough.py) and its caption in [record-full-demo.py](../../../scripts/demo/record-full-demo.py). Use fictional trip data, the app's normal entry points, and assertions for visible outcomes.
3. On a clean disposable Android 16 emulator with the debug APK installed, set `ANDROID_SERIAL` and run `python3 scripts/demo/record-full-demo.py --site /tmp/wanderstow-demo-site` from the repository root. This records every chapter and assembles the video, captions, and Pages artifact. For an individual manual take, use [record-demo.sh](scripts/record-demo.sh).
4. Pushes to `main` that touch Android UI files trigger [the Pages workflow](../../../.github/workflows/pages-demo.yml). It publishes only if the entire walkthrough succeeds. Verify the [live demo](https://shruti2208.github.io/WanderStow/#demo) after deployment, or inspect the first failing chapter in the workflow log.
