# WanderStow project plan

## First release goal

A traveller can plan a Lake District trip, download a permitted map region, places and a forecast before departure, then reopen the trip in airplane mode. They can read the itinerary and packing list, explore the saved map and places, record a walk, and add a journal entry while offline.

The release demo starts from a fresh launch and creates a fictional Grasmere trip. It covers trip planning, downloading a trip pack, reopening it in airplane mode, recording a simulated walk, and saving a photo journal entry. The workflow uses local storage and needs no account.

## Milestone 1 · Project foundation

- [x] Created the native Kotlin and Jetpack Compose project with application ID `com.shruti.wanderstow` and a single Gradle module, `:app`.
- [x] Verified the debug build, local unit test, and Android lint with `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.
- [x] Launched the starter app from Android Studio and confirmed that it displays **Hello Android!**
- [x] Pushed the [README](README.md), [contributor guide](AGENTS.md), [design showcase](docs/index.html), and [ADR 0001](docs/adr/0001-sdk-and-single-module.md) to GitHub. The ADR records API 26 as the minimum, 36 as the target, and 37.1 as the compile SDK.

## Milestone 2 · Design system

- [x] Apply a reusable Material 3 Compose theme with light and dark colour schemes, the Forest Pine, Parchment, Trail Orange, and Charcoal palette, and Libre Baskerville headings with Manrope body text and controls.
- [x] Wire a basic Navigation Compose shell with Trips, Explore, Journal, and Settings. Each tab opens its destination and has a visible and accessible selected state. Use placeholders for destinations whose features come later.
- [x] Create one trip-summary screen with sample data and reusable itinerary and offline-readiness components. Provide readable text labels for readiness states and show ready and incomplete variants in Compose previews.
- [x] Check the trip summary in light and dark mode and at large font sizes. Run the shell on an emulator or device, verify tab navigation, and check that TalkBack announces tab selection and readiness labels.

Verified on the Android 16 emulator. The Trips summary displayed in light mode and in dark mode at 150% text size. The debug build, unit test, and lint passed. TalkBack 16.0 announced all four tab names and their selected state on activation. It read each readiness row as one focus stop, including Maps as Not saved, Places as Ready, and Weather as Stale.

## Milestone 3 · Local trip management

- [x] Persist trip details in Room and expose observable Active trips and Archived trips lists through the Hilt-backed repository and ViewModel.
- [x] Create and edit trips with the shared form, required fields, and date-order validation. Archive a trip from its edit form and preserve its saved details.
- [x] Verify the full workflow on an Android 16 emulator with airplane mode on, Wi-Fi off, and no active default network. Cold-launched the app after each operation. The created trip reappeared, edits to the name, destination, and dates persisted, and the edited trip stayed in Archived trips after confirmation.
- [x] Pass the debug build, local unit tests, lint, and all eight Room and ViewModel instrumentation tests. The instrumentation tests also ran in airplane mode.

## Milestone 4 · Local trip planning

- [x] Add, edit, delete, and reorder itinerary items within a date on an active trip.
- [x] Add, edit, delete, and mark packing items packed or unpacked on a per-trip checklist.
- [x] Add, edit, and delete saved places with validated coordinates.
- [x] Bring the trip dates, itinerary preview, packing progress, and saved places together in **Trip overview**.
- [x] Verify Room upgrades from versions 1, 2, and 3 preserve existing trip data.

Verified on the Android 16 emulator with airplane mode on, Wi-Fi and mobile data off, and no active default network. After a force-stop and cold launch, **Trip overview** showed both saved itinerary days in order, **1 of 2 packed**, and the saved place. Opening Saved places from the overview displayed the same place and its coordinates. The debug build, unit tests, lint, and all 38 emulator regression tests passed before the separate offline check.

Reusable packing checklist templates remain a follow-up.

## Milestone 5 · API integration

- [x] Search by place name in **Explore** using Android geocoding. Add a result to an active trip with its coordinates filled in automatically.
- [x] Fetch daily highs, lows, and precipitation chances from [Open-Meteo](https://open-meteo.com/en/docs) in **Trip overview**. Cache the forecast in Room, show when it was last updated, flag older data, and keep the saved forecast visible if a refresh fails.
- [x] Find campsites, parking, toilets, drinking water, and showers within 5 km of a trip destination using [OpenStreetMap data via Overpass](https://wiki.openstreetmap.org/wiki/Overpass_API#Public_Overpass_API_instances). Filter the results and save individual amenities with their category and coordinates for offline use.
- [x] Verify that the Room upgrades through versions 5 and 6 preserve existing trip data and forecasts.

Verified a live place-name search for Grasmere on the Android 16 emulator. Checked the live forecast API response separately and verified that a cached forecast displayed when **Trip overview** reopened in airplane mode. Switched to the VK Maps Overpass endpoint after the previous provider returned server errors, then found and saved **Rydal Hall Campsite** in Explore. After a force-stop and cold launch in airplane mode with no active network, **Saved places** still showed its name, category, and coordinates.

The debug build, local unit tests, lint, and all 43 emulator tests passed. Bulk preparation of weather and places for a trip pack is part of Milestone 6.

## Milestone 6 · Offline trip packs

- [x] Show separate **Not saved**, **Ready**, and **Stale** labels for Weather and Places in Trip overview, based on the downloads stored in Room.
- [x] Prepare both components with progress, then read the saved daily forecast and the downloaded amenity list offline.
- [x] Cancel and retry preparation while keeping prior downloads available. Retry skips components already completed in the attempt.
- [x] Store preparation progress per trip so **Resume preparation** can continue unfinished work after the app closes.
- [x] Move preparation and recovery into the Hilt-scoped `TripPreparationCoordinator` and verify the flows after the refactor.

Verified on the Android 16 emulator with a temporary Grasmere trip. A live preparation downloaded both components. Cancelling a refresh and retrying without a network kept both components Ready. After reconnecting, Retry completed the downloads.

Force-stopping a subsequent refresh and cold-launching in airplane mode with no active network retained both Ready labels, and both the forecast and downloaded amenity details opened. Resume was available after the cold launch. After reconnecting, the resumed Places request failed once, and Retry completed it without discarding the saved pack.

The debug build, local unit tests, lint, and all 51 emulator tests passed, including cancellation, cache preservation, and resuming only the unfinished component after reopening Room.

## Milestone 7 · Maps

- [x] Show each active trip’s saved places as tappable pins in MapLibre.
- [x] Filter pins by campsite, parking, facilities, or other saved places.
- [x] Download one Grasmere region on request. MapLibre keeps completed resources and paused progress in its local offline database.
- [x] Verify pins, filters, and a cold launch in airplane mode on the emulator.

Grasmere uses the OpenFreeMap Liberty style at download zoom levels 11–15. The app identifies itself in the User-Agent, limits concurrency to four requests, and bounds the download to 3,000 tiles and 50 MB under the [OpenFreeMap terms](https://openfreemap.org/tos/).

On the Android 16 emulator, the saved Grasmere map rendered and panned after a force-stop and cold launch in airplane mode with Wi-Fi off. On the full map, a saved parking pin opened its details, disappeared under **Campsites**, and returned under **All**. The active test trips had no saved pins inside the downloaded region.

The debug build and lint passed after correcting the MapLibre initialization order. The Milestone 7 unit tests and debug test APK build also passed.

## Milestone 8 · Journey recording

- [x] Record GPS from Field with a foreground service and an ongoing notification that returns to the recording controls. Pause, resume, and stop from Field.
- [x] Save GPS points and elapsed time in Room. Recover an interrupted journey after relaunch and resume it or stop to keep the saved points.
- [x] Preview current and saved routes in MapLibre, with **Fit route** to restore the route view. Keep recording segments separate in the preview and count distance only between consecutive fixes in the same segment.
- [x] Reopen recordings and imported tracks from **Saved journeys**. Search by name or date and sort by newest saved, oldest saved, or longest distance.
- [x] Rename from the saved journey detail screen and show the updated name in the list and future GPX files. Confirm deletion before removing the journey and its points from Room.
- [x] Import GPX via the system file picker, saving each track as a separate journey. Export to a chosen file or share a GPX attachment through the Android share sheet. Preserve segment boundaries and existing point timestamps. Imported points without timestamps stay untimed.

On the Android 16 emulator, approximate location kept recording idle and precise location allowed simulated GPS fixes. Screen-off recording, notification navigation, pause and resume, and force-stop recovery were verified. A saved route reopened in airplane mode using cached map data. A simulated pause gap held the distance at 65 m, and the next recorded leg brought it to 130 m in both saved views.

Emulator checks also covered reopening older journeys, rename, search, sort, delete confirmation and cancellation, and GPX import, export, and share. The shared test track retained its name, two segments, and ten timestamps. The imported track remained available after relaunch.

The final walkthrough repeated screen-off recording, force-stop recovery, and the distance check, then renamed a disposable journey, inspected its two-segment GPX through the share sheet, and checked both delete cancellation and confirmation.

The final regression passed the debug build, lint, all 22 JVM tests, and all 67 Android instrumentation tests. The Android suite covered Room upgrades through schema 11, including preservation of existing journey points and timestamps, plus journey recovery, distance, rename, deletion, and GPX import, export, and sharing.

## Milestone 9 · Travel journal

- [x] Save offline notes to a trip and show them newest first. Open a journal from the Journal tab or Trip overview, and revisit archived trip journals from the Journal tab.
- [x] Attach up to six photos through the Android photo picker and keep app-managed copies for offline viewing. Add an optional place-name tag and show it alongside the photos and note in the timeline.
- [x] Verify the real photo picker and a cold relaunch in airplane mode on the emulator.

On the Android 16 emulator, with airplane mode enabled, Wi-Fi off, and no active network, a test entry was saved with a photo selected through the Android photo picker and the location tag **Easedale Tarn**. The source photo was removed and WanderStow was force-stopped. A cold relaunch with the emulator still offline showed the note, the attached photo, and the location tag in the same trip timeline.

The debug app and test APK builds passed. All 15 focused emulator tests passed without an active network. They covered Room migrations through schema 13, including existing text notes, plus attachment persistence and cleanup, trip isolation, and journal navigation.

## Milestone 10 · Advanced Android

Scope includes widgets, reminders and deep links, adaptive layouts, accessibility checks, and backup and restore. See the [README](README.md#manage-trips-routes-and-backups) for current features. Milestone 10 remains in progress.

## Milestone 11 · Production readiness

- [x] Define the first performance scenarios and prioritize integration checks.
- [x] Prepare the profileable build and [performance baseline procedure](docs/performance-baseline.md).
- [x] Prepare the Baseline Profile generator for launch and trip journal navigation.
- [x] Review integration coverage for offline cold launch and local backup restore.
- [x] Prepare the [device checklist](docs/offline-device-checklist.md) for both walkthroughs.
- [x] Evaluate crash reporting and feature flags against offline behavior, data collection, and maintenance cost.
- [x] Run the offline local regression after the benchmark and Baseline Profile changes. Debug and benchmark APK builds passed, both profile-generation APKs were up to date, all 34 JVM tests passed, and debug lint passed. The fixture ZIP integrity check and `git diff --check` also passed.

The coverage review found separate checks for journal activity relaunch, journal photo persistence, and pack preparation after Room reopens. Earlier milestones recorded offline cold launches for individual features. `LocalBackupTest` covers restoring packing data and a journal photo, preserving existing data when a ZIP is incomplete, and replacing it on a successful restore.

- **Crash reporting.** Defer a reporting SDK until external testing needs diagnostics the team cannot reproduce locally. Automatic reports would help triage those crashes but add a dependency, upload handling, and a data review. If adopted, keep startup independent of reporting, bound the offline queue, and verify that reports exclude trip names, coordinates, journal content, and file paths.
- **Feature flags.** Defer flag infrastructure until a feature needs staged rollout or a kill switch. Use a build-time toggle for an internal experiment when needed. A remote rollout would add a service and require testing defaults, cached values, and stale values. Any future remote flag should ship with an offline default and resolve without delaying launch.

### Device verification

Follow the [device run order](docs/performance-baseline.md#device-run-order) for APK switches and fixture restores.

- [x] Restore the benchmark fixture and measure offline cold startup, Active trips scrolling, and trip journal scrolling on the Android 16 emulator.
- [x] Collect, package, and install the Baseline Profile. Repeat the three scenarios with matching compilation settings and record the [emulator results](docs/performance-emulator-results.md). Physical-device performance remains unmeasured.
- [x] Force-stop and cold-launch with airplane mode on and Wi-Fi off. Reopen a prepared trip and verify its itinerary, saved map, cached forecast and places, and journal photo.
- [x] Export a local ZIP through Settings and the system file picker. Restore it into a disposable installation offline, relaunch, and verify the restored trip, itinerary, cached forecast and places, and journal photo.

The first optimized APK crashed during startup. Disabling R8 class repackaging preserved Kotlin package access and fixed the launch. The rebuilt benchmark APK, JVM tests, debug lint, and the Baseline Profile generator test passed.

## Milestone 12 · Release and documentation complete

- [x] Set up Android CI for pull requests and pushes to `main`. The first run passed the debug build, JVM tests, and Android lint. See the [workflow](.github/workflows/android-ci.yml) and [passing run](https://github.com/Shruti2208/WanderStow/actions/runs/52539367799).
- [x] Verify a signed release build. `assembleRelease` and release lint passed. The APK was signed with a temporary test key, and APK alignment and v2/v3 signature verification passed. It installed on the Android 16 emulator (API 36), cold-launched, and stayed in the foreground.
- [x] Prepare the [project showcase and screenshot walkthrough](docs/index.html#walkthrough) and [full captioned demo](docs/index.html#demo) using a fictional Grasmere trip on the Android 16 emulator.
- [x] Publish the project documentation, 18 screenshots, and full captioned demo on GitHub Pages. See the [live WanderStow walkthrough](https://shruti2208.github.io/WanderStow/#walkthrough).
