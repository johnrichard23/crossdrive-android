package com.crossdrivemissions.crossdrive.vendors.google

import android.content.Context
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.session.SocialCredential
import com.crossdrivemissions.crossdrive.core.session.SocialProvider
import com.crossdrivemissions.crossdrive.core.session.SocialSignIn
import com.crossdrivemissions.crossdrive.core.session.SocialSignInError
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.SecureRandom

/**
 * Sign in with Google through Credential Manager. The only file that imports
 * the Google ID library. [serverClientId] is the public "Web application"
 * OAuth client id the backend checks the token against.
 */
class GoogleSocialSignIn(
    private val serverClientId: String,
) : SocialSignIn {
    override val isAvailable: Boolean = serverClientId.isNotBlank()

    override suspend fun signIn(activityContext: Context): SocialCredential {
        if (!isAvailable) throw SocialSignInError.NotConfigured()
        val nonce = newNonce()
        val request =
            GetCredentialRequest
                .Builder()
                .addCredentialOption(
                    GetSignInWithGoogleOption.Builder(serverClientId).setNonce(nonce).build(),
                ).build()
        val credential =
            try {
                CredentialManager.create(activityContext).getCredential(activityContext, request).credential
            } catch (_: GetCredentialCancellationException) {
                throw SocialSignInError.Cancelled()
            } catch (error: GetCredentialException) {
                AppLog.warn(domain = "google_sign_in", code = "get_credential_failed")
                throw SocialSignInError.Failed(cause = error)
            }
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw SocialSignInError.Failed()
        }
        val token =
            try {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } catch (error: GoogleIdTokenParsingException) {
                throw SocialSignInError.Failed(cause = error)
            }
        return SocialCredential(provider = SocialProvider.Google, token = token, nonce = nonce)
    }

    private fun newNonce(): String {
        val bytes = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    private companion object {
        const val NONCE_BYTES = 32
    }
}
