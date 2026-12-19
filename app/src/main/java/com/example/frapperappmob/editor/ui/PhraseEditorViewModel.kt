package com.example.frapperappmob.editor.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.frapperappmob.App
import com.example.frapperappmob.EditorRoute
import com.example.frapperappmob.core.network.ApiError
import com.example.frapperappmob.core.network.ApiResult
import com.example.frapperappmob.core.settings.SettingsRepository
import com.example.frapperappmob.phrases.data.PhraseDraft
import com.example.frapperappmob.phrases.data.PhraseRepository
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.MaskUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why the last save failed. [Field] is a 422 the server tied to one text. */
sealed interface EditorError {
    data class Field(val translate: Boolean, val message: String) : EditorError
    data object Unauthorized : EditorError
    data object NotFound : EditorError
    data class Http(val code: Int) : EditorError
    data object Network : EditorError
}

data class PhraseEditorUiState(
    val lang: Lang,
    /** Null for a new phrase. */
    val id: Int?,
    val target: String,
    val translate: String,
    val targetMask: String,
    val translateMask: String,
    val original: PhraseDraft,
    val saving: Boolean = false,
    val error: EditorError? = null,
    val saved: Boolean = false,
) {
    val draft: PhraseDraft get() = PhraseDraft(target, translate, targetMask, translateMask)
    val dirty: Boolean get() = draft != original
    val tag: String get() = MaskUtils.tag(target, targetMask)
    val canSave: Boolean get() = !saving && dirty && target.isNotBlank() && translate.isNotBlank()
}

class PhraseEditorViewModel(
    savedStateHandle: SavedStateHandle,
    private val settingsRepository: SettingsRepository,
    private val phraseRepository: PhraseRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState(savedStateHandle.toRoute<EditorRoute>()))
    val state: StateFlow<PhraseEditorUiState> = _state.asStateFlow()

    fun onTargetChange(text: String) = _state.update {
        it.copy(target = text, targetMask = MaskUtils.syncMask(text, it.targetMask), error = null)
    }

    fun onTranslateChange(text: String) = _state.update {
        it.copy(translate = text, translateMask = MaskUtils.syncMask(text, it.translateMask), error = null)
    }

    fun onToggleTargetWord(index: Int) = _state.update { it.copy(targetMask = MaskUtils.toggle(it.targetMask, index), error = null) }

    fun onToggleTranslateWord(index: Int) =
        _state.update { it.copy(translateMask = MaskUtils.toggle(it.translateMask, index), error = null) }

    fun onSave() {
        val st = _state.value
        if (!st.canSave) return
        if (settingsRepository.authRejected.value) {
            _state.update { it.copy(error = EditorError.Unauthorized) }
            return
        }
        // Trimmed like the web; the masks follow the trimmed word lists, which are the same words.
        val draft = PhraseDraft(st.target.trim(), st.translate.trim(), st.targetMask, st.translateMask)
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val result = phraseRepository.save(st.lang, st.id, draft)
            if (result is ApiResult.Failure && result.error == ApiError.Unauthorized) {
                settingsRepository.setAuthRejected(true)
            }
            _state.update {
                when (result) {
                    is ApiResult.Success -> it.copy(saving = false, saved = true)
                    is ApiResult.Failure -> it.copy(saving = false, error = result.error.toEditorError())
                }
            }
        }
    }

    private fun ApiError.toEditorError(): EditorError = when (this) {
        ApiError.Unauthorized -> EditorError.Unauthorized
        ApiError.NotFound -> EditorError.NotFound
        // The server names the field it rejects (`target_mask ...` or `translate ...`).
        is ApiError.Validation -> EditorError.Field(translate = "translate" in message, message = message)
        is ApiError.Http -> EditorError.Http(code)
        ApiError.Network -> EditorError.Network
    }

    companion object {
        private fun initialState(route: EditorRoute): PhraseEditorUiState {
            val targetMask = MaskUtils.syncMask(route.target, route.targetMask)
            val translateMask = MaskUtils.syncMask(route.translate, route.translateMask)
            return PhraseEditorUiState(
                lang = Lang.fromCode(route.lang),
                id = route.id.takeIf { it > 0 },
                target = route.target,
                translate = route.translate,
                targetMask = targetMask,
                translateMask = translateMask,
                original = PhraseDraft(route.target, route.translate, targetMask, translateMask),
            )
        }

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as App).container
                PhraseEditorViewModel(createSavedStateHandle(), container.settingsRepository, container.phraseRepository)
            }
        }
    }
}
