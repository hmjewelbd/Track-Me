package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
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
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val pkg = context.packageName
    val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = info.signingInfo
        val cert = if (signingInfo?.hasMultipleSigners() == true) {
            signingInfo.apkContentsSigners?.firstOrNull()
        } else {
            signingInfo?.signingCertificateHistory?.firstOrNull()
        }
        cert?.toByteArray()
    } else {
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
    } ?: return@runCatching null

    MessageDigest.getInstance("SHA-1")
        .digest(sigBytes)
        .joinToString(":") { "%02X".format(it) }
}.onFailure { e ->
    Log.w("Auth", "Unable to read signing SHA-1", e)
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
    onAuthSuccess: (FirebaseUser?) -> Unit,
    onUnauthenticated: () -> Unit
): Job? {
    val auth = safeFirebaseAuth(context) ?: run {
        onUnauthenticated()
        return null
    }
    auth.currentUser?.let { existing ->
        onAuthSuccess(existing)
        return null
    }
    val manager = credentialManager ?: run {
        onUnauthenticated()
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return null
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return scope.launch {
        try {
            val cred = manager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                withContext(Dispatchers.Main) {
                    onAuthSuccess(result.user ?: auth.currentUser)
                }
            } else {
                withContext(Dispatchers.Main) { onUnauthenticated() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Auto sign-in skipped: ${e.message}")
            withContext(Dispatchers.Main) { onUnauthenticated() }
        }
    }
}

private fun formatFirebaseAuthError(e: FirebaseAuthException): String {
    val code = e.errorCode
    val hint = when (code) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Firebase Console-এ Google Sign-In প্রোভাইডার চালু (Enable) নেই।"
        "ERROR_INVALID_CREDENTIAL" ->
            "গুগল ক্রেডেনশিয়ালটি যাচাই করা যায়নি (সম্ভাব্য SHA-1 বা OAuth অমিল)।"
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "ইন্টারনেট সংযোগে সমস্যা হয়েছে। নেটওয়ার্ক যাচাই করে আবার চেষ্টা করুন।"
        "ERROR_USER_DISABLED" ->
            "এই গুগল অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে।"
        else ->
            e.localizedMessage ?: "ফায়ারবেস অথেনটিকেশন সম্পন্ন হয়নি।"
    }
    return "$hint ($code)"
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser?) -> Unit,
    onAuthError: (message: String, showSha1Hint: Boolean) -> Unit,
    onAuthCancelled: (message: String?, showSha1Hint: Boolean) -> Unit = { _, _ -> }
) {
    val auth = safeFirebaseAuth(context) ?: run {
        onAuthError(
            "ফায়ারবেস কনফিগারেশন পাওয়া যায়নি (app/google-services.json)। GitHub Secret-এ GOOGLE_SERVICES_JSON_BASE64 সেট করে পুনরায় বিল্ড করুন।",
            false
        )
        return
    }
    val manager = credentialManager ?: run {
        onAuthError("এই ডিভাইসে Google Play Services বা Credential Manager সাপোর্ট পাওয়া যায়নি।", false)
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("গুগল সাইন-ইন চালু করতে অ্যাক্টিভিটি পাওয়া যায়নি।", false)
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(
            "গুগল সাইন-ইন কনফিগারেশন পাওয়া যায়নি (default_web_client_id)। app/google-services.json যুক্ত করে পুনরায় বিল্ড করুন।",
            true
        )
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
                Log.w("Auth", "Primary Google sign-in failed (${e::class.simpleName}): ${e.message}", e)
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
                val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val signedInUser = result.user ?: auth.currentUser
                withContext(Dispatchers.Main) {
                    if (signedInUser != null) {
                        onAuthSuccess(signedInUser)
                    } else {
                        onAuthError("সাইন-ইন সম্পন্ন হলেও ব্যবহারকারীর তথ্য পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।", false)
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    onAuthError("অপ্রত্যাশিত ক্রেডেনশিয়াল টাইপ (${cred.type})। অনুগ্রহ করে আবার চেষ্টা করুন।", false)
                }
            }
        } catch (e: GetCredentialCancellationException) {
            val raw = e.message?.trim().orEmpty()
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: $raw", e)
            val looksLikeConfigOrPlayError = raw.contains("284") ||
                raw.contains("developer", ignoreCase = true) ||
                raw.contains("reauth", ignoreCase = true) ||
                raw.contains("match", ignoreCase = true) ||
                raw.contains("sha", ignoreCase = true) ||
                raw.contains("config", ignoreCase = true)
            val userMsg = when {
                looksLikeConfigOrPlayError ->
                    "গুগল সাইন-ইন সম্পন্ন হয়নি—সম্ভাব্য SHA-1 অমিল বা Play Services ত্রুটি।\nবিস্তারিত: $raw"
                raw.isNotEmpty() ->
                    "গুগল সাইন-ইন বাতিল হয়েছে ($raw)। যদি মেইল সিলেক্ট করার পরও এটি আসে, নিচের SHA-1 কপি করে Firebase-এ মিলিয়ে নিন।"
                else ->
                    "গুগল সাইন-ইন বাতিল হয়েছে। মেইল সিলেক্ট করার পরও একই পেজে থাকলে নিচের SHA-1 মিলিয়ে দেখুন।"
            }
            withContext(Dispatchers.Main) {
                onAuthCancelled(userMsg, true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "FirebaseAuthException (${e.errorCode}): ${e.message}", e)
            withContext(Dispatchers.Main) {
                onAuthError(formatFirebaseAuthError(e), e.errorCode == "ERROR_INVALID_CREDENTIAL")
            }
        } catch (e: NoCredentialException) {
            Log.e("Auth", "No Google account credential available", e)
            withContext(Dispatchers.Main) {
                onAuthError(
                    "এই ফোনে কোনো গুগল অ্যাকাউন্ট পাওয়া যায়নি বা SHA-1 মেলেনি। ফোনের Settings থেকে Google অ্যাকাউন্ট এবং নিচের SHA-1 যাচাই করুন।",
                    true
                )
            }
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e("Auth", "Credential provider config error", e)
            withContext(Dispatchers.Main) {
                onAuthError("Google Play Services আপডেট নেই বা SHA-1 কনফিগারেশন মেলেনি।", true)
            }
        } catch (e: GetCredentialUnsupportedException) {
            Log.e("Auth", "CredentialManager unsupported", e)
            withContext(Dispatchers.Main) {
                onAuthError("এই ফোনের Android ভার্সনে Google Credential Manager সাপোর্টেড নয়।", false)
            }
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed (${e::class.simpleName})", e)
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "সাইন-ইন সম্পন্ন হয়নি, ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।"
            withContext(Dispatchers.Main) {
                onAuthError("$detail (${e::class.simpleName})", true)
            }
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
