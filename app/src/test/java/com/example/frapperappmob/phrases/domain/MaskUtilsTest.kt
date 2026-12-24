package com.example.frapperappmob.phrases.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MaskUtilsTest {
    /** Highlighted substrings, for readable assertions. */
    private fun marked(text: String, mask: String): List<String> {
        val shown = MaskUtils.displayText(text)
        return MaskUtils.highlightRanges(text, mask).map { shown.substring(it) }
    }

    @Test
    fun wordsSplitOnWhitespaceRuns() {
        assertEquals(listOf("a", "b", "c"), MaskUtils.words("  a \t b\n c "))
        assertEquals(emptyList<String>(), MaskUtils.words("   "))
        assertEquals("a b c", MaskUtils.displayText(" a  b c"))
    }

    @Test
    fun adjacentWordsShareOneMarker() {
        assertEquals(listOf("Zależy mi na"), marked("Zależy mi na tym projekcie.", "11100"))
    }

    @Test
    fun trailingPunctuationStaysOutside() {
        assertEquals(listOf("mówiąc"), marked("Szczerze mówiąc, nie wiem.", "0100"))
        assertEquals(listOf("after all"), marked("She stayed for dinner, after all.", "000011"))
    }

    @Test
    fun punctuationBetweenWordsEndsTheMarker() {
        assertEquals(listOf("dinner", "after"), marked("She stayed for dinner, after all.", "000110"))
    }

    @Test
    fun quotesAroundAPhrase() {
        assertEquals(listOf("Nie mam ochoty"), marked("„Nie mam ochoty” — powiedziała.", "11100"))
    }

    @Test
    fun innerApostrophesAndHyphensStayMarked() {
        assertEquals(listOf("don't", "e-mail"), marked("I don't check e-mail.", "0101"))
    }

    @Test
    fun punctuationOnlyWordGetsNoMarker() {
        assertEquals(listOf("powiedziała"), marked("Tak — powiedziała.", "011"))
        assertEquals(listOf("a", "b"), marked("a — b", "111"))
    }

    @Test
    fun shortOrLongMaskIsSafe() {
        assertEquals(listOf("one"), marked("one two three", "1"))
        assertEquals(listOf("one"), marked("one", "1111"))
        assertEquals(emptyList<String>(), marked("", "1"))
    }

    @Test
    fun syncMaskKeepsBitsByIndex() {
        assertEquals("1010", MaskUtils.syncMask("a b c d", "101"))
        assertEquals("10", MaskUtils.syncMask(" a  b ", "1011"))
        assertEquals("", MaskUtils.syncMask("  ", "1"))
        assertEquals("01", MaskUtils.syncMask("a b", "x1"))
    }

    @Test
    fun toggleAndTag() {
        assertEquals("110", MaskUtils.toggle("100", 1))
        assertEquals("000", MaskUtils.toggle("100", 0))
        assertEquals("zależy mi", MaskUtils.tag("Zależy mi na tym.", "1100"))
        assertEquals("us go", MaskUtils.tag("Now then, let us go.", "00011"))
        assertEquals("", MaskUtils.tag("a — b", "010"))
        assertEquals("", MaskUtils.tag("a b", "00"))
    }

    @Test
    fun wordAtOffset() {
        val text = "  She ended up   staying for dinner. "
        // Display text: "She ended up staying for dinner."
        assertEquals("She", MaskUtils.wordAt(text, 0))
        assertEquals("staying", MaskUtils.wordAt(text, 15))
        assertEquals("dinner", MaskUtils.wordAt(text, 30))
        assertEquals(null, MaskUtils.wordAt(text, 3))
        assertEquals("don't", MaskUtils.wordAt("\"don't\"", 2))
        assertEquals(null, MaskUtils.wordAt("a — b", 2))
        assertEquals(null, MaskUtils.wordAt("a", 5))
    }

    /** The cases of the server's core/tests/test_tags.py. */
    @Test
    fun cleanTagFollowsTheServer() {
        mapOf(
            "Now then," to "now then",
            "zdanie." to "zdanie",
            "bez trzymanki..." to "bez trzymanki",
            "chciałbym powiedzieć:" to "chciałbym powiedzieć",
            "well, then;" to "well then",
            "really?! no…" to "really no",
            "„mądre głowy”" to "mądre głowy",
            "(graniczące z pewnością)" to "graniczące z pewnością",
            "musiałbym być -" to "musiałbym być",
            "Żaden" to "żaden",
            "don't" to "don't",
            "go fishin'." to "go fishin'",
            "well-known 1,848.5 100%" to "well-known 1,848.5 100%",
            "..." to "",
            "-" to "",
        ).forEach { (raw, clean) ->
            assertEquals(clean, MaskUtils.cleanTag(raw))
            assertEquals(clean, MaskUtils.cleanTag(clean))
        }
    }
}
