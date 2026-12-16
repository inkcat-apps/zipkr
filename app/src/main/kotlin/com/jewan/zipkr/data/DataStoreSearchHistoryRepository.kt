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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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

        override suspend fun removeFavorite(address: Address) {
            editList(KEY_FAVORITES) { current -> current.filterNot { it.stableKey == address.stableKey } }
        }

        override fun observeSavedFavorites(): Flow<List<SavedFavorite>> =
            dataStore.data.map { prefs ->
                prefs
                    .readRows(KEY_FAVORITES)
                    .orEmpty()
                    .mapNotNull { it.savedFavoriteOrNull() }
                    .distinctBy { it.address.stableKey }
            }

        private fun JsonElement.savedFavoriteOrNull(): SavedFavorite? {
            val address = addressOrNull() ?: return null
            val name = (this as? JsonObject)?.get(NICKNAME) as? JsonPrimitive
            return SavedFavorite(address, name?.takeIf { it.isString }?.content.orEmpty())
        }

        override suspend fun renameFavorite(
            address: Address,
            nickname: String,
        ) {
            val name = nickname.trim()
            dataStore.edit { prefs ->
                val rows = prefs.readRows(KEY_FAVORITES) ?: return@edit
                val updated =
                    rows.map { row ->
                        if (row !is JsonObject || row.addressOrNull()?.stableKey != address.stableKey) return@map row
                        if (name.isEmpty()) {
                            JsonObject(row - NICKNAME)
                        } else {
                            JsonObject(row + (NICKNAME to JsonPrimitive(name)))
                        }
                    }
                if (rows != updated) prefs[KEY_FAVORITES] = JsonArray(updated).toString()
            }
        }

        override suspend fun removeRecent(address: Address): (suspend () -> Boolean)? {
            var undo: (suspend () -> Boolean)? = null
            dataStore.edit { prefs ->
                val rows = prefs.readRows(KEY_RECENT) ?: return@edit
                val index = rows.indexOfFirst { it.addressOrNull()?.stableKey == address.stableKey }
                if (index < 0) return@edit
                val kept = rows.filterNot { it.addressOrNull()?.stableKey == address.stableKey }
                prefs[KEY_RECENT] = JsonArray(kept).toString()
                undo = { restoreRecent(address, rows[index], index) }
            }
            return undo
        }

        private suspend fun restoreRecent(
            address: Address,
            row: JsonElement,
            index: Int,
        ): Boolean {
            // Merge into the latest list without replacing newer visits or dropping unknown fields.
            val result =
                dataStore.edit { prefs ->
                    val rows = prefs.readRows(KEY_RECENT) ?: return@edit
                    val current = rows.mapNotNull { it.addressOrNull() }
                    if (current.size >= RECENT_LIMIT || current.any { it.stableKey == address.stableKey }) return@edit
                    val restored = rows.toMutableList().apply { add(index.coerceAtMost(size), row) }
                    prefs[KEY_RECENT] = JsonArray(restored).toString()
                }
            return result.readRows(KEY_RECENT).orEmpty().any { it.addressOrNull()?.stableKey == address.stableKey }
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
            const val NICKNAME = "favoriteNickname"
            val KEY_RECENT = stringPreferencesKey("recent_addresses_json")
            val KEY_FAVORITES = stringPreferencesKey("favorite_addresses_json")
        }
    }
