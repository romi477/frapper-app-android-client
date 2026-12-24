package com.example.frapperappmob.canvas.domain

import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.MaskUtils
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import com.example.frapperappmob.phrases.domain.QueryMode
import kotlin.random.Random

/** [seq] is the card's running number on its canvas; it is also the card's key there. */
data class Card(val phrase: Phrase, val seq: Int, val collapsed: Boolean = false)

sealed interface BatchStatus {
    data object Loading : BatchStatus
    data class Results(val cards: List<Card>) : BatchStatus
    data object NotFound : BatchStatus
    data object Invalid : BatchStatus

    /** [message] is the server's `detail`, when it sent one. */
    data class Error(val code: Int, val message: String? = null) : BatchStatus
    data object NetworkError : BatchStatus
}

/**
 * Label: `LANG · Mode · desc` plus the status, `Shuffled · N` when [shuffled], `LANG · New · created`
 * when [created]. [query] is kept for Retry; null for invalid input, shuffled and created batches.
 */
data class Batch(
    val id: Long,
    val lang: Lang,
    val mode: QueryMode,
    val desc: String,
    val query: PhraseQuery?,
    val status: BatchStatus,
    val shuffled: Boolean = false,
    val created: Boolean = false,
)

/** A unique construction tag on a canvas: first spelling seen, its card's language, how many cards have it. */
data class Badge(val text: String, val lang: Lang, val count: Int)

/** Newest batch first. */
data class Canvas(
    val batches: List<Batch> = emptyList(),
    val cardSeq: Int = 0,
    val nextBatchId: Long = 1,
) {
    val cards: List<Card> get() = batches.flatMap { (it.status as? BatchStatus.Results)?.cards.orEmpty() }
    val cardCount: Int get() = cards.size
}

object CanvasReducer {
    /** A phrase made with the editor goes on top in a batch of its own, with the next number (web parity). */
    fun prependCreated(canvas: Canvas, phrase: Phrase): Canvas {
        val seq = canvas.cardSeq + 1
        val batch = Batch(
            id = canvas.nextBatchId,
            lang = phrase.lang,
            mode = QueryMode.TAG,
            desc = "created",
            query = null,
            status = BatchStatus.Results(listOf(Card(phrase, seq))),
            created = true,
        )
        return canvas.copy(batches = listOf(batch) + canvas.batches, cardSeq = seq, nextBatchId = canvas.nextBatchId + 1)
    }

    /** Every card of this phrase (same `lang` + `id`) shows the saved version; numbers and collapse stay. */
    fun replacePhrase(canvas: Canvas, phrase: Phrase): Canvas = mapCards(canvas) {
        if (it.phrase.lang == phrase.lang && it.phrase.id == phrase.id) it.copy(phrase = phrase) else it
    }

    /** Drops every card of a deleted phrase; batches left without cards go too. */
    fun removePhrase(canvas: Canvas, lang: Lang, id: Int): Canvas = canvas.copy(
        batches = canvas.batches.mapNotNull { batch ->
            val status = batch.status as? BatchStatus.Results ?: return@mapNotNull batch
            val kept = status.cards.filterNot { it.phrase.lang == lang && it.phrase.id == id }
            when {
                kept.size == status.cards.size -> batch
                kept.isEmpty() -> null
                else -> batch.copy(status = BatchStatus.Results(kept))
            }
        },
    )

    /** Prepends a batch; a null [query] means invalid input (no request is made). */
    fun prepend(canvas: Canvas, lang: Lang, mode: QueryMode, desc: String, query: PhraseQuery?): Canvas {
        val status = if (query == null) BatchStatus.Invalid else BatchStatus.Loading
        val batch = Batch(canvas.nextBatchId, lang, mode, desc, query, status)
        return canvas.copy(batches = listOf(batch) + canvas.batches, nextBatchId = canvas.nextBatchId + 1)
    }

