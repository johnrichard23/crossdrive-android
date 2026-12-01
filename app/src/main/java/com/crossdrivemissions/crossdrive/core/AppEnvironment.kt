package com.crossdrivemissions.crossdrive.core

import android.content.Intent
import com.crossdrivemissions.crossdrive.BuildConfig
import com.crossdrivemissions.crossdrive.app.AppFeatures
import com.crossdrivemissions.crossdrive.app.AuthMode
import com.crossdrivemissions.crossdrive.app.OnboardingPlacement

enum class BuildFlavor {
    Debug,
    Staging,
    Release,
    ;

    companion object {
        fun fromName(value: String): BuildFlavor =
            when (value.lowercase()) {
                "debug" -> Debug
                "staging" -> Staging
                else -> Release
            }
    }
}

data class LaunchOverrides(
    val authMode: AuthMode? = null,
    val onboarding: Boolean? = null,
    val onboardingPlacement: OnboardingPlacement? = null,
    val stubApi: Boolean? = null,
    val simulateOffline: Boolean? = null,
) {
    val isEmpty: Boolean
        get() =
            authMode == null &&
                onboarding == null &&
                onboardingPlacement == null &&
                stubApi == null &&
                simulateOffline == null

    companion object {
        private const val EXTRA_AUTH_MODE = "feature_auth"
        private const val EXTRA_ONBOARDING = "feature_onboarding"
        private const val EXTRA_ONBOARDING_PLACEMENT = "feature_onboarding_placement"
        private const val EXTRA_STUB_API = "stub_api"
        private const val EXTRA_SIMULATE_OFFLINE = "simulate_offline"

        fun fromIntent(intent: Intent?): LaunchOverrides? {
            val extras = intent?.extras ?: return null
            val auth =
                extras.getString(EXTRA_AUTH_MODE)?.lowercase()?.let { raw ->
                    when (raw) {
                        "none" -> AuthMode.None
                        "optional" -> AuthMode.Optional
                        "required" -> AuthMode.Required
                        else -> null
                    }
                }
            val placement =
                extras.getString(EXTRA_ONBOARDING_PLACEMENT)?.lowercase()?.let { raw ->
                    when (raw) {
                        "beforesignin" -> OnboardingPlacement.BeforeSignIn
                        "aftersignin" -> OnboardingPlacement.AfterSignIn
                        else -> null
                    }
                }
            val onboarding = if (extras.containsKey(EXTRA_ONBOARDING)) extras.getBoolean(EXTRA_ONBOARDING) else null
            val stubApi = if (extras.containsKey(EXTRA_STUB_API)) extras.getBoolean(EXTRA_STUB_API) else null
            val offline =
                if (extras.containsKey(EXTRA_SIMULATE_OFFLINE)) {
                    extras.getBoolean(EXTRA_SIMULATE_OFFLINE)
                } else {
                    null
                }
            val overrides =
                LaunchOverrides(
                    authMode = auth,
                    onboarding = onboarding,
                    onboardingPlacement = placement,
                    stubApi = stubApi,
                    simulateOffline = offline,
                )
            return overrides.takeUnless { it.isEmpty }
        }
    }
}

data class AppEnvironment(
    val flavor: BuildFlavor,
    val apiBaseUrl: String,
    val deepLinkScheme: String,
    val useStubApi: Boolean,
    val simulateOffline: Boolean,
    val features: AppFeatures,
) {
    companion object {
        fun fromBuildConfig(overrides: LaunchOverrides? = null): AppEnvironment =
            resolve(
                flavor = BuildFlavor.fromName(BuildConfig.BUILD_FLAVOR),
                defaultBaseUrl = BuildConfig.API_BASE_URL,
                defaultScheme = BuildConfig.DEEP_LINK_SCHEME,
                overrides = overrides,
            )

        fun resolve(
            flavor: BuildFlavor,
            defaultBaseUrl: String,
            defaultScheme: String,
            overrides: LaunchOverrides?,
        ): AppEnvironment {
            val defaultFeatures = AppFeatures()
            if (flavor == BuildFlavor.Release) {
                return AppEnvironment(
                    flavor = flavor,
                    apiBaseUrl = defaultBaseUrl,
                    deepLinkScheme = defaultScheme,
                    useStubApi = false,
                    simulateOffline = false,
                    features = defaultFeatures,
                )
            }
            val useStubDefault = flavor == BuildFlavor.Debug
            val resolvedFeatures =
                AppFeatures(
                    authentication = overrides?.authMode ?: defaultFeatures.authentication,
                    onboarding = overrides?.onboarding ?: defaultFeatures.onboarding,
                    onboardingPlacement = overrides?.onboardingPlacement ?: defaultFeatures.onboardingPlacement,
                )
            return AppEnvironment(
                flavor = flavor,
                apiBaseUrl = defaultBaseUrl,
                deepLinkScheme = defaultScheme,
                useStubApi = overrides?.stubApi ?: useStubDefault,
                simulateOffline = overrides?.simulateOffline ?: false,
                features = resolvedFeatures,
            )
        }
    }
}
