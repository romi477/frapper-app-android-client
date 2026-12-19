package com.example.frapperappmob.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.frapperappmob.core.network.ApiConfig
import com.example.frapperappmob.phrases.domain.Lang
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

data class Settings(
    /** Null when no complete connection details are saved. */
    val connection: ApiConfig?,
    val lang: Lang,
    val debug: Boolean,
)

class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val cipher: PasswordCipher,
    scope: CoroutineScope,
) {
    /** Null until the first read finishes. */
    val settings: StateFlow<Settings?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val _authRejected = MutableStateFlow(false)

    /**
     * True after the server answered 401 to a saved-details request. Queries stay blocked until
     * the details are verified again in Settings. Kept in memory only.
     */
    val authRejected: StateFlow<Boolean> = _authRejected.asStateFlow()

    fun setAuthRejected(rejected: Boolean) {
        _authRejected.value = rejected
    }

    suspend fun saveConnection(config: ApiConfig) {
        val encrypted = withContext(Dispatchers.Default) { cipher.encrypt(config.password) }
        dataStore.edit {
            it[BASE_URL] = config.baseUrl
            it[USERNAME] = config.username
            it[PASSWORD] = encrypted
        }
        _authRejected.value = false
    }

    suspend fun clearConnection() {
        dataStore.edit {
            it.remove(BASE_URL)
            it.remove(USERNAME)
            it.remove(PASSWORD)
        }
        _authRejected.value = false
    }

    suspend fun setLang(lang: Lang) {
        dataStore.edit { it[LANG] = lang.code }
    }

    suspend fun setDebug(enabled: Boolean) {
        dataStore.edit { it[DEBUG] = enabled }
    }

    private fun Preferences.toSettings(): Settings {
        val baseUrl = this[BASE_URL]
        val username = this[USERNAME]
        val password = this[PASSWORD]?.let(cipher::decrypt)
        val connection = if (baseUrl != null && username != null && password != null) {
            ApiConfig(baseUrl, username, password)
        } else {
            null
        }
        return Settings(connection, Lang.fromCode(this[LANG]), this[DEBUG] ?: false)
    }

    private companion object {
        val BASE_URL = stringPreferencesKey("base_url")
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD = stringPreferencesKey("password_encrypted")
        val LANG = stringPreferencesKey("lang")
        val DEBUG = booleanPreferencesKey("debug")
    }
}
