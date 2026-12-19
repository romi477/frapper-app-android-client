package com.example.frapperappmob.phrases.domain

import com.example.frapperappmob.phrases.domain.ParsedQuery.Invalid
import com.example.frapperappmob.phrases.domain.ParsedQuery.Valid
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class QueryParserTest {
    private fun parse(mode: QueryMode, input: String, today: LocalDate = LocalDate.now()) =
        QueryParser.parse(mode, input, today)

    @Test
    fun tag() {
        assertEquals(Valid(PhraseQuery.Tag(null), "random"), parse(QueryMode.TAG, "  "))
        assertEquals(Valid(PhraseQuery.Tag("mam ochoty=="), "\"mam ochoty==\""), parse(QueryMode.TAG, " mam ochoty== "))
    }

    @Test
    fun tail() {
        assertEquals(Valid(PhraseQuery.Tail(null, null), "default"), parse(QueryMode.TAIL, ""))
        assertEquals(Valid(PhraseQuery.Tail(null, 10), "count 10"), parse(QueryMode.TAIL, "10"))
        assertEquals(Valid(PhraseQuery.Tail(200, 10), "tail 200, count 10"), parse(QueryMode.TAIL, "200:10"))
        assertEquals(Invalid("200:"), parse(QueryMode.TAIL, "200:"))
        assertEquals(Invalid("1:2:3"), parse(QueryMode.TAIL, "1:2:3"))
        assertEquals(Invalid("-5"), parse(QueryMode.TAIL, "-5"))
    }

    @Test
    fun count() {
        assertEquals(Valid(PhraseQuery.Count(null), "default"), parse(QueryMode.COUNT, ""))
        assertEquals(Valid(PhraseQuery.Count(7), "7"), parse(QueryMode.COUNT, "7"))
        assertEquals(Invalid("abc"), parse(QueryMode.COUNT, "abc"))
    }

    @Test
    fun slice() {
        assertEquals(Invalid("empty"), parse(QueryMode.SLICE, " "))
        assertEquals(Valid(PhraseQuery.Slice(120, null), "since 120, count 10"), parse(QueryMode.SLICE, "120"))
        assertEquals(Valid(PhraseQuery.Slice(120, 20), "since 120, count 20"), parse(QueryMode.SLICE, "120:20"))
        assertEquals(Invalid("12o"), parse(QueryMode.SLICE, "12o"))
    }

    @Test
    fun id() {
        assertEquals(Valid(PhraseQuery.Id(42), "42"), parse(QueryMode.ID, "42"))
        assertEquals(Invalid("default"), parse(QueryMode.ID, ""))
        assertEquals(Invalid("99999999999"), parse(QueryMode.ID, "99999999999"))
    }

    @Test
    fun date() {
        val today = LocalDate.of(2026, 3, 14)
        val d = LocalDate.of(2026, 3, 13)
        assertEquals(Valid(PhraseQuery.Date(d), "2026-03-13"), parse(QueryMode.DATE, " 2026/03/13 ", today))
        assertEquals(Valid(PhraseQuery.Date(today), "2026-03-14"), parse(QueryMode.DATE, "2026-03-14", today))
        assertEquals(Invalid("2026-03-15"), parse(QueryMode.DATE, "2026-03-15", today))
        assertEquals(Invalid("2026-02-30"), parse(QueryMode.DATE, "2026-02-30", today))
        assertEquals(Invalid("2026-3-1"), parse(QueryMode.DATE, "2026-3-1", today))
        assertEquals(Invalid("empty"), parse(QueryMode.DATE, "", today))
    }
}
