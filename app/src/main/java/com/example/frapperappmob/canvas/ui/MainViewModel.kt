package com.example.frapperappmob.canvas.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.frapperappmob.App
import com.example.frapperappmob.canvas.domain.Badge
import com.example.frapperappmob.canvas.domain.BatchStatus
import com.example.frapperappmob.canvas.domain.Canvas
import com.example.frapperappmob.canvas.domain.CanvasReducer
import com.example.frapperappmob.core.network.ApiError
import com.example.frapperappmob.core.network.ApiResult
import com.example.frapperappmob.core.settings.SettingsRepository
import com.example.frapperappmob.phrases.data.PhraseChange
import com.example.frapperappmob.phrases.data.PhraseRepository
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.ParsedQuery
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import com.example.frapperappmob.phrases.domain.QueryMode
import com.example.frapperappmob.phrases.domain.QueryParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MainUiState(
    val lang: Lang = Lang.PL,
    val debug: Boolean = false,
    val mode: QueryMode = QueryMode.COUNT,
    val query: String = "",
    val canvases: List<Canvas> = freshCanvases(),
    val active: Int = 0,
    val running: Boolean = false,
    /** The server rejected the saved login: show the banner and block queries. */
    val authRejected: Boolean = false,
    /** Phrases on the chosen day in Date mode, null until the server answers. */
    val dateCount: Int? = null,
    /** The delete confirmation, while it is open. */
    val deleting: DeleteState? = null,
) {
    val canvas: Canvas get() = canvases[active]
    val badges: List<Badge> get() = CanvasReducer.badges(canvas)
    val modes: List<QueryMode> get() = QueryMode.entries.filter { debug || it != QueryMode.ID }
    val canQuery: Boolean get() = !running && !authRejected
    val canRun: Boolean get() = canQuery && !(mode == QueryMode.SLICE && query.isBlank())
    val date: LocalDate? get() = if (mode == QueryMode.DATE) QueryParser.parseDate(query) else null
    val canGoNextDay: Boolean get() = date?.isBefore(LocalDate.now()) == true
}

/** [error] is the last failed attempt, shown in the dialog. */
data class DeleteState(val phrase: Phrase, val busy: Boolean = false, val error: ApiError? = null)

const val CANVAS_COUNT = 4

private fun freshCanvases() = List(CANVAS_COUNT) { Canvas() }

/** Screen-local part of the state; settings come from [SettingsRepository]. */
private data class LocalState(
    val mode: QueryMode = QueryMode.COUNT,
    val query: String = "",
    val canvases: List<Canvas> = freshCanvases(),
    val active: Int = 0,
    val running: Boolean = false,
    val dateCount: Int? = null,
    val deleting: DeleteState? = null,
) {
    fun updateCanvas(index: Int, change: (Canvas) -> Canvas) =
        copy(canvases = canvases.mapIndexed { i, c -> if (i == index) change(c) else c })

    fun updateActive(change: (Canvas) -> Canvas) = updateCanvas(active, change)

    fun updateAll(change: (Canvas) -> Canvas) = copy(canvases = canvases.map(change))
}

