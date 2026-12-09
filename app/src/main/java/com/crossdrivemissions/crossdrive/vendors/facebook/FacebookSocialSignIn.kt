package com.crossdrivemissions.crossdrive.vendors.facebook

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.session.SocialCredential
import com.crossdrivemissions.crossdrive.core.session.SocialProvider
import com.crossdrivemissions.crossdrive.core.session.SocialSignIn
import com.crossdrivemissions.crossdrive.core.session.SocialSignInError
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.FacebookSdk
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Facebook sign-in. The only file that imports the Facebook SDK. Android has
 * no Limited Login, so the server gets the classic access token, which it
 * checks with Facebook. The SDK's own copy is cleared right after.
 */
class FacebookSocialSignIn(
    private val appId: String,
    private val clientToken: String,
) : SocialSignIn {
    override val isAvailable: Boolean = appId.isNotBlank() && clientToken.isNotBlank()

    override suspend fun signIn(activityContext: Context): SocialCredential {
        if (!isAvailable) throw SocialSignInError.NotConfigured()
        val activity = activityContext.findActivity() ?: throw SocialSignInError.Failed()
        ensureInitialized(activity.applicationContext)
        val manager = LoginManager.getInstance()
        val callbackManager = CallbackManager.Factory.create()
        return try {
            suspendCancellableCoroutine { continuation ->
                // The result goes to this Activity only: if it is destroyed first, stop waiting.
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_DESTROY && continuation.isActive) {
                            continuation.resumeWithException(SocialSignInError.Cancelled())
                        }
                    }
                activity.lifecycle.addObserver(observer)
                continuation.invokeOnCancellation { activity.lifecycle.removeObserver(observer) }
                manager.registerCallback(
                    callbackManager,
                    object : FacebookCallback<LoginResult> {
                        override fun onSuccess(result: LoginResult) {
                            activity.lifecycle.removeObserver(observer)
                            val token = result.accessToken.token
                            if (continuation.isActive) {
                                continuation.resume(
                                SocialCredential(
                                    provider = SocialProvider.Facebook,
                                    token = token,
                                    accessToken = token,
                                    ),
                                )
                            }
                        }

                        override fun onCancel() {
                            activity.lifecycle.removeObserver(observer)
                            if (continuation.isActive) {
                                continuation.resumeWithException(SocialSignInError.Cancelled())
                            }
                        }

                        override fun onError(error: FacebookException) {
                            activity.lifecycle.removeObserver(observer)
                            AppLog.warn(domain = "facebook_sign_in", code = "login_failed")
                            if (continuation.isActive) {
                                continuation.resumeWithException(SocialSignInError.Failed(cause = error))
                            }
                        }
                    },
                )
                // ComponentActivity is an ActivityResultRegistryOwner, so LoginManager delivers
                // the result directly to callbackManager via ActivityResultRegistry.
                manager.logIn(activity, callbackManager, PERMISSIONS)
            }
        } finally {
            manager.unregisterCallback(callbackManager)
            // Clearing the SDK's copy must never replace the login result.
            runCatching { manager.logOut() }
        }
    }

    private fun ensureInitialized(appContext: Context) {
        if (!FacebookSdk.isInitialized()) {
            FacebookSdk.setApplicationId(appId)
            FacebookSdk.setClientToken(clientToken)
            FacebookSdk.setAutoLogAppEventsEnabled(false)
            FacebookSdk.setAdvertiserIDCollectionEnabled(false)
            @Suppress("DEPRECATION")
            FacebookSdk.sdkInitialize(appContext)
        }
        // AutoInitEnabled=false leaves the SDK half set up even after its startup provider runs;
        // login's Graph calls need this flag. It turns on no app events or advertiser ID.
        FacebookSdk.fullyInitialize()
    }

    private fun Context.findActivity(): ComponentActivity? =
        when (this) {
            is ComponentActivity -> this
            is ContextWrapper -> baseContext.findActivity()
            else -> null
        }

    private companion object {
        val PERMISSIONS = listOf("public_profile", "email")
    }
}
