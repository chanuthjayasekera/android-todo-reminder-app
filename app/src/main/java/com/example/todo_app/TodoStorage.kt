package com.example.todo_app

import android.content.Context
import android.content.SharedPreferences

/**
 * SharedPreferences storage.
 * Stores tasks as lines:
 * id|done|createdAt|dueAtMillisOr0|escapedText
 */
class TodoStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("todo_storage", Context.MODE_PRIVATE)

    fun load(): List<TodoItem> {
        val raw = prefs.getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()

        return raw.split("\n").mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 5) return@mapNotNull null

            val id = parts[0]
            val done = parts[1] == "1"
            val createdAt = parts[2].toLongOrNull() ?: System.currentTimeMillis()
            val dueRaw = parts[3].toLongOrNull() ?: 0L
            val dueAtMillis = if (dueRaw <= 0L) null else dueRaw

            val text = unescape(parts.subList(4, parts.size).joinToString("|"))
            if (text.isBlank()) null else TodoItem(
                id = id,
                text = text,
                isDone = done,
                createdAt = createdAt,
                dueAtMillis = dueAtMillis
            )
        }
    }

    fun save(items: List<TodoItem>) {
        val encoded = items.joinToString("\n") { i ->
            val done = if (i.isDone) "1" else "0"
            val due = i.dueAtMillis ?: 0L
            "${i.id}|$done|${i.createdAt}|$due|${escape(i.text)}"
        }
        prefs.edit().putString(KEY, encoded).apply()
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("\n", "\\n")

    private fun unescape(s: String): String =
        s.replace("\\n", "\n").replace("\\\\", "\\")

    private companion object {
        private const val KEY = "items_v2"
    }
}
