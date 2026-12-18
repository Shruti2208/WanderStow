# Jetpack Compose presentation

- Compose screens from state and callbacks. Keep data access and writes out of rendering. Run navigation, snackbar, or lifecycle effects in a deliberate effect scope keyed to the relevant event or state.
- Use Material 3 color roles, typography, and controls from the app theme. Reuse a component when its interaction and appearance fit the feature. Keep a screen focused on layout and state wiring and extract cohesive elements such as a form or chart card.
- Design for available space. Check keyboard insets, system bars, scrolling, narrow widths, and larger text. Keep touch targets and focus order usable, and give icon-only actions meaningful accessibility labels.
- Use string resources for new user-facing copy. Use plurals and localized dates, distances, and units where appropriate.
- Cover the UI states users can reach, including loading, empty results, stale or unavailable offline data, errors, and actions in progress where the feature exposes them. Use Compose previews for deterministic visual states. Check the actual navigation path and back behavior when connecting a destination.
