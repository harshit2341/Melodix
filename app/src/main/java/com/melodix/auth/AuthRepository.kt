package com.melodix.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

/** Thin Firebase email/password adapter. Construct only when Firebase is configured. */
class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val currentUser: FirebaseUser? get() = auth.currentUser
    fun signIn(email:String,password:String,callback:(Result<FirebaseUser>)->Unit) {
        auth.signInWithEmailAndPassword(email.trim(),password)
            .addOnCompleteListener { task ->
                val user=task.result?.user
                if(task.isSuccessful && user!=null) callback(Result.success(user))
                else callback(Result.failure(task.exception ?: IllegalStateException("Sign-in failed")))
            }
    }
    fun signUp(email:String,password:String,callback:(Result<FirebaseUser>)->Unit) {
        if(password.length<8) { callback(Result.failure(IllegalArgumentException("Password must be at least 8 characters."))); return }
        auth.createUserWithEmailAndPassword(email.trim(),password)
            .addOnCompleteListener { task ->
                val user=task.result?.user
                if(task.isSuccessful && user!=null) {
                    user.sendEmailVerification().addOnCompleteListener { verification -> if (verification.isSuccessful) callback(Result.success(user)) else callback(Result.failure(verification.exception ?: IllegalStateException("Account created, but the verification email could not be sent. Try resending it."))) }
                } else callback(Result.failure(task.exception ?: IllegalStateException("Account creation failed")))
            }
    }
    fun sendPasswordReset(email:String,callback:(Result<Unit>)->Unit) {
        if(email.isBlank()) { callback(Result.failure(IllegalArgumentException("Enter your email address first."))); return }
        auth.sendPasswordResetEmail(email.trim()).addOnCompleteListener { task ->
            if(task.isSuccessful) callback(Result.success(Unit))
            else callback(Result.failure(task.exception ?: IllegalStateException("Password reset failed")))
        }
    }
    fun signOut() = auth.signOut()
}