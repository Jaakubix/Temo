package com.movieshelf.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.movieshelf.app.data.local.GUEST_ID
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Logowanie / rejestracja przez Firebase Authentication (e-mail + hasło).
 * Sesja jest cache'owana lokalnie — po zalogowaniu app działa offline
 * (Firebase trzyma currentUser bez ciągłego netu).
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    /** Do kogo należy półka: id zalogowanego konta albo gość */
    val ownerId: String
        get() = auth.currentUser?.uid ?: GUEST_ID

    /** Strumień użytkownika — null = wylogowany */
    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /** Logowanie. runCatching zamienia wyjątek na Result z błędem */
    suspend fun signIn(email: String, password: String): Result<FirebaseUser> =
        runCatching {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            result.user ?: error("Brak użytkownika po logowaniu.")
        }

    /** Założenie konta w Firebase */
    suspend fun register(email: String, password: String): Result<FirebaseUser> =
        runCatching {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            result.user ?: error("Brak użytkownika po rejestracji.")
        }

    /** Wylogowanie */
    fun signOut() {
        auth.signOut()
    }
}
