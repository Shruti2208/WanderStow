# WanderStow

**Pack light. Wander far.**

WanderStow is an offline-first adventure companion for camping and road trips. The goal is to help travellers plan a trip, download maps and essential information before departure, and record routes and travel memories when signal is limited.

## Project status

**Milestone 6 · Offline trip packs complete.** Open **Trip overview** and tap **Prepare trip** to save Weather and nearby Places for offline use. The overview shows download progress and readiness for each component. You can cancel, retry, or resume an interrupted preparation. See the [project plan](PROJECT_PLAN.md#milestone-6--offline-trip-packs) for the verification details.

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

See [AGENTS.md](AGENTS.md) for the working agreement and links to the Android architecture, state management, Compose, and testing guides. The [showcase](docs/index.html) presents the planned experience and the Lake District design mockup.
