package com.jewan.zipkr.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jewan.zipkr.analytics.AnalyticsTracker
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.analytics.SearchOutcome
import com.jewan.zipkr.analytics.SearchQueryType
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.data.AddressPage
import com.jewan.zipkr.data.AddressRepository
import com.jewan.zipkr.data.Result
import com.jewan.zipkr.data.SearchHistoryRepository
import com.jewan.zipkr.data.Sido
import com.jewan.zipkr.data.isPostalCode
import com.jewan.zipkr.data.usesKakaoSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 검색 화면의 ViewModel이다.
 * 입력 변경에 debounce 700ms를 적용해 자동 검색을 트리거하며,
 * searchNow()로 즉시 트리거도 지원한다.
 * 리스트 끝 도달 시 loadMore()를 통해 다음 page를 누적 로드한다.
 */
@HiltViewModel
class SearchViewModel
    @Inject
    constructor(
        private val repository: AddressRepository,
        private val historyRepository: SearchHistoryRepository,
        private val analyticsTracker: AnalyticsTracker,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SearchUiState())
        val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

        /**
         * EmptyState 영역에서 노출되는 즐겨찾기·최근 칩 행이다.
         * stateIn으로 hot stream화해 Composable이 중복 collect해도 1번만 dataStore를 읽는다.
         */
        val favorites: StateFlow<List<Address>> =
            historyRepository
                .observeFavorites()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        val recent: StateFlow<List<Address>> =
            historyRepository
                .observeRecent()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        // 자동 검색 대기, 첫 페이지, 다음 페이지는 동시에 진행하지 않는다.
        private var searchJob: Job? = null
        private var debouncing = false

        fun onQueryChange(query: String) {
            if (query == _uiState.value.query) return
            updateInput(_uiState.value.copy(query = query), delayMs = DEBOUNCE_MS)
        }

        fun onSidoChange(sido: Sido?) {
            if (sido == _uiState.value.selectedSido) return
            updateInput(_uiState.value.copy(selectedSido = sido), delayMs = 0)
        }

        private fun updateInput(
            state: SearchUiState,
            delayMs: Long,
        ) {
            if (state.query.trim().length < MIN_QUERY_LEN) {
                searchJob?.cancel()
                debouncing = false
                _uiState.value = state.copy(phase = SearchUiState.Phase.Idle)
            } else {
                runSearch(state, delayMs)
            }
        }

        fun searchNow() {
            val state = _uiState.value
            // Submitting can skip the debounce or retry a failure, but must not replay a completed search.
            if (debouncing || state.phase == SearchUiState.Phase.Idle || state.phase is SearchUiState.Phase.Error) {
                runSearch(state, delayMs = 0)
            }
        }

        suspend fun removeRecent(address: Address) = historyRepository.removeRecent(address)

        fun trackCopy(kind: CopyKind) {
            analyticsTracker.trackCopy(kind)
        }

        fun trackDetailOpen() {
            analyticsTracker.trackDetailOpen()
        }

        /**
         * 리스트 끝에 도달했을 때 다음 page를 fetch한다.
         * 중복 호출 방지: isLoadingMore 상태이거나 hasNext가 false면 즉시 return한다.
         */
        fun loadMore() {
            val current = _uiState.value.phase as? SearchUiState.Phase.Success ?: return
            val query = _uiState.value.query.trim()
            if (!current.hasNext || current.isLoadingMore || query.length < MIN_QUERY_LEN) return

            // 재시도 케이스를 위해 loadMoreError도 함께 reset한다.
            _uiState.value =
                _uiState.value.copy(
                    phase = current.copy(isLoadingMore = true, loadMoreError = null),
                )
            // page 2+도 동일한 sido prefix를 유지해야 한다 (서울 검색의 다음 페이지가 전국으로 섞이면 안 됨).
            val effective = effectiveQuery(query, _uiState.value.selectedSido)
            searchJob =
                viewModelScope.launch {
                    val result = repository.search(effective, page = current.currentPage + 1, pageSize = PAGE_SIZE)
                    ensureActive()
                    val nextPhase = mapLoadMore(result, current)
                    _uiState.value = _uiState.value.copy(phase = nextPhase)
                }
        }

        /**
         * loadMore 결과를 누적 results에 머지한다.
         * 실패 시에도 기존 results를 유지하고 loadMoreError만 설정해 사용자가 보던 결과가 사라지지 않게 한다.
         */
        private fun mapLoadMore(
            result: Result<AddressPage>,
            current: SearchUiState.Phase.Success,
        ): SearchUiState.Phase =
            when (result) {
                is Result.Success -> {
                    val page = result.value
                    current.copy(
                        results = current.results + page.items,
                        currentPage = page.currentPage,
                        hasNext = page.hasNext(PAGE_SIZE),
                        isLoadingMore = false,
                        loadMoreError = null,
                    )
                }
                is Result.Failure ->
                    current.copy(
                        isLoadingMore = false,
                        loadMoreError = result.error,
                    )
            }

        private fun runSearch(
            state: SearchUiState,
            delayMs: Long,
        ) {
            searchJob?.cancel()
            val query = state.query.trim()
            if (query.isEmpty()) {
                _uiState.value = state.copy(phase = SearchUiState.Phase.Idle)
                return
            }
            // 대기 중에도 이전 결과로 다음 페이지를 요청할 수 없도록 즉시 상태를 바꾼다.
            debouncing = delayMs > 0
            _uiState.value = state.copy(phase = SearchUiState.Phase.Loading)
            searchJob =
                viewModelScope.launch {
                    delay(delayMs)
                    debouncing = false
                    analyticsTracker.trackSearchAddress(
                        queryType = query.searchQueryType(),
                        sidoSelected = state.selectedSido != null,
                    )
                    val effective = effectiveQuery(query, state.selectedSido)
                    val result = repository.search(effective, page = 1, pageSize = PAGE_SIZE)
                    ensureActive()
                    val englishSido = state.selectedSido?.takeIf { query.usesKakaoSearch() }
                    val phase = mapFirstPage(result, englishSido)
                    _uiState.value = state.copy(phase = phase)
                    analyticsTracker.trackSearchResult(
                        when (phase) {
                            is SearchUiState.Phase.Success -> SearchOutcome.Success
                            SearchUiState.Phase.Empty -> SearchOutcome.Empty
                            is SearchUiState.Phase.Error -> SearchOutcome.Error
                            else -> return@launch
                        },
                    )
                }
        }

        // 영문 검색은 한글을 붙이면 카카오로 전달되지 않으므로 반환된 주소에서 시·도를 거른다.
        private fun effectiveQuery(
            query: String,
            sido: Sido?,
        ): String =
            when {
                sido == null -> query
                query.isPostalCode() || query.usesKakaoSearch() -> query
                else -> "${sido.apiPrefix} $query"
            }

        private fun String.searchQueryType(): SearchQueryType =
            when {
                isPostalCode() -> SearchQueryType.PostalCode
                usesKakaoSearch() -> SearchQueryType.English
                else -> SearchQueryType.Korean
            }

        /** 첫 page(runSearch) 결과를 매핑한다. accumulated 없이 단순 변환만 한다. */
        private fun mapFirstPage(
            result: Result<AddressPage>,
            englishSido: Sido?,
        ): SearchUiState.Phase =
            when (result) {
                is Result.Success -> {
                    val page = result.value
                    val items =
                        if (englishSido == null) {
                            page.items
                        } else {
                            page.items.filter {
                                it.sido.ifBlank { it.roadAddress.substringBefore(' ') } == englishSido.apiPrefix
                            }
                        }
                    if (items.isEmpty()) {
                        SearchUiState.Phase.Empty
                    } else {
                        SearchUiState.Phase.Success(
                            results = items,
                            currentPage = page.currentPage,
                            hasNext = page.hasNext(PAGE_SIZE),
                        )
                    }
                }
                // AppError 자체를 보존한다 — 사용자 메시지는 Composable에서 stringResource로 매핑.
                is Result.Failure -> SearchUiState.Phase.Error(result.error)
            }

        private companion object {
            // 자동 검색 debounce 시간이다 (한국어 조합 입력을 고려해 700ms로 설정한다).
            const val DEBOUNCE_MS = 700L
            const val MIN_QUERY_LEN = 2

            // 행안부 API 최대 countPerPage는 100이다. 50으로 설정해 네트워크·처리 부담을 줄인다.
            const val PAGE_SIZE = 50

            // WhileSubscribed의 stop timeout — 화면 회전 등 짧은 unsubscribe 시 dataStore 재구독 비용을 회피한다.
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
