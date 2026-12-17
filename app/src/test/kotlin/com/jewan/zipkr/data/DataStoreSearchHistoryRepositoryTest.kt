package com.jewan.zipkr.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.common.truth.Truth.assertThat
import com.jewan.zipkr.data.SearchHistoryRepository.Companion.RECENT_LIMIT
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class DataStoreSearchHistoryRepositoryTest {
    private val favorites = stringPreferencesKey("favorite_addresses_json")
    private val recent = stringPreferencesKey("recent_addresses_json")
    private val first = Address("00000", "가상로 1", "", "", "", "", "", "")
    private val second = first.copy(roadAddress = "가상로 2")
    private val incomplete = """{"zipCode":"11111"}"""
    private val encoded = Json.encodeToString(Address.serializer(), first)

    @get:Rule val folder = TemporaryFolder()

    private fun createStore(scope: CoroutineScope) =
        PreferenceDataStoreFactory.create(scope = scope) {
            folder.root.resolve("test.preferences_pb")
        }

    @Test
    fun `즐겨찾기 한 건이 불완전해도 다른 주소와 알 수 없는 필드를 보존한다`() =
        runTest {
            val store = createStore(backgroundScope)
            val repository = DataStoreSearchHistoryRepository(store)
            val extended = encoded.replaceFirst("{", """{"future":true,""")
            store.edit { it[favorites] = "[$extended,$incomplete]" }

            assertThat(repository.observeFavorites().first()).containsExactly(first)
            assertThat(repository.toggleFavorite(second)).isTrue()
            assertThat(repository.observeFavorites().first()).containsExactly(first, second).inOrder()
            assertThat(store.data.first()[favorites]).contains("future")
            assertThat(repository.toggleFavorite(second.copy(jibunAddress = "가상동"))).isFalse()
            assertThat(repository.observeFavorites().first()).containsExactly(first)
            repository.removeFavorite(first)
            assertThat(store.data.first()[favorites]).isEqualTo("[$incomplete]")
        }

    @Test
    fun `최근 주소는 불완전한 항목을 제외한 최신 다섯 건만 중복 없이 표시한다`() =
        runTest {
            val store = createStore(backgroundScope)
            val repository = DataStoreSearchHistoryRepository(store)
            store.edit { it[recent] = "[$incomplete,$encoded]" }
            assertThat(repository.observeRecent().first()).containsExactly(first)
            repository.addRecent(second)
            assertThat(repository.observeRecent().first()).containsExactly(second, first).inOrder()

            val latest = (1..RECENT_LIMIT).map { first.copy(roadAddress = "테스트길 $it") }
            latest.forEach { repository.addRecent(it) }
            repository.addRecent(latest.first())
            val expected = listOf(latest.first()) + latest.drop(1).reversed()
            assertThat(repository.observeRecent().first()).containsExactlyElementsIn(expected).inOrder()
            repository.removeRecent(latest.first())
            assertThat(repository.observeRecent().first()).containsExactlyElementsIn(expected.drop(1)).inOrder()
            assertThat(store.data.first()[recent]).contains(incomplete)
        }

    @Test
    fun `이전 준비본의 별명이 있어도 주소만 표시하고 원본 필드는 유지한다`() =
        runTest {
            val store = createStore(backgroundScope)
            val repository = DataStoreSearchHistoryRepository(store)
            val legacy = encoded.replaceFirst("{", """{"favoriteNickname":"테스트",""")
            store.edit { it[favorites] = "[$legacy]" }

            assertThat(repository.observeFavorites().first()).containsExactly(first)
            repository.toggleFavorite(second)
            repository.addRecent(first)
            repository.addRecent(second)
            repository.removeRecent(second)
            assertThat(store.data.first()[favorites]).contains(legacy)
            assertThat(repository.observeRecent().first()).containsExactly(first)
            assertThat(store.data.first()[recent]).doesNotContain("favoriteNickname")
        }

    @Test
    fun `목록 자체를 읽지 못하면 원본을 덮어쓰지 않는다`() =
        runTest {
            val store = createStore(backgroundScope)
            val repository = DataStoreSearchHistoryRepository(store)
            val original =
                store.edit {
                    it[favorites] = "["
                    it[recent] = "{}"
                }
            assertThat(repository.observeFavorites().first()).isEmpty()
            assertThat(repository.observeRecent().first()).isEmpty()
            assertWriteFailure { repository.toggleFavorite(second) }
            assertWriteFailure { repository.addRecent(second) }
            assertWriteFailure { repository.removeFavorite(first) }
            assertWriteFailure { repository.removeRecent(first) }
            assertThat(store.data.first()).isEqualTo(original)
        }

    private suspend fun assertWriteFailure(write: suspend () -> Unit) {
        assertThat(runCatching { write() }.exceptionOrNull()).isInstanceOf(IOException::class.java)
    }

    @Test
    fun `저장소를 읽지 못하면 원본을 건드리지 않고 빈 목록을 보여준다`() =
        runTest {
            val store = mockk<DataStore<Preferences>>()
            every { store.data } returns flow { throw IOException() }
            val repository = DataStoreSearchHistoryRepository(store)

            assertThat(repository.observeFavorites().first()).isEmpty()
            assertThat(repository.observeRecent().first()).isEmpty()
        }
}
