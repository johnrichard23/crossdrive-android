package com.crossdrivemissions.crossdrive.features.ministries

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.features.giving.GiveSheetHost
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryFund
import com.crossdrivemissions.crossdrive.models.MinistryFundCost
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.MinistrySection
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.networking.GivingApi
import com.crossdrivemissions.crossdrive.networking.MinistriesApi

@Immutable
data class MinistriesUiState(
    val loadState: LoadState<List<Ministry>> = LoadState.Loading,
    val selectedKind: MinistryKind? = null,
) {
    val ministries: List<Ministry>
        get() = loadState.valueOrNull.orEmpty()

    val kinds: List<MinistryKind>
        get() = MinistrySection.kinds(ministries)

    val effectiveKind: MinistryKind?
        get() = selectedKind?.takeIf { it in kinds }

    val sections: List<MinistrySection>
        get() = MinistrySection.sections(from = ministries, showing = effectiveKind)
}

@Composable
fun MinistriesRouteHost(
    ministriesApi: MinistriesApi,
    givingApi: GivingApi,
    isOffline: Boolean,
    resetToken: Int,
    dispatchers: DispatcherProvider,
    userName: String?,
    onOpenMinistry: (String) -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
) {
    val ministriesViewModel: MinistriesViewModel =
        viewModel(
            key = "ministries_$resetToken",
            factory = MinistriesViewModel.factory(ministriesApi, dispatchers),
        )
    val state by ministriesViewModel.uiState.collectAsStateWithLifecycle()
    var wasOffline by remember(ministriesViewModel) { mutableStateOf(isOffline) }
    var givingMinistry by remember { mutableStateOf<Ministry?>(null) }

    LaunchedEffect(ministriesViewModel) { ministriesViewModel.load() }
    LaunchedEffect(ministriesViewModel, isOffline) {
        if (wasOffline && !isOffline) {
            ministriesViewModel.onConnectionRestored()
        }
        wasOffline = isOffline
    }

    MinistriesScreen(
        state = state,
        onSelectKind = ministriesViewModel::selectKind,
        onRetry = { ministriesViewModel.load(forceReload = true) },
        onOpenMinistry = onOpenMinistry,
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
fun GuestMinistriesTab(
    isOffline: Boolean,
    dispatchers: DispatcherProvider,
    userName: String?,
    onOpenMinistry: (String) -> Unit,
    onRequireAccount: (() -> Unit) -> Unit,
) {
    var selectedKind by remember { mutableStateOf<MinistryKind?>(null) }
    var givingMinistry by remember { mutableStateOf<Ministry?>(null) }
    MinistriesScreen(
        state =
            MinistriesUiState(
                loadState =
                    if (isOffline) {
                        LoadState.Offline
                    } else {
                        LoadState.Loaded(MinistriesSampleData.guestMinistries)
                    },
                selectedKind = selectedKind,
            ),
        onSelectKind = { selectedKind = it },
        onRetry = null,
        onOpenMinistry = onOpenMinistry,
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

/**
 * Sample Ministries data matching iOS SampleStub+Ministries.swift for guest-first UI and previews.
 */
object MinistriesSampleData {
    private const val PHOTO_BIBLE = 13_011_294
    private const val PHOTO_MEAL = 38_186_695
    private const val PHOTO_FAMILIES = 16_934_870
    private const val PHOTO_SCHOOL = 13_040_204
    private const val PHOTO_FARMING = 7_658_774
    private const val PHOTO_CROCHET = 3_945_638
    private const val PHOTO_MENTAL_HEALTH = 5_711_170
    private const val WIDTH_DEFAULT = 600
    private const val WIDTH_THUMB = 400
    private const val WIDTH_HERO = 800

    private fun photo(
        id: Int,
        width: Int = WIDTH_DEFAULT,
    ): String = "https://images.pexels.com/photos/$id/pexels-photo-$id.jpeg?auto=compress&w=$width"

    val guestMinistries: List<Ministry> =
        listOf(
            Ministry(
                id = "bible-studies",
                kind = MinistryKind.BibleStudy,
                name = "Gatbo",
                schedule = "Every week",
                place = "Bacon, Sorsogon City",
                summary = "We visit a community each week and study the Bible in their place.",
                imageUrl = photo(PHOTO_BIBLE, WIDTH_HERO),
                photoUrls =
                    listOf(
                        photo(PHOTO_BIBLE),
                        photo(PHOTO_MEAL, WIDTH_THUMB),
                        photo(PHOTO_FAMILIES, WIDTH_THUMB),
                    ),
            ),
            Ministry(
                id = "community-2",
                kind = MinistryKind.BibleStudy,
                name = "San Isidro",
                schedule = "Every week",
                place = "Katorse, Sorsogon",
                summary = "We visit a community each week and study the Bible in their place.",
                photoUrls =
                    listOf(
                        photo(PHOTO_FAMILIES),
                        photo(PHOTO_BIBLE, WIDTH_THUMB),
                        photo(PHOTO_MEAL, WIDTH_THUMB),
                    ),
            ),
            Ministry(
                id = "community-3",
                kind = MinistryKind.BibleStudy,
                name = "Cambulaga",
                schedule = "Every week",
                place = "Sorsogon City",
                summary = "We visit a community each week and study the Bible in their place.",
                photoUrls =
                    listOf(
                        photo(PHOTO_MEAL),
                        photo(PHOTO_FAMILIES, WIDTH_THUMB),
                        photo(PHOTO_BIBLE, WIDTH_THUMB),
                    ),
            ),
            Ministry(
                id = "school-fund",
                kind = MinistryKind.School,
                name = "School fund",
                schedule = "Every month",
                place = "Gatbo and Bacon",
                summary = "Your gift pays school fees, jeepney fare and notebooks for kids in Gatbo and Bacon.",
                imageUrl = photo(PHOTO_SCHOOL, WIDTH_HERO),
                fund =
                    MinistryFund(
                        kidsPaid = 12,
                        kidsGoal = 20,
                        raised = Money(amountMinor = 9_600_000L),
                        goal = Money(amountMinor = 16_000_000L),
                        costs =
                            listOf(
                                MinistryFundCost("School fees", Money(amountMinor = 45_000L)),
                                MinistryFundCost("Jeepney fare to school", Money(amountMinor = 25_000L)),
                                MinistryFundCost("Notebooks and pens", Money(amountMinor = 10_000L)),
                            ),
                    ),
            ),
            Ministry(
                id = "farming",
                kind = MinistryKind.Skill,
                name = "Farming",
                partner = "Bro. Jonathan & family",
                summary = "Grow food for the family.",
                imageUrl = photo(PHOTO_FARMING),
            ),
            Ministry(
                id = "crochet",
                kind = MinistryKind.Skill,
                name = "Crochet",
                partner = "Studio_rae",
                summary = "Make things to sell.",
                imageUrl = photo(PHOTO_CROCHET),
            ),
            Ministry(
                id = "mental-health",
                kind = MinistryKind.Skill,
                name = "Mental health awareness",
                partner = "Love Project",
                summary = "Know the signs, and where to get help.",
                imageUrl = photo(PHOTO_MENTAL_HEALTH),
            ),
        )
}
