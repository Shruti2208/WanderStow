package com.shruti.wanderstow.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shruti.wanderstow.R
import com.shruti.wanderstow.settings.AppearanceMode
import com.shruti.wanderstow.ui.components.PageHeaderBackground
import com.shruti.wanderstow.ui.explore.ExploreRoute
import com.shruti.wanderstow.ui.explore.offline.OfflineTripMapRoute
import com.shruti.wanderstow.ui.field.FieldRoute
import com.shruti.wanderstow.ui.field.saved.detail.JOURNEY_ID_ARGUMENT
import com.shruti.wanderstow.ui.field.saved.detail.SavedJourneyRoute
import com.shruti.wanderstow.ui.itinerary.ITINERARY_DAY_ARGUMENT
import com.shruti.wanderstow.ui.itinerary.ITINERARY_ITEM_ID_ARGUMENT
import com.shruti.wanderstow.ui.itinerary.ItineraryRoute
import com.shruti.wanderstow.ui.itinerary.form.ItineraryItemFormRoute
import com.shruti.wanderstow.ui.journal.JournalTimelineRoute
import com.shruti.wanderstow.ui.journal.JournalTripsRoute
import com.shruti.wanderstow.ui.packing.PACKING_ITEM_ID_ARGUMENT
import com.shruti.wanderstow.ui.packing.PackingListRoute
import com.shruti.wanderstow.ui.packing.form.PackingItemFormRoute
import com.shruti.wanderstow.ui.places.SAVED_PLACE_ID_ARGUMENT
import com.shruti.wanderstow.ui.places.SavedPlacesRoute
import com.shruti.wanderstow.ui.places.form.SavedPlaceFormRoute
import com.shruti.wanderstow.ui.settings.AppearanceUiState
import com.shruti.wanderstow.ui.settings.SettingsScreen
import com.shruti.wanderstow.ui.theme.ForestPine
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.TripPanePlaceholder
import com.shruti.wanderstow.ui.trips.TripsListPane
import com.shruti.wanderstow.ui.trips.TripsRoute
import com.shruti.wanderstow.ui.trips.form.TripFormRoute
import com.shruti.wanderstow.ui.trips.overview.TripOverviewRoute

private const val CREATE_TRIP_ROUTE = "trips/create"
private const val EDIT_TRIP_PREFIX = "trips/edit"
private const val EDIT_TRIP_ROUTE = "$EDIT_TRIP_PREFIX/{$TRIP_ID_ARGUMENT}"
private const val TRIP_OVERVIEW_PREFIX = "trips/overview"
private const val TRIP_OVERVIEW_ROUTE = "$TRIP_OVERVIEW_PREFIX/{$TRIP_ID_ARGUMENT}"
private const val OFFLINE_TRIP_MAP_PREFIX = "trips/offline-map"
private const val OFFLINE_TRIP_MAP_ROUTE = "$OFFLINE_TRIP_MAP_PREFIX/{$TRIP_ID_ARGUMENT}"

private const val ITINERARY_PREFIX = "trips/itinerary"
private const val ITINERARY_ROUTE = "$ITINERARY_PREFIX/{$TRIP_ID_ARGUMENT}"
private const val ADD_ITINERARY_ITEM_ROUTE = "$ITINERARY_ROUTE/add"
private const val EDIT_ITINERARY_ITEM_ROUTE = "$ITINERARY_ROUTE/items/{$ITINERARY_ITEM_ID_ARGUMENT}/edit"

private const val PACKING_LIST_PREFIX = "trips/packing"
private const val PACKING_LIST_ROUTE = "$PACKING_LIST_PREFIX/{$TRIP_ID_ARGUMENT}"
private const val ADD_PACKING_ITEM_ROUTE = "$PACKING_LIST_ROUTE/add"
private const val EDIT_PACKING_ITEM_ROUTE = "$PACKING_LIST_ROUTE/items/{$PACKING_ITEM_ID_ARGUMENT}/edit"

private const val SAVED_PLACES_PREFIX = "trips/places"
private const val SAVED_PLACES_ROUTE = "$SAVED_PLACES_PREFIX/{$TRIP_ID_ARGUMENT}"
private const val ADD_SAVED_PLACE_ROUTE = "$SAVED_PLACES_ROUTE/add"
private const val EDIT_SAVED_PLACE_ROUTE = "$SAVED_PLACES_ROUTE/items/{$SAVED_PLACE_ID_ARGUMENT}/edit"

