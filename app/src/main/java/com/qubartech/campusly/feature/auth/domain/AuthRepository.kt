package com.qubartech.campusly.feature.auth.domain

import com.qubartech.campusly.core.model.SessionUser
import com.qubartech.campusly.core.model.UserRole

interface AuthRepository {
    suspend fun currentSession(): SessionUser?
    suspend fun login(email: String, password: String): Result<SessionUser>
    suspend fun register(email: String, password: String, role: UserRole): Result<SessionUser>
    fun logout()
}
