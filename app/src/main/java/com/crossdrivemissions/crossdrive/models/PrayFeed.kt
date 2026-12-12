package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.roundToInt

private const val MILLION = 1_000_000
private const val MILLION_DOUBLE = 1_000_000.0
private const val TENTH_ROUND_FACTOR = 10.0
private const val DAYS_PER_WEEK = 7
private const val DAYS_PER_MONTH = 30
private const val VERY_FEW_THRESHOLD = 1.0

@Immutable
data class PrayFeed(
    val today: PrayerItem? = null,
    val nation: NationToPray? = null,
    val requests: List<PrayerItem> = emptyList(),
    val prayedToday: Set<String> = emptySet(),
) {
    val isEmpty: Boolean
        get() = today == null && nation == null && requests.isEmpty()

    fun hasPrayed(id: String): Boolean = id in prayedToday

    fun requestById(id: String): PrayerItem? =
        if (today?.id == id) {
            today
        } else {
            requests.firstOrNull { it.id == id }
        }

    fun markPrayed(id: String): PrayFeed {
        if (id in prayedToday) return this
        return copy(
            today = today?.let { if (it.id == id) it.copy(prayedCount = it.prayedCount + 1) else it },
            nation = nation?.let { if (it.id == id) it.copy(prayedCount = it.prayedCount + 1) else it },
            requests =
                requests.map { item ->
                    if (item.id == id) item.copy(prayedCount = item.prayedCount + 1) else item
                },
            prayedToday = prayedToday + id,
        )
    }
}

@Immutable
data class PrayerItem(
    val id: String,
    val tag: String? = null,
    val body: String,
    val prayedCount: Int,
    val postedAt: Instant? = null,
) {
    val cleanTag: String?
        get() = tag?.trim()?.takeIf { it.isNotEmpty() }

    fun postedAge(now: Instant = Instant.now()): PrayerPostedAge? {
        val posted = postedAt ?: return null
        val days = Duration.between(posted, now).toDays().coerceAtLeast(0L).toInt()
        return when {
            days == 0 -> PrayerPostedAge.Today
            days == 1 -> PrayerPostedAge.Yesterday
            days < DAYS_PER_WEEK -> PrayerPostedAge.DaysAgo(days)
            days < DAYS_PER_MONTH -> PrayerPostedAge.WeeksAgo(days / DAYS_PER_WEEK)
            else -> PrayerPostedAge.MonthsAgo(days / DAYS_PER_MONTH)
        }
    }
}

@Immutable
sealed interface PrayerPostedAge {
    data object Today : PrayerPostedAge

    data object Yesterday : PrayerPostedAge

    data class DaysAgo(
        val days: Int,
    ) : PrayerPostedAge

    data class WeeksAgo(
        val weeks: Int,
    ) : PrayerPostedAge

    data class MonthsAgo(
        val months: Int,
    ) : PrayerPostedAge
}

@Immutable
data class NationToPray(
    val id: String,
    val name: String,
    val country: String,
    val population: Int,
    val percentEvangelical: Double? = null,
    val photoUrl: String? = null,
    val photoLicensed: Boolean = false,
    val photoCredit: String? = null,
    val readMoreUrl: String? = null,
    val prayedCount: Int,
    val summary: String? = null,
    val religion: String? = null,
    val language: String? = null,
    val bibleStatus: String? = null,
    val prayerPoints: List<String> = emptyList(),
) {
    val displayPhotoUrl: String?
        get() = photoUrl?.takeIf { photoLicensed && it.startsWith("https://", ignoreCase = true) }

    val safeReadMoreUrl: String?
        get() = readMoreUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }

    val cleanPhotoCredit: String?
        get() = photoCredit?.trim()?.takeIf { it.isNotEmpty() }

    val formattedPopulation: String?
        get() =
            when {
                population <= 0 -> null
                population >= MILLION -> {
                    val tenths = ((population / MILLION_DOUBLE) * TENTH_ROUND_FACTOR).roundToInt()
                    val whole = tenths / TENTH_ROUND_FACTOR.toInt()
                    val decimal = tenths % TENTH_ROUND_FACTOR.toInt()
                    if (decimal == 0) "$whole million" else "$whole.$decimal million"
                }
                else -> NumberFormat.getIntegerInstance(Locale.US).format(population)
            }

    val followersLine: NationFollowers?
        get() {
            val pct = percentEvangelical ?: return null
            return if (pct < VERY_FEW_THRESHOLD) {
                NationFollowers.VeryFew
            } else {
                NationFollowers.AboutInHundred(pct.roundToInt())
            }
        }

    val facts: List<NationFact>
        get() =
            buildList {
                formattedPopulation?.let { add(NationFact(NationFactKind.Population, it)) }
                country.trim().takeIf { it.isNotEmpty() }?.let { add(NationFact(NationFactKind.Country, it)) }
                religion?.trim()?.takeIf { it.isNotEmpty() }?.let { add(NationFact(NationFactKind.Religion, it)) }
                language?.trim()?.takeIf { it.isNotEmpty() }?.let { add(NationFact(NationFactKind.Language, it)) }
                bibleStatus?.trim()?.takeIf { it.isNotEmpty() }?.let { add(NationFact(NationFactKind.Bible, it)) }
            }
}

@Immutable
sealed interface NationFollowers {
    data object VeryFew : NationFollowers

    data class AboutInHundred(
        val perHundred: Int,
    ) : NationFollowers
}

enum class NationFactKind {
    Population,
    Country,
    Religion,
    Language,
    Bible,
}

@Immutable
data class NationFact(
    val kind: NationFactKind,
    val value: String,
)
