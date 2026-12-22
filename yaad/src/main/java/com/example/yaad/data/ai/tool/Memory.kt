package com.example.yaad.data.ai.tool

import android.content.Context
import org.json.JSONArray

/**
 * Manages persistent user facts and preferences in SharedPreferences (up to 20 recent facts).
 */
class Memory(context: Context) {
    private val prefs = context.getSharedPreferences("memory", Context.MODE_PRIVATE)

    fun facts(): List<String> = JSONArray(prefs.getString("facts", "[]") ?: "[]").strings()

    fun forget(fact: String) = save(facts() - fact)

    fun add(fact: String) = save((facts() - fact + fact).takeLast(20))

    fun clear() = prefs.edit().remove("facts").apply()

    private fun save(facts: List<String>) =
        prefs.edit().putString("facts", JSONArray(facts).toString()).apply()
}

private fun JSONArray.strings(): List<String> = List(length()) { optString(it, "") }
