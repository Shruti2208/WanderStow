# Working on WanderStow

WanderStow is an offline-first Android companion for camping and road trips. The [README](README.md) records the current milestone and local setup. The [showcase](docs/index.html) presents the design concept. The repository currently contains the Kotlin and Compose starter app.

## Project skills

When starting a feature or module, begin with Android architecture. Open the relevant `SKILL.md` files as the work moves into state, presentation, or testing. Each entry point links to its detailed guide and WanderStow-specific guidance where relevant.

| When working on | Skill | Guide |
| --- | --- | --- |
| Feature packages, Gradle modules, Hilt, or data access | [Android architecture](docs/skills/android-architecture/SKILL.md) | [Feature architecture](docs/skills/android-architecture/references/architecture.md) |
| State ownership, ViewModels, Room Flow, or asynchronous actions | [Android state management](docs/skills/android-state-management/SKILL.md) | [State and effects](docs/skills/android-state-management/references/state-management.md) |
| Compose screens, layout, theme, navigation, or accessibility | [Android presentation](docs/skills/android-presentation/SKILL.md) | [Compose presentation](docs/skills/android-presentation/references/presentation.md) |
| Test coverage, regressions, or device verification | [Android testing](docs/skills/android-testing/SKILL.md) | [Test levels and checks](docs/skills/android-testing/references/testing.md) |
| Any user-visible Android UI change | [Android UI demo](docs/skills/android-ui-demo/SKILL.md) | Compose UI coverage and the GitHub Pages walkthrough |

## Architecture decisions

- **Structure.** Start in the single `:app` module and keep each feature's UI, state, and data responsibilities clear. Introduce Gradle modules, Hilt, and convention plugins when there is a concrete dependency boundary or repeated wiring to address.
- **UI and state.** Compose renders immutable screen state and forwards user actions. ViewModels expose `StateFlow` collected with lifecycle awareness. When Navigation Compose is introduced, use IDs as route arguments and have the destination load its data from the repository.
- **Persistence.** Room will be the source of truth for trips, itineraries, checklists, saved places, and cached forecasts. Repositories expose local flows and write successful refreshes back to Room. Store map regions and media in app-managed storage, with references and availability in Room. Use DataStore for preferences.
- **Trip dates and recordings.** Model itinerary dates as calendar dates. Use instants for journal entries and recorded points, and keep location permissions, recording state, and elapsed time explicit in Field mode.
- **Offline readiness.** Track availability and freshness for each pack component. Keep a working pack during refresh and verify replacements before marking them available. Use map sources whose terms explicitly permit offline downloads.
- **Dependencies.** Keep versions in the [Gradle version catalog](gradle/libs.versions.toml). Check the [app build file](app/build.gradle.kts) and [Gradle JVM criteria](gradle/gradle-daemon-jvm.properties) when setup requirements change.

## Working agreement

- Match the user's requested scope. For a guidance request, provide the next step without editing the project. For an implementation request, make the requested edits and preserve existing behavior around them.
- Run commands, builds, and Git operations within the user's authorization. Report which checks ran and which Android behavior still needs device verification.
