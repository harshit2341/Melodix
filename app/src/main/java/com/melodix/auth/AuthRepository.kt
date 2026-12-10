package com.melodix.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

/** Thin Firebase email/password adapter. Construct only when Firebase is configured. */
class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val currentUser: FirebaseUser? get() = auth.currentUser

    fun signIn(email: String, password: String, callback: (Result<FirebaseUser>) -> Unit) {
        AuthInputPolicy.emailError(email)?.let {
            callback(Result.failure(IllegalArgumentException(it)))
            return
        }
        if (password.isEmpty()) {
            callback(Result.failure(IllegalArgumentException("Enter your password.")))
            return
        }
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                val user = task.result?.user
                if (!task.isSuccessful || user == null) {
                    callback(Result.failure(task.exception ?: IllegalStateException("Sign-in failed")))
                } else if (!user.isEmailVerified) {
                    auth.signOut()
                    callback(Result.failure(IllegalStateException("Please verify your email before signing in. Check your inbox for the verification link.")))
                } else {
                    callback(Result.success(user))
                }
            }
    }

    fun signUp(email: String, password: String, callback: (Result<FirebaseUser>) -> Unit) {
        AuthInputPolicy.emailError(email)?.let {
            callback(Result.failure(IllegalArgumentException(it)))
            return
        }
        AuthInputPolicy.passwordError(password)?.let {
            callback(Result.failure(IllegalArgumentException(it)))
            return
        }
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                val user = task.result?.user
                if (task.isSuccessful && user != null) {
                    user.sendEmailVerification().addOnCompleteListener { verification ->
                        if (verification.isSuccessful) {
                            auth.signOut()
                            callback(Result.success(user))
                        } else {
                            auth.signOut()
                            callback(Result.failure(
                                verification.exception ?: IllegalStateException(
                                    "Account created, but the verification email could not be sent. Try again later."
                                )
                            ))
                        }
                    }
                } else {
                    callback(Result.failure(task.exception ?: IllegalStateException("Account creation failed")))
                }
            }
    }

    fun resendVerificationEmail(
        email: String,
        password: String,
        callback: (Result<Unit>) -> Unit
    ) {
        AuthInputPolicy.emailError(email)?.let {
            callback(Result.failure(IllegalArgumentException(it)))
            return
        }
        if (password.isEmpty()) {
            callback(Result.failure(IllegalArgumentException("Enter your password to resend verification.")))
            return
        }
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { signIn ->
                val user = signIn.result?.user
                if (!signIn.isSuccessful || user == null) {
                    callback(Result.failure(signIn.exception ?: IllegalStateException("Could not verify account credentials")))
                } else if (user.isEmailVerified) {
                    auth.signOut()
                    callback(Result.failure(IllegalStateException("This email is already verified. Sign in normally.")))
                } else {
                    user.sendEmailVerification().addOnCompleteListener { send ->
                        auth.signOut()
                        if (send.isSuccessful) callback(Result.success(Unit))
                        else callback(Result.failure(send.exception ?: IllegalStateException("Could not resend verification email")))
                    }
                }
            }
    }

    fun sendPasswordReset(email: String, callback: (Result<Unit>) -> Unit) {
        AuthInputPolicy.emailError(email)?.let {
            callback(Result.failure(IllegalArgumentException(it)))
            return
        }
        auth.sendPasswordResetEmail(email.trim()).addOnCompleteListener { task ->
            if (task.isSuccessful) callback(Result.success(Unit))
            else callback(Result.failure(task.exception ?: IllegalStateException("Password reset failed")))
        }
    }

    fun signOut() = auth.signOut()
}