    /** Fills a loading batch. Cards are numbered like the web: the first card gets the highest number. */
    fun complete(canvas: Canvas, batchId: Long, phrases: List<Phrase>): Canvas {
        if (phrases.isEmpty()) return setStatus(canvas, batchId, BatchStatus.NotFound)
        val n = phrases.size
        val cards = phrases.mapIndexed { i, p -> Card(p, canvas.cardSeq + n - i) }
        return setStatus(canvas, batchId, BatchStatus.Results(cards)).copy(cardSeq = canvas.cardSeq + n)
    }

    fun setStatus(canvas: Canvas, batchId: Long, status: BatchStatus): Canvas =
        canvas.copy(batches = canvas.batches.map { if (it.id == batchId) it.copy(status = status) else it })

    fun remove(canvas: Canvas, batchId: Long): Canvas =
        canvas.copy(batches = canvas.batches.filterNot { it.id == batchId })

    fun toggleCollapse(canvas: Canvas, seq: Int): Canvas = mapCards(canvas) {
        if (it.seq == seq) it.copy(collapsed = !it.collapsed) else it
    }

    fun setAllCollapsed(canvas: Canvas, collapsed: Boolean): Canvas = mapCards(canvas) { it.copy(collapsed = collapsed) }

    /** Empties the canvas and restarts card numbering, like the web Clear. */
    fun clear(canvas: Canvas): Canvas = Canvas(nextBatchId = canvas.nextBatchId)

    /** All cards in random order under one `Shuffled · N` batch; cards keep their numbers. Loading batches stay on top. */
    fun shuffle(canvas: Canvas, random: Random = Random.Default): Canvas {
        val cards = canvas.cards
        if (cards.size < 2) return canvas
        val batch = Batch(
            id = canvas.nextBatchId,
            lang = canvas.batches.first().lang,
            mode = canvas.batches.first().mode,
            desc = "",
            query = null,
            status = BatchStatus.Results(cards.shuffled(random)),
            shuffled = true,
        )
        // A query still loading keeps its batch, so its results have somewhere to land.
        val loading = canvas.batches.filter { it.status == BatchStatus.Loading }
        return canvas.copy(batches = loading + batch, nextBatchId = canvas.nextBatchId + 1)
    }

    /**
     * Keep unique, as the web client does: going top to bottom, a card goes when its phrase or its
     * construction tag was already seen. Batches left without cards go too; other batches stay.
     */
    fun dedupe(canvas: Canvas): Canvas {
        val seenIds = HashSet<Pair<Lang, Int>>()
        val seenTags = HashSet<String>()
        return canvas.copy(
            batches = canvas.batches.mapNotNull { batch ->
                val status = batch.status as? BatchStatus.Results ?: return@mapNotNull batch
                val kept = status.cards.filter { card ->
                    val id = card.phrase.lang to card.phrase.id
                    val tag = badgeKey(card.phrase.targetTag)
                    val duplicate = id in seenIds || (tag.isNotEmpty() && tag in seenTags)
                    if (!duplicate) {
                        seenIds += id
                        if (tag.isNotEmpty()) seenTags += tag
                    }
                    !duplicate
                }
                if (kept.isEmpty()) null else batch.copy(status = BatchStatus.Results(kept))
            },
        )
    }

    /** Unique tags, top to bottom. */
    fun badges(canvas: Canvas): List<Badge> {
        val byKey = LinkedHashMap<String, Badge>()
        canvas.cards.forEach { card ->
            val key = badgeKey(card.phrase.targetTag)
            if (key.isEmpty()) return@forEach
            val seen = byKey[key]
            byKey[key] = seen?.copy(count = seen.count + 1) ?: Badge(key, card.phrase.lang, 1)
        }
        return byKey.values.toList()
    }

    /** Web `cleanPhraseTag`: the clean tag; a tag of punctuation only (`-` means no tag) stays as it is. */
    fun badgeKey(tag: String): String = MaskUtils.cleanTag(tag).ifEmpty { tag.trim().lowercase() }

    private fun mapCards(canvas: Canvas, transform: (Card) -> Card): Canvas = canvas.copy(
        batches = canvas.batches.map { batch ->
            val status = batch.status
            if (status is BatchStatus.Results) batch.copy(status = BatchStatus.Results(status.cards.map(transform))) else batch
        },
    )
}