private const val JOURNAL_TIMELINE_PREFIX = "journal/trips"
private const val JOURNAL_TIMELINE_ROUTE = "$JOURNAL_TIMELINE_PREFIX/{$TRIP_ID_ARGUMENT}"

private const val SAVED_JOURNEY_PREFIX = "field/journeys"
private const val SAVED_JOURNEY_ROUTE = "$SAVED_JOURNEY_PREFIX/{$JOURNEY_ID_ARGUMENT}"

private enum class TopLevelDestination(
    val route: String,
    @get:StringRes val label: Int,
    @get:DrawableRes val icon: Int,
) {
    Trips("trips", R.string.nav_trips, R.drawable.ic_nav_trips),
    Explore("explore", R.string.nav_explore, R.drawable.ic_nav_explore),
    Field("field", R.string.field_title, R.drawable.ic_journey_recording),
    Journal("journal", R.string.nav_journal, R.drawable.ic_nav_journal),
    Settings("settings", R.string.nav_settings, R.drawable.ic_nav_settings),
}

@Composable
internal fun WanderStowApp(
    appearance: AppearanceUiState,
    onAppearanceChange: (AppearanceMode) -> Unit,
    openField: Boolean = false,
    onFieldOpened: () -> Unit = {},
    openTripId: String? = null,
    onTripOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val windowSize = LocalWindowInfo.current.containerSize
    val wideTripsLayout by rememberUpdatedState(
        with(LocalDensity.current) { windowSize.width.toDp() >= 720.dp && windowSize.height.toDp() >= 480.dp },
    )
    val overviewOpen = currentDestination?.route == TRIP_OVERVIEW_ROUTE
    val showTripsPane = wideTripsLayout &&
        (currentDestination?.route == TopLevelDestination.Trips.route || overviewOpen)
    val tripsPaneState = rememberSaveableStateHolder()

    fun createTrip() {
        navController.navigate(CREATE_TRIP_ROUTE) { launchSingleTop = true }
    }

    fun navigateTo(destination: TopLevelDestination) {
        if (showTripsPane && overviewOpen && destination == TopLevelDestination.Trips) {
            navController.popBackStack(destination.route, inclusive = false)
            return
        }
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTripOverview(tripId: String, replaceSelection: Boolean = false) {
        val current = navController.currentBackStackEntry
        if (current?.destination?.route == TRIP_OVERVIEW_ROUTE &&
            current.arguments?.getString(TRIP_ID_ARGUMENT) == tripId
        ) return
        navController.navigate("$TRIP_OVERVIEW_PREFIX/$tripId") {
            if (replaceSelection && current?.destination?.route == TRIP_OVERVIEW_ROUTE) {
                popUpTo(TRIP_OVERVIEW_ROUTE) { inclusive = true }
            }
        }
    }

    LaunchedEffect(openTripId, currentDestination) {
        if (openTripId != null && currentDestination != null) {
            openTripOverview(openTripId)
            onTripOpened()
        }
    }

    LaunchedEffect(openField, currentDestination) {
        if (openField && currentDestination != null) {
            when (currentDestination.route) {
                TopLevelDestination.Field.route -> Unit
                SAVED_JOURNEY_ROUTE -> navController.popBackStack(TopLevelDestination.Field.route, inclusive = false)
                else -> navigateTo(TopLevelDestination.Field)
            }
        }
    }
    val tabColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onTertiary,
        selectedTextColor = Parchment,
        indicatorColor = MaterialTheme.colorScheme.tertiary,
        unselectedIconColor = Parchment,
        unselectedTextColor = Parchment,
    )

    TripsScaffold(
        listPane = if (showTripsPane) {
            {
                val tripsEntry = remember(navController, backStackEntry) {
                    navController.getBackStackEntry(TopLevelDestination.Trips.route)
                }
                tripsPaneState.SaveableStateProvider(TopLevelDestination.Trips.route) {
                    TripsListPane(
                        viewModel = hiltViewModel(tripsEntry),
                        selectedTripId = backStackEntry?.arguments?.getString(TRIP_ID_ARGUMENT),
                        onCreateTrip = ::createTrip,
                        onSelectTrip = { openTripOverview(it.toString(), replaceSelection = true) },
                        modifier = Modifier.width(320.dp).fillMaxHeight(),
                    )
                }
            }
        } else null,
        topBar = {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.safeDrawing)
                    .background(PageHeaderBackground),
            )
        },
        bottomBar = {
            val route = currentDestination?.route
            if (showTripsPane || route == null || TopLevelDestination.entries.any { it.route == route }) {
                NavigationBar(containerColor = ForestPine, contentColor = Parchment) {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = (showTripsPane && destination == TopLevelDestination.Trips) ||
                                currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = { navigateTo(destination) },
                            icon = {
                                Icon(
                                    painter = painterResource(destination.icon),
                                    contentDescription = null,
                                )
                            },
                            label = {
                                Text(
                                    stringResource(destination.label),
                                    autoSize = TextAutoSize.StepBased(10.sp, 12.sp, 0.5.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = tabColors,
                        )
                    }
                }
            }
        },
    ) { contentModifier ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.Trips.route,
            modifier = contentModifier,
        ) {
            TopLevelDestination.entries.forEach { destination ->
                composable(destination.route) {
                    when (destination) {
                        TopLevelDestination.Trips -> if (wideTripsLayout) {
                            TripPanePlaceholder()
                        } else {
                            TripsRoute(
                                onCreateTrip = ::createTrip,
                                onEditTrip = { tripId ->
                                    navController.navigate("$EDIT_TRIP_PREFIX/$tripId") { launchSingleTop = true }
                                },
                                onOpenOverview = { tripId -> openTripOverview(tripId.toString()) },
                            )
                        }
                        TopLevelDestination.Explore -> ExploreRoute()
                        TopLevelDestination.Field -> FieldRoute(
                            onOpenJourney = { journeyId ->
                                navController.navigate("$SAVED_JOURNEY_PREFIX/$journeyId") { launchSingleTop = true }
                            },
                            openRecordingControls = openField && currentDestination?.route == destination.route,
                            onRecordingControlsOpened = onFieldOpened,
                        )
                        TopLevelDestination.Journal -> JournalTripsRoute(
                            onOpenTrip = { tripId ->
                                navController.navigate("$JOURNAL_TIMELINE_PREFIX/$tripId") { launchSingleTop = true }
                            },
                        )
                        TopLevelDestination.Settings -> SettingsScreen(appearance, onAppearanceChange)
                    }
                }
            }
            composable(
                route = SAVED_JOURNEY_ROUTE,
                arguments = listOf(navArgument(JOURNEY_ID_ARGUMENT) { type = NavType.LongType }),
            ) {
                SavedJourneyRoute(onBack = { navController.popBackStack() })
            }
            composable(CREATE_TRIP_ROUTE) {
                TripFormRoute(onClose = { navController.popBackStack() })
            }
            composable(
                route = EDIT_TRIP_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) {
                TripFormRoute(
                    onClose = { navController.popBackStack() },
                    backLabel = if (navController.previousBackStackEntry?.destination?.route == TRIP_OVERVIEW_ROUTE) {
                        R.string.trip_back_to_overview
                    } else {
                        R.string.trip_back_to_trips
                    },
                )
            }
            composable(
                route = TRIP_OVERVIEW_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) { entry ->
                val tripId = requireNotNull(entry.arguments?.getString(TRIP_ID_ARGUMENT))
                TripOverviewRoute(
                    isDetailPane = wideTripsLayout,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("$EDIT_TRIP_PREFIX/$tripId") { launchSingleTop = true } },
                    onOpenItinerary = { day ->
                        val query = day?.let { "?$ITINERARY_DAY_ARGUMENT=${it.toEpochDay()}" }.orEmpty()
                        navController.navigate("$ITINERARY_PREFIX/$tripId$query") { launchSingleTop = true }
                    },
                    onOpenPacking = {
                        navController.navigate("$PACKING_LIST_PREFIX/$tripId") { launchSingleTop = true }
                    },
                    onOpenJournal = {
                        navController.navigate("$JOURNAL_TIMELINE_PREFIX/$tripId") { launchSingleTop = true }
                    },
                    onOpenPlaces = {
                        navController.navigate("$SAVED_PLACES_PREFIX/$tripId") { launchSingleTop = true }
                    },
                    onOpenOfflineMap = {
                        navController.navigate("$OFFLINE_TRIP_MAP_PREFIX/$tripId") { launchSingleTop = true }
                    },
                )
            }
            composable(
                route = OFFLINE_TRIP_MAP_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) {
                OfflineTripMapRoute(onBack = { navController.popBackStack() })
            }
            composable(
                route = JOURNAL_TIMELINE_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) {
                JournalTimelineRoute(
                    onBack = { navController.popBackStack() },
                    backLabel = if (navController.previousBackStackEntry?.destination?.route == TRIP_OVERVIEW_ROUTE) {
                        R.string.trip_back_to_overview
                    } else {
                        R.string.journal_back_to_trips
                    },
                )
            }
            composable(
                route = "$ITINERARY_ROUTE?$ITINERARY_DAY_ARGUMENT={$ITINERARY_DAY_ARGUMENT}",
                arguments = listOf(
                    navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType },
                    navArgument(ITINERARY_DAY_ARGUMENT) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val tripId = requireNotNull(entry.arguments?.getString(TRIP_ID_ARGUMENT))
                ItineraryRoute(
                    initialDay = entry.arguments?.getString(ITINERARY_DAY_ARGUMENT)?.toLongOrNull(),
                    onBack = { navController.popBackStack() },
                    backLabel = if (navController.previousBackStackEntry?.destination?.route == TRIP_OVERVIEW_ROUTE) {
                        R.string.trip_back_to_overview
                    } else {
                        R.string.trip_back_to_trips
                    },
                    onAddItem = {
                        navController.navigate("$ITINERARY_PREFIX/$tripId/add") { launchSingleTop = true }
                    },
                    onEditItem = { itemId ->
                        navController.navigate("$ITINERARY_PREFIX/$tripId/items/$itemId/edit") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = SAVED_PLACES_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) { entry ->
                val tripId = requireNotNull(entry.arguments?.getString(TRIP_ID_ARGUMENT))
                SavedPlacesRoute(
                    onBack = { navController.popBackStack() },
                    backLabel = if (navController.previousBackStackEntry?.destination?.route == TRIP_OVERVIEW_ROUTE) {
                        R.string.trip_back_to_overview
                    } else {
                        R.string.trip_back_to_trips
                    },
                    onAddPlace = {
                        navController.navigate("$SAVED_PLACES_PREFIX/$tripId/add") { launchSingleTop = true }
                    },
                    onEditPlace = { placeId ->
                        navController.navigate("$SAVED_PLACES_PREFIX/$tripId/items/$placeId/edit") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = ADD_SAVED_PLACE_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) {
                SavedPlaceFormRoute(onClose = { navController.popBackStack() })
            }
            composable(
                route = EDIT_SAVED_PLACE_ROUTE,
                arguments = listOf(
                    navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType },
                    navArgument(SAVED_PLACE_ID_ARGUMENT) { type = NavType.StringType },
                ),
            ) {
                SavedPlaceFormRoute(onClose = { navController.popBackStack() })
            }
            composable(
                route = PACKING_LIST_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) { entry ->
                val tripId = requireNotNull(entry.arguments?.getString(TRIP_ID_ARGUMENT))
                PackingListRoute(
                    onBack = { navController.popBackStack() },
                    backLabel = if (navController.previousBackStackEntry?.destination?.route == TRIP_OVERVIEW_ROUTE) {
                        R.string.trip_back_to_overview
                    } else {
                        R.string.trip_back_to_trips
                    },
                    onAddItem = {
                        navController.navigate("$PACKING_LIST_PREFIX/$tripId/add") { launchSingleTop = true }
                    },
                    onEditItem = { itemId ->
                        navController.navigate("$PACKING_LIST_PREFIX/$tripId/items/$itemId/edit") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = ADD_PACKING_ITEM_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) {
                PackingItemFormRoute(onClose = { navController.popBackStack() })
            }
            composable(
                route = EDIT_PACKING_ITEM_ROUTE,
                arguments = listOf(
                    navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType },
                    navArgument(PACKING_ITEM_ID_ARGUMENT) { type = NavType.StringType },
                ),
            ) {
                PackingItemFormRoute(onClose = { navController.popBackStack() })
            }
            composable(
                route = ADD_ITINERARY_ITEM_ROUTE,
                arguments = listOf(navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType }),
            ) {
                ItineraryItemFormRoute(onClose = { navController.popBackStack() })
            }
            composable(
                route = EDIT_ITINERARY_ITEM_ROUTE,
                arguments = listOf(
                    navArgument(TRIP_ID_ARGUMENT) { type = NavType.StringType },
                    navArgument(ITINERARY_ITEM_ID_ARGUMENT) { type = NavType.StringType },
                ),
            ) {
                ItineraryItemFormRoute(onClose = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun TripsScaffold(
    listPane: (@Composable () -> Unit)?,
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = topBar,
        bottomBar = bottomBar,
    ) { innerPadding ->
        Row(Modifier.padding(innerPadding).consumeWindowInsets(innerPadding).fillMaxSize()) {
            if (listPane != null) {
                listPane()
                VerticalDivider()
            }
            val detailModifier = Modifier.weight(1f).fillMaxHeight()
            content(
                if (listPane == null) detailModifier
                else detailModifier.semantics { isTraversalGroup = true },
            )
        }
    }
}
