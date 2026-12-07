package com.crossdrivemissions.crossdrive.features.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDLanes
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.coroutines.launch

private const val PRIMARY_PRESSED_SCALE = 0.97f
private const val HERO_FADE_STOP = 0.92f
private const val MARK_BACKDROP_ALPHA = 0.88f

/**
 * Three-page onboarding flow matching canvas S01 on Pine ground (docs/prd.md US1).
 */
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    isCompleting: Boolean = false,
) {
    val pages = OnboardingCatalog.pages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val motion = CrossdriveTheme.motion
    val currentPage = pagerState.currentPage
    val isLastPage = OnboardingCatalog.isLastPage(currentPage, pages.size)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.extras.pineGround),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { pageIndex ->
                OnboardingPageContent(page = pages[pageIndex])
            }
            OnboardingFooter(
                stepNumber = OnboardingCatalog.stepNumber(currentPage, pages.size),
                totalSteps = pages.size,
                isLastPage = isLastPage,
                isCompleting = isCompleting,
                onPrimaryClick = {
                    if (isLastPage) {
                        onComplete()
                    } else {
                        val nextPage = currentPage + 1
                        scope.launch {
                            if (motion.reducedMotion) {
                                pagerState.scrollToPage(nextPage)
                            } else {
                                pagerState.animateScrollToPage(
                                    page = nextPage,
                                    animationSpec = motion.enterSpec(),
                                )
                            }
                        }
                    }
                },
            )
        }
        OnboardingHeader(
            showSkip = !isLastPage,
            isCompleting = isCompleting,
            onSkip = onComplete,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
        )
    }
}

@Composable
private fun OnboardingHeader(
    showSkip: Boolean,
    isCompleting: Boolean,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .padding(
                    start = CrossdriveTheme.spacing.xl,
                    end = CrossdriveTheme.spacing.md,
                    top = CrossdriveTheme.spacing.xs,
                ),
    ) {
        Image(
            painter = painterResource(R.drawable.img_cd_lockup_white),
            contentDescription = null,
            alignment = Alignment.CenterStart,
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .padding(end = CrossdriveTheme.spacing.xs)
                    .height(CrossdriveTheme.sizes.onboardingHeaderLogoHeight),
        )
        if (showSkip) {
            TextButton(
                onClick = onSkip,
                enabled = !isCompleting,
                modifier =
                    Modifier.defaultMinSize(
                        minWidth = CrossdriveTheme.sizes.minTouchTarget,
                        minHeight = CrossdriveTheme.sizes.minTouchTarget,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    style = CrossdriveTheme.typography.bodyEmphasized,
                    color = CrossdriveTheme.extras.onPine,
                )
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
    ) {
        OnboardingHeroArea(hero = page.hero)
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset(y = -CrossdriveTheme.sizes.onboardingCopyOverlap)
                    .padding(horizontal = CrossdriveTheme.spacing.xl),
        ) {
            CDLanes(color = CrossdriveTheme.extras.lanesOnPine)
            Text(
                text = stringResource(page.titleRes),
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.extras.onPine,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(page.bodyRes),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.extras.onPineMuted,
            )
        }
    }
}

@Composable
private fun OnboardingHeroArea(hero: OnboardingHero) {
    val pine = CrossdriveTheme.extras.pineGround
    val topFade = Brush.verticalGradient(listOf(pine, Color.Transparent))
    val bottomFade =
        Brush.verticalGradient(
            0f to Color.Transparent,
            HERO_FADE_STOP to pine,
            1f to pine,
        )

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(CrossdriveTheme.sizes.onboardingHeroHeight)
                .clipToBounds()
                .clearAndSetSemantics {},
    ) {
        when (hero) {
            is OnboardingHero.Photo -> {
                Image(
                    painter = painterResource(hero.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.sizes.onboardingTopFadeHeight)
                            .align(Alignment.TopCenter)
                            .background(topFade),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.sizes.onboardingBottomFadeHeight)
                            .align(Alignment.BottomCenter)
                            .background(bottomFade),
                )
            }
            is OnboardingHero.MarkWithCutout -> {
                Image(
                    painter = painterResource(hero.markRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alpha = MARK_BACKDROP_ALPHA,
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.sizes.onboardingMarkBackdropSize)
                            .align(Alignment.TopEnd)
                            .offset(
                                x = CrossdriveTheme.sizes.onboardingMarkOffsetX,
                                y = -CrossdriveTheme.sizes.onboardingMarkOffsetY,
                            ),
                )
                Image(
                    painter = painterResource(hero.foregroundRes),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(
                                end = CrossdriveTheme.spacing.md,
                                bottom = CrossdriveTheme.spacing.xxl,
                            ),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.sizes.onboardingTopFadeHeight)
                            .align(Alignment.BottomCenter)
                            .background(bottomFade),
                )
            }
        }
    }
}

@Composable
private fun OnboardingFooter(
    stepNumber: Int,
    totalSteps: Int,
    isLastPage: Boolean,
    isCompleting: Boolean,
    onPrimaryClick: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = CrossdriveTheme.spacing.xl,
                    end = CrossdriveTheme.spacing.xl,
                    top = CrossdriveTheme.spacing.sm,
                    bottom = CrossdriveTheme.spacing.md,
                ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.onboardingStepGap),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.onboarding_step_progress, stepNumber, totalSteps),
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.extras.onPineMuted,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            ) {
                val barShape = RoundedCornerShape(CrossdriveTheme.radius.pill)
                val motion = CrossdriveTheme.motion
                repeat(totalSteps) { index ->
                    val targetColor =
                        if (index < stepNumber) {
                            CrossdriveTheme.extras.accentOnPine
                        } else {
                            CrossdriveTheme.extras.pineDivider
                        }
                    val barColor by animateColorAsState(
                        targetValue = targetColor,
                        animationSpec = motion.enterSpec(),
                        label = "onboardingStepBar$index",
                    )
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(CrossdriveTheme.spacing.onboardingProgressHeight)
                                .clip(barShape)
                                .background(barColor),
                    )
                }
            }
        }
        val label =
            stringResource(
                if (isLastPage) R.string.onboarding_show_trips else R.string.onboarding_continue,
            )
        OnboardingPrimaryButton(
            label = label,
            enabled = !isCompleting,
            onClick = onPrimaryClick,
        )
    }
}

@Composable
private fun OnboardingPrimaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRIMARY_PRESSED_SCALE else 1f,
        animationSpec = CrossdriveTheme.motion.pressSpec(),
        label = "onboardingPrimaryScale",
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(CrossdriveTheme.radius.button),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = CrossdriveTheme.colors.accent,
                contentColor = CrossdriveTheme.colors.onAccent,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.primaryButtonHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
    ) {
        Text(
            text = label,
            style = CrossdriveTheme.typography.buttonLabel,
        )
    }
}

@Preview(name = "Onboarding Light")
@Composable
private fun OnboardingScreenLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        OnboardingScreen(onComplete = {})
    }
}

@Preview(name = "Onboarding Dark Large", fontScale = 2.0f)
@Composable
private fun OnboardingScreenDarkLargePreview() {
    CrossdriveTheme(darkTheme = true) {
        OnboardingScreen(onComplete = {})
    }
}
