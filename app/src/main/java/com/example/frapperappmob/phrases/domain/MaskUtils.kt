package com.example.frapperappmob.phrases.domain

object MaskUtils {
    private val whitespace = Regex("\\s+")

    // Same set as `clean_tag` in frapper_core/tags.py. Apostrophes stay: they belong to words (don't, fishin').
    private const val TAG_PUNCTUATION = ".,:;!?…\"“”„«»()[]-–—"

    /** Same split as the web `rebuildString` and the server's `len(text.split())`. */
    fun words(text: String): List<String> {
        val trimmed = text.trim()
        return if (trimmed.isEmpty()) emptyList() else trimmed.split(whitespace)
    }

    /** The words joined by single spaces: the text a card shows. */
    fun displayText(text: String): String = words(text).joinToString(" ")

    /**
     * Character ranges of [displayText] to draw as highlights. Word `i` is highlighted when
     * `mask[i] == '1'`. Leading/trailing characters that are not letters or digits stay outside
     * the marker; neighbouring highlighted words share one marker unless punctuation ends it;
     * a word with no letters or digits gets none.
     */
    fun highlightRanges(text: String, mask: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var start = 0
        // Range of the previous highlighted word, if it reached its own end (so it may join the next).
        var open: IntRange? = null
        words(text).forEachIndexed { i, word ->
            val end = start + word.length
            val first = word.indexOfFirst { it.isLetterOrDigit() }
            if (mask.getOrNull(i) == '1' && first >= 0) {
                val last = word.indexOfLast { it.isLetterOrDigit() }
                val core = (start + first)..(start + last)
                val prev = open
                if (prev != null && first == 0) {
                    ranges[ranges.lastIndex] = prev.first..core.last
                } else {
                    ranges += core
                }
                open = if (last == word.lastIndex) ranges.last() else null
            } else {
                open = null
            }
            start = end + 1
        }
        return ranges
    }

    /** Web `syncMaskArray`: keeps bits by word index, new words get `0`, removed words drop out. */
    fun syncMask(text: String, mask: String): String =
        words(text).indices.joinToString("") { if (mask.getOrNull(it) == '1') "1" else "0" }

    /** Flips the bit of word [index]. */
    fun toggle(mask: String, index: Int): String =
        mask.mapIndexed { i, c -> if (i == index) (if (c == '1') '0' else '1') else c }.joinToString("")

    /** The construction tag the server derives: highlighted words, cleaned. Empty when nothing is left. */
    fun tag(text: String, mask: String): String =
        cleanTag(words(text).filterIndexed { i, _ -> mask.getOrNull(i) == '1' }.joinToString(" "))

    /** Server `clean_tag`: lower case words without the punctuation around them. */
    fun cleanTag(tag: String): String =
        words(tag.lowercase()).map { word -> word.trim { it in TAG_PUNCTUATION } }.filter { it.isNotEmpty() }.joinToString(" ")

    /**
     * The word of [displayText] at character [offset], without the punctuation around it
     * (`dinner.` → `dinner`), for YouGlish. Null between words or on punctuation only.
     */
    fun wordAt(text: String, offset: Int): String? {
        var start = 0
        for (word in words(text)) {
            val end = start + word.length
            if (offset in start until end) {
                return word.trim { !it.isLetterOrDigit() }.ifEmpty { null }
            }
            start = end + 1
        }
        return null
    }
}
