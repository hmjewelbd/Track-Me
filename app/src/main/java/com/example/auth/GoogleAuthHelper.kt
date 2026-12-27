package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Checks whether FirebaseApp is initialized (or can be initialized safely from resources).
 * Prevents startup crashes when an APK is built without app/google-services.json.
 */
fun isFirebaseReady(context: Context): Boolean {
    val appContext = context.applicationContext
    return runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            true
        } else {
            FirebaseApp.initializeApp(appContext) != null
        }
    }.onFailure { e ->
        Log.e("Auth", "FirebaseApp initialization unavailable", e)
    }.getOrDefault(false)
}

fun safeFirebaseAuth(context: Context): FirebaseAuth? {
    if (!isFirebaseReady(context)) return null
    return runCatching { Firebase.auth }.onFailure { e ->
        Log.e("Auth", "Failed to obtain FirebaseAuth", e)
    }.getOrNull()
}

fun safeCurrentUser(context: Context): FirebaseUser? =
    safeFirebaseAuth(context)?.let { auth -> runCatching { auth.currentUser }.getOrNull() }

fun safeCreateCredentialManager(context: Context): CredentialManager? =
    runCatching { CredentialManager.create(context) }.onFailure { e ->
        Log.e("Auth", "CredentialManager unavailable on this device", e)
    }.getOrNull()

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    val auth = safeFirebaseAuth(context) ?: run {
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val manager = credentialManager ?: run {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = manager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Auto sign-in skipped: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {}
) {
    val auth = safeFirebaseAuth(context) ?: run {
        onAuthError("ফায়ারবেস কনফিগারেশন পাওয়া যায়নি (app/google-services.json)। GitHub Secret-এ GOOGLE_SERVICES_JSON_BASE64 সেট করে পুনরায় বিল্ড করুন।")
        return
    }
    val manager = credentialManager ?: run {
        onAuthError("এই ডিভাইসে Google Play Services বা Credential Manager সাপোর্ট পাওয়া যায়নি।")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("গুগল সাইন-ইন চালু করতে অ্যাক্টিভিটি পাওয়া যায়নি।")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError("গুগল সাইন-ইন কনফিগারেশন পাওয়া যায়নি (default_web_client_id)। app/google-services.json যুক্ত করে পুনরায় বিল্ড করুন।")
        return
    }

    val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(primaryOption)
        .build()

    scope.launch {
        try {
            val cred = try {
                manager.getCredential(activity, primaryRequest).credential
            } catch (cancel: GetCredentialCancellationException) {
                throw cancel
            } catch (e: GetCredentialException) {
                Log.w("Auth", "Primary Google sign-in failed (${e::class.simpleName}), trying fallback", e)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                manager.getCredential(activity, fallbackRequest).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("অপ্রত্যাশিত ক্রেডেনশিয়াল টাইপ। অনুগ্রহ করে আবার চেষ্টা করুন।")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.e("Auth", "No Google account credential available", e)
            onAuthError("এই ফোনে কোনো গুগল অ্যাকাউন্ট পাওয়া যায়নি। ফোনের Settings থেকে Google অ্যাকাউন্ট যোগ করুন।")
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e("Auth", "Credential provider config error", e)
            onAuthError("Google Play Services আপডেট নেই বা SHA-1 কনফিগারেশন মেলেনি।")
        } catch (e: GetCredentialUnsupportedException) {
            Log.e("Auth", "CredentialManager unsupported", e)
            onAuthError("এই ফোনের Android ভার্সনে Google Credential Manager সাপোর্টেড নয়।")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "সাইন-ইন সম্পন্ন হয়নি, ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।")
        }
    }
}

fun performSignOut(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    context: Context? = null,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching {
                    val auth = context?.let { safeFirebaseAuth(it) }
                        ?: run {
                            if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isNotEmpty()) {
                                Firebase.auth
                            } else null
                        }
                    auth?.signOut()
                }.onFailure { e ->
                    Log.w("Auth", "Sign-out skipped: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}
