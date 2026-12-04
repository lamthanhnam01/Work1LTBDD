package com.example.uthtodo.data

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine

data class Account(val key: String, val name: String, val email: String?, val google: Boolean) {
    val isGuest get() = key == GuestOwner
}

internal fun firebaseAuthOrNull(): FirebaseAuth? =
    try {
        FirebaseAuth.getInstance()
    } catch (_: IllegalStateException) {
        null
    }

internal fun FirebaseUser.ownerKey() = "firebase_$uid"

class FirebaseSession(private val context: Context) {
    private val auth = firebaseAuthOrNull()
    private val webClientId = context.resources.getIdentifier(
        "default_web_client_id", "string", context.packageName
    ).takeIf { it != 0 }?.let(context::getString)

    val emailAvailable get() = auth != null
    val googleAvailable get() = auth != null && !webClientId.isNullOrBlank()
    val currentAccount: Flow<Account?> = auth?.let { firebase ->
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { state ->
                trySend(state.currentUser?.account())
            }
            firebase.addAuthStateListener(listener)
            awaitClose { firebase.removeAuthStateListener(listener) }
        }
    } ?: flowOf(null)

    suspend fun signInWithGoogle(activity: Activity): Boolean {
        val firebase = requireAuth()
        val clientId = checkNotNull(webClientId)
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val credential = try {
            CredentialManager.create(activity).getCredential(activity, request).credential
        } catch (_: NoCredentialException) {
            return false
        }
        check(credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        )
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        firebase.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).awaitResult()
        return true
    }

    suspend fun signIn(email: String, password: String, register: Boolean) {
        val firebase = requireAuth()
        if (register) firebase.createUserWithEmailAndPassword(email, password).awaitResult()
        else firebase.signInWithEmailAndPassword(email, password).awaitResult()
    }

    suspend fun resetPassword(email: String) {
        requireAuth().sendPasswordResetEmail(email).awaitResult()
    }

    suspend fun signOut() {
        auth?.signOut()
        if (googleAvailable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: ClearCredentialException) {
                // Firebase has already cleared the session.
            }
        }
    }

    private fun requireAuth() = checkNotNull(auth)

    private fun FirebaseUser.account() = Account(
        key = ownerKey(),
        name = displayName?.takeIf(String::isNotBlank) ?: email?.substringBefore('@') ?: "bạn",
        email = email,
        google = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    )
}

private suspend fun <T> Task<T>.awaitResult(): Unit = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!continuation.isActive) return@addOnCompleteListener
        when {
            task.isCanceled -> continuation.cancel()
            task.isSuccessful -> continuation.resumeWith(Result.success(Unit))
            else -> continuation.resumeWith(Result.failure(checkNotNull(task.exception)))
        }
    }
}
