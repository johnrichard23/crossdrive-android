package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable

enum class MinistryKind {
    BibleStudy,
    School,
    Skill,
    Other,
}

@Immutable
data class MinistryFundCost(
    val title: String,
    val amount: Money,
)

@Immutable
data class MinistryFund(
    val kidsPaid: Int,
    val kidsGoal: Int,
    val raised: Money? = null,
    val goal: Money? = null,
    val costs: List<MinistryFundCost> = emptyList(),
) {
    val kidsFraction: Float
        get() =
            if (kidsGoal <= 0) {
                0f
            } else {
                (kidsPaid.toFloat() / kidsGoal.toFloat()).coerceIn(0f, 1f)
            }

    val fraction: Float
        get() {
            val currentRaised = raised ?: return 0f
            val currentGoal = goal ?: return 0f
            if (!currentRaised.currency.equals(currentGoal.currency, ignoreCase = true)) return 0f
            if (currentGoal.amountMinor <= 0L) return 0f
            return (currentRaised.amountMinor.toDouble() / currentGoal.amountMinor.toDouble())
                .toFloat()
                .coerceIn(0f, 1f)
        }

    val toGo: Money?
        get() {
            val currentRaised = raised ?: return null
            val currentGoal = goal ?: return null
            if (!currentRaised.currency.equals(currentGoal.currency, ignoreCase = true)) return null
            return Money(
                amountMinor = (currentGoal.amountMinor - currentRaised.amountMinor).coerceAtLeast(0L),
                currency = currentGoal.currency,
            )
        }

    val kidMonthMinor: Long?
        get() = if (costs.isEmpty()) null else costs.sumOf { it.amount.amountMinor }
}

@Immutable
data class Ministry(
    val id: String,
    val name: String,
    val schedule: String? = null,
    val place: String? = null,
    val summary: String = "",
    val imageUrl: String? = null,
    val kind: MinistryKind = MinistryKind.Other,
    val photoUrls: List<String> = emptyList(),
    val partner: String? = null,
    val fund: MinistryFund? = null,
) {
    val heroUrl: String?
        get() = imageUrl ?: photoUrls.firstOrNull()
}

@Immutable
data class MinistrySection(
    val kind: MinistryKind,
    val ministries: List<Ministry>,
) {
    /**
     * Shared schedule across all ministries in a multi-place Bible study section,
     * or null when schedules differ or only one community exists (matches iOS MinistrySection.swift).
     */
    val sharedSchedule: String?
        get() {
            if (kind != MinistryKind.BibleStudy || ministries.size <= 1) return null
            val distinctSchedules = ministries.map { it.schedule?.trim()?.takeIf { s -> s.isNotEmpty() } }.toSet()
            return if (distinctSchedules.size == 1) distinctSchedules.first() else null
        }

    companion object {
        fun kinds(inList: List<Ministry>): List<MinistryKind> {
            val present = inList.map { it.kind }.toSet()
            return MinistryKind.entries.filter { it in present }
        }

        fun sections(
            from: List<Ministry>,
            showing: MinistryKind?,
        ): List<MinistrySection> =
            kinds(from)
                .filter { showing == null || it == showing }
                .map { kind ->
                    MinistrySection(
                        kind = kind,
                        ministries = from.filter { it.kind == kind },
                    )
                }
    }
}
