package com.example.domain

import android.content.SharedPreferences

/** Current-round answers are separate from cumulative learning/error history. */
class PracticeRoundStore(private val preferences: SharedPreferences) {
    // The original name is part of the established shuffle algorithm. Keep its salt on rename.
    fun shuffleIdentity(bank: String) = preferences.getString("practice_shuffle_origin_$bank", bank) ?: bank

    /** Migrate only this bank's round and cursor keys, including category-specific cursors. */
    fun moveBank(source: String, target: String, editor: SharedPreferences.Editor) {
        val values = preferences.all
        editor.remove("practice_shuffle_origin_$source")
            .putString("practice_shuffle_origin_$target", shuffleIdentity(source))
            .remove("practice_round_explicit_$source")
            .putBoolean("practice_round_explicit_$target", preferences.getBoolean("practice_round_explicit_$source", false))
            .remove("practice_round_answers_$source")
            .putStringSet("practice_round_answers_$target", preferences.getStringSet("practice_round_answers_$source", emptySet()))
        for (order in PracticeOrder.entries) {
            for (scope in listOf("all", "errors")) {
                val suffix = "_${order.name.lowercase()}_${scope}_"
                val from = "practice_question_id_$source$suffix"
                val to = "practice_question_id_$target$suffix"
                values.keys.filter { it.startsWith(to) }.forEach { editor.remove(it) }
                values.forEach { (key, id) ->
                    if (id is Int && key.startsWith(from)) {
                        editor.remove(key).putInt(to + key.removePrefix(from), id)
                    }
                }
            }
        }
    }

    fun generation(): Int = preferences.getInt("practice_round_generation", 0)
    fun restart(bank: String): Int {
        val next = generation() + 1
        preferences.edit().putInt("practice_round_generation", next)
            .putBoolean("practice_round_explicit_$bank", true)
            .putStringSet("practice_round_answers_$bank", emptySet()).apply()
        return next
    }
    fun shouldRestore(bank: String, id: Int): Boolean =
        !preferences.getBoolean("practice_round_explicit_$bank", false) ||
            id.toString() in preferences.getStringSet("practice_round_answers_$bank", emptySet()).orEmpty()

    fun answered(bank: String, id: Int) {
        val ids = preferences.getStringSet("practice_round_answers_$bank", emptySet()).orEmpty() + id.toString()
        preferences.edit().putStringSet("practice_round_answers_$bank", ids).apply()
    }
}
