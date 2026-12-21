package com.crossdrivemissions.crossdrive.features.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.zIndex
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDOfflineBanner
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.features.events.EventDetailSource
import com.crossdrivemissions.crossdrive.features.ministries.MinistriesTabGraph
import com.crossdrivemissions.crossdrive.features.pray.PrayTabGraph
import com.crossdrivemissions.crossdrive.features.trips.myTripDestinations
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.serialization.Serializable

@Serializable
data object HomeRootRoute

@Serializable
data object StoriesRoute

@Serializable
data class StoryDetailRoute(
    val storyId: String,
)

@Serializable
data class PhotoViewerRoute(
    val storyId: String,
    val startIndex: Int = 0,
)

@Serializable
data object EventsRootRoute

@Serializable
data class EventDetailRoute(
    val eventId: String,
)

@Serializable
data class MyTripRoute(
    val tripId: String,
)

@Serializable
data class ScheduleRoute(
    val tripId: String,
)

@Serializable
data class ActivityDetailRoute(
    val tripId: String,
    val itemId: String,
)

@Serializable
data object MinistriesRootRoute

@Serializable
data class MinistryDetailRoute(
    val ministryId: String,
)

@Serializable
data object PrayRootRoute

@Serializable
data class PrayerRequestRoute(
    val itemId: String,
)

@Serializable
data object PrayNationRoute

@Serializable
data object ProfileRootRoute

@Serializable
data object ProfileNotificationsRoute

@Serializable
data object ProfilePrivacyRoute

@Serializable
data object ProfileAboutRoute

@Serializable
data object ProfileContactLegalRoute

private const val MAX_TAB_FONT_SCALE = 1.15f

/**
 * Five-tab main shell matching iOS MainTabView.swift:
 * Home, Events, Ministries, Pray, Profile — each with its own Navigation Compose stack.
 * Reselecting the active tab pops that tab's stack back to its root.
 */