class MainViewModel(
    private val settingsRepository: SettingsRepository,
    private val phraseRepository: PhraseRepository,
) : ViewModel() {

    private val local = MutableStateFlow(LocalState())

    val state: StateFlow<MainUiState> = combine(
        local,
        settingsRepository.settings.filterNotNull(),
        settingsRepository.authRejected,
    ) { l, s, rejected ->
        MainUiState(
            lang = s.lang,
            debug = s.debug,
            // ID mode disappears when debug mode is switched off.
            mode = if (l.mode == QueryMode.ID && !s.debug) QueryMode.COUNT else l.mode,
            query = l.query,
            canvases = l.canvases,
            active = l.active,
            running = l.running,
            authRejected = rejected,
            dateCount = l.dateCount,
            deleting = l.deleting,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState())

    private fun initialState() = MainUiState(
        lang = settingsRepository.settings.value?.lang ?: Lang.PL,
        debug = settingsRepository.settings.value?.debug ?: false,
        authRejected = settingsRepository.authRejected.value,
    )

    fun onLangChange(lang: Lang) {
        viewModelScope.launch { settingsRepository.setLang(lang) }
    }

    init {
        // Saved in the editor or deleted here: every canvas shows the server's version.
        viewModelScope.launch {
            phraseRepository.changes.collect { change ->
                local.update {
                    when (change) {
                        is PhraseChange.Created -> it.updateActive { c -> CanvasReducer.prependCreated(c, change.phrase) }
                        is PhraseChange.Updated -> it.updateAll { c -> CanvasReducer.replacePhrase(c, change.phrase) }
                        is PhraseChange.Deleted -> it.updateAll { c -> CanvasReducer.removePhrase(c, change.lang, change.id) }
                    }
                }
            }
        }
        // Like the web prefetch: the Run button shows how many phrases the chosen day has.
        viewModelScope.launch {
            state.map { st -> st.date?.let { it to st.lang }.takeUnless { st.authRejected } }
                .distinctUntilChanged()
                .collectLatest { key ->
                    local.update { it.copy(dateCount = null) }
                    val (date, lang) = key ?: return@collectLatest
                    delay(250)
                    val result = phraseRepository.dateCount(lang, date)
                    if (result is ApiResult.Success) local.update { it.copy(dateCount = result.value) }
                }
        }
    }

    /** Date mode starts on today, as on the web; leaving it clears the date. */
    fun onModeChange(mode: QueryMode) = local.update {
        when {
            mode == it.mode -> it
            mode == QueryMode.DATE -> it.copy(mode = mode, query = LocalDate.now().toString())
            it.mode == QueryMode.DATE -> it.copy(mode = mode, query = "")
            else -> it.copy(mode = mode)
        }
    }

    fun onDatePick(date: LocalDate) {
        if (!date.isAfter(LocalDate.now())) local.update { it.copy(query = date.toString()) }
    }

    fun onShiftDate(days: Long) {
        state.value.date?.let { onDatePick(it.plusDays(days)) }
    }

    /** Date mode for the card's day and language; the user runs it (web `searchByDate`). */
    fun onDateClick(phrase: Phrase) {
        val date = phrase.messageDate ?: return
        if (phrase.lang != state.value.lang) onLangChange(phrase.lang)
        local.update { it.copy(mode = QueryMode.DATE, query = date) }
    }

    fun onQueryChange(query: String) = local.update { it.copy(query = query) }

    fun onRun() {
        val st = state.value
        if (!st.canRun) return
        when (val parsed = QueryParser.parse(st.mode, st.query)) {
            is ParsedQuery.Valid -> start(st.lang, st.mode, parsed.desc, parsed.query)
            is ParsedQuery.Invalid -> local.update {
                it.updateActive { c -> CanvasReducer.prepend(c, st.lang, st.mode, parsed.desc, null) }
            }
        }
    }

    /** Runs the batch's query again as a new batch on top; the failed batch goes away. */
    fun onRetry(batchId: Long) {
        if (!state.value.canQuery) return
        val batch = state.value.canvas.batches.firstOrNull { it.id == batchId } ?: return
        val query = batch.query ?: return
        local.update { it.updateActive { c -> CanvasReducer.remove(c, batchId) } }
        start(batch.lang, batch.mode, batch.desc, query)
    }

    /**
     * Tap on a card's highlighted words: Tag mode with the card's construction tag in the query field,
     * in the card's language, like the web tag button. The user runs it.
     */
    fun onTagClick(phrase: Phrase) {
        val tag = CanvasReducer.badgeKey(phrase.targetTag)
        if (tag.isEmpty() || tag == "-") return
        if (phrase.lang != state.value.lang) onLangChange(phrase.lang)
        local.update { it.copy(mode = QueryMode.TAG, query = tag) }
    }

    fun onBadgeClick(badge: Badge) = searchTag(badge.text, badge.lang)

    private fun searchTag(tag: String, lang: Lang) {
        if (tag.isBlank()) return
        if (lang != state.value.lang) onLangChange(lang)
        local.update { it.copy(mode = QueryMode.TAG, query = tag) }
        if (!state.value.canQuery) return
        val parsed = QueryParser.parse(QueryMode.TAG, tag) as ParsedQuery.Valid
        start(lang, QueryMode.TAG, parsed.desc, parsed.query)
    }

    fun onDeleteRequest(phrase: Phrase) = local.update { it.copy(deleting = DeleteState(phrase)) }

    fun onDeleteDismiss() = local.update { if (it.deleting?.busy == true) it else it.copy(deleting = null) }

    fun onDeleteConfirm() {
        val del = local.value.deleting ?: return
        if (del.busy) return
        local.update { it.copy(deleting = del.copy(busy = true, error = null)) }
        viewModelScope.launch {
            val result = phraseRepository.delete(del.phrase.lang, del.phrase.id)
            val error = (result as? ApiResult.Failure)?.error
            // On 401 the banner explains it; the dialog closes like on success.
            if (error == ApiError.Unauthorized) settingsRepository.setAuthRejected(true)
            local.update {
                it.copy(deleting = if (error == null || error == ApiError.Unauthorized) null else del.copy(error = error))
            }
        }
    }

    fun onToggleCollapse(seq: Int) = local.update { it.updateActive { c -> CanvasReducer.toggleCollapse(c, seq) } }

    /** Pager settled on [index]. Mode and query stay, so a query can be carried to another canvas (person's call, unlike the web). */
    fun onCanvasChange(index: Int) = local.update {
        if (index == it.active || index !in 0 until CANVAS_COUNT) it else it.copy(active = index)
    }

    fun onClearCanvas() = local.update { it.updateActive(CanvasReducer::clear) }

    fun onCollapseAll() = local.update { it.updateActive { c -> CanvasReducer.setAllCollapsed(c, true) } }

    fun onExpandAll() = local.update { it.updateActive { c -> CanvasReducer.setAllCollapsed(c, false) } }

    fun onShuffle() = local.update { it.updateActive { c -> CanvasReducer.shuffle(c) } }

    fun onDedupe() = local.update { it.updateActive(CanvasReducer::dedupe) }

    /** Rebuilds all four canvases. A query still running has nowhere to land and is dropped. */
    fun onResetAll() {
        resets++
        local.update { LocalState(running = it.running) }
    }

    /** Bumped by [onResetAll]: a query started before it must not fill a fresh canvas. */
    private var resets = 0

    /** Results land on the canvas that was active when the query started. */
    private fun start(lang: Lang, mode: QueryMode, desc: String, query: PhraseQuery) {
        if (local.value.running) return
        var batchId = 0L
        var index = 0
        val startedAt = resets
        local.update {
            index = it.active
            batchId = it.canvases[index].nextBatchId
            it.updateCanvas(index) { c -> CanvasReducer.prepend(c, lang, mode, desc, query) }.copy(running = true)
        }
        viewModelScope.launch {
            val result = phraseRepository.fetch(lang, query)
            if (result is ApiResult.Failure && result.error == ApiError.Unauthorized) {
                settingsRepository.setAuthRejected(true)
            }
            local.update {
                val target = if (resets == startedAt) it.updateCanvas(index) { c -> apply(c, batchId, result) } else it
                target.copy(running = false)
            }
        }
    }

    private fun apply(canvas: Canvas, batchId: Long, result: ApiResult<List<Phrase>>): Canvas = when (result) {
        is ApiResult.Success -> CanvasReducer.complete(canvas, batchId, result.value)
        is ApiResult.Failure -> when (val e = result.error) {
            // The banner explains it; the cards stay as they were.
            ApiError.Unauthorized -> CanvasReducer.remove(canvas, batchId)
            ApiError.NotFound -> CanvasReducer.setStatus(canvas, batchId, BatchStatus.Error(404))
            is ApiError.Validation -> CanvasReducer.setStatus(canvas, batchId, BatchStatus.Error(e.code, e.message))
            is ApiError.Http -> CanvasReducer.setStatus(canvas, batchId, BatchStatus.Error(e.code))
            ApiError.Network -> CanvasReducer.setStatus(canvas, batchId, BatchStatus.NetworkError)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as App).container
                MainViewModel(container.settingsRepository, container.phraseRepository)
            }
        }
    }
}
