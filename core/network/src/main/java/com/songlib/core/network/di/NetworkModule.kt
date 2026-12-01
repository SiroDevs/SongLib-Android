package com.songlib.core.network.di

import com.songlib.core.network.auth.AuthTokenStore
import com.songlib.core.network.auth.TokenAuthenticator
import com.songlib.core.network.services.AuthService
import com.songlib.core.network.services.PaystackService
import com.songlib.core.network.services.SongLibService
import com.songlib.core.common.utils.ApiConstants
import com.songlib.core.network.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named

private const val AUTH_READ_TIMEOUT_SECONDS = 30L

// Logs request lines in debug builds only
private fun loggingInterceptor() = HttpLoggingInterceptor().apply {
    level = if (BuildConfig.DEBUG) {
        HttpLoggingInterceptor.Level.BASIC
    } else {
        HttpLoggingInterceptor.Level.NONE
    }
}

@InstallIn(SingletonComponent::class)
@Module
@Suppress("unused")
object NetworkModule {
    @Provides
    @Reusable
    @Named("songlibApiClient")
    fun provideSonglibOkHttpClient(
        authTokenStore: AuthTokenStore,
        tokenAuthenticator: TokenAuthenticator,
    ): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val requestBuilder = chain.request().newBuilder()
            if (BuildConfig.SonglibApiKey.isNotBlank()) {
                requestBuilder.addHeader("x-api-key", BuildConfig.SonglibApiKey)
            }
            authTokenStore.accessToken()?.let { token ->
                requestBuilder.addHeader("Authorization", "Bearer $token")
            }
            chain.proceed(requestBuilder.build())
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .addInterceptor(loggingInterceptor())
            .build()
    }

    @Provides
    @Reusable
    @Named("songlibAuthClient")
    fun provideAuthOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .readTimeout(AUTH_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor())
        .build()

    @Provides
    @Reusable
    @Named("paystackApiClient")
    fun providePaystackOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Reusable
    fun provideSonglibApiService(
        @Named("songlibApi") retrofit: Retrofit
    ): SongLibService {
        return retrofit.create(SongLibService::class.java)
    }

    @Provides
    @Reusable
    fun provideAuthService(
        @Named("songlibAuthApi") retrofit: Retrofit
    ): AuthService {
        return retrofit.create(AuthService::class.java)
    }

    @Provides
    @Named("songlibApi")
    @Reusable
    fun provideSonglibApi(
        @Named("songlibApiClient") okHttpClient: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(ApiConstants.SONGLIB_BASE)
            .addConverterFactory(GsonConverterFactory.create())
            .client(okHttpClient)
            .build()
    }

    @Provides
    @Named("songlibAuthApi")
    @Reusable
    fun provideAuthApi(
        @Named("songlibAuthClient") okHttpClient: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(ApiConstants.SONGLIB_BASE)
            .addConverterFactory(GsonConverterFactory.create())
            .client(okHttpClient)
            .build()
    }

    @Provides
    @Reusable
    fun providePaystackApiService(
        @Named("paystackApi") retrofit: Retrofit
    ): PaystackService {
        return retrofit.create(PaystackService::class.java)
    }

    @Provides
    @Named("paystackApi")
    @Reusable
    fun providePaystackApi(
        @Named("paystackApiClient") okHttpClient: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(ApiConstants.PAYSTACK_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(okHttpClient)
            .build()
    }
}
