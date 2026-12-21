package com.crossdrivemissions.crossdrive.features.pray

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.features.main.PrayNationRoute
import com.crossdrivemissions.crossdrive.features.main.PrayRootRoute
import com.crossdrivemissions.crossdrive.features.main.PrayerRequestRoute
import com.crossdrivemissions.crossdrive.models.NationFactKind
import com.crossdrivemissions.crossdrive.models.NationToPray
import com.crossdrivemissions.crossdrive.models.PrayFeed
import com.crossdrivemissions.crossdrive.models.PrayerItem
import com.crossdrivemissions.crossdrive.models.PrayerPostedAge
import java.time.Duration
import java.time.Instant

internal const val JOSHUA_PROJECT_URL = "https://joshuaproject.net"

enum class PrayToast {
    PrayFailed,
}

@Immutable
data class PrayUiState(
    val loadState: LoadState<PrayFeed> = LoadState.Loading,
    val toast: PrayToast? = null,
) {
    val feed: PrayFeed?
        get() = loadState.valueOrNull
}

/**
 * Sample Pray data matching iOS SampleStub+Prayer.swift for guest-first UI and previews.
 */
object PraySampleData {
    private const val HOURS_RECENT = 2L
    private const val DAYS_TWO = 2L
    private const val DAYS_NINE = 9L

    private val sampleToday =
        PrayerItem(
            id = "pray-behia-seas",
            tag = "For the Behia trip",
            body = "Safe seas for the boat to Bagatao on Saturday morning.",
            prayedCount = 48,
        )

    private val sampleNation =
        NationToPray(
            id = "jp-tausug-today",
            name = "Tausug",
            country = "Philippines",
            population = 1_300_000,
            percentEvangelical = 0.1,
            photoUrl = "https://joshuaproject.net/assets/media/profiles/photos/p15394.jpg",
            photoLicensed = false,
            photoCredit = "Joshua Project",
            readMoreUrl = "https://joshuaproject.net/people_groups/15394/RP",
            prayedCount = 12,
            summary =
                "The Tausug are a Muslim people of the Sulu Archipelago in the southern " +
                    "Philippines, known as the people of the current. Most live by fishing, " +
                    "trade and farming. This text is a stand-in until the server sends " +
                    "Joshua Project's profile.",
            religion = "Islam",
            language = "Tausug",
            bibleStatus = "Stand-in until the server sends it",
            prayerPoints =
                listOf(
                    "Pray for Tausug believers to stand firm and share Jesus with their families.",
                    "Pray for peace and safety across the Sulu islands.",
                    "Pray for the Bible and Christian radio in Tausug to reach many homes.",
                ),
        )

    fun guestFeed(now: Instant = Instant.now()): PrayFeed =
        PrayFeed(
            today = sampleToday,
            nation = sampleNation,
            requests =
                listOf(
                    PrayerItem(
                        id = "pray-gatbo-families",
                        tag = "Community Bible studies",
                        body = "The families we visit this week.",
                        prayedCount = 31,
                        postedAt = now.minus(Duration.ofHours(HOURS_RECENT)),
                    ),
                    PrayerItem(
                        id = "pray-joy-mother",
                        body =
                            "Joy's mother has surgery on Monday. Pray it goes well, and that she " +
                                "isn't afraid going in.",
                        prayedCount = 19,
                        postedAt = now.minus(Duration.ofDays(DAYS_TWO)),
                    ),
                    PrayerItem(
                        id = "pray-school-fund",
                        tag = "School fund",
                        body = "Eight more kids to pay for this school year.",
                        prayedCount = 7,
                        postedAt = now.minus(Duration.ofDays(DAYS_NINE)),
                    ),
                ),
        )

    fun withPrayedIds(
        feed: PrayFeed,
        prayedIds: Set<String>,
    ): PrayFeed = prayedIds.fold(feed) { acc, id -> acc.markPrayed(id) }
}

