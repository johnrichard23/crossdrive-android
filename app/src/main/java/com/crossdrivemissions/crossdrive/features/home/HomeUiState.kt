package com.crossdrivemissions.crossdrive.features.home

import androidx.compose.runtime.Immutable
import com.crossdrivemissions.crossdrive.core.LoadState

@Immutable
data class HomeTripUi(
    val eventId: String,
    val dayNumber: String,
    val monthAbbreviation: String,
    val spokenDate: String,
    val title: String,
    val placeLine: String?,
    val statusChip: String? = null,
    val chips: List<String> = emptyList(),
    val heroImageUrl: String? = null,
)

@Immutable
data class HomeStoryUi(
    val id: String,
    val kindLabel: String? = null,
    val title: String,
    val quote: String,
    val madeBy: String? = null,
    val imageUrl: String? = null,
    val hasFilm: Boolean = false,
)

@Immutable
data class HomeFeedUi(
    val nextTrip: HomeTripUi?,
    val latestStory: HomeStoryUi?,
    val earlierStories: List<HomeStoryUi> = emptyList(),
)

@Immutable
data class HomeUiState(
    val loadState: LoadState<HomeFeedUi> = LoadState.Loading,
    val isRefreshing: Boolean = false,
)

/**
 * Sample guest feed for Home UI previews and UI-first layout verification
 * until the Home API and ViewModel land in the next PR.
 */
object HomeSampleData {
    val guestFeed: HomeFeedUi =
        HomeFeedUi(
            nextTrip =
                HomeTripUi(
                    eventId = "behia",
                    dayNumber = "12",
                    monthAbbreviation = "DEC",
                    spokenDate = "December 12",
                    title = "Behia Mission Trip",
                    placeLine = "Magallanes to Bagatao Island",
                    chips = listOf("3 days, 2 nights", "₱1,500", "12 slots left"),
                    heroImageUrl = null,
                ),
            latestStory =
                HomeStoryUi(
                    id = "behia-2025",
                    kindLabel = "Mission trip",
                    title = "Behia 2025",
                    quote = "They waited for us on the shore before sunrise.",
                    madeBy = "Filmed by the youth of Behia",
                    imageUrl = null,
                    hasFilm = true,
                ),
            earlierStories = emptyList(),
        )
}
