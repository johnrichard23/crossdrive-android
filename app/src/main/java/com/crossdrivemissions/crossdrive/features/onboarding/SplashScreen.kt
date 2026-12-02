package com.crossdrivemissions.crossdrive.features.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Brand splash screen shown while launch routing resolves (canvas S13).
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.extras.pineGround),
    ) {
        Image(
            painter = painterResource(R.drawable.img_cd_lockup_white),
            contentDescription = stringResource(R.string.splash_logo_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.width(CrossdriveTheme.sizes.splashLockupWidth),
        )
    }
}

@Preview(name = "SplashScreen Light")
@Composable
private fun SplashScreenLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        SplashScreen()
    }
}

@Preview(name = "SplashScreen Dark")
@Composable
private fun SplashScreenDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        SplashScreen()
    }
}
