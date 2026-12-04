package com.example.mindjar.core.firebase

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

internal data class FirebaseAccount(val uid: String, val email: String?)

internal fun firebaseAuth(context: Context): FirebaseAuth? =
    FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
        ?.let { FirebaseAuth.getInstance(it) }

internal class FirebaseAccountState(private val client: FirebaseAuth?) {
    constructor(context: Context) : this(firebaseAuth(context))

    val available: Boolean get() = client != null
    var account by mutableStateOf(client?.currentUser?.let { FirebaseAccount(it.uid, it.email) })
        private set
    var busy by mutableStateOf(false)
        private set

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        account = auth.currentUser?.let { FirebaseAccount(it.uid, it.email) }
    }

    fun observe() { client?.addAuthStateListener(authListener) }
    fun stopObserving() { client?.removeAuthStateListener(authListener) }

    fun authenticate(email: String, password: String, create: Boolean, onError: (String) -> Unit) {
        if (busy) return
        val auth = client ?: return onError("Bản này chưa được kết nối với Firebase.")
        busy = true
        val task = if (create) auth.createUserWithEmailAndPassword(email, password)
            else auth.signInWithEmailAndPassword(email, password)
        finish(task, onError) {}
    }

    fun resetPassword(email: String, onError: (String) -> Unit, onSent: () -> Unit) {
        if (busy) return
        val auth = client ?: return onError("Bản này chưa được kết nối với Firebase.")
        busy = true
        finish(auth.sendPasswordResetEmail(email), onError, onSent)
    }

    fun signOut() { client?.signOut() }

    private fun finish(task: Task<*>, onError: (String) -> Unit, onSuccess: () -> Unit) {
        task.addOnCompleteListener { result ->
            busy = false
            if (result.isSuccessful) {
                onSuccess()
                return@addOnCompleteListener
            }
            val message = when (result.exception) {
                is FirebaseNetworkException -> "Không kết nối được. Bạn thử lại khi có mạng nhé."
                is FirebaseTooManyRequestsException -> "Bạn đã thử quá nhiều lần. Hãy thử lại sau."
                is FirebaseAuthWeakPasswordException -> "Mật khẩu chưa đáp ứng yêu cầu của Firebase."
                is FirebaseAuthUserCollisionException -> "Email này đã có tài khoản. Hãy đăng nhập."
                is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException ->
                    "Thông tin tài khoản chưa đúng. Hãy kiểm tra email và mật khẩu."
                else -> "Firebase chưa xử lý được yêu cầu. Bạn thử lại nhé."
            }
            onError(message)
        }
    }
}
