package com.qubartech.campusly.feature.auth.data

import com.qubartech.campusly.feature.auth.domain.AuthRepository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.qubartech.campusly.core.model.SessionUser
import com.qubartech.campusly.core.model.UserRole
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override suspend fun currentSession(): SessionUser? {
        val user = auth.currentUser ?: return null
        val role = fetchRole(user.uid) ?: UserRole.STUDENT
        return SessionUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            role = role
        )
    }

    override suspend fun login(email: String, password: String): Result<SessionUser> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: error("Login failed.")
        val role = fetchRole(user.uid) ?: UserRole.STUDENT
        SessionUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            role = role
        )
    }

    override suspend fun register(email: String, password: String, role: UserRole): Result<SessionUser> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: error("Registration failed.")
        firestore.collection("users")
            .document(user.uid)
            .set(
                mapOf(
                    "email" to email,
                    "role" to role.name
                )
            ).await()
        SessionUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            role = role
        )
    }

    override fun logout() {
        auth.signOut()
    }

    private suspend fun fetchRole(uid: String): UserRole? = runCatching {
        val snapshot = firestore.collection("users")
            .document(uid)
            .get()
            .await()
        val role = snapshot.getString("role") ?: return@runCatching null
        UserRole.valueOf(role)
    }.getOrNull()
}
