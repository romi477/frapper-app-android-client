package com.example.frapperappmob.phrases.data

import com.example.frapperappmob.core.network.ApiConfig
import com.example.frapperappmob.core.network.ApiError
import com.example.frapperappmob.core.network.ApiResult
import com.example.frapperappmob.core.network.apiCall
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.time.LocalDate

/** A phrase saved or deleted on the server; open canvases update their cards. */
sealed interface PhraseChange {
    data class Created(val phrase: Phrase) : PhraseChange
    data class Updated(val phrase: Phrase) : PhraseChange
    data class Deleted(val lang: Lang, val id: Int) : PhraseChange
}

/** What the editor sends; masks must already match the word counts. */
data class PhraseDraft(val target: String, val translate: String, val targetMask: String, val translateMask: String)

class PhraseRepository(private val api: PhraseApi) {
    private val _changes = MutableSharedFlow<PhraseChange>(extraBufferCapacity = 16)
    val changes: SharedFlow<PhraseChange> = _changes

    /** Creates a phrase when [id] is null, otherwise updates it. Returns the server's copy. */
    suspend fun save(lang: Lang, id: Int?, draft: PhraseDraft): ApiResult<Phrase> {
        val body = PhraseUpdateDto(draft.target, draft.translate, draft.targetMask, draft.translateMask)
        val result = apiCall {
            (if (id == null) api.create(lang.code, body) else api.update(id, lang.code, body)).toPhrase(lang)
        }
        if (result is ApiResult.Success) {
            _changes.emit(if (id == null) PhraseChange.Created(result.value) else PhraseChange.Updated(result.value))
        }
        return result
    }

    /** A phrase that is already gone (404) counts as deleted, as on the web. */
    suspend fun delete(lang: Lang, id: Int): ApiResult<Unit> {
        val result = when (val r = apiCall { api.delete(id, lang.code) }) {
            is ApiResult.Failure if r.error == ApiError.NotFound -> ApiResult.Success(Unit)
            else -> r
        }
        if (result is ApiResult.Success) _changes.emit(PhraseChange.Deleted(lang, id))
        return result
    }

    /** Stats with the saved connection details, or with [config] when given. */
    suspend fun stats(config: ApiConfig? = null): ApiResult<StatsDto> = apiCall { api.stats(config) }

    suspend fun dateCount(lang: Lang, date: LocalDate): ApiResult<Int> =
        apiCall { api.dateCount(lang.code, date.toString()).count }

    suspend fun fetch(lang: Lang, query: PhraseQuery): ApiResult<List<Phrase>> = apiCall {
        val l = lang.code
        when (query) {
            is PhraseQuery.Tag -> api.targetTag(l, query.tag)
            is PhraseQuery.Tail -> api.fetchTail(l, query.tail, query.count)
            is PhraseQuery.Count -> api.fetchCount(l, query.count)
            is PhraseQuery.Slice -> api.fetchSlice(l, query.sinceId, query.count)
            is PhraseQuery.Date -> api.fetchDate(l, query.date.toString())
            is PhraseQuery.Id -> api.byId(query.id, l)
        }.map { it.toPhrase(lang) }
    }
}

private val isoDate = Regex("^\\d{4}-\\d{2}-\\d{2}")

internal fun PhraseDto.toPhrase(lang: Lang) = Phrase(
    id = id,
    lang = lang,
    target = target,
    translate = translate,
    targetTag = targetTag.orEmpty().trim(),
    targetMask = targetMask.orEmpty(),
    translateMask = translateMask.orEmpty(),
    messageDate = messageDate?.trim()?.let { isoDate.find(it)?.value ?: it.ifEmpty { null } },
)