@Composable
internal fun PrayerPostedAge.label(): String =
    when (this) {
        PrayerPostedAge.Today -> stringResource(R.string.pray_posted_today)
        PrayerPostedAge.Yesterday -> stringResource(R.string.pray_posted_yesterday)
        is PrayerPostedAge.DaysAgo -> pluralStringResource(R.plurals.pray_posted_days_ago, days, days)
        is PrayerPostedAge.WeeksAgo -> pluralStringResource(R.plurals.pray_posted_weeks_ago, weeks, weeks)
        is PrayerPostedAge.MonthsAgo -> pluralStringResource(R.plurals.pray_posted_months_ago, months, months)
    }

@Composable
internal fun NationFactKind.label(): String =
    when (this) {
        NationFactKind.Population -> stringResource(R.string.pray_nation_fact_population)
        NationFactKind.Country -> stringResource(R.string.pray_nation_fact_country)
        NationFactKind.Religion -> stringResource(R.string.pray_nation_fact_religion)
        NationFactKind.Language -> stringResource(R.string.pray_nation_fact_language)
        NationFactKind.Bible -> stringResource(R.string.pray_nation_fact_bible)
    }

@Composable
fun GuestPrayContent(
    isOffline: Boolean,
    prayedIds: Set<String>,
    onMarkPrayed: (String) -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
    onOpenRequest: (String) -> Unit,
    onOpenNation: () -> Unit,
) {
    val context = LocalContext.current
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val noBrowserMessage = stringResource(R.string.pray_toast_no_browser)
    val baseFeed = remember { PraySampleData.guestFeed() }
    val feed = remember(baseFeed, prayedIds) { PraySampleData.withPrayedIds(baseFeed, prayedIds) }

    PrayScreen(
        state =
            PrayUiState(
                loadState = if (isOffline) LoadState.Offline else LoadState.Loaded(feed),
            ),
        onRetry = null,
        onPray = { itemId ->
            onRequireAccount { onMarkPrayed(itemId) }
        },
        onOpenRequest = onOpenRequest,
        onOpenNation = onOpenNation,
        onOpenExternalUrl = { url -> openPrayExternalUrl(context, url) { toastMessage = noBrowserMessage } },
        toastMessage = toastMessage,
        onDismissToast = { toastMessage = null },
    )
}

@Composable
fun GuestPrayerRequestContent(
    itemId: String,
    isOffline: Boolean,
    prayedIds: Set<String>,
    onMarkPrayed: (String) -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val baseFeed = remember { PraySampleData.guestFeed() }
    val feed = remember(baseFeed, prayedIds) { PraySampleData.withPrayedIds(baseFeed, prayedIds) }
    val item = remember(feed, itemId) { feed.requestById(itemId) }

    PrayerRequestScreen(
        item = if (isOffline) null else item,
        hasPrayed = feed.hasPrayed(itemId),
        isOffline = isOffline,
        onBack = onBack,
        onPray = { onRequireAccount { onMarkPrayed(itemId) } },
    )
}

@Composable
fun GuestNationDetailContent(
    isOffline: Boolean,
    prayedIds: Set<String>,
    onMarkPrayed: (String) -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val noBrowserMessage = stringResource(R.string.pray_toast_no_browser)
    val baseFeed = remember { PraySampleData.guestFeed() }
    val feed = remember(baseFeed, prayedIds) { PraySampleData.withPrayedIds(baseFeed, prayedIds) }
    val nation = feed.nation

    NationDetailScreen(
        nation = if (isOffline) null else nation,
        hasPrayed = nation != null && feed.hasPrayed(nation.id),
        isOffline = isOffline,
        onBack = onBack,
        onPray = {
            if (nation != null) {
                onRequireAccount { onMarkPrayed(nation.id) }
            }
        },
        onOpenExternalUrl = { url -> openPrayExternalUrl(context, url) { toastMessage = noBrowserMessage } },
        toastMessage = toastMessage,
        onDismissToast = { toastMessage = null },
    )
}

