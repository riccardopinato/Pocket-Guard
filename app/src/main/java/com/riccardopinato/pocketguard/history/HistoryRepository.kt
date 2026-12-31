package com.riccardopinato.pocketguard.history

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.historyDataStore by preferencesDataStore(
    name = "pocket_guard_history"
)

data class GuardHistoryEvent(
    val timestamp: Long,
    val type: String,
    val detail: String
)

class HistoryRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.historyDataStore)

    private val key = stringPreferencesKey("events")

    val eventsFlow: Flow<List<GuardHistoryEvent>> =
        dataStore.data.map {
            decode(it[key].orEmpty())
        }

    suspend fun add(type: String, detail: String) {
        val event = GuardHistoryEvent(
            System.currentTimeMillis(),
            sanitize(type),
            sanitize(detail)
        )
        // Read and append in the same serialized DataStore transaction.
        // A clear committed before this edit must not be overwritten by a
        // previously read history snapshot.
        dataStore.edit { preferences ->
            val current = decode(preferences[key].orEmpty()).toMutableList()
            current.add(0, event)
            preferences[key] = encode(current.take(MAX_EVENTS))
        }
    }

    suspend fun clear() {
        dataStore.edit { it.remove(key) }
    }

    private fun encode(events: List<GuardHistoryEvent>): String =
        events.joinToString("\n") {
            "${it.timestamp}\t${sanitize(it.type)}\t${sanitize(it.detail)}"
        }

    private fun decode(raw: String): List<GuardHistoryEvent> {
        if (raw.isBlank()) return emptyList()

        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split('\t', limit = 3)
            if (parts.size != 3) return@mapNotNull null
            val timestamp = parts[0].toLongOrNull() ?: return@mapNotNull null
            GuardHistoryEvent(timestamp, parts[1], parts[2])
        }.toList()
    }

    private fun sanitize(value: String): String =
        value.replace('\n', ' ').replace('\t', ' ')

    private companion object {
        const val MAX_EVENTS = 100
    }
}
