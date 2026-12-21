package com.crossdrivemissions.crossdrive.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.BuildConfig
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.core.session.SessionState
import com.crossdrivemissions.crossdrive.features.entry.EntrySheet
import com.crossdrivemissions.crossdrive.features.entry.EntryViewModel
import com.crossdrivemissions.crossdrive.features.entry.toGateTripContext
import com.crossdrivemissions.crossdrive.features.events.EventDetailScreen
import com.crossdrivemissions.crossdrive.features.events.EventDetailSource
import com.crossdrivemissions.crossdrive.features.events.EventDetailToast
import com.crossdrivemissions.crossdrive.features.events.EventDetailViewModel
import com.crossdrivemissions.crossdrive.features.events.EventsScope
import com.crossdrivemissions.crossdrive.features.events.EventsScreen
import com.crossdrivemissions.crossdrive.features.events.EventsViewModel
import com.crossdrivemissions.crossdrive.features.home.HomeRouteHost
import com.crossdrivemissions.crossdrive.features.main.MainTab
import com.crossdrivemissions.crossdrive.features.main.MainTabScreen
import com.crossdrivemissions.crossdrive.features.ministries.MinistriesRouteHost
import com.crossdrivemissions.crossdrive.features.ministries.MinistryDetailRouteHost
import com.crossdrivemissions.crossdrive.features.onboarding.OnboardingScreen
import com.crossdrivemissions.crossdrive.features.onboarding.SplashScreen
import com.crossdrivemissions.crossdrive.features.pray.NationDetailRouteHost
import com.crossdrivemissions.crossdrive.features.pray.PrayRouteHost
import com.crossdrivemissions.crossdrive.features.pray.PrayViewModel
import com.crossdrivemissions.crossdrive.features.pray.PrayerRequestRouteHost
import com.crossdrivemissions.crossdrive.features.profile.AboutScreen
import com.crossdrivemissions.crossdrive.features.profile.CROSSDRIVE_FACEBOOK_URL
import com.crossdrivemissions.crossdrive.features.profile.NotificationSettingsScreen
import com.crossdrivemissions.crossdrive.features.profile.ProfileContactLegalContent
import com.crossdrivemissions.crossdrive.features.profile.ProfilePrivacyContent
import com.crossdrivemissions.crossdrive.features.profile.ProfileTabHost
import com.crossdrivemissions.crossdrive.features.profile.openProfileExternalUrl
import com.crossdrivemissions.crossdrive.features.registration.PayTripViewModel
import com.crossdrivemissions.crossdrive.features.registration.RegistrationSheet
import com.crossdrivemissions.crossdrive.features.registration.RegistrationViewModel
import com.crossdrivemissions.crossdrive.features.stories.PhotoViewerRouteHost
import com.crossdrivemissions.crossdrive.features.stories.StoriesRouteHost
import com.crossdrivemissions.crossdrive.features.stories.StoryDetailRouteHost
import com.crossdrivemissions.crossdrive.features.stories.openStoryFilmUrl
import com.crossdrivemissions.crossdrive.features.trips.ActivityDetailRouteHost
import com.crossdrivemissions.crossdrive.features.trips.MyEventsList
import com.crossdrivemissions.crossdrive.features.trips.MyTripScreen
import com.crossdrivemissions.crossdrive.features.trips.MyTripViewModel
import com.crossdrivemissions.crossdrive.features.trips.MyTripsViewModel
import com.crossdrivemissions.crossdrive.features.trips.ScheduleRouteHost
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.models.MyTripLead
import com.crossdrivemissions.crossdrive.models.MyTripMeetup
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant

