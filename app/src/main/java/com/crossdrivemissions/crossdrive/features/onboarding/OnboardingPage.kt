package com.crossdrivemissions.crossdrive.features.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.crossdrivemissions.crossdrive.R

@Immutable
sealed interface OnboardingHero {
    data class Photo(
        @param:DrawableRes val imageRes: Int,
    ) : OnboardingHero

    data class MarkWithCutout(
        @param:DrawableRes val markRes: Int,
        @param:DrawableRes val foregroundRes: Int,
    ) : OnboardingHero
}

@Immutable
data class OnboardingPage(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
    val hero: OnboardingHero,
)

/**
 * Three-page onboarding copy and bundled canvas visuals matching S01 and docs/prd.md US1.
 */
object OnboardingCatalog {
    val pages: List<OnboardingPage> =
        listOf(
            OnboardingPage(
                titleRes = R.string.onboarding_page_1_title,
                bodyRes = R.string.onboarding_page_1_body,
                hero = OnboardingHero.Photo(R.drawable.img_onboarding_1),
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_page_2_title,
                bodyRes = R.string.onboarding_page_2_body,
                hero =
                    OnboardingHero.MarkWithCutout(
                        markRes = R.drawable.img_cd_mark_purple,
                        foregroundRes = R.drawable.img_onboarding_2_truck,
                    ),
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_page_3_title,
                bodyRes = R.string.onboarding_page_3_body,
                hero = OnboardingHero.Photo(R.drawable.img_onboarding_3),
            ),
        )

    fun isLastPage(
        pageIndex: Int,
        totalPages: Int = pages.size,
    ): Boolean = totalPages > 0 && pageIndex >= totalPages - 1

    fun stepNumber(
        pageIndex: Int,
        totalPages: Int = pages.size,
    ): Int = (pageIndex + 1).coerceIn(1, totalPages.coerceAtLeast(1))
}
