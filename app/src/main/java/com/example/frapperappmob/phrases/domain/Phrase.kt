package com.example.frapperappmob.phrases.domain

/** A phrase as shown on a card. [lang] is the language it was fetched with; edit/delete send it back. */
data class Phrase(
    val id: Int,
    val lang: Lang,
    val target: String,
    val translate: String,
    val targetTag: String,
    val targetMask: String,
    val translateMask: String,
    /** Date part only (`YYYY-MM-DD`), or null when the server sent none. */
    val messageDate: String?,
)
