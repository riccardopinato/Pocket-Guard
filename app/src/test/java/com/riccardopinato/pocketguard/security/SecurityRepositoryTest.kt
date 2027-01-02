package com.riccardopinato.pocketguard.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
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
import org.junit.Assert.*
import org.junit.Test

class SecurityRepositoryTest {
    private val salt = stringPreferencesKey("pin_salt")
    private val verifier = stringPreferencesKey("pin_verifier")

    // Mirrors the serialized edit contract. Delay one caller before its
    // transform, so the other commits before it checks the actual snapshot.
    private class GatedDataStore(
        initial: Preferences,
        private val gateFirst: Boolean = false
    ) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        private val mutex = Mutex()
        private var calls = 0
        val firstEditEntered = CompletableDeferred<Unit>()
        val releaseFirstEdit = CompletableDeferred<Unit>()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences {
            if (++calls == 1 && gateFirst) {
                firstEditEntered.complete(Unit)
                releaseFirstEdit.await()
            }
            return mutex.withLock {
                transform(state.value).also { state.value = it }
            }
        }
    }

    @Test
    fun freshSetupWritesBothFieldsAndReportsCreated() = runBlocking {
        val store = GatedDataStore(mutablePreferencesOf())
        val repository = SecurityRepository(store)

        assertFalse(repository.hasPinFlow.first())
        assertTrue(repository.createPinIfAbsent { "salt-a" to "verifier-a" })
        assertEquals("salt-a" to "verifier-a", repository.getPinMaterial())
        assertTrue(repository.hasPinFlow.first())
    }

    @Test
    fun staleSetupCannotReplaceExistingMaterialOrGenerateNewKeyMaterial() = runBlocking {
        val initial = mutablePreferencesOf().apply {
            this[salt] = "salt-a"
            this[verifier] = "verifier-a"
        }
        val store = GatedDataStore(initial)
        val repository = SecurityRepository(store)

        assertFalse(repository.createPinIfAbsent { error("must not generate") })
        assertEquals(initial.asMap(), store.data.first().asMap())
        assertEquals("salt-a" to "verifier-a", repository.getPinMaterial())
    }

    @Test
    fun partialOrBlankMaterialIsNeverTreatedAsAbsent() = runBlocking {
        for (initial in listOf(
            mutablePreferencesOf().apply { this[salt] = "salt-a" },
            mutablePreferencesOf().apply { this[verifier] = "verifier-a" },
            mutablePreferencesOf().apply { this[salt] = "" },
            mutablePreferencesOf().apply {
                this[salt] = "malformed"
                this[verifier] = ""
            }
        )) {
            val store = GatedDataStore(initial)
            val repository = SecurityRepository(store)

            assertFalse(repository.createPinIfAbsent { error("must not generate") })
            assertEquals(initial.asMap(), store.data.first().asMap())
        }
    }

    @Test
    fun wrongTypedFieldsWithSameNameAreNeverReplaced() = runBlocking {
        for (initial in listOf(
            mutablePreferencesOf().apply {
                this[intPreferencesKey("pin_salt")] = 17
            },
            mutablePreferencesOf().apply {
                this[intPreferencesKey("pin_verifier")] = 29
            },
            mutablePreferencesOf().apply {
                this[intPreferencesKey("pin_salt")] = 17
                this[verifier] = "existing-verifier"
            },
            mutablePreferencesOf().apply {
                this[salt] = "existing-salt"
                this[intPreferencesKey("pin_verifier")] = 29
            }
        )) {
            val store = GatedDataStore(initial)
            val repository = SecurityRepository(store)

            assertFalse(repository.createPinIfAbsent { error("must not generate") })
            assertEquals(initial.asMap(), store.data.first().asMap())
        }
    }

    @Test
    fun overlappingSetupRequestsOnlyFirstCommittedOneCreatesPin() = runBlocking {
        val store = GatedDataStore(mutablePreferencesOf(), gateFirst = true)
        val first = SecurityRepository(store)
        val second = SecurityRepository(store)
        var staleResult: Boolean? = null
        val stale = launch {
            staleResult = first.createPinIfAbsent { error("must not generate") }
        }
        try {
            withTimeout(5_000L) { store.firstEditEntered.await() }
            assertTrue(second.createPinIfAbsent { "salt-b" to "verifier-b" })
        } finally {
            store.releaseFirstEdit.complete(Unit)
        }
        stale.join()
        assertEquals(false, staleResult)
        assertEquals("salt-b" to "verifier-b", first.getPinMaterial())
    }

    @Test
    fun failedMaterialGenerationDoesNotLeavePartialCredential() = runBlocking {
        val repository = SecurityRepository(GatedDataStore(mutablePreferencesOf()))
        try {
            repository.createPinIfAbsent { throw java.security.GeneralSecurityException("fixture") }
            fail("Expected generation failure")
        } catch (_: java.security.GeneralSecurityException) {
            assertNull(repository.getPinMaterial())
            assertFalse(repository.hasPinFlow.first())
        }
        assertTrue(repository.createPinIfAbsent { "salt-a" to "verifier-a" })
    }
}
