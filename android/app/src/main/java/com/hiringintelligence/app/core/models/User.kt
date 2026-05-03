package com.hiringintelligence.app.core.models

import com.google.gson.annotations.SerializedName

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = ""
)

data class AuthResponse(
    @SerializedName("access_token") val accessToken: String = "",
    @SerializedName("token_type") val tokenType: String = "bearer",
    val user: User = User()
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String
)

data class LoginRequest(
    val email: String,
    val password: String
)
