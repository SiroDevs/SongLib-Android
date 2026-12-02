package com.songlib.core.network.dtos

import androidx.annotation.Keep

@Keep
data class RequestCodeBody(val email: String)

@Keep
data class VerifyCodeBody(val email: String, val code: String)

@Keep
data class RefreshBody(val refreshToken: String)

@Keep
data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long = 0,
    val user: UserDto? = null,
)

@Keep
data class AuthErrorBody(val code: String? = null)