@Composable
fun MainTabScreen(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    isOffline: Boolean,
    modifier: Modifier = Modifier,
    resetToken: Int = 0,
    tabPopRootCounter: Int = 0,
    homeContent: @Composable (
        onOpenEvent: (String) -> Unit,
        onOpenStory: (String) -> Unit,
        onSeeAllStories: () -> Unit,
    ) -> Unit = { _, _, _ -> DefaultTabEmptyPanel(MainTab.Home) },
    storiesContent: @Composable (
        onBack: () -> Unit,
        onOpenStory: (String) -> Unit,
    ) -> Unit = { _, _ -> },
    storyDetailContent: @Composable (
        storyId: String,
        onBack: () -> Unit,
        onOpenPhotoViewer: (String, Int) -> Unit,
        onOpenTrip: (String) -> Unit,
    ) -> Unit = { _, _, _, _ -> },
    photoViewerContent: @Composable (storyId: String, startIndex: Int, onClose: () -> Unit) -> Unit = { _, _, _ -> },
    eventsContent: @Composable (
        onOpenEvent: (String) -> Unit,
        onOpenMyTrip: (String) -> Unit,
    ) -> Unit = { _, _ -> DefaultTabEmptyPanel(MainTab.Events) },
    eventDetailContent: @Composable (
        eventId: String,
        source: EventDetailSource,
        onOpenMyTrip: (String) -> Unit,
        onBack: () -> Unit,
    ) -> Unit = { _, _, _, _ -> },
    myTripContent: @Composable (
        tripId: String,
        onOpenSchedule: () -> Unit,
        onBack: () -> Unit,
    ) -> Unit = { _, _, _ -> },
    scheduleContent: @Composable (
        tripId: String,
        onOpenActivity: (String) -> Unit,
        onBack: () -> Unit,
    ) -> Unit = { _, _, _ -> },
    activityDetailContent: @Composable (tripId: String, itemId: String, onBack: () -> Unit) -> Unit = { _, _, _ -> },
    ministriesContent: @Composable (onOpenMinistry: (String) -> Unit) -> Unit = {
        DefaultTabEmptyPanel(MainTab.Ministries)
    },
    ministryDetailContent: @Composable (ministryId: String, onBack: () -> Unit) -> Unit = { _, _ -> },
    prayContent: @Composable (
        onOpenRequest: (String) -> Unit,
        onOpenNation: () -> Unit,
    ) -> Unit = { _, _ -> DefaultTabEmptyPanel(MainTab.Pray) },
    prayerRequestContent: @Composable (itemId: String, onBack: () -> Unit) -> Unit = { _, _ -> },
    prayNationContent: @Composable (onBack: () -> Unit) -> Unit = {},
    profileContent: @Composable (
        onOpenNotifications: () -> Unit,
        onOpenPrivacy: () -> Unit,
        onOpenAbout: () -> Unit,
        onOpenMyTrip: (String) -> Unit,
    ) -> Unit = { _, _, _, _ -> DefaultTabEmptyPanel(MainTab.Profile) },
    profileNotificationsContent: @Composable (onBack: () -> Unit) -> Unit = {},
    profilePrivacyContent: @Composable (onBack: () -> Unit) -> Unit = {},
    profileAboutContent: @Composable (onBack: () -> Unit, onOpenContactLegal: () -> Unit) -> Unit = { _, _ -> },
    profileContactLegalContent: @Composable (onBack: () -> Unit) -> Unit = {},
) {
    key(resetToken) {
        val homeNav = rememberNavController()
        val eventsNav = rememberNavController()
        val ministriesNav = rememberNavController()
        val prayNav = rememberNavController()
        val profileNav = rememberNavController()
        val homeEntry by homeNav.currentBackStackEntryAsState()
        val eventsEntry by eventsNav.currentBackStackEntryAsState()
        val ministriesEntry by ministriesNav.currentBackStackEntryAsState()
        val prayEntry by prayNav.currentBackStackEntryAsState()
        val profileEntry by profileNav.currentBackStackEntryAsState()
        val activeEntry =
            mapOf(
                MainTab.Home to homeEntry,
                MainTab.Events to eventsEntry,
                MainTab.Ministries to ministriesEntry,
                MainTab.Pray to prayEntry,
                MainTab.Profile to profileEntry,
            )[selectedTab]
        val activeDest = activeEntry?.destination
        val showingDetail =
            activeDest != null &&
                listOf(
                    EventDetailRoute::class,
                    MyTripRoute::class,
                    ScheduleRoute::class,
                    ActivityDetailRoute::class,
                    StoryDetailRoute::class,
                    PhotoViewerRoute::class,
                    MinistryDetailRoute::class,
                    PrayerRequestRoute::class,
                    PrayNationRoute::class,
                    ProfileNotificationsRoute::class,
                    ProfilePrivacyRoute::class,
                    ProfileAboutRoute::class,
                    ProfileContactLegalRoute::class,
                ).any { activeDest.hasRoute(it) }

        LaunchedEffect(tabPopRootCounter) {
            if (tabPopRootCounter > 0) {
                when (selectedTab) {
                    MainTab.Home -> homeNav.popBackStack<HomeRootRoute>(inclusive = false)
                    MainTab.Events -> eventsNav.popBackStack<EventsRootRoute>(inclusive = false)
                    MainTab.Ministries -> ministriesNav.popBackStack<MinistriesRootRoute>(inclusive = false)
                    MainTab.Pray -> prayNav.popBackStack<PrayRootRoute>(inclusive = false)
                    MainTab.Profile -> profileNav.popBackStack<ProfileRootRoute>(inclusive = false)
                }
            }
        }

        Scaffold(
            containerColor = CrossdriveTheme.colors.background,
            bottomBar = {
                if (!showingDetail) {
                    MainBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = onSelectTab,
                        isOffline = isOffline,
                    )
                }
            },
            modifier = modifier.fillMaxSize(),
        ) { innerPadding ->
            MainTabLayerBox(
                selectedTab = selectedTab,
            ) { tab ->
                when (tab) {
                    MainTab.Home ->
                        HomeTabGraph(
                            navController = homeNav,
                            innerPadding = innerPadding,
                            homeContent = homeContent,
                            storiesContent = storiesContent,
                            storyDetailContent = storyDetailContent,
                            photoViewerContent = photoViewerContent,
                            eventDetailContent = eventDetailContent,
                            myTripContent = myTripContent,
                            scheduleContent = scheduleContent,
                            activityDetailContent = activityDetailContent,
                        )
                    MainTab.Events ->
                        EventsTabGraph(
                            navController = eventsNav,
                            innerPadding = innerPadding,
                            eventsContent = eventsContent,
                            eventDetailContent = eventDetailContent,
                            myTripContent = myTripContent,
                            scheduleContent = scheduleContent,
                            activityDetailContent = activityDetailContent,
                        )
                    MainTab.Ministries ->
                        MinistriesTabGraph(
                            navController = ministriesNav,
                            innerPadding = innerPadding,
                            ministriesContent = ministriesContent,
                            ministryDetailContent = ministryDetailContent,
                        )
                    MainTab.Pray ->
                        PrayTabGraph(
                            navController = prayNav,
                            innerPadding = innerPadding,
                            prayContent = prayContent,
                            prayerRequestContent = prayerRequestContent,
                            prayNationContent = prayNationContent,
                        )
                    MainTab.Profile ->
                        ProfileTabGraph(
                            navController = profileNav,
                            innerPadding = innerPadding,
                            profileContent = profileContent,
                            profileNotificationsContent = profileNotificationsContent,
                            profilePrivacyContent = profilePrivacyContent,
                            profileAboutContent = profileAboutContent,
                            profileContactLegalContent = profileContactLegalContent,
                            myTripContent = myTripContent,
                            scheduleContent = scheduleContent,
                            activityDetailContent = activityDetailContent,
                        )
                }
            }
        }
    }
}

