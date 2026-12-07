package com.crossdrivemissions.crossdrive.features.onboarding

import com.crossdrivemissions.crossdrive.R
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingPageTest {
    private data class ProgressCase(
        val index: Int,
        val expectedStep: Int,
        val expectedLast: Boolean,
    )

    @Test
    fun `pages contains three distinct slides with canvas photo and truck cutout heroes`() {
        val pages = OnboardingCatalog.pages

        assertEquals(3, pages.size)
        assertEquals(3, pages.map { it.titleRes }.toSet().size)
        assertEquals(3, pages.map { it.bodyRes }.toSet().size)

        assertEquals(OnboardingHero.Photo(R.drawable.img_onboarding_1), pages[0].hero)
        assertEquals(OnboardingHero.Photo(R.drawable.img_onboarding_2), pages[1].hero)
        assertEquals(
            OnboardingHero.MarkWithCutout(
                markRes = R.drawable.img_cd_mark_purple,
                foregroundRes = R.drawable.img_onboarding_2_truck,
            ),
            pages[2].hero,
        )
    }

    @Test
    fun `stepNumber and isLastPage clamp bounds and identify the final slide`() {
        val cases =
            listOf(
                ProgressCase(index = -1, expectedStep = 1, expectedLast = false),
                ProgressCase(index = 0, expectedStep = 1, expectedLast = false),
                ProgressCase(index = 1, expectedStep = 2, expectedLast = false),
                ProgressCase(index = 2, expectedStep = 3, expectedLast = true),
                ProgressCase(index = 5, expectedStep = 3, expectedLast = true),
            )

        for (case in cases) {
            assertEquals("step for ${case.index}", case.expectedStep, OnboardingCatalog.stepNumber(case.index))
            assertEquals("last for ${case.index}", case.expectedLast, OnboardingCatalog.isLastPage(case.index))
        }
    }
}