@Composable
fun RootScreen(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val state by container.coordinator.uiState.collectAsStateWithLifecycle()
    val darkTheme = isSystemInDarkTheme()
    val useDarkSystemBarIcons =
        !darkTheme && state.flow != AppFlow.Launching && state.flow != AppFlow.Onboarding

    CrossdriveTheme(darkTheme = darkTheme) {
        SystemBarStyleEffect(darkIcons = useDarkSystemBarIcons)
        Surface(
            color = CrossdriveTheme.colors.background,
            modifier = modifier.fillMaxSize(),
        ) {
            Crossfade(
                targetState = state.flow,
                animationSpec = CrossdriveTheme.motion.enterSpec(),
                label = "appFlowCrossfade",
            ) { flow ->
                when (flow) {
                    AppFlow.Launching -> SplashScreen()
                    AppFlow.Onboarding ->
                        OnboardingScreen(
                            onComplete = container.coordinator::completeOnboarding,
                            isCompleting = state.isCompletingOnboarding,
                        )
                    AppFlow.Auth ->
                        CDStatePanel(
                            state =
                                DataStateUi.Empty(
                                    title = stringResource(R.string.auth_placeholder_title),
                                    body = stringResource(R.string.auth_placeholder_body),
                                ),
                        )
                    AppFlow.Main -> MainFlowContent(container = container, state = state)
                }
            }

            val gate = state.accountGate
            if (gate != null) {
                val entryViewModel: EntryViewModel =
                    viewModel(
                        key = "entry_${gate.id}",
                        factory =
                            EntryViewModel.factory(
                                authSession = container.authSession,
                                dispatchers = container.dispatchers,
                                onAuthenticated = { container.coordinator.onAccountAuthenticated() },
                                initialOffline = state.isOffline,
                            ),
                    )
                val entryState by entryViewModel.uiState.collectAsStateWithLifecycle()
                // The Activity, which Credential Manager needs to show Google's screen.
                val activityContext = LocalContext.current
                LaunchedEffect(state.isOffline) {
                    entryViewModel.setOffline(state.isOffline)
                }
                EntrySheet(
                    state = entryState,
                    trip = gate.trip,
                    onDismiss = { container.coordinator.dismissAccountGate() },
                    onAction = entryViewModel::onAction,
                    onGoogle =
                        if (container.googleSignIn.isAvailable) {
                            { entryViewModel.onSocialSignIn { container.googleSignIn.signIn(activityContext) } }
                        } else {
                            null
                        },
                    onFacebook =
                        if (container.facebookSignIn.isAvailable) {
                            { entryViewModel.onSocialSignIn { container.facebookSignIn.signIn(activityContext) } }
                        } else {
                            null
                        },
                )
            }
        }
    }
}