@Composable
private fun MainTabLayerBox(
    selectedTab: MainTab,
    content: @Composable (MainTab) -> Unit,
) {
    var visitedTabs by remember { mutableStateOf(setOf(selectedTab)) }
    LaunchedEffect(selectedTab) {
        if (selectedTab !in visitedTabs) {
            visitedTabs = visitedTabs + selectedTab
        }
    }
    val tabsToRender = if (selectedTab in visitedTabs) visitedTabs else visitedTabs + selectedTab
    val backgroundColor = CrossdriveTheme.colors.background
    Box(modifier = Modifier.fillMaxSize()) {
        tabsToRender.forEach { tab ->
            key(tab) {
                val isActive = tab == selectedTab
                val tabModifier =
                    if (isActive) {
                        Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                            .background(backgroundColor)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .zIndex(0f)
                            .graphicsLayer { alpha = 0f }
                            .focusProperties { canFocus = false }
                            .clearAndSetSemantics {}
                    }
                Box(modifier = tabModifier) {
                    content(tab)
                }
            }
        }
    }
}

@Composable
private fun ProfileTabGraph(
    navController: NavHostController,
    innerPadding: PaddingValues,
    profileContent: @Composable (
        onOpenNotifications: () -> Unit,
        onOpenPrivacy: () -> Unit,
        onOpenAbout: () -> Unit,
        onOpenMyTrip: (String) -> Unit,
    ) -> Unit,
    profileNotificationsContent: @Composable (onBack: () -> Unit) -> Unit,
    profilePrivacyContent: @Composable (onBack: () -> Unit) -> Unit,
    profileAboutContent: @Composable (onBack: () -> Unit, onOpenContactLegal: () -> Unit) -> Unit,
    profileContactLegalContent: @Composable (onBack: () -> Unit) -> Unit,
    myTripContent: @Composable (tripId: String, onOpenSchedule: () -> Unit, onBack: () -> Unit) -> Unit,
    scheduleContent: @Composable (tripId: String, onOpenActivity: (String) -> Unit, onBack: () -> Unit) -> Unit,
    activityDetailContent: @Composable (tripId: String, itemId: String, onBack: () -> Unit) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = ProfileRootRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable<ProfileRootRoute> {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                profileContent(
                    {
                        if (navController.currentBackStackEntry?.destination?.hasRoute<ProfileRootRoute>() == true) {
                            navController.navigate(ProfileNotificationsRoute)
                        }
                    },
                    {
                        if (navController.currentBackStackEntry?.destination?.hasRoute<ProfileRootRoute>() == true) {
                            navController.navigate(ProfilePrivacyRoute)
                        }
                    },
                    {
                        if (navController.currentBackStackEntry?.destination?.hasRoute<ProfileRootRoute>() == true) {
                            navController.navigate(ProfileAboutRoute)
                        }
                    },
                    { tripId ->
                        if (navController.currentBackStackEntry?.destination?.hasRoute<ProfileRootRoute>() == true) {
                            navController.navigate(MyTripRoute(tripId))
                        }
                    },
                )
            }
        }
        composable<ProfileNotificationsRoute> { backStackEntry ->
            profileNotificationsContent {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
        composable<ProfilePrivacyRoute> { backStackEntry ->
            profilePrivacyContent {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
        composable<ProfileAboutRoute> { backStackEntry ->
            profileAboutContent(
                {
                    if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                        navController.popBackStack()
                    }
                },
                {
                    if (navController.currentBackStackEntry?.destination?.hasRoute<ProfileAboutRoute>() == true) {
                        navController.navigate(ProfileContactLegalRoute)
                    }
                },
            )
        }
        composable<ProfileContactLegalRoute> { backStackEntry ->
            profileContactLegalContent {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
        myTripDestinations(
            navController = navController,
            myTripContent = myTripContent,
            scheduleContent = scheduleContent,
            activityDetailContent = activityDetailContent,
        )
    }
}

@Composable
private fun HomeTabGraph(
    navController: NavHostController,
    innerPadding: PaddingValues,
    homeContent: @Composable (
        onOpenEvent: (String) -> Unit,
        onOpenStory: (String) -> Unit,
        onSeeAllStories: () -> Unit,
    ) -> Unit,
    storiesContent: @Composable (
        onBack: () -> Unit,
        onOpenStory: (String) -> Unit,
    ) -> Unit,
    storyDetailContent: @Composable (
        storyId: String,
        onBack: () -> Unit,
        onOpenPhotoViewer: (String, Int) -> Unit,
        onOpenTrip: (String) -> Unit,
    ) -> Unit,
    photoViewerContent: @Composable (storyId: String, startIndex: Int, onClose: () -> Unit) -> Unit,
    eventDetailContent: @Composable (
        eventId: String,
        source: EventDetailSource,
        onOpenMyTrip: (String) -> Unit,
        onBack: () -> Unit,
    ) -> Unit,
    myTripContent: @Composable (tripId: String, onOpenSchedule: () -> Unit, onBack: () -> Unit) -> Unit,
    scheduleContent: @Composable (tripId: String, onOpenActivity: (String) -> Unit, onBack: () -> Unit) -> Unit,
    activityDetailContent: @Composable (tripId: String, itemId: String, onBack: () -> Unit) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = HomeRootRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable<HomeRootRoute> {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                homeContent(
                    { eventId ->
                        if (navController.currentBackStackEntry?.destination?.hasRoute<HomeRootRoute>() == true) {
                            navController.navigate(EventDetailRoute(eventId))
                        }
                    },
                    { storyId ->
                        if (navController.currentBackStackEntry?.destination?.hasRoute<HomeRootRoute>() == true) {
                            navController.navigate(StoryDetailRoute(storyId))
                        }
                    },
                    {
                        if (navController.currentBackStackEntry?.destination?.hasRoute<HomeRootRoute>() == true) {
                            navController.navigate(StoriesRoute)
                        }
                    },
                )
            }
        }
        composable<StoriesRoute> { backStackEntry ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                storiesContent(
                    {
                        if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                            navController.popBackStack()
                        }
                    },
                    { storyId -> navController.navigate(StoryDetailRoute(storyId)) },
                )
            }
        }
        composable<StoryDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<StoryDetailRoute>()
            storyDetailContent(
                route.storyId,
                {
                    if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                        navController.popBackStack()
                    }
                },
                { storyId, startIndex -> navController.navigate(PhotoViewerRoute(storyId, startIndex)) },
                { eventId -> navController.navigate(EventDetailRoute(eventId)) },
            )
        }
        composable<PhotoViewerRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PhotoViewerRoute>()
            photoViewerContent(route.storyId, route.startIndex) {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
        composable<EventDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<EventDetailRoute>()
            eventDetailContent(
                route.eventId,
                EventDetailSource.Home,
                { tripId -> navController.navigate(MyTripRoute(tripId)) },
                {
                    if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                        navController.popBackStack()
                    }
                },
            )
        }
        myTripDestinations(
            navController = navController,
            myTripContent = myTripContent,
            scheduleContent = scheduleContent,
            activityDetailContent = activityDetailContent,
        )
    }
}

