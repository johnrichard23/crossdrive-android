package com.crossdrivemissions.crossdrive.features.ministries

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.features.giving.GiveSheetHost
import com.crossdrivemissions.crossdrive.features.main.MinistriesRootRoute
import com.crossdrivemissions.crossdrive.features.main.MinistryDetailRoute
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryDetail
import com.crossdrivemissions.crossdrive.models.MinistryNeed
import com.crossdrivemissions.crossdrive.models.MinistryPhoto
import com.crossdrivemissions.crossdrive.models.MinistryPrayer
import com.crossdrivemissions.crossdrive.models.MinistryUpdate
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.networking.GivingApi
import com.crossdrivemissions.crossdrive.networking.MinistriesApi
import com.crossdrivemissions.crossdrive.networking.PrayerApi
import java.time.Instant

@Immutable
data class MinistryDetailUiState(
    val loadState: LoadState<MinistryDetail> = LoadState.Loading,
    val isUnavailable: Boolean = false,
    val hasPrayed: Boolean = false,
)

/**
 * Sample Ministry detail data matching iOS SampleStub.ministryDetailJSON and SampleStub+Ministries.swift.
 */
object MinistryDetailSampleData {
    private const val PHOTO_BIBLE = 13_011_294
    private const val PHOTO_MEAL = 38_186_695
    private const val PHOTO_SCHOOL = 13_040_204
    private const val PHOTO_FAMILIES = 16_934_870

    private fun photo(
        id: Int,
        width: Int,
    ): String = "https://images.pexels.com/photos/$id/pexels-photo-$id.jpeg?auto=compress&w=$width"

    val samplePhotos: List<MinistryPhoto> =
        listOf(
            MinistryPhoto(
                url = photo(PHOTO_BIBLE, 500),
                caption = "Reading the Bible together",
            ),
            MinistryPhoto(
                url = photo(PHOTO_MEAL, 500),
                caption = "Sharing a meal with the families",
            ),
            MinistryPhoto(
                url = photo(PHOTO_SCHOOL, 500),
                caption = "Children from the community",
            ),
            MinistryPhoto(
                url = photo(PHOTO_FAMILIES, 500),
                caption = "Families we visit",
            ),
        )

    val sampleUpdates: List<MinistryUpdate> =
        listOf(
            MinistryUpdate(
                id = "u1",
                postedAt = Instant.parse("2026-11-09T02:00:00Z"),
                text = "We finished the study on Psalm 23 with 14 families in Gatbo.",
                imageUrl = photo(PHOTO_BIBLE, 200),
            ),
            MinistryUpdate(
                id = "u2",
                postedAt = Instant.parse("2026-11-02T02:00:00Z"),
                text = "Eight new families joined us this week. Thank you for praying.",
                imageUrl = photo(PHOTO_MEAL, 200),
            ),
        )

    val samplePrayer: MinistryPrayer =
        MinistryPrayer(
            id = "p1",
            body = "For the families we visit this week.",
            prayedCount = 31,
        )

    val sampleNeed: MinistryNeed =
        MinistryNeed(
            title = "Bibles and a place to meet for the studies",
            raised = Money(amountMinor = 1_200_000L),
            goal = Money(amountMinor = 3_000_000L),
        )

    fun detailFor(ministryId: String): MinistryDetail? {
        val ministry =
            MinistriesSampleData.guestMinistries.firstOrNull { it.id == ministryId }
                ?: return null
        return MinistryDetail(
            ministry = ministry,
            photos = samplePhotos,
            updates = sampleUpdates,
            prayer = samplePrayer,
            need = sampleNeed,
        )
    }
}

@Composable
fun MinistryDetailRouteHost(
    ministryId: String,
    ministriesApi: MinistriesApi,
    prayerApi: PrayerApi,
    givingApi: GivingApi,
    isOffline: Boolean,
    resetToken: Int,
    dispatchers: DispatcherProvider,
    userName: String?,
    onBack: () -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
) {
    val detailViewModel: MinistryDetailViewModel =
        viewModel(
            key = "ministry_detail_${ministryId}_$resetToken",
            factory =
                MinistryDetailViewModel.factory(
                    ministryId = ministryId,
                    ministriesApi = ministriesApi,
                    prayerApi = prayerApi,
                    dispatchers = dispatchers,
                ),
        )
    val state by detailViewModel.uiState.collectAsStateWithLifecycle()
    var wasOffline by remember(detailViewModel) { mutableStateOf(isOffline) }
    var givingMinistry by remember(ministryId) { mutableStateOf<Ministry?>(null) }

    LaunchedEffect(detailViewModel) { detailViewModel.load() }
    LaunchedEffect(detailViewModel, isOffline) {
        if (wasOffline && !isOffline) {
            detailViewModel.onConnectionRestored()
        }
        wasOffline = isOffline
    }

    MinistryDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = { detailViewModel.load(forceReload = true) },
        onPray = { onRequireAccount { detailViewModel.markPrayed() } },
        onGive = { ministry -> onRequireAccount { givingMinistry = ministry } },
    )
    givingMinistry?.let { ministry ->
        GiveSheetHost(
            ministry = ministry,
            isOffline = isOffline,
            userName = userName,
            dispatchers = dispatchers,
            onClose = { givingMinistry = null },
            givingApi = givingApi,
        )
    }
}

@Composable
fun GuestMinistryDetailContent(
    ministryId: String,
    isOffline: Boolean,
    dispatchers: DispatcherProvider,
    userName: String?,
    onBack: () -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
) {
    var hasPrayed by remember(ministryId) { mutableStateOf(false) }
    var givingMinistry by remember(ministryId) { mutableStateOf<Ministry?>(null) }
    val detail = remember(ministryId) { MinistryDetailSampleData.detailFor(ministryId) }
    val loadState =
        when {
            isOffline -> LoadState.Offline
            detail == null -> LoadState.Failed("404")
            else -> {
                val updatedPrayer =
                    detail.prayer?.let { prayer ->
                        prayer.copy(prayedCount = prayer.prayedCount + if (hasPrayed) 1 else 0)
                    }
                LoadState.Loaded(detail.copy(prayer = updatedPrayer))
            }
        }

    MinistryDetailScreen(
        state =
            MinistryDetailUiState(
                loadState = loadState,
                isUnavailable = !isOffline && detail == null,
                hasPrayed = hasPrayed,
            ),
        onBack = onBack,
        onRetry = null,
        onPray = {
            onRequireAccount {
                if (!hasPrayed) {
                    hasPrayed = true
                }
            }
        },
        onGive = { ministry ->
            onRequireAccount { givingMinistry = ministry }
        },
    )
    givingMinistry?.let { ministry ->
        GiveSheetHost(
            ministry = ministry,
            isOffline = isOffline,
            userName = userName,
            dispatchers = dispatchers,
            onClose = { givingMinistry = null },
        )
    }
}

@Composable
fun MinistriesTabGraph(
    navController: NavHostController,
    innerPadding: PaddingValues,
    ministriesContent: @Composable (onOpenMinistry: (String) -> Unit) -> Unit,
    ministryDetailContent: @Composable (ministryId: String, onBack: () -> Unit) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = MinistriesRootRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable<MinistriesRootRoute> {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                ministriesContent { ministryId ->
                    val onRoot =
                        navController.currentBackStackEntry
                            ?.destination
                            ?.hasRoute<MinistriesRootRoute>() == true
                    if (onRoot) {
                        navController.navigate(MinistryDetailRoute(ministryId))
                    }
                }
            }
        }
        composable<MinistryDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<MinistryDetailRoute>()
            ministryDetailContent(route.ministryId) {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            }
        }
    }
}
