package com.crossdrivemissions.crossdrive.app

import android.content.Context
import com.crossdrivemissions.crossdrive.BuildConfig
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.core.AppEnvironment
import com.crossdrivemissions.crossdrive.core.DefaultDispatcherProvider
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.connectivity.ConnectivityObserver
import com.crossdrivemissions.crossdrive.core.connectivity.SimulatedOfflineConnectivityObserver
import com.crossdrivemissions.crossdrive.core.connectivity.SystemConnectivityObserver
import com.crossdrivemissions.crossdrive.core.onboarding.DataStoreOnboardingStore
import com.crossdrivemissions.crossdrive.core.onboarding.OnboardingStore
import com.crossdrivemissions.crossdrive.core.push.NoOpPushRegistrar
import com.crossdrivemissions.crossdrive.core.push.NotificationTapHandler
import com.crossdrivemissions.crossdrive.core.push.PushRegistrar
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.BetterAuthSession
import com.crossdrivemissions.crossdrive.core.session.KeystoreSecretStore
import com.crossdrivemissions.crossdrive.core.session.SecretStore
import com.crossdrivemissions.crossdrive.core.session.SocialSignIn
import com.crossdrivemissions.crossdrive.core.trips.EncryptedMyTripsRepository
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.networking.AccountApi
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.GivingApi
import com.crossdrivemissions.crossdrive.networking.HomeApi
import com.crossdrivemissions.crossdrive.networking.HttpClient
import com.crossdrivemissions.crossdrive.networking.HttpClientFactory
import com.crossdrivemissions.crossdrive.networking.MinistriesApi
import com.crossdrivemissions.crossdrive.networking.MyTripsApi
import com.crossdrivemissions.crossdrive.networking.PrayerApi
import com.crossdrivemissions.crossdrive.networking.RemoteAccountApi
import com.crossdrivemissions.crossdrive.networking.RemoteEventsApi
import com.crossdrivemissions.crossdrive.networking.RemoteGivingApi
import com.crossdrivemissions.crossdrive.networking.RemoteHomeApi
import com.crossdrivemissions.crossdrive.networking.RemoteMinistriesApi
import com.crossdrivemissions.crossdrive.networking.RemoteMyTripsApi
import com.crossdrivemissions.crossdrive.networking.RemotePrayerApi
import com.crossdrivemissions.crossdrive.networking.RemoteStoriesApi
import com.crossdrivemissions.crossdrive.networking.StoriesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import com.crossdrivemissions.crossdrive.vendors.facebook.FacebookSocialSignIn
import com.crossdrivemissions.crossdrive.vendors.google.GoogleSocialSignIn
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Manual dependency container created once in Application.onCreate (Constitution §4).
 * Never holds an Activity context.
 */
class AppContainer(
    appContext: Context,
    val environment: AppEnvironment = AppEnvironment.fromBuildConfig(),
    val dispatchers: DispatcherProvider = DefaultDispatcherProvider(),
) {
    private val appScope = CoroutineScope(SupervisorJob() + dispatchers.main)

    private val okHttpClient: OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

    val httpClient: HttpClient =
        HttpClientFactory.create(
            environment = environment,
            okHttpClient = okHttpClient,
        )

    val homeApi: HomeApi = RemoteHomeApi(client = httpClient)

    val eventsApi: EventsApi = RemoteEventsApi(client = httpClient)

    val prayerApi: PrayerApi = RemotePrayerApi(client = httpClient)

    val ministriesApi: MinistriesApi = RemoteMinistriesApi(client = httpClient)

    val storiesApi: StoriesApi = RemoteStoriesApi(client = httpClient)

    val givingApi: GivingApi = RemoteGivingApi(client = httpClient)

    val accountApi: AccountApi =
        RemoteAccountApi(
            client = httpClient,
            origin = RemoteAccountApi.originFromBaseUrl(environment.apiBaseUrl),
        )

    private val secretStore: SecretStore = KeystoreSecretStore(appContext.applicationContext, dispatchers)

    val authSession: AuthSession = BetterAuthSession(accountApi = accountApi, secretStore = secretStore)

    val googleSignIn: SocialSignIn = GoogleSocialSignIn(serverClientId = BuildConfig.GOOGLE_SERVER_CLIENT_ID)

    val facebookSignIn: SocialSignIn =
        FacebookSocialSignIn(
            appId = appContext.getString(R.string.facebook_app_id),
            clientToken = appContext.getString(R.string.facebook_client_token),
        )

    val myTripsApi: MyTripsApi =
        RemoteMyTripsApi(
            client = httpClient,
            tokenProvider = authSession::accessToken,
        )

    val myTripsRepository: MyTripsRepository =
        EncryptedMyTripsRepository(
            api = myTripsApi,
            secretStore = secretStore,
            dispatchers = dispatchers,
        )

    val onboardingStore: OnboardingStore = DataStoreOnboardingStore(appContext.applicationContext)
    val pushRegistrar: PushRegistrar = NoOpPushRegistrar()
    val notificationTapHandler: NotificationTapHandler = NotificationTapHandler()
    val connectivityObserver: ConnectivityObserver =
        if (environment.simulateOffline) {
            SimulatedOfflineConnectivityObserver()
        } else {
            SystemConnectivityObserver(appContext.applicationContext, appScope)
        }

    val coordinator: AppCoordinator =
        AppCoordinator(
            features = environment.features,
            authSession = authSession,
            onboardingStore = onboardingStore,
            pushRegistrar = pushRegistrar,
            connectivityObserver = connectivityObserver,
            dispatchers = dispatchers,
            scope = appScope,
            myTripsRepository = myTripsRepository,
        )

    private companion object {
        const val HTTP_TIMEOUT_SECONDS = 15L
    }
}
