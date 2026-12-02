package com.songlib.core.network.auth

import com.google.gson.Gson
import com.songlib.core.network.dtos.AuthErrorBody
import retrofit2.HttpException
import java.io.IOException

enum class AuthFailureReason {
    INVALID_EMAIL,
    INVALID_CODE,
    TOO_MANY_ATTEMPTS,
    RATE_LIMITED,
    SEND_FAILED,
    NETWORK,
    UNKNOWN,
}

// Sign-in error that the UI maps to a localised message
class AuthFailure(val reason: AuthFailureReason) : Exception(reason.name)

// Converts any thrown error into an AuthFailure using the API's error code
fun Throwable.toAuthFailure(): AuthFailure {
    if (this is AuthFailure) return this
    if (this is IOException) return AuthFailure(AuthFailureReason.NETWORK)
    if (this !is HttpException) return AuthFailure(AuthFailureReason.UNKNOWN)

    val errorCode = runCatching {
        Gson().fromJson(response()?.errorBody()?.string(), AuthErrorBody::class.java)?.code
    }.getOrNull()
    val reason = when (errorCode) {
        "invalid_email" -> AuthFailureReason.INVALID_EMAIL
        "invalid_code" -> AuthFailureReason.INVALID_CODE
        "too_many_attempts" -> AuthFailureReason.TOO_MANY_ATTEMPTS
        "rate_limited" -> AuthFailureReason.RATE_LIMITED
        "send_failed" -> AuthFailureReason.SEND_FAILED
        else -> if (code() == HTTP_TOO_MANY_REQUESTS) AuthFailureReason.RATE_LIMITED else AuthFailureReason.UNKNOWN
    }
    return AuthFailure(reason)
}

private const val HTTP_TOO_MANY_REQUESTS = 429
