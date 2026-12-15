package io.github.shaoxianshi.health.core.data.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class CachedToken(
    val token: String,
    val expiresAtMillis: Long,
)

/**
 * Garmin Personal API Key 与 24 小时访问令牌的本机存储。
 *
 * 两项都用 Android Keystore 里的 AES-GCM 密钥加密后再写入 SharedPreferences；
 * 密钥材料不可导出，应用卸载时一并清除。应用不备份这些数据（allowBackup=false）。
 */
class CredentialStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    fun hasApiKey(): Boolean = prefs.contains(KEY_API_KEY)

    fun readApiKey(): String? {
        val stored = prefs.getString(KEY_API_KEY, null) ?: return null
        return runCatching { decrypt(stored) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun saveApiKey(apiKey: String) {
        prefs.edit()
            .putString(KEY_API_KEY, encrypt(apiKey.trim()))
            .remove(KEY_TOKEN)
            .apply()
    }

    fun readToken(apiKey: String): CachedToken? {
        val stored = prefs.getString(KEY_TOKEN, null) ?: return null
        val plain = runCatching { decrypt(stored) }.getOrNull() ?: return null
        val parts = plain.split('\n', limit = 3)
        if (parts.size != 3) return null
        if (parts[0] != fingerprint(apiKey)) return null
        val expiresAt = parts[2].toLongOrNull() ?: return null
        return CachedToken(token = parts[1], expiresAtMillis = expiresAt)
    }

    fun saveToken(apiKey: String, token: CachedToken) {
        val payload = listOf(fingerprint(apiKey), token.token, token.expiresAtMillis.toString()).joinToString("\n")
        prefs.edit().putString(KEY_TOKEN, encrypt(payload)).apply()
    }

    fun clearToken() {
        prefs.edit().remove(KEY_TOKEN).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun encryptionKey(): SecretKey {
        val existing = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        iv.copyInto(combined, destinationOffset = 1)
        ciphertext.copyInto(combined, destinationOffset = 1 + iv.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.isNotEmpty())
        val ivSize = combined[0].toInt() and 0xFF
        require(ivSize in 12..16 && combined.size > 1 + ivSize)
        val iv = combined.copyOfRange(1, 1 + ivSize)
        val ciphertext = combined.copyOfRange(1 + ivSize, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, encryptionKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun fingerprint(apiKey: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(apiKey.trim().toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val PREFS_NAME = "health_secrets"
        const val KEY_API_KEY = "garmin_api_key"
        const val KEY_TOKEN = "garmin_token"
        const val KEY_ALIAS = "health_garmin_secrets_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/** 只显示 Key 的开头与末尾，用于设置页展示；完整 Key 永不进入 UI 或日志。 */
fun maskApiKey(apiKey: String): String {
    val clean = apiKey.trim()
    return if (clean.length <= 12) {
        "•".repeat(clean.length.coerceAtLeast(4))
    } else {
        clean.take(9) + "…" + clean.takeLast(4)
    }
}
