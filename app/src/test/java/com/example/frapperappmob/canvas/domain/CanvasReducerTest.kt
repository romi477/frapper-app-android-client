package com.example.frapperappmob.canvas.domain

import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import com.example.frapperappmob.phrases.domain.QueryMode
import org.junit.Assert.assertEquals
import org.junit.Test

class CanvasReducerTest {
    private fun phrase(id: Int) = Phrase(id, Lang.PL, "t", "tr", "", "1", "1", null)
    private val query = PhraseQuery.Count(null)

    @Test
    fun newBatchesGoOnTopAndCardsAreNumberedAcrossBatches() {
        var c = CanvasReducer.prepend(Canvas(), Lang.PL, QueryMode.COUNT, "default", query)
        c = CanvasReducer.complete(c, 1, listOf(phrase(1), phrase(2)))
        c = CanvasReducer.prepend(c, Lang.EN, QueryMode.COUNT, "3", query)
        c = CanvasReducer.complete(c, 2, listOf(phrase(3), phrase(4), phrase(5)))

        assertEquals(listOf(2L, 1L), c.batches.map { it.id })
        val seqs = c.batches.map { b -> (b.status as BatchStatus.Results).cards.map { it.seq } }
        assertEquals(listOf(listOf(5, 4, 3), listOf(2, 1)), seqs)
        assertEquals(5, c.cardCount)
    }

    @Test
    fun invalidInputAndEmptyResults() {
        var c = CanvasReducer.prepend(Canvas(), Lang.PL, QueryMode.SLICE, "empty", null)
        assertEquals(BatchStatus.Invalid, c.batches.single().status)
        c = CanvasReducer.prepend(c, Lang.PL, QueryMode.TAG, "random", PhraseQuery.Tag(null))
        c = CanvasReducer.complete(c, 2, emptyList())
        assertEquals(BatchStatus.NotFound, c.batches.first().status)
        assertEquals(0, c.cardSeq)
    }

    @Test
    fun toggleCollapseAndRemove() {
        var c = CanvasReducer.prepend(Canvas(), Lang.PL, QueryMode.COUNT, "default", query)
        c = CanvasReducer.complete(c, 1, listOf(phrase(1), phrase(2)))
        c = CanvasReducer.toggleCollapse(c, 2)
        val cards = (c.batches.single().status as BatchStatus.Results).cards
        assertEquals(listOf(true, false), cards.map { it.collapsed })
        assertEquals(emptyList<Batch>(), CanvasReducer.remove(c, 1).batches)
    }

    private fun tagged(id: Int, tag: String, lang: Lang = Lang.PL) =
        Phrase(id, lang, "t", "tr", tag, "1", "1", null)

    private fun canvasOf(vararg batches: List<Phrase>): Canvas = batches.fold(Canvas()) { c, phrases ->
        val next = CanvasReducer.prepend(c, Lang.PL, QueryMode.COUNT, "x", query)
        CanvasReducer.complete(next, next.batches.first().id, phrases)
    }

    @Test
    fun dedupeDropsRepeatedIdsAndTagsAndEmptiedBatches() {
        // The second list is the newer batch, so it is on top and wins.
        val c = canvasOf(
            listOf(tagged(1, "Zależy mi na"), tagged(3, "zależy mi na.")),
            listOf(tagged(1, "Zależy mi na"), tagged(2, "inne"), tagged(1, "x", Lang.EN)),
        )
        val d = CanvasReducer.dedupe(c)
        assertEquals(listOf(listOf(1, 2, 1)), d.batches.map { b -> (b.status as BatchStatus.Results).cards.map { it.phrase.id } })
        assertEquals(listOf(Lang.PL, Lang.PL, Lang.EN), d.cards.map { it.phrase.lang })
    }

    @Test
    fun badgesCountDuplicatesAndShowCleanTags() {
        val c = canvasOf(listOf(tagged(1, "Zależy, mi na"), tagged(2, "„zależy mi na!”"), tagged(3, " "), tagged(4, "Warto"), tagged(5, "-")))
        assertEquals(
            listOf(Badge("zależy mi na", Lang.PL, 2), Badge("warto", Lang.PL, 1), Badge("-", Lang.PL, 1)),
            CanvasReducer.badges(c),
        )
    }

    @Test
    fun shuffleKeepsCardsUnderOneBatchAndClearResetsNumbering() {
        val c = canvasOf(listOf(phrase(1), phrase(2)), listOf(phrase(3)))
        val s = CanvasReducer.shuffle(c, kotlin.random.Random(1))
        assertEquals(1, s.batches.size)
        assertEquals(true, s.batches.single().shuffled)
        assertEquals(setOf(1, 2, 3), s.cards.map { it.seq }.toSet())
        assertEquals(3, s.cardSeq)

        val cleared = CanvasReducer.clear(s)
        assertEquals(0, cleared.cardSeq)
        assertEquals(emptyList<Batch>(), cleared.batches)
        assertEquals(s.nextBatchId, cleared.nextBatchId)
    }

    @Test
    fun shuffleKeepsALoadingBatchSoItsResultsStillLand() {
        var c = canvasOf(listOf(phrase(1), phrase(2)))
        c = CanvasReducer.prepend(c, Lang.PL, QueryMode.COUNT, "3", query)
        val loadingId = c.batches.first().id

        c = CanvasReducer.shuffle(c, kotlin.random.Random(1))
        assertEquals(listOf(loadingId), c.batches.filter { it.status == BatchStatus.Loading }.map { it.id })

        c = CanvasReducer.complete(c, loadingId, listOf(phrase(3)))
        assertEquals(3, c.cardCount)
    }

    @Test
    fun collapseAll() {
        val c = CanvasReducer.setAllCollapsed(canvasOf(listOf(phrase(1), phrase(2))), true)
        assertEquals(listOf(true, true), c.cards.map { it.collapsed })
    }

    @Test
    fun createdUpdatedDeleted() {
        var c = CanvasReducer.prepend(Canvas(), Lang.PL, QueryMode.COUNT, "default", query)
        c = CanvasReducer.complete(c, 1, listOf(phrase(1), phrase(2)))
        c = CanvasReducer.prepend(c, Lang.PL, QueryMode.COUNT, "default", query)
        c = CanvasReducer.complete(c, 2, listOf(phrase(1)))

        c = CanvasReducer.prependCreated(c, phrase(9))
        val created = c.batches.first()
        assertEquals(true, created.created)
        assertEquals(listOf(4), (created.status as BatchStatus.Results).cards.map { it.seq })

        val edited = phrase(1).copy(target = "new")
        c = CanvasReducer.replacePhrase(c, edited)
        assertEquals(listOf("t", "new", "new", "t"), c.cards.map { it.phrase.target })
        // Same id in the other language is another phrase.
        c = CanvasReducer.removePhrase(c, Lang.EN, 1)
        assertEquals(4, c.cardCount)
        c = CanvasReducer.removePhrase(c, Lang.PL, 1)
        assertEquals(listOf(9, 2), c.cards.map { it.phrase.id })
        assertEquals(listOf(3L, 1L), c.batches.map { it.id })
    }
}
