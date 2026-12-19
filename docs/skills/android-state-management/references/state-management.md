# Android state management

## Organise screen state files

- Put a screen's immutable UI state in its own `<Screen>UiState.kt` file next to the ViewModel. Keep derived UI flags with the state that owns them. See [TripsUiState](../../../../app/src/main/java/com/shruti/wanderstow/ui/trips/TripsUiState.kt) and [TripFormUiState](../../../../app/src/main/java/com/shruti/wanderstow/ui/trips/form/TripFormUiState.kt).
- When a screen uses a standalone status enum or sealed type, give it a separate `<Screen>Status.kt` file in the same package. Use the existing state variants directly when they already express the status. See [TripFormStatus](../../../../app/src/main/java/com/shruti/wanderstow/ui/trips/form/TripFormStatus.kt).

## Choose the owner and lifetime

- Use Compose state for UI details owned by one screen. Use `rememberSaveable` when the interaction should survive recreation, such as a selected itinerary day or search term. Keep navigation arguments and small restorable inputs in `SavedStateHandle` where the ViewModel owns them.
- Use a screen or navigation-scoped ViewModel for business actions and state derived from repositories. Keep mutable implementation state private, expose immutable `StateFlow`, and collect it with `collectAsStateWithLifecycle()` at the screen boundary. Pass display state and callbacks to child composables.
- Use the repository's Room `Flow` for persisted data. Map or combine flows in the ViewModel to produce the view the feature needs. Let Room invalidation refresh the result after writes. Keep a single owner for app-wide state such as theme or measurement units.

## Handle actions and effects

- Model an in-flight or error state when the UI must react, such as disabling repeated saves, reporting a failed delete, or returning after a confirmed save. Use screen state for outcomes a recreated view still needs. Scope one-time navigation or snackbar effects to the screen and guard against replay.
- When overlap matters, choose a policy for the action. A save can ignore repeat taps while the first save runs. A newer query can supersede earlier work. Database changes that must succeed together belong in a transaction.
- Keep I/O off the main thread and let cancellation propagate. Check who owns an in-progress operation when the user rotates the device, backs out, or returns from a picker.

Persist information users expect to recover after process loss, such as partially prepared downloads and recorded route points. Derive their screen state from persisted records and the owner of the running operation.
