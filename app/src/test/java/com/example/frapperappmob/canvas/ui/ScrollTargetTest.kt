package com.example.frapperappmob.canvas.ui

import com.example.frapperappmob.canvas.domain.Canvas
import com.example.frapperappmob.canvas.domain.CanvasReducer
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import com.example.frapperappmob.phrases.domain.QueryMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollTargetTest {
    private val phrase = Phrase(1, Lang.PL, "t", "tr", "", "1", "1", null)
    private val feed = CanvasReducer.prepend(Canvas(), Lang.PL, QueryMode.COUNT, "default", PhraseQuery.Count(null))

    @Test
    fun createdPhraseKeepsThePlaceInTheFeed() {
        val once = CanvasReducer.prependCreated(feed, phrase)
        assertEquals(9, scrollTarget(once, feed.nextBatchId, 7))
        assertEquals(11, scrollTarget(CanvasReducer.prependCreated(once, phrase), feed.nextBatchId, 7))
    }

    @Test
    fun createdPhraseIsShownWhenTheFeedIsAtTheTop() {
        assertEquals(0, scrollTarget(CanvasReducer.prependCreated(feed, phrase), feed.nextBatchId, 0))
    }

    @Test
    fun queryAndShuffleGoToTheTop() {
        val query = CanvasReducer.prepend(feed, Lang.PL, QueryMode.COUNT, "default", PhraseQuery.Count(null))
        assertEquals(0, scrollTarget(query, feed.nextBatchId, 7))
        assertEquals(0, scrollTarget(CanvasReducer.prependCreated(query, phrase), feed.nextBatchId, 7))
    }
}