@Composable
private fun EventsTabGraph(
    navController: NavHostController,
    innerPadding: PaddingValues,
    eventsContent: @Composable (
        onOpenEvent: (String) -> Unit,
        onOpenMyTrip: (String) -> Unit,
    ) -> Unit,
    eventDetailContent: @Composable (
        eventId: String,
        source: EventDetailSource,
        onOpenMyTrip: (String) -> Unit,
        onBack: () -> Unit,
    ) -> Unit,
    myTripContent: @Composable (tripId: String, onOpenSchedule: () -> Unit, onBack: () -> Unit) -> Unit,
    scheduleContent: @Composable (tripId: String, onOpenActivity: (String) -> Unit, onBack: () -> Unit) -> Unit,
    activityDetailContent: @Composable (tripId: String, itemId: String, onBack: () -> Unit) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = EventsRootRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable<EventsRootRoute> {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                eventsContent(
                    { eventId ->
                        val onRoot =
                            navController.currentBackStackEntry
                                ?.destination
                                ?.hasRoute<EventsRootRoute>() == true
                        if (onRoot) {
                            navController.navigate(EventDetailRoute(eventId))
                        }
                    },
                    { tripId ->
                        val onRoot =
                            navController.currentBackStackEntry
                                ?.destination
                                ?.hasRoute<EventsRootRoute>() == true
                        if (onRoot) {
                            navController.navigate(MyTripRoute(tripId))
                        }
                    },
                )
            }
        }
        composable<EventDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<EventDetailRoute>()
            eventDetailContent(
                route.eventId,
                EventDetailSource.Events,
                { tripId -> navController.navigate(MyTripRoute(tripId)) },
                {
                    if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                        navController.popBackStack()
                    }
                },
            )
        }
        myTripDestinations(
            navController = navController,
            myTripContent = myTripContent,
            scheduleContent = scheduleContent,
            activityDetailContent = activityDetailContent,
        )
    }
}