@Composable
private fun SystemBarStyleEffect(darkIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view, darkIcons) {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = darkIcons
            controller.isAppearanceLightNavigationBars = darkIcons
        }
        onDispose {}
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
private fun MainFlowContent(
    container: AppContainer,
    state: CoordinatorUiState,
) {
    val eventsViewModel: EventsViewModel =
        viewModel(
            key = "events_${state.mainResetToken}",
            factory = EventsViewModel.factory(container.eventsApi, container.dispatchers),
        )
    val myTripsViewModel: MyTripsViewModel =
        viewModel(
            key = "my_trips_${state.mainResetToken}",
            factory =
                MyTripsViewModel.factory(
                    repository = container.myTripsRepository,
                    isSignedIn = { container.authSession.state.value is SessionState.SignedIn },
                    dispatchers = container.dispatchers,
                ),
        )
    val prayViewModel: PrayViewModel =
        viewModel(
            key = "pray_${state.mainResetToken}",
            factory = PrayViewModel.factory(container.prayerApi, container.dispatchers),
        )
    val context = LocalContext.current

    MainTabScreen(
        selectedTab = state.selectedTab,
        onSelectTab = container.coordinator::selectTab,
        isOffline = state.isOffline,
        resetToken = state.mainResetToken,
        tabPopRootCounter = state.tabPopRootCounter,
        homeContent = { onOpenEvent, onOpenStory, onSeeAllStories ->
            HomeRouteHost(
                homeApi = container.homeApi,
                dispatchers = container.dispatchers,
                isOffline = state.isOffline,
                resetToken = state.mainResetToken,
                onOpenTrip = onOpenEvent,
                onOpenStory = onOpenStory,
                onSeeAllStories = onSeeAllStories,
            )
        },
        storiesContent = { onBack, onOpenStory ->
            StoriesRouteHost(
                storiesApi = container.storiesApi,
                isOffline = state.isOffline,
                resetToken = state.mainResetToken,
                dispatchers = container.dispatchers,
                onBack = onBack,
                onSeeNextTrip = { container.coordinator.selectTab(MainTab.Events) },
                onOpenStory = onOpenStory,
            )
        },
        storyDetailContent = { storyId, onBack, onOpenPhotoViewer, onOpenTrip ->
            StoryDetailRouteHost(
                storyId = storyId,
                storiesApi = container.storiesApi,
                isOffline = state.isOffline,
                resetToken = state.mainResetToken,
                dispatchers = container.dispatchers,
                onBack = onBack,
                onOpenPhotoViewer = onOpenPhotoViewer,
                onOpenTrip = onOpenTrip,
                onOpenFilm = { url, onUnavailable -> openStoryFilmUrl(context, url, onUnavailable) },
            )
        },
        photoViewerContent = { storyId, startIndex, onClose ->
            PhotoViewerRouteHost(
                storyId = storyId,
                startIndex = startIndex,
                storiesApi = container.storiesApi,
                resetToken = state.mainResetToken,
                dispatchers = container.dispatchers,
                onClose = onClose,
            )
        },
        eventsContent = { onOpenEvent, onOpenMyTrip ->
            val sessionState by container.authSession.state.collectAsStateWithLifecycle()
            val eventsState by eventsViewModel.uiState.collectAsStateWithLifecycle()
            val myTripsState by myTripsViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(eventsViewModel) {
                eventsViewModel.load()
            }
            LaunchedEffect(myTripsViewModel, sessionState) {
                myTripsViewModel.load(forceReload = true)
            }
            LaunchedEffect(eventsViewModel, myTripsViewModel, state.isOffline) {
                if (!state.isOffline) {
                    eventsViewModel.onConnectionRestored()
                    myTripsViewModel.onConnectionRestored()
                }
            }
            EventsScreen(
                state = eventsState,
                onSelectScope = eventsViewModel::selectScope,
                onSelectKind = eventsViewModel::selectKind,
                onRefresh = { eventsViewModel.load(forceReload = true) },
                onRetry = { eventsViewModel.load(forceReload = true) },
                onDismissToast = eventsViewModel::consumeToast,
                onEventClick = { event -> onOpenEvent(event.id) },
                myEventsContent = {
                    MyEventsList(
                        state = myTripsState,
                        onRefresh = { myTripsViewModel.load(forceReload = true) },
                        onRetry = { myTripsViewModel.load(forceReload = true) },
                        onSeeOpenEvents = { eventsViewModel.selectScope(EventsScope.Upcoming) },
                        onSignIn = {
                            container.coordinator.requireAccount {
                                myTripsViewModel.load(forceReload = true)
                            }
                        },
                        onTripClick = { trip -> onOpenMyTrip(trip.id) },
                    )
                },
            )
        },
        eventDetailContent = { eventId, detailSource, onOpenMyTrip, onBack ->
            val detailViewModel: EventDetailViewModel =
                viewModel(
                    factory =
                        EventDetailViewModel.factory(
                            eventId = eventId,
                            eventsApi = container.eventsApi,
                            dispatchers = container.dispatchers,
                        ),
                )
            val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
            var activeRegistration by remember { mutableStateOf<EventDetail?>(null) }
            LaunchedEffect(detailViewModel) {
                detailViewModel.load()
            }
            LaunchedEffect(detailViewModel, state.isOffline) {
                if (!state.isOffline) {
                    detailViewModel.onConnectionRestored()
                }
            }
            EventDetailScreen(
                state = detailState,
                source = detailSource,
                onBack = onBack,
                onRetry = { detailViewModel.load(forceReload = true) },
                onShare = { event -> shareEvent(context, event) },
                onOpenLocation = { location ->
                    openEventLocation(context, location) {
                        detailViewModel.showToast(EventDetailToast.NoMapsApp)
                    }
                },
                onRegister = {
                    val detail = detailState.loadState.valueOrNull ?: return@EventDetailScreen
                    container.coordinator.requireAccount(trip = detail.toGateTripContext()) {
                        activeRegistration = detail
                    }
                },
                onOpenTrip = { onOpenMyTrip(eventId) },
                onDismissToast = detailViewModel::consumeToast,
            )

            val regDetail = activeRegistration
            if (regDetail != null) {
                val regViewModel: RegistrationViewModel =
                    viewModel(
                        key = "reg_${regDetail.event.id}",
                        factory =
                            RegistrationViewModel.factory(
                                detail = regDetail,
                                eventsApi = container.eventsApi,
                                dispatchers = container.dispatchers,
                                initialOffline = state.isOffline,
                            ),
                    )
                val regState by regViewModel.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state.isOffline) { regViewModel.setOffline(state.isOffline) }

                val payViewModel =
                    regState.result?.let { result ->
                        viewModel<PayTripViewModel>(
                            key = "pay_${result.id}",
                            factory =
                                PayTripViewModel.factory(
                                    detail = regDetail,
                                    registration = result,
                                    eventsApi = container.eventsApi,
                                    dispatchers = container.dispatchers,
                                    initialOffline = state.isOffline,
                                ),
                        )
                    }
                val payState = payViewModel?.uiState?.collectAsStateWithLifecycle()?.value
                LaunchedEffect(payViewModel, state.isOffline) {
                    payViewModel?.setOffline(state.isOffline)
                }

                RegistrationSheet(
                    state = regState,
                    payState = payState,
                    onAction = regViewModel::onAction,
                    onPayMarkSent = { payViewModel?.markSent() },
                    onPayShowAgain = { payViewModel?.showHowToPayAgain() },
                    onPayRevealGCash = { payViewModel?.revealGCash() },
                    onPayCopied = { payViewModel?.onCopied() },
                    onPayDismissToast = { payViewModel?.consumeToast() },
                    onClose = { registered ->
                        activeRegistration = null
                        if (registered) {
                            detailViewModel.load(forceReload = true)
                        }
                    },
                )
            }
        },
        myTripContent = { tripId, onOpenSchedule, onBack ->
            val tripViewModel: MyTripViewModel =
                viewModel(
                    key = "my_trip_${state.mainResetToken}_$tripId",
                    factory =
                        MyTripViewModel.factory(
                            tripId = tripId,
                            repository = container.myTripsRepository,
                            api = container.myTripsApi,
                            dispatchers = container.dispatchers,
                            currentUserId = {
                                (container.authSession.state.value as? SessionState.SignedIn)?.user?.id
                            },
                            hasNotificationPermission = {
                                NotificationManagerCompat.from(context).areNotificationsEnabled()
                            },
                            initialOnline = !state.isOffline,
                        ),
                )
            val tripState by tripViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(tripViewModel) {
                tripViewModel.load()
            }
            LaunchedEffect(tripViewModel, state.isOffline) {
                tripViewModel.setOnline(!state.isOffline)
            }
            MyTripScreen(
                state = tripState,
                now = Instant.now(),
                onBack = onBack,
                onRetry = { tripViewModel.load(forceReload = true) },
                onRefresh = { tripViewModel.load(forceReload = true) },
                onSelectTab = tripViewModel::selectTab,
                onOpenToDos = { tripViewModel.setToDosVisible(true) },
                onDismissToDos = { tripViewModel.setToDosVisible(false) },
                onPayFee = { tripViewModel.setToDosVisible(false) },
                onOpenDirections = { meetup -> openMeetupDirections(context, meetup) },
                onCallLead = { lead -> openDialer(context, lead) },
                onOpenSchedule = { onOpenSchedule() },
                onTogglePacking = tripViewModel::togglePacking,
                onToggleReminder = tripViewModel::setReminder,
                onOpenNotificationSettings = { openNotificationSettings(context) },
                onDismissToast = tripViewModel::consumeToast,
            )
        },
        scheduleContent = { tripId, onOpenActivity, onBack ->
            ScheduleRouteHost(
                tripId = tripId,
                resetToken = state.mainResetToken,
                isOffline = state.isOffline,
                repository = container.myTripsRepository,
                dispatchers = container.dispatchers,
                onBack = onBack,
                onOpenActivity = onOpenActivity,
            )
        },
        activityDetailContent = { tripId, itemId, onBack ->
            ActivityDetailRouteHost(
                tripId = tripId,
                itemId = itemId,
                resetToken = state.mainResetToken,
                isOffline = state.isOffline,
                repository = container.myTripsRepository,
                dispatchers = container.dispatchers,
                onBack = onBack,
            )
        },
        ministriesContent = { onOpenMinistry ->
            val sessionState by container.authSession.state.collectAsStateWithLifecycle()
            val currentUserName = (sessionState as? SessionState.SignedIn)?.user?.name
            MinistriesRouteHost(
                ministriesApi = container.ministriesApi,
                givingApi = container.givingApi,
                isOffline = state.isOffline,
                resetToken = state.mainResetToken,
                dispatchers = container.dispatchers,
                userName = currentUserName,
                onOpenMinistry = onOpenMinistry,
                onRequireAccount = { afterAuth -> container.coordinator.requireAccount { afterAuth() } },
            )
        },
        ministryDetailContent = { ministryId, onBack ->
            val sessionState by container.authSession.state.collectAsStateWithLifecycle()
            val currentUserName = (sessionState as? SessionState.SignedIn)?.user?.name
            MinistryDetailRouteHost(
                ministryId = ministryId,
                ministriesApi = container.ministriesApi,
                prayerApi = container.prayerApi,
                givingApi = container.givingApi,
                isOffline = state.isOffline,
                resetToken = state.mainResetToken,
                dispatchers = container.dispatchers,
                userName = currentUserName,
                onBack = onBack,
                onRequireAccount = { afterAuth -> container.coordinator.requireAccount { afterAuth() } },
            )
        },
        prayContent = { onOpenRequest, onOpenNation ->
            PrayRouteHost(
                viewModel = prayViewModel,
                isOffline = state.isOffline,
                onRequireAccount = { afterAuth -> container.coordinator.requireAccount { afterAuth() } },
                onOpenRequest = onOpenRequest,
                onOpenNation = onOpenNation,
            )
        },
        prayerRequestContent = { itemId, onBack ->
            PrayerRequestRouteHost(
                viewModel = prayViewModel,
                itemId = itemId,
                isOffline = state.isOffline,
                onRequireAccount = { afterAuth -> container.coordinator.requireAccount { afterAuth() } },
                onBack = onBack,
            )
        },
        prayNationContent = { onBack ->
            NationDetailRouteHost(
                viewModel = prayViewModel,
                isOffline = state.isOffline,
                onRequireAccount = { afterAuth -> container.coordinator.requireAccount { afterAuth() } },
                onBack = onBack,
            )
        },
        profileContent = { onOpenNotifications, onOpenPrivacy, onOpenAbout, onOpenMyTrip ->
            val sessionState by container.authSession.state.collectAsStateWithLifecycle()
            val myTripsState by myTripsViewModel.uiState.collectAsStateWithLifecycle()
            val signedInUser = (sessionState as? SessionState.SignedIn)?.user
            LaunchedEffect(myTripsViewModel, signedInUser?.id) {
                myTripsViewModel.load(forceReload = true)
            }
            ProfileTabHost(
                authenticationOptional =
                    container.environment.features.authentication == AuthMode.Optional,
                signedInUser = signedInUser,
                tripsLoadState = myTripsState.loadState,
                isSigningOut = state.isSigningOut,
                isOffline = state.isOffline,
                dispatchers = container.dispatchers,
                onSignIn = { container.coordinator.requireAccount {} },
                onOpenNotifications = onOpenNotifications,
                onMessageCrossDrive = { onUnavailable -> openMessenger(context, onUnavailable) },
                onOpenPrivacy = onOpenPrivacy,
                onOpenAbout = onOpenAbout,
                onSignOut = container.coordinator::signOut,
                onOpenTrip = { trip -> onOpenMyTrip(trip.id) },
                onSeeAllTrips = {
                    eventsViewModel.selectScope(EventsScope.Mine)
                    container.coordinator.selectTab(MainTab.Events)
                },
                onSeeOpenEvents = {
                    eventsViewModel.selectScope(EventsScope.Upcoming)
                    container.coordinator.selectTab(MainTab.Events)
                },
                onRetryTrips = { myTripsViewModel.load(forceReload = true) },
            )
        },
        profileNotificationsContent = { onBack ->
            var notificationsEnabled by remember {
                mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
            }
            val permissionLauncher =
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) {
                    val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                    notificationsEnabled = enabled
                    if (!enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val activity = context.findActivity()
                        val canAskAgain =
                            activity != null &&
                                ActivityCompat.shouldShowRequestPermissionRationale(
                                    activity,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                )
                        if (!canAskAgain) {
                            openNotificationSettings(context)
                        }
                    }
                }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, context) {
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            notificationsEnabled =
                                NotificationManagerCompat.from(context).areNotificationsEnabled()
                        }
                    }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            NotificationSettingsScreen(
                notificationsEnabled = notificationsEnabled,
                onBack = onBack,
                onOpenSettings = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationSettings(context)
                    }
                },
            )
        },
        profilePrivacyContent = { onBack ->
            ProfilePrivacyContent(
                isOffline = state.isOffline,
                dispatchers = container.dispatchers,
                onBack = onBack,
                onDeleteAccount = { container.coordinator.signOut() },
            )
        },
        profileAboutContent = { onBack, onOpenContactLegal ->
            var aboutToast by remember { mutableStateOf<String?>(null) }
            val noBrowserMessage = stringResource(R.string.contact_legal_no_browser)
            AboutScreen(
                versionName = BuildConfig.VERSION_NAME,
                onBack = onBack,
                onOpenContactLegal = onOpenContactLegal,
                onOpenFacebook = {
                    openProfileExternalUrl(context, CROSSDRIVE_FACEBOOK_URL) { aboutToast = noBrowserMessage }
                },
                toastMessage = aboutToast,
                onDismissToast = { aboutToast = null },
            )
        },
        profileContactLegalContent = { onBack ->
            ProfileContactLegalContent(onBack = onBack)
        },
    )
}

