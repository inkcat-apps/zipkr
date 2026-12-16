package com.jewan.zipkr.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.common.truth.Truth.assertThat
import com.jewan.zipkr.data.SearchHistoryRepository.Companion.RECENT_LIMIT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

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
            repository.toggleFavorite(second)
            assertThat(repository.observeFavorites().first()).containsExactly(first, second).inOrder()
            assertThat(store.data.first()[favorites]).contains("future")
            repository.toggleFavorite(second.copy(jibunAddress = "가상동"))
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
    fun `별명은 즐겨찾기에만 저장하고 비우거나 해제하면 지워진다`() =
        runTest {
            val store = createStore(backgroundScope)
            val repository = DataStoreSearchHistoryRepository(store)
            val extended = encoded.replaceFirst("{", """{"future":true,""")
            store.edit { it[favorites] = "[$extended,$incomplete]" }

            assertThat(repository.observeSavedFavorites().first()).containsExactly(SavedFavorite(first))
            repository.renameFavorite(first, "  이름표  ")
            repository.toggleFavorite(second)
            assertThat(repository.observeSavedFavorites().first())
                .containsExactly(SavedFavorite(first, "이름표"), SavedFavorite(second))
                .inOrder()
            repository.addRecent(repository.observeFavorites().first().first())
            assertThat(store.data.first()[recent]).doesNotContain("이름표")
            repository.toggleFavorite(second)
            repository.renameFavorite(first, "  ")
            assertThat(store.data.first()[favorites]).isEqualTo("[$extended,$incomplete]")

            repository.renameFavorite(first, "테스트")
            repository.toggleFavorite(first)
            repository.renameFavorite(first, "이전 이름")
            assertThat(store.data.first()[favorites]).isEqualTo("[$incomplete]")
            repository.toggleFavorite(first)
            assertThat(repository.observeSavedFavorites().first()).containsExactly(SavedFavorite(first))
        }

    @Test
    fun `최근 본 주소 삭제 취소 시 원래 순서와 알 수 없는 필드를 보존한다`() =
        runTest {
            val store = createStore(backgroundScope)
            val repository = DataStoreSearchHistoryRepository(store)
            val extended = encoded.replaceFirst("{", """{"future":true,""")
            store.edit { it[recent] = "[$extended,$incomplete]" }
            repository.addRecent(second)
            val before = store.data.first()
            val restore = checkNotNull(repository.removeRecent(first))
            assertThat(repository.observeRecent().first()).containsExactly(second)
            assertThat(repository.removeRecent(first)).isNull()
            assertThat(restore()).isTrue()
            assertThat(store.data.first()).isEqualTo(before)
        }

    @Test
    fun `삭제 취소는 새로 본 주소를 덮어쓰거나 목록 한도를 넘지 않는다`() =
        runTest {
            val repository = DataStoreSearchHistoryRepository(createStore(backgroundScope))
            repository.addRecent(first)
            val restore = checkNotNull(repository.removeRecent(first))
            val updated = first.copy(jibunAddress = "새 주소")
            repository.addRecent(updated)
            assertThat(restore()).isTrue()
            assertThat(repository.observeRecent().first()).containsExactly(updated)

            val restoreWhenFull = checkNotNull(repository.removeRecent(updated))
            val latest = (1..RECENT_LIMIT).map { first.copy(roadAddress = "테스트길 $it") }
            latest.forEach { repository.addRecent(it) }
            assertThat(restoreWhenFull()).isFalse()
            assertThat(repository.observeRecent().first()).containsExactlyElementsIn(latest.reversed()).inOrder()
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
            repository.toggleFavorite(second)
            repository.addRecent(second)
            repository.removeFavorite(first)
            repository.renameFavorite(first, "이름표")
            assertThat(repository.removeRecent(first)).isNull()
            assertThat(store.data.first()).isEqualTo(original)
        }
}
