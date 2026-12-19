package com.example.frapperappmob.phrases.domain

enum class Lang(val code: String) {
    PL("pl"),
    EN("en");

    companion object {
        fun fromCode(code: String?): Lang = entries.firstOrNull { it.code == code } ?: PL
    }
}
