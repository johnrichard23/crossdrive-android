package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.ProfileSummary
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val LARGE_FONT_SCALE = 1.5f
private const val SCRIM_START_STOP = 0.35f
private const val SCRIM_END_ALPHA = 0.8f
private val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
private val MONTH_YEAR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
private val MONTH_DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val DAY_ONLY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d", Locale.US)

/**
 * Profile -> Your trips: up to three photo tiles, each opening My trip.
 * Side by side at default sizes, stacked vertically at large font scales (matches iOS ProfileTripsRow.swift).
 */
@Composable
internal fun ProfileTripsRow(
    trips: List<MyTrip>,
    now: Instant,
    onTripClick: (MyTrip) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLargeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    if (isLargeFont) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier = modifier.fillMaxWidth(),
        ) {
            trips.forEach { trip ->
                ProfileTripTile(
                    trip = trip,
                    now = now,
                    isLargeFont = true,
                    onClick = { onTripClick(trip) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier = modifier.fillMaxWidth(),
        ) {
            trips.forEach { trip ->
                ProfileTripTile(
                    trip = trip,
                    now = now,
                    isLargeFont = false,
                    onClick = { onTripClick(trip) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ProfileTripTile(
    trip: MyTrip,
    now: Instant,
    isLargeFont: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPast = trip.hasEnded(now)
    val dateText = formatTripTileDate(trip = trip, isPast = isPast)
    val shape = RoundedCornerShape(CrossdriveTheme.sizes.profileTripTileRadius)
    val pineGround = CrossdriveTheme.extras.pineGround

    Box(
        modifier =
            modifier
                .height(CrossdriveTheme.sizes.profileTripTileHeight)
                .clip(shape)
                .background(CrossdriveTheme.extras.pineBand)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {},
    ) {
        trip.event.heroImageUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            SCRIM_START_STOP to pineGround.copy(alpha = 0f),
                            1f to pineGround.copy(alpha = SCRIM_END_ALPHA),
                        ),
                    ),
        )
        if (!isPast) {
            ProfileTripStatusChip(
                status = trip.status,
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(CrossdriveTheme.spacing.xs),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(CrossdriveTheme.spacing.gridGap),
        ) {
            Text(
                text = trip.event.name,
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.extras.onPine,
                maxLines = if (isLargeFont) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = dateText,
                style = CrossdriveTheme.typography.caption1,
                color = CrossdriveTheme.extras.onScrimMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileTripStatusChip(
    status: MyTripStatus,
    modifier: Modifier = Modifier,
) {
    val (labelRes, containerColor, contentColor) =
        when (status) {
            MyTripStatus.Going ->
                Triple(
                    R.string.my_events_status_going_compact,
                    CrossdriveTheme.extras.successSoft,
                    CrossdriveTheme.colors.success,
                )
            MyTripStatus.Pending ->
                Triple(
                    R.string.my_events_status_pending_compact,
                    CrossdriveTheme.extras.harvestSoft,
                    CrossdriveTheme.extras.onHarvestSoft,
                )
            MyTripStatus.Waitlisted ->
                Triple(
                    R.string.my_events_status_waitlisted_compact,
                    CrossdriveTheme.extras.brandSoft,
                    CrossdriveTheme.extras.onBrandSoft,
                )
        }
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(CrossdriveTheme.radius.tag))
                .background(containerColor)
                .padding(
                    horizontal = CrossdriveTheme.spacing.xs,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
    ) {
        Text(
            text = stringResource(labelRes),
            style = CrossdriveTheme.typography.caption2,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ProfileTripsSkeleton(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.profile_trips_loading_a11y)
    Row(
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        modifier =
            modifier
                .fillMaxWidth()
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        repeat(ProfileSummary.TRIPS_SHOWN) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(CrossdriveTheme.sizes.profileTripTileHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.sizes.profileTripTileRadius))
                        .background(CrossdriveTheme.colors.surfacePressed)
                        .clearAndSetSemantics {},
            )
        }
    }
}

private fun formatTripTileDate(
    trip: MyTrip,
    isPast: Boolean,
): String {
    val start = trip.event.startsAt.atZone(MANILA_ZONE)
    if (isPast) return MONTH_YEAR_FORMAT.format(start)
    val end = trip.event.endsAt?.atZone(MANILA_ZONE)
    return when {
        end == null || start.toLocalDate() == end.toLocalDate() -> MONTH_DAY_FORMAT.format(start)
        start.month == end.month && start.year == end.year ->
            "${MONTH_DAY_FORMAT.format(start)}–${DAY_ONLY_FORMAT.format(end)}"
        else -> "${MONTH_DAY_FORMAT.format(start)}–${MONTH_DAY_FORMAT.format(end)}"
    }
}
