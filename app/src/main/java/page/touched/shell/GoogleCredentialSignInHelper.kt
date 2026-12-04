package page.touched.shell

import android.app.Activity
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

object GoogleCredentialSignInHelper {

    private const val TAG = "GoogleCredentialHelper"

    fun launch(
        activity: Activity,
        webClientId: String,
        onResultJson: (String) -> Unit,
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        try {
            val credentialManager = CredentialManager.create(activity)
            credentialManager.getCredentialAsync(
                activity,
                request,
                null,
                ContextCompat.getMainExecutor(activity),
                object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                    override fun onResult(result: GetCredentialResponse) {
                        val credential = result.credential
                        if (credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            try {
                                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                val idToken = googleCredential.idToken.trim()
                                if (idToken.isNotEmpty()) {
                                    onResultJson(OAuthNavigationHelper.buildGoogleSignInSuccessJson(idToken))
                                } else {
                                    onResultJson(
                                        OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                            cancelled = false,
                                            fallback = true,
                                            reason = "empty_id_token",
                                        ),
                                    )
                                }
                            } catch (e: GoogleIdTokenParsingException) {
                                Log.w(TAG, "Failed to parse Google ID token credential", e)
                                onResultJson(
                                    OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                        cancelled = false,
                                        fallback = true,
                                        reason = "invalid_google_credential",
                                    ),
                                )
                            }
                        } else {
                            Log.w(TAG, "Unexpected credential type: ${credential.type}")
                            onResultJson(
                                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                    cancelled = false,
                                    fallback = true,
                                    reason = "unexpected_credential_type",
                                ),
                            )
                        }
                    }

                    override fun onError(e: GetCredentialException) {
                        Log.w(TAG, "CredentialManager Google sign-in failed (${e.type})", e)
                        val payload = when (e) {
                            is GetCredentialCancellationException ->
                                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                    cancelled = true,
                                    fallback = false,
                                    reason = "user_cancelled",
                                )
                            is NoCredentialException ->
                                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                    cancelled = false,
                                    fallback = true,
                                    reason = "no_credential",
                                )
                            is GetCredentialProviderConfigurationException ->
                                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                    cancelled = false,
                                    fallback = true,
                                    reason = "provider_configuration_error",
                                )
                            is GetCredentialUnsupportedException ->
                                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                    cancelled = false,
                                    fallback = true,
                                    reason = "credential_unsupported",
                                )
                            else ->
                                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                                    cancelled = false,
                                    fallback = true,
                                    reason = e.type.ifBlank { "credential_failed" },
                                )
                        }
                        onResultJson(payload)
                    }
                },
            )
        } catch (e: Exception) {
            Log.w(TAG, "CredentialManager invocation failed", e)
            onResultJson(
                OAuthNavigationHelper.buildGoogleSignInErrorJson(
                    cancelled = false,
                    fallback = true,
                    reason = "credential_manager_error",
                ),
            )
        }
    }
}
