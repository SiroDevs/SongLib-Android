package com.songlib.core.network.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationService
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KeycloakAuthStateStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun save(state: AuthState) {
        preferences.edit { putString(AUTH_STATE_KEY, encrypt(state.jsonSerializeString())) }
    }

    fun clear() {
        preferences.edit { remove(AUTH_STATE_KEY) }
    }

    fun hasSavedState(): Boolean {
        val value = preferences.getString(AUTH_STATE_KEY, null) ?: return false
        val isValid = runCatching { AuthState.jsonDeserialize(decrypt(value)) }.isSuccess
        if (!isValid) clear()
        return isValid
    }

    @Synchronized
    fun freshAccessToken(context: Context): String? {
        val encryptedState = preferences.getString(AUTH_STATE_KEY, null) ?: return null
        val serializedState = try {
            decrypt(encryptedState)
        } catch (_: Exception) {
            clear()
            return null
        }
        val state = runCatching { AuthState.jsonDeserialize(serializedState) }.getOrNull() ?: return null
        val authorizationService = AuthorizationService(context)
        val completed = CountDownLatch(1)
        var accessToken: String? = null

        return try {
            state.performActionWithFreshTokens(authorizationService) { token, _, error ->
                if (error == null && !token.isNullOrBlank()) {
                    runCatching { save(state) }
                    accessToken = token
                }
                completed.countDown()
            }
            if (completed.await(TOKEN_REFRESH_TIMEOUT_SECONDS, TimeUnit.SECONDS)) accessToken else null
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } finally {
            authorizationService.dispose()
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ciphertext = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$iv:$ciphertext"
    }

    private fun decrypt(value: String): String {
        val parts = value.split(':', limit = 2)
        require(parts.size == 2)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, Base64.decode(parts[0], Base64.NO_WRAP)),
        )
        val plaintext = cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP))
        return String(plaintext, StandardCharsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "keycloak_auth"
        const val AUTH_STATE_KEY = "auth_state"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "songlib_keycloak_auth"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128
        const val TOKEN_REFRESH_TIMEOUT_SECONDS = 20L
    }
}
