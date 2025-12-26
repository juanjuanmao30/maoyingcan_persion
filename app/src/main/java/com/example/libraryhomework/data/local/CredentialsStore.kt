package com.example.libraryhomework.data.local

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.libraryhomework.util.PasswordHasher

data class SavedCredentials(val studentId: Int, val passwordHash: String, val autoLogin: Boolean)

object CredentialsStore {
    private const val PREF_NAME = "secure_prefs"
    private const val KEY_ID = "student_id"
    private const val KEY_PASSWORD = "password_hash"
    private const val KEY_AUTO_LOGIN = "auto_login"

    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        context,
        PREF_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun save(context: Context, studentId: Int, password: String, autoLogin: Boolean) {
        val hashed = PasswordHasher.hash(password)
        prefs(context).edit()
            .putInt(KEY_ID, studentId)
            .putString(KEY_PASSWORD, hashed)
            .putBoolean(KEY_AUTO_LOGIN, autoLogin)
            .apply()
    }

    fun load(context: Context): SavedCredentials? {
        val p = prefs(context)
        if (!p.contains(KEY_ID) || !p.contains(KEY_PASSWORD)) return null
        val id = p.getInt(KEY_ID, -1)
        val pwd = p.getString(KEY_PASSWORD, null) ?: return null
        val auto = p.getBoolean(KEY_AUTO_LOGIN, false)
        if (id <= 0) return null
        return SavedCredentials(id, pwd, auto)
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun updateAutoLogin(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_LOGIN, enabled).apply()
    }
}
