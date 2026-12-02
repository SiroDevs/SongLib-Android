package com.songlib.core.network.services

import androidx.annotation.Keep
import com.songlib.core.common.utils.ApiConstants
import com.songlib.core.network.dtos.RefreshBody
import com.songlib.core.network.dtos.RequestCodeBody
import com.songlib.core.network.dtos.TokenResponse
import com.songlib.core.network.dtos.VerifyCodeBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

// Sign-in endpoints that do not need a bearer token
@Keep
interface AuthService {
    @POST(ApiConstants.AUTH_REQUEST_CODE)
    suspend fun requestCode(@Body body: RequestCodeBody)

    @POST(ApiConstants.AUTH_VERIFY_CODE)
    suspend fun verifyCode(@Body body: VerifyCodeBody): TokenResponse

    @POST(ApiConstants.AUTH_REFRESH)
    fun refreshTokens(@Body body: RefreshBody): Call<TokenResponse>

    @POST(ApiConstants.AUTH_LOGOUT)
    suspend fun logout(@Body body: RefreshBody)
}
