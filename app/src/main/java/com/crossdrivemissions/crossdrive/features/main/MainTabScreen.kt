package com.crossdrivemissions.crossdrive.features.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDOfflineBanner
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.serialization.Serializable

@Serializable
data object HomeRootRoute

@Serializable
data object EventsRootRoute

@Serializable
data object MinistriesRootRoute

@Serializable
data object PrayRootRoute

@Serializable
data object ProfileRootRoute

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
    eventsContent: @Composable () -> Unit = { DefaultTabEmptyPanel(MainTab.Events) },
) {
    key(resetToken) {
        val homeNav = rememberNavController()
        val eventsNav = rememberNavController()
        val ministriesNav = rememberNavController()
        val prayNav = rememberNavController()
        val profileNav = rememberNavController()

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
                MainBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    isOffline = isOffline,
                )
            },
            modifier = modifier.fillMaxSize(),
        ) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            ) {
                when (selectedTab) {
                    MainTab.Home ->
                        TabRootGraph(
                            navController = homeNav,
                            startRoute = HomeRootRoute,
                        ) { DefaultTabEmptyPanel(MainTab.Home) }
                    MainTab.Events ->
                        TabRootGraph(
                            navController = eventsNav,
                            startRoute = EventsRootRoute,
                            content = eventsContent,
                        )
                    MainTab.Ministries ->
                        TabRootGraph(
                            navController = ministriesNav,
                            startRoute = MinistriesRootRoute,
                        ) { DefaultTabEmptyPanel(MainTab.Ministries) }
                    MainTab.Pray ->
                        TabRootGraph(
                            navController = prayNav,
                            startRoute = PrayRootRoute,
                        ) { DefaultTabEmptyPanel(MainTab.Pray) }
                    MainTab.Profile ->
                        TabRootGraph(
                            navController = profileNav,
                            startRoute = ProfileRootRoute,
                        ) { DefaultTabEmptyPanel(MainTab.Profile) }
                }
            }
        }
    }
}

@Composable
private inline fun <reified T : Any> TabRootGraph(
    navController: NavHostController,
    startRoute: T,
    crossinline content: @Composable () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable<T> {
            content()
        }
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
                                fontScale = currentDensity.fontScale.coerceAtMost(1.15f),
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
