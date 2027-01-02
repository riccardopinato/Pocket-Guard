package com.riccardopinato.pocketguard.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.securityDataStore by preferencesDataStore(
    name = "pocket_guard_security"
)

class SecurityRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.securityDataStore)

    private val saltKey = stringPreferencesKey("pin_salt")
    private val verifierKey = stringPreferencesKey("pin_verifier")

    val hasPinFlow: Flow<Boolean> =
        dataStore.data.map {
            !it[saltKey].isNullOrBlank() &&
                !it[verifierKey].isNullOrBlank()
        }

    /**
     * Initial setup only. UI snapshots can be stale and two setup requests
     * can overlap. Any existing field, even incomplete or malformed, is
     * unavailable for unauthenticated replacement.
     */
    internal suspend fun createPinIfAbsent(
        createMaterial: () -> Pair<String, String>
    ): Boolean {
        var created = false
        dataStore.edit { preferences ->
            if (preferences.asMap().containsKey(saltKey) ||
                preferences.asMap().containsKey(verifierKey)
            ) return@edit

            // Do not generate or touch the Keystore for a rejected request.
            val (saltBase64, verifierBase64) = createMaterial()
            require(saltBase64.isNotBlank() && verifierBase64.isNotBlank())
            preferences[saltKey] = saltBase64
            preferences[verifierKey] = verifierBase64
            created = true
        }
        // edit only returns after DataStore has accepted the transaction.
        return created
    }

    suspend fun getPinMaterial(): Pair<String, String>? {
        val prefs = dataStore.data.first()
        val salt = prefs[saltKey]
        val verifier = prefs[verifierKey]

        return if (!salt.isNullOrBlank() && !verifier.isNullOrBlank()) {
            salt to verifier
        } else {
            null
        }
    }

    suspend fun clearPin() {
        dataStore.edit {
            it.remove(saltKey)
            it.remove(verifierKey)
        }
    }
}
