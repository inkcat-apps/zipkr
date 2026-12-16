package com.jewan.zipkr.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jewan.zipkr.data.SearchHistoryRepository.Companion.RECENT_LIMIT
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreSearchHistoryRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SearchHistoryRepository {
        private val json = Json { ignoreUnknownKeys = true }

        override fun observeRecent(): Flow<List<Address>> = observeList(KEY_RECENT)

        override fun observeFavorites(): Flow<List<Address>> = observeList(KEY_FAVORITES)

        private fun observeList(key: Preferences.Key<String>): Flow<List<Address>> =
            dataStore.data.map { prefs ->
                prefs
                    .readRows(key)
                    .orEmpty()
                    .mapNotNull { it.addressOrNull() }
                    .distinctBy { it.stableKey }
            }

        override suspend fun addRecent(address: Address) {
            editList(KEY_RECENT) { current ->
                (listOf(address) + current).distinctBy { it.stableKey }.take(RECENT_LIMIT)
            }
        }

        override suspend fun toggleFavorite(address: Address) {
            editList(KEY_FAVORITES) { current ->
                val remaining = current.filterNot { it.stableKey == address.stableKey }
                if (remaining.size == current.size) current + address else remaining
            }
        }

        override suspend fun removeRecent(address: Address) = removeFromList(KEY_RECENT, address)

        override suspend fun removeFavorite(address: Address) = removeFromList(KEY_FAVORITES, address)

        private suspend fun removeFromList(
            key: Preferences.Key<String>,
            address: Address,
        ) {
            editList(key) { current -> current.filterNot { it.stableKey == address.stableKey } }
        }

        private suspend fun editList(
            key: Preferences.Key<String>,
            update: (List<Address>) -> List<Address>,
        ) {
            dataStore.edit { prefs ->
                val rows = prefs.readRows(key) ?: return@edit
                // Keep unknown fields and unreadable records when editing other addresses.
                val originals = linkedMapOf<Address, JsonElement>()
                val unreadable = mutableListOf<JsonElement>()
                for (row in rows) {
                    val address = row.addressOrNull()
                    if (address == null) unreadable += row else originals[address] = row
                }
                val updated =
                    update(originals.keys.toList()).map {
                        originals[it] ?: json.encodeToJsonElement(Address.serializer(), it)
                    }
                prefs[key] = JsonArray(updated + unreadable).toString()
            }
        }

        // An absent key is an empty list. A broken array must never be replaced with one.
        private fun Preferences.readRows(key: Preferences.Key<String>): List<JsonElement>? {
            val raw = this[key] ?: return emptyList()
            return try {
                json.parseToJsonElement(raw) as? JsonArray
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private fun JsonElement.addressOrNull(): Address? =
            try {
                json.decodeFromJsonElement(Address.serializer(), this)
            } catch (_: IllegalArgumentException) {
                null
            }

        private companion object {
            val KEY_RECENT = stringPreferencesKey("recent_addresses_json")
            val KEY_FAVORITES = stringPreferencesKey("favorite_addresses_json")
        }
    }