@Composable
fun PrayRouteHost(
    viewModel: PrayViewModel,
    isOffline: Boolean,
    onRequireAccount: (() -> Unit) -> Unit,
    onOpenRequest: (String) -> Unit,
    onOpenNation: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var wasOffline by remember(viewModel) { mutableStateOf(isOffline) }
    var linkErrorMessage by remember { mutableStateOf<String?>(null) }
    val noBrowserMessage = stringResource(R.string.pray_toast_no_browser)
    val prayFailedMessage = stringResource(R.string.pray_toast_pray_failed)

    LaunchedEffect(viewModel) { viewModel.load() }
    LaunchedEffect(viewModel, isOffline) {
        if (wasOffline && !isOffline) {
            viewModel.onConnectionRestored()
        }
        wasOffline = isOffline
    }

    val toastMessage =
        when {
            linkErrorMessage != null -> linkErrorMessage
            state.toast == PrayToast.PrayFailed -> prayFailedMessage
            else -> null
        }

    PrayScreen(
        state = state,
        onRetry = { viewModel.load(forceReload = true) },
        onPray = { itemId -> onRequireAccount { viewModel.markPrayed(itemId) } },
        onOpenRequest = onOpenRequest,
        onOpenNation = onOpenNation,
        onOpenExternalUrl = { url -> openPrayExternalUrl(context, url) { linkErrorMessage = noBrowserMessage } },
        toastMessage = toastMessage,
        onDismissToast = {
            if (linkErrorMessage != null) {
                linkErrorMessage = null
            } else {
                viewModel.consumeToast()
            }
        },
    )
}

@Composable
fun PrayerRequestRouteHost(
    viewModel: PrayViewModel,
    itemId: String,
    isOffline: Boolean,
    onRequireAccount: (() -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }
    val feed = state.feed
    val item = feed?.requestById(itemId)

    PrayerRequestScreen(
        item = if (isOffline && item == null) null else item,
        hasPrayed = feed?.hasPrayed(itemId) == true,
        isOffline = isOffline && item == null,
        onBack = onBack,
        onPray = { onRequireAccount { viewModel.markPrayed(itemId) } },
    )
}

@Composable
fun NationDetailRouteHost(
    viewModel: PrayViewModel,
    isOffline: Boolean,
    onRequireAccount: (() -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val noBrowserMessage = stringResource(R.string.pray_toast_no_browser)
    val nation = state.feed?.nation

    NationDetailScreen(
        nation = if (isOffline && nation == null) null else nation,
        hasPrayed = nation != null && state.feed?.hasPrayed(nation.id) == true,
        isOffline = isOffline && nation == null,
        onBack = onBack,
        onPray = {
            if (nation != null) {
                onRequireAccount { viewModel.markPrayed(nation.id) }
            }
        },
        onOpenExternalUrl = { url -> openPrayExternalUrl(context, url) { toastMessage = noBrowserMessage } },
        toastMessage = toastMessage,
        onDismissToast = { toastMessage = null },
    )
}

@Composable
fun PrayTabGraph(
    navController: NavHostController,
    innerPadding: PaddingValues,
    prayContent: @Composable (
        onOpenRequest: (String) -> Unit,
        onOpenNation: () -> Unit,
    ) -> Unit,
    prayerRequestContent: @Composable (itemId: String, onBack: () -> Unit) -> Unit,
    prayNationContent: @Composable (onBack: () -> Unit) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = PrayRootRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable<PrayRootRoute> {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                prayContent(
                    { itemId ->
                        val onRoot =
                            navController.currentBackStackEntry
                                ?.destination
                                ?.hasRoute<PrayRootRoute>() == true
                        if (onRoot) {
                            navController.navigate(PrayerRequestRoute(itemId))
                        }
                    },
                    {
                        val onRoot =
                            navController.currentBackStackEntry
                                ?.destination
                                ?.hasRoute<PrayRootRoute>() == true
                        if (onRoot) {
                            navController.navigate(PrayNationRoute)
                        }
                    },
                )
            }
        }
        composable<PrayerRequestRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PrayerRequestRoute>()
            prayerRequestContent(route.itemId) {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
        composable<PrayNationRoute> { backStackEntry ->
            prayNationContent {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
    }
}

fun openPrayExternalUrl(
    context: Context,
    url: String,
    onUnavailable: () -> Unit = {},
) {
    if (!url.startsWith("https://", ignoreCase = true)) {
        onUnavailable()
        return
    }
    val uri = url.toUri()
    runCatching { CustomTabsIntent.Builder().build().launchUrl(context, uri) }
        .recoverCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        .onFailure { onUnavailable() }
}
