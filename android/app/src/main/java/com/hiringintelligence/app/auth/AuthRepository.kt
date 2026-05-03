package com.hiringintelligence.app.auth

import com.hiringintelligence.app.core.datastore.UserPreferences
import com.hiringintelligence.app.core.models.LoginRequest
import com.hiringintelligence.app.core.models.RegisterRequest
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val userPreferences: UserPreferences
) {
    suspend fun login(request: LoginRequest): String {
        return withContext(Dispatchers.IO) {
            val response = apiService.login(request)
            userPreferences.saveAuthData(
                token = response.accessToken,
                role = response.user.role,
                userId = response.user.id,
                name = response.user.name,
                email = response.user.email
            )
            response.user.role
        }
    }

    suspend fun register(request: RegisterRequest): String {
        return withContext(Dispatchers.IO) {
            val response = apiService.register(request)
            userPreferences.saveAuthData(
                token = response.accessToken,
                role = response.user.role,
                userId = response.user.id,
                name = response.user.name,
                email = response.user.email
            )
            response.user.role
        }
    }
}
