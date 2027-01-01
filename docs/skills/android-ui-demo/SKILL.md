---
name: android-ui-demo
description: Add UI regression coverage and refresh the captioned WanderStow GitHub Pages demo after user-visible Android UI changes.
---

# Android UI changes and demo

1. Add or extend a Compose UI test in `app/src/androidTest` for each changed user-visible behavior. Use the [Android testing guide](../android-testing/references/testing.md) to pick the smallest instrumentation target. Assert the observable result of the interaction and run the affected test classes on an emulator.
2. Record the verified build on an emulator with fictional trip data. Use `bash docs/skills/android-ui-demo/scripts/record-demo.sh SERIAL OUTPUT.mp4` and press Enter to finish each take. The script also accepts a walkthrough command as separate arguments after the output path. It passes the selected serial to the command as `ANDROID_SERIAL`. Capture longer walkthroughs in multiple takes.
3. Assemble the full walkthrough, retaining relevant chapters and replacing footage that shows superseded behavior. Review the edit for personal information and check playback and English cue timing. Update `docs/media/wanderstow-demo.mp4`, `docs/media/wanderstow-demo.en.vtt`, and the description and duration in `docs/index.html`. Refresh the poster if the title card changes. Preserve relevant media and map credits.
4. When the user requests publishing, ship the reviewed showcase files through the repository's GitHub Pages source on `main` under `docs/`. Verify that the [live demo](https://shruti2208.github.io/WanderStow/#demo) serves the updated video and captions.
