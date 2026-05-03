package com.hiringintelligence.app.core.network

import com.hiringintelligence.app.core.datastore.UserPreferences
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OkHttp interceptor that attaches the JWT token from DataStore
 * to all outgoing requests as an Authorization Bearer header.
 * If no token is stored, the request proceeds without the header (for public endpoints).
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val userPreferences: UserPreferences
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Read token synchronously (OkHttp interceptors are synchronous)
        val token = runBlocking {
            userPreferences.getToken()
        }

        val request = if (!token.isNullOrEmpty()) {
            originalRequest.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }

        return chain.proceed(request)
    }
}
