package com.crossdrivemissions.crossdrive.core.session

import android.content.Context

/** A company the person can sign in with instead of an email and password. */
enum class SocialProvider(
    val id: String,
) {
    Google("google"),
    Facebook("facebook"),
}

/**
 * What a provider hands back after the person agreed on its own screen. The
 * server checks it with the provider; the app never keeps it.
 */
data class SocialCredential(
    val provider: SocialProvider,
    /** The provider's signed identity token (or its access token, when that is all it gave). */
    val token: String,
    val nonce: String? = null,
    /** Set only when [token] is not an identity token, so the server can ask the provider. */
    val accessToken: String? = null,
) {
    override fun toString(): String = "SocialCredential(provider=$provider)"
}

sealed class SocialSignInError(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /** The provider is not set up for this build. */
    class NotConfigured : SocialSignInError("Not configured")

    /** The person closed the provider's screen. */
    class Cancelled : SocialSignInError("Cancelled")

    /** The provider failed or gave nothing to send. */
    class Failed(
        cause: Throwable? = null,
    ) : SocialSignInError("Failed", cause)
}

/**
 * One provider's sign-in, behind an interface the app owns, so the vendor SDK
 * is imported in `vendors/` only and tests never open a provider screen.
 */
interface SocialSignIn {
    /** False until the provider is set up for this build; its button stays hidden. */
    val isAvailable: Boolean

    /** Opens the provider's own screen from [activityContext] and returns what it gave. */
    suspend fun signIn(activityContext: Context): SocialCredential
}

/** The default: the provider is not set up. */
class UnavailableSocialSignIn : SocialSignIn {
    override val isAvailable: Boolean = false

    override suspend fun signIn(activityContext: Context): SocialCredential = throw SocialSignInError.NotConfigured()
}
