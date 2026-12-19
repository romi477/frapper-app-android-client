package com.example.frapperappmob.phrases.domain

import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Declared in the order of the mode tabs (person's call, 2026-12-20). */
enum class QueryMode(val label: String) {
    COUNT("Count"),
    TAG("Tag"),
    DATE("Date"),
    TAIL("Tail"),
    SLICE("Slice"),
    ID("ID"),
}

/** What to ask the server for. Null fields use the server defaults. */
sealed interface PhraseQuery {
    data class Tag(val tag: String?) : PhraseQuery
    data class Tail(val tail: Int?, val count: Int?) : PhraseQuery
    data class Count(val count: Int?) : PhraseQuery
    data class Slice(val sinceId: Int, val count: Int?) : PhraseQuery
    data class Date(val date: LocalDate) : PhraseQuery
    data class Id(val id: Int) : PhraseQuery
}

sealed interface ParsedQuery {
    /** [desc] goes into the batch label, as in the web client. */
    val desc: String

    data class Valid(val query: PhraseQuery, override val desc: String) : ParsedQuery
    data class Invalid(override val desc: String) : ParsedQuery
}

/** Same input rules and batch descriptions as the web client's `MODES[*].build`. */
object QueryParser {
    private val digits = Regex("\\d+")

    fun parse(mode: QueryMode, input: String, today: LocalDate = LocalDate.now()): ParsedQuery {
        val value = input.trim()
        return when (mode) {
            QueryMode.TAG -> ParsedQuery.Valid(
                PhraseQuery.Tag(value.ifEmpty { null }),
                if (value.isEmpty()) "random" else "\"$value\"",
            )
            QueryMode.COUNT -> when {
                value.isEmpty() -> ParsedQuery.Valid(PhraseQuery.Count(null), "default")
                else -> number(value)?.let { ParsedQuery.Valid(PhraseQuery.Count(it), value) }
                    ?: ParsedQuery.Invalid(value)
            }
            QueryMode.TAIL -> when {
                value.isEmpty() -> ParsedQuery.Valid(PhraseQuery.Tail(null, null), "default")
                else -> pair(value)?.let { (a, b) ->
                    if (b == null) {
                        ParsedQuery.Valid(PhraseQuery.Tail(null, a), "count $a")
                    } else {
                        ParsedQuery.Valid(PhraseQuery.Tail(a, b), "tail $a, count $b")
                    }
                } ?: ParsedQuery.Invalid(value)
            }
            QueryMode.SLICE -> when {
                value.isEmpty() -> ParsedQuery.Invalid("empty")
                else -> pair(value)?.let { (id, count) ->
                    ParsedQuery.Valid(PhraseQuery.Slice(id, count), "since $id, count ${count ?: 10}")
                } ?: ParsedQuery.Invalid(value)
            }
            QueryMode.DATE -> parseDate(value, today)?.let { ParsedQuery.Valid(PhraseQuery.Date(it), it.toString()) }
                ?: ParsedQuery.Invalid(value.ifEmpty { "empty" })
            QueryMode.ID -> number(value)?.let { ParsedQuery.Valid(PhraseQuery.Id(it), value) }
                ?: ParsedQuery.Invalid(value.ifEmpty { "default" })
        }
    }

    private val isoDate = Regex("\\d{4}-\\d{2}-\\d{2}")

    /** `YYYY-MM-DD` (or with `/`), a real calendar date, not after [today]. Web `parseDateValue`. */
    fun parseDate(input: String, today: LocalDate = LocalDate.now()): LocalDate? {
        val text = input.trim().replace('/', '-')
        if (!isoDate.matches(text)) return null
        val date = try {
            LocalDate.parse(text)
        } catch (_: DateTimeParseException) {
            return null
        }
        return date.takeUnless { it.isAfter(today) }
    }

    private fun number(s: String): Int? = if (digits.matches(s)) s.toIntOrNull() else null

    /** `a` or `a:b`, digits only. */
    private fun pair(s: String): Pair<Int, Int?>? {
        val parts = s.split(':')
        return when (parts.size) {
            1 -> number(parts[0])?.let { it to null }
            2 -> {
                val a = number(parts[0]) ?: return null
                val b = number(parts[1]) ?: return null
                a to b
            }
            else -> null
        }
    }
}
