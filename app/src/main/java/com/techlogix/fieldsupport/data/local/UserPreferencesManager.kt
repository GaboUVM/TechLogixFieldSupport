package com.techlogix.fieldsupport.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class UserSession(
    val isLoggedIn: Boolean = false,
    val name: String = "Alejandro",
    val roleTitle: String = "Técnico de Soporte TI",
    val email: String = "tecnico@techlogix.com",
    val authProvider: String = "Local Offline"
)

class UserPreferencesManager(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _session = MutableStateFlow(readSession())
    val session: StateFlow<UserSession> = _session.asStateFlow()

    private fun readSession(): UserSession {
        return UserSession(
            isLoggedIn = prefs.getBoolean(KEY_LOGGED_IN, false),
            name = prefs.getString(KEY_USER_NAME, DEFAULT_USER_NAME) ?: DEFAULT_USER_NAME,
            roleTitle = prefs.getString(KEY_USER_ROLE, DEFAULT_USER_ROLE) ?: DEFAULT_USER_ROLE,
            email = prefs.getString(KEY_USER_EMAIL, DEFAULT_USER_EMAIL) ?: DEFAULT_USER_EMAIL,
            authProvider = prefs.getString(KEY_AUTH_PROVIDER, "Local Offline") ?: "Local Offline"
        )
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _isDarkMode.value = enabled
    }

    fun saveSession(
        name: String,
        email: String,
        token: String,
        authProvider: String
    ) {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_ROLE, DEFAULT_USER_ROLE)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_SESSION_TOKEN, token)
            .putString(KEY_AUTH_PROVIDER, authProvider)
            .apply()
        _session.value = readSession()
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .remove(KEY_SESSION_TOKEN)
            .remove(KEY_AUTH_PROVIDER)
            .apply()
        _session.value = readSession().copy(isLoggedIn = false)
    }

    fun calculateLocalStorageBytes(): Long {
        var totalBytes = 0L
        val dbFile = context.getDatabasePath(TechLogixDatabase.DATABASE_NAME)
        val dbParent = dbFile.parentFile
        if (dbParent != null && dbParent.exists()) {
            dbParent.listFiles()
                ?.filter { it.name.startsWith(TechLogixDatabase.DATABASE_NAME) }
                ?.forEach { totalBytes += it.length() }
        }
        val cacheDir: File? = context.cacheDir
        if (cacheDir != null && cacheDir.exists()) {
            totalBytes += directorySize(cacheDir)
        }
        return totalBytes
    }

    private fun directorySize(dir: File): Long {
        var size = 0L
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) directorySize(file) else file.length()
        }
        return size
    }

    companion object {
        private const val PREFS_NAME = "techlogix_field_support_prefs"
        private const val KEY_DARK_MODE = "dark_mode_enabled"
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_SESSION_TOKEN = "session_token"
        private const val KEY_AUTH_PROVIDER = "auth_provider"

        const val DEFAULT_USER_NAME = "Alejandro"
        const val DEFAULT_USER_ROLE = "Técnico de Soporte TI"
        const val DEFAULT_USER_EMAIL = "tecnico@techlogix.com"
    }
}