private const val MESSENGER_URL = "https://m.me/61555548324105"

private fun openMessenger(
    context: Context,
    onUnavailable: () -> Unit,
) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, MESSENGER_URL.toUri())) }
        .onFailure { onUnavailable() }
}

private fun openMeetupDirections(
    context: Context,
    meetup: MyTripMeetup,
) {
    val lat = meetup.latitude
    val lng = meetup.longitude
    if (lat != null && lng != null) {
        val label = Uri.encode(meetup.point)
        val uri = "geo:$lat,$lng?q=$lat,$lng($label)".toUri()
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }
}

private fun openDialer(
    context: Context,
    lead: MyTripLead,
) {
    val digits = lead.phone?.filter { it.isDigit() || it == '+' }.orEmpty()
    if (digits.isNotEmpty()) {
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$digits".toUri())) }
    }
}

private fun openNotificationSettings(context: Context) {
    val intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    runCatching { context.startActivity(intent) }
}

private fun shareEvent(
    context: Context,
    event: Event,
) {
    val shareText = "${event.title}, ${event.dateRangeLabel}"
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    runCatching { context.startActivity(Intent.createChooser(intent, event.title)) }
}

private fun openEventLocation(
    context: Context,
    location: EventLocation,
    onNoMapsApp: () -> Unit,
) {
    val intent = Intent(Intent.ACTION_VIEW, location.geoUri.toUri())
    runCatching { context.startActivity(intent) }.onFailure { onNoMapsApp() }
}
