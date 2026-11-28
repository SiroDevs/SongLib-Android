package com.songlib.core.network.di

import android.content.Context
import com.songlib.core.network.auth.KeycloakAuthStateStore
import com.songlib.core.network.services.PaystackService
import com.songlib.core.network.services.SongLibService
import com.songlib.core.common.utils.ApiConstants
import com.songlib.core.network.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named

@InstallIn(SingletonComponent::class)
@Module
@Suppress("unused")
object NetworkModule {
    @Provides
    @Reusable
    @Named("songlibApiClient")
    fun provideSonglibOkHttpClient(
        @ApplicationContext context: Context,
        authStateStore: KeycloakAuthStateStore,
    ): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val requestBuilder = chain.request().newBuilder()
            if (BuildConfig.SonglibApiKey.isNotBlank()) {
                requestBuilder.addHeader("x-api-key", BuildConfig.SonglibApiKey)
            }
            authStateStore.freshAccessToken(context)?.let { token ->
                requestBuilder.addHeader("Authorization", "Bearer $token")
            }
            chain.proceed(requestBuilder.build())
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BASIC
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                }
            )
            .build()
    }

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
