# WanderStow

**Pack light. Wander far.**

WanderStow is an offline-first Android companion for camping and road trips. Plan before you leave, bring your maps and essential information offline, and record the places and moments you want to remember.

[Explore the screenshot walkthrough and captioned demo](https://shruti2208.github.io/WanderStow/#walkthrough).

## How a trip works

1. **Plan your trip.** Open **Trips → New trip** and enter a destination and dates. Select **View trip** to build an itinerary, add gear to your packing list, and save places. You can also set a reminder from the trip overview.
2. **Prepare for limited signal.** While online, select **Download trip** in the trip overview. Check readiness for the forecast, nearby places, and the map around your destination. In **Explore → Map**, select your trip to browse and filter its saved pins, or open the saved map once it’s ready. Use **Saved places → Add place → Drop a pin** to save a spot from the downloaded map while offline.
3. **Record a route.** Open **Field → Start recording** and allow precise location. Pause, resume, or stop and save as you go. The recording notification returns you to Field. If a recording is interrupted, reopen Field to resume or save the points already recorded.
4. **Keep a travel journal.** Open **Journal**, choose your trip, and select **Add note**. Attach up to six photos and add an optional location tag. WanderStow stores its own copies of the photos for offline viewing. Archived trips remain available in Journal.

## Manage trips, routes, and backups

- **Trips and reminders.** Use the trip’s options menu to edit or archive it. Add the **Next trip** home-screen widget to see the earliest upcoming trip and open its overview.
- **Saved journeys and GPX.** In **Field → Saved journeys**, search, sort, rename, or delete recordings. Import a GPX file from the list, or export and share one from a journey’s details. GPX exchange preserves route segments and available timestamps.
- **Appearance.** Under **Settings → Appearance**, choose **System**, **Light**, or **Dark**.
- **Local backup.** Under **Settings → Local backup**, create a ZIP and save it to your device. On a new installation, select **Restore from backup** and open the ZIP. Restore replaces the trips, journeys, and journal on that installation. The archive includes journal photos and cached forecasts and places. Offline maps, cover images, appearance settings, and reminders are stored separately.

Trips can show a licensed destination photo from Flickr via [Openverse](https://openverse.org/). Loaded covers are cached for offline use.

## Run locally

1. Clone the repository and open its root folder in Android Studio Rabbit 3 or a compatible newer version.
2. In SDK Manager, install Android SDK Platform **37.1**. The app targets API 36 and runs on API 26 or newer.
3. Sync using the included Gradle wrapper. The project specifies **JDK 25** for the Gradle daemon, and Gradle can provision it during sync.
4. Select the **app** run configuration, choose an emulator or connected device, and click **Run**.

The application ID is `com.shruti.wanderstow`.

## Verify the build

From the repository root, run the debug build, JVM tests, and Android lint:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

## Automatic showcase demo

A push to `main` that changes Android UI files runs the [Pages workflow](.github/workflows/pages-demo.yml). It builds WanderStow, drives the UI on a clean Android emulator, records a silent video, and publishes the video and English captions to GitHub Pages. A failing walkthrough leaves the last successful deployment live. The workflow uses GitHub Actions runner time and makes no AI calls. Showcase edits ship with the next UI-triggered deployment, or you can run the workflow manually from Actions.

To preview a complete recording locally, install a debug APK on a clean, disposable Android 16 emulator, then run:

```bash
ANDROID_SERIAL=emulator-5554 python3 scripts/demo/record-full-demo.py --site /tmp/wanderstow-demo-site
```

The output directory must be new. Preview its `index.html` through a local web server.

## Contributor guidance

See the [project plan](PROJECT_PLAN.md) for implementation history and verification results, [AGENTS.md](AGENTS.md) for contributor guidance, and the [SDK and module decision](docs/adr/0001-sdk-and-single-module.md) for the project’s technical baseline.
