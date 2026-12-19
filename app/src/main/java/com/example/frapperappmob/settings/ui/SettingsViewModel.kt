package com.example.frapperappmob.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.frapperappmob.App
import com.example.frapperappmob.SettingsRoute
import com.example.frapperappmob.core.network.ApiConfig
import com.example.frapperappmob.core.network.ApiError
import com.example.frapperappmob.core.network.ApiResult
import com.example.frapperappmob.core.network.normalizeBaseUrl
import com.example.frapperappmob.core.settings.SettingsRepository
import com.example.frapperappmob.phrases.data.PhraseRepository
import com.example.frapperappmob.phrases.data.StatsDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ConnectionStatus {
    data object Idle : ConnectionStatus
    data object Testing : ConnectionStatus
    /** The server accepted the login; [stats] is what the old Stats menu showed. */
    data class Connected(val stats: StatsDto) : ConnectionStatus
    data object WrongCredentials : ConnectionStatus
    data object Unreachable : ConnectionStatus
    data class ServerError(val code: Int) : ConnectionStatus
}

sealed interface SettingsEvent {
    /** Details verified and saved: first run goes to the main screen, otherwise back. */
    data object Saved : SettingsEvent
    data object SignedOut : SettingsEvent
}

data class SettingsUiState(
    /** Opened because nothing is saved yet (no back, no sign out). */
    val firstRun: Boolean,
    val loaded: Boolean = false,
    val baseUrl: String = "",
    val username: String = "",
    val password: String = "",
    val urlError: Boolean = false,
    val status: ConnectionStatus = ConnectionStatus.Idle,
    val debug: Boolean = false,
    /** Fields differ from the saved details (always false on first run). */
    val dirty: Boolean = false,
    val event: SettingsEvent? = null,
) {
    val busy get() = status == ConnectionStatus.Testing
    private val filled get() = baseUrl.isNotBlank() && username.isNotEmpty() && password.isNotEmpty()
    val canTest get() = filled && !busy
    val canSave get() = canTest && (firstRun || dirty)
}

class SettingsViewModel(
    firstRun: Boolean,
    private val settingsRepository: SettingsRepository,
    private val phraseRepository: PhraseRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsUiState(firstRun = firstRun),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    /** Details the app currently uses; null on first run. */
    private var saved: ApiConfig? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.filterNotNull().first()
            saved = settings.connection.takeUnless { _state.value.firstRun }
            _state.update { st ->
                val c = saved
                st.copy(
                    loaded = true,
                    baseUrl = c?.baseUrl ?: "",
                    username = c?.username ?: "",
                    password = c?.password ?: "",
                    status = if (c != null && settingsRepository.authRejected.value) {
                        ConnectionStatus.WrongCredentials
                    } else {
                        ConnectionStatus.Idle
                    },
                )
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.filterNotNull().collect { s ->
                _state.update { it.copy(debug = s.debug) }
            }
        }
    }

    fun onBaseUrlChange(value: String) = edit { it.copy(baseUrl = value, urlError = false) }
    fun onUsernameChange(value: String) = edit { it.copy(username = value) }
    fun onPasswordChange(value: String) = edit { it.copy(password = value) }

    private fun edit(change: (SettingsUiState) -> SettingsUiState) = _state.update { st ->
        val next = change(st)
        val c = saved
        val dirty = !next.firstRun &&
            (c == null || next.baseUrl != c.baseUrl || next.username != c.username || next.password != c.password)
        next.copy(dirty = dirty, status = if (next.busy) next.status else ConnectionStatus.Idle)
    }

    fun onDebugChange(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDebug(enabled) }
    }

    fun onTest() {
        if (!_state.value.canTest) return
        viewModelScope.launch { test() }
    }

    /** Tests the details and saves them only if the server accepts them. */
    fun onSave() {
        if (!_state.value.canSave) return
        viewModelScope.launch {
            val config = test() ?: return@launch
            settingsRepository.saveConnection(config)
            saved = config
            _state.update { st ->
                st.copy(
                    baseUrl = config.baseUrl,
                    dirty = false,
                    event = SettingsEvent.Saved,
                )
            }
        }
    }

    fun onSignOut() {
        viewModelScope.launch {
            settingsRepository.clearConnection()
            _state.update { it.copy(event = SettingsEvent.SignedOut) }
        }
    }

    fun onEventHandled() = _state.update { it.copy(event = null) }

    /** Returns the accepted config, or null after showing why it failed. */
    private suspend fun test(): ApiConfig? {
        val st = _state.value
        val baseUrl = normalizeBaseUrl(st.baseUrl)
        if (baseUrl == null) {
            _state.update { it.copy(urlError = true, status = ConnectionStatus.Unreachable) }
            return null
        }
        val config = ApiConfig(baseUrl, st.username, st.password)
        _state.update { it.copy(urlError = false, status = ConnectionStatus.Testing) }
        val status = when (val result = phraseRepository.stats(config)) {
            is ApiResult.Success -> ConnectionStatus.Connected(result.value)
            is ApiResult.Failure -> when (val e = result.error) {
                ApiError.Unauthorized -> ConnectionStatus.WrongCredentials
                ApiError.Network -> ConnectionStatus.Unreachable
                ApiError.NotFound -> ConnectionStatus.ServerError(404)
                is ApiError.Http -> ConnectionStatus.ServerError(e.code)
                is ApiError.Validation -> ConnectionStatus.ServerError(e.code)
            }
        }
        _state.update { it.copy(status = status, urlError = status == ConnectionStatus.Unreachable) }
        if (status is ConnectionStatus.Connected && config == saved) settingsRepository.setAuthRejected(false)
        return config.takeIf { status is ConnectionStatus.Connected }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as App).container
                SettingsViewModel(
                    createSavedStateHandle().toRoute<SettingsRoute>().firstRun,
                    container.settingsRepository,
                    container.phraseRepository,
                )
            }
        }
    }
}
