package com.riccardopinato.pocketguard.history

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryRepositoryTest {

    // Delay the first edit before its atomic transform. Other edits can commit
    // first, but each transform receives only the current committed preferences.
    private class GatedDataStore(initial: Preferences) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        private val mutex = Mutex()
        private var calls = 0
        val firstEditEntered = CompletableDeferred<Unit>()
        val releaseFirstEdit = CompletableDeferred<Unit>()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences {
            if (++calls == 1) {
                firstEditEntered.complete(Unit)
                releaseFirstEdit.await()
            }
            return mutex.withLock {
                transform(state.value).also { state.value = it }
            }
        }
    }

    @Test
    fun clearBeforeAppendCommitDoesNotResurrectDeletedHistory() = runBlocking {
        val key = stringPreferencesKey("events")
        val store = GatedDataStore(mutablePreferencesOf().apply {
            this[key] = "1\tOLD\tprior event"
        })
        val repository = HistoryRepository(store)
        val add = launch { repository.add("ARM", "new event") }

        try {
            withTimeout(5_000L) { store.firstEditEntered.await() }
            repository.clear()
            assertEquals(emptyList<GuardHistoryEvent>(), repository.eventsFlow.first())
        } finally {
            store.releaseFirstEdit.complete(Unit)
        }
        add.join()

        val events = repository.eventsFlow.first()
        assertEquals(listOf("ARM"), events.map { it.type })
        assertEquals(listOf("new event"), events.map { it.detail })
    }

    @Test
    fun overlappingRepositoriesAppendAgainstLatestCommittedHistory() = runBlocking {
        val store = GatedDataStore(mutablePreferencesOf())
        val firstRepository = HistoryRepository(store)
        val secondRepository = HistoryRepository(store)
        val add = launch { firstRepository.add("ARM", "first event") }

        try {
            withTimeout(5_000L) { store.firstEditEntered.await() }
            secondRepository.add("DISARM", "second event")
        } finally {
            store.releaseFirstEdit.complete(Unit)
        }
        add.join()
        assertEquals(
            listOf("ARM", "DISARM"),
            firstRepository.eventsFlow.first().map { it.type }
        )
    }
}