@Composable
private fun DefaultTabEmptyPanel(tab: MainTab) {
    CDStatePanel(
        state =
            DataStateUi.Empty(
                title = stringResource(tab.emptyTitleRes),
                body = stringResource(tab.emptyBodyRes),
            ),
    )
}

@Composable
private fun MainBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    isOffline: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (isOffline) {
            CDOfflineBanner(message = stringResource(R.string.state_offline_banner))
        }
        HorizontalDivider(
            thickness = CrossdriveTheme.spacing.hairline,
            color = CrossdriveTheme.colors.separator,
        )
        NavigationBar(
            containerColor = CrossdriveTheme.colors.surface,
            contentColor = CrossdriveTheme.colors.labelPrimary,
        ) {
            MainTab.entries.forEach { tab ->
                val label = stringResource(tab.titleRes)
                val isSelected = tab == selectedTab
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        CDIconView(
                            icon = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(CrossdriveTheme.sizes.iconTab),
                        )
                    },
                    label = {
                        val currentDensity = LocalDensity.current
                        val tabDensity =
                            Density(
                                density = currentDensity.density,
                                fontScale = currentDensity.fontScale.coerceAtMost(MAX_TAB_FONT_SCALE),
                            )
                        CompositionLocalProvider(LocalDensity provides tabDensity) {
                            Text(
                                text = label,
                                style = CrossdriveTheme.typography.caption2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    colors =
                        NavigationBarItemDefaults.colors(
                            selectedIconColor = CrossdriveTheme.colors.accent,
                            selectedTextColor = CrossdriveTheme.colors.accent,
                            indicatorColor = CrossdriveTheme.extras.brandSoft,
                            unselectedIconColor = CrossdriveTheme.colors.labelSecondary,
                            unselectedTextColor = CrossdriveTheme.colors.labelSecondary,
                        ),
                )
            }
        }
    }
}

@Preview(name = "MainTabScreen Light")
@Composable
private fun MainTabScreenLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        MainTabScreen(
            selectedTab = MainTab.Home,
            onSelectTab = {},
            isOffline = false,
        )
    }
}

@Preview(name = "MainTabScreen Dark Offline")
@Composable
private fun MainTabScreenDarkOfflinePreview() {
    CrossdriveTheme(darkTheme = true) {
        MainTabScreen(
            selectedTab = MainTab.Events,
            onSelectTab = {},
            isOffline = true,
        )
    }
}

@Preview(name = "MainTabScreen Large Font", fontScale = 2.0f)
@Composable
private fun MainTabScreenLargeFontPreview() {
    CrossdriveTheme(darkTheme = false) {
        MainTabScreen(
            selectedTab = MainTab.Pray,
            onSelectTab = {},
            isOffline = false,
        )
    }
}
