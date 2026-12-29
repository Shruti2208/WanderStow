# WanderStow

**Pack light. Wander far.**

WanderStow is an offline-first adventure companion for camping and road trips. The goal is to help travellers plan a trip, download maps and essential information before departure, and record routes and travel memories when signal is limited.

## Project status

**Milestone 7 · Maps complete.** In **Explore → Map**, choose a trip and filter its saved pins by category. Open **Offline map** to download Grasmere, then select **Open saved map** when it’s ready. See the [project plan](PROJECT_PLAN.md#milestone-7--maps) for the emulator checks.

**Milestone 8 · Journey recording complete.** Open **Field → Start recording** and allow precise location. Use **Pause**, **Resume**, or **Stop and save** in Field. The ongoing notification returns you to the recording controls. If recording is interrupted, reopen Field to recover the saved points and resume or finish the journey.

- **Preview routes.** Field shows GPS points, elapsed time, and distance. MapLibre draws each recording segment separately, and distance excludes the gaps between segments.
- **Manage saved journeys.** Open an older recording or imported track from **Saved journeys**. Search by name or date, sort by newest saved, oldest saved, or longest distance, and rename or delete journeys from their details. Delete asks for confirmation.
- **Exchange GPX files.** Use **Field → Saved journeys → Import GPX** to save tracks from a file. Use **Export GPX** in a journey’s details to save a copy or **Share GPX** to open the Android share sheet. GPX files preserve segment boundaries and available point timestamps, and exported and shared files use the saved journey name.

See the [Milestone 8 checks](PROJECT_PLAN.md#milestone-8--journey-recording) for emulator coverage.

**Milestone 9 · Travel journal complete.** Open **Journal → select a trip** or **Trip overview → Trip journal**. Select **Add note** to write a note, attach up to six photos, and add an optional place-name tag. The journal stores its own copies of photos for offline viewing. The timeline shows entries newest first, and archived trips remain available from Journal.

On the Android 16 emulator, a photo selected through the Android photo picker and its location tag were visible after a cold relaunch in airplane mode with Wi-Fi off. See the [Milestone 9 checks](PROJECT_PLAN.md#milestone-9--travel-journal) for the walkthrough.

**Milestone 10 · Advanced Android in progress.** Add WanderStow’s **Next trip** widget from the Android home screen widget picker. It shows the earliest unarchived trip starting today or later. Tap the widget to open that trip’s overview.

Under **Settings → Appearance**, choose **System**, **Light**, or **Dark**. WanderStow remembers your choice between launches.

Under **Settings → Local backup**, choose **Create backup** and save the ZIP to Downloads or another local folder. On a new installation, choose **Restore from backup**, select the ZIP, and confirm. Restore replaces the trips, journeys, and journal on that installation and works in airplane mode when the file is stored locally. The ZIP includes journal photos and cached forecasts and places. Offline maps, cover images, appearance settings, and reminders are outside the archive.

**Milestone 11 · Production readiness complete on the Android 16 emulator.** The app packages a Baseline Profile, and the offline cold launch and backup restore walkthroughs passed. See the [benchmark results](docs/performance-emulator-results.md) and [device verification](PROJECT_PLAN.md#device-verification).

**Milestone 12 · Release and documentation in progress.** The first Android CI run passed the debug build, JVM tests, and Android lint. The release APK, signed with a temporary test key, installed and cold-launched on the Android 16 emulator (API 36). See the [CI run](https://github.com/Shruti2208/WanderStow/actions/runs/52539367799) and [release verification](PROJECT_PLAN.md#milestone-12--release-and-documentation).

Follow the fictional Grasmere trip from creation through offline use in the [screenshot walkthrough](docs/index.html#walkthrough) or download the [captioned demo preview](docs/media/wanderstow-demo.mp4).

## Run locally

1. Clone the repository and open its root folder in Android Studio Rabbit 3 or a compatible newer version.
2. In SDK Manager, install Android SDK Platform **37.1**. The app targets API 36 and runs on API 26 or newer.
3. Sync Gradle using the included wrapper. The project specifies **JDK 25** for the Gradle daemon. Gradle can provision it during sync if it is missing.
4. Select the **app** run configuration and a compatible emulator or connected device. Click **Run**. On **Trips**, select **New trip** to add a trip, tap an active trip to edit or archive it, or select **Trip overview** to see its saved plans.

The application ID is `com.shruti.wanderstow`.

Trips automatically look for licensed Flickr landscape photos through [Openverse](https://openverse.org/) using the destination. The app caches loaded covers for offline use and shows a compact card when a matching photo is unavailable.

## Verify the build

From the repository root, run the debug build, local unit tests, and Android lint:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

## Contributor guidance

The [first architecture decision record](docs/adr/0001-sdk-and-single-module.md) explains the SDK baseline and why the project starts with one Gradle module.

See [AGENTS.md](AGENTS.md) for the working agreement and links to the Android architecture, state management, Compose, and testing guides.
