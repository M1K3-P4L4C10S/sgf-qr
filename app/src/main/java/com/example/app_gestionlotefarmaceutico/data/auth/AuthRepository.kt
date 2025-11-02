package com.example.app_gestionlotefarmaceutico.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth
) {
    suspend fun signIn(email: String, password: String): Result<Unit> =
        runCatching { auth.signInWithEmailAndPassword(email, password).await() }
            .map { Unit }

    suspend fun signUp(email: String, password: String): Result<Unit> =
        runCatching { auth.createUserWithEmailAndPassword(email, password).await() }
            .map { Unit }

    fun signOut() {
        auth.signOut()
    }

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    val email: String?
        get() = auth.currentUser?.email
}
