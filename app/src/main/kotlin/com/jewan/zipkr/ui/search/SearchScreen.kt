package com.jewan.zipkr.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jewan.zipkr.BuildConfig
import com.jewan.zipkr.R
import com.jewan.zipkr.ads.AdBanner
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.data.ApiErrorKind
import com.jewan.zipkr.data.AppError
import com.jewan.zipkr.data.SavedFavorite
import com.jewan.zipkr.data.isPostalCode
import com.jewan.zipkr.ui.components.EmptyState
import com.jewan.zipkr.ui.components.ErrorView
import com.jewan.zipkr.ui.components.HistoryFavoritesPanel
import com.jewan.zipkr.ui.components.SavedActions
import com.jewan.zipkr.ui.components.SidoAnchor
import com.jewan.zipkr.ui.components.SidoSelectorSheet
import com.jewan.zipkr.ui.components.rememberSavedActions
import com.jewan.zipkr.ui.detail.DetailSheet
import com.jewan.zipkr.ui.theme.ZipkrSpacing

private val SEARCH_BAR_RADIUS = 14.dp

/**
 * 검색 메인 화면이다.
 * - 진입 시 입력창 자동 포커스 + 키보드 자동 표시 (즉시성).
 * - 검색 결과와 상세 화면에서 같은 복사 버튼을 사용한다.
 * - 리스트 끝 도달 시 무한 스크롤로 다음 page를 자동 fetch한다.
 * - 카드 탭 시 DetailSheet 모달을 띄운다 (네비 없이 화면 내부 sheet 패턴).
 */
@Composable
fun SearchScreen(viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val input = LocalInputModeManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // 시트 열림 상태는 순수 UI라 ViewModel이 아닌 화면 내 saveable로 관리한다 (Address는 @Parcelize).
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var detailSheetAddress by rememberSaveable { mutableStateOf<Address?>(null) }

    val host = remember { SnackbarHostState() }
    val callbacks =
        rememberSearchCallbacks(
            onCardClick = {
                focusManager.clearFocus()
                detailSheetAddress = it
            },
            viewModel = viewModel,
            saved = rememberSavedActions(viewModel, host),
            onOpenSheet = {
                focusManager.clearFocus()
                sheetOpen = true
            },
            onSubmitExtra = {
                if (input.inputMode == InputMode.Touch) focusManager.clearFocus()
                keyboard?.hide()
            },
        )

    Scaffold(
        snackbarHost = { SnackbarHost(host, modifier = Modifier.imePadding()) },
    ) { padding ->
        SearchScreenContent(
            state = state,
            favorites = favorites,
            recent = recent,
            callbacks = callbacks,
            contentPadding = padding,
        )
    }

    SearchOverlays(
        state = state,
        sheetOpen = sheetOpen,
        detailAddress = detailSheetAddress,
        onSidoSelect = viewModel::onSidoChange,
        onSidoDismiss = { sheetOpen = false },
        onDetailDismiss = { detailSheetAddress = null },
    )
}

/**
 * 시·도 선택 시트와 상세 시트 두 모달을 묶은 overlay layer이다.
 * SearchScreen 본체 길이를 50 lines 이내로 유지하기 위해 분리했다.
 */
@Composable
private fun SearchOverlays(
    state: SearchUiState,
    sheetOpen: Boolean,
    detailAddress: Address?,
    onSidoSelect: (com.jewan.zipkr.data.Sido?) -> Unit,
    onSidoDismiss: () -> Unit,
    onDetailDismiss: () -> Unit,
) {
    if (sheetOpen) {
        SidoSelectorSheet(
            selected = state.selectedSido,
            onSelect = onSidoSelect,
            onDismiss = onSidoDismiss,
        )
    }
    detailAddress?.let { addr ->
        DetailSheet(
            address = addr,
            onDismiss = onDetailDismiss,
            query = state.query,
        )
    }
}

@Composable
private fun SearchScreenContent(
    state: SearchUiState,
    favorites: List<SavedFavorite>,
    recent: List<Address>,
    callbacks: SearchCallbacks,
    contentPadding: PaddingValues,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = ZipkrSpacing.md, vertical = ZipkrSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        SearchHeader(state, callbacks.onOpenSheet)
        SearchBar(
            query = state.query,
            onQueryChange = callbacks.onQueryChange,
            onSearch = callbacks.onSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
        // SearchBody가 fillMaxSize인 EmptyState 등을 가질 수 있어 weight(1f)로 영역 보장한다.
        // 그래야 마지막 자식 AdBanner가 바닥에 고정되어 그려진다.
        Box(modifier = Modifier.weight(1f)) {
            SearchBody(
                state = state,
                favorites = favorites,
                recent = recent,
                callbacks = callbacks,
            )
        }
        AdBanner()
    }
}

@Composable
private fun rememberSearchCallbacks(
    onCardClick: (Address) -> Unit,
    viewModel: SearchViewModel,
    saved: SavedActions,
    onOpenSheet: () -> Unit,
    onSubmitExtra: () -> Unit,
): SearchCallbacks =
    remember(onCardClick, viewModel, saved, onOpenSheet, onSubmitExtra) {
        SearchCallbacks(
            onQueryChange = viewModel::onQueryChange,
            onSubmit = {
                viewModel.searchNow()
                onSubmitExtra()
            },
            onCopyPostalCode = viewModel::trackCopyPostalCode,
            onCardClick = onCardClick,
            onRetry = viewModel::searchNow,
            onLoadMore = viewModel::loadMore,
            onOpenSheet = onOpenSheet,
            saved = saved,
            onResetRegion = { viewModel.onSidoChange(null) },
        )
    }

/**
 * 빈 결과 패널이다. 우편번호(5자리 숫자) 검색이면 "해당 우편번호의 주소가 없어요"로 분기해
 * 사용자 의도에 맞는 메시지를 노출한다.
 */
@Composable
private fun EmptyResultPanel(
    query: String,
    onResetRegion: (() -> Unit)?,
) {
    val isZipQuery = query.isPostalCode()
    val titleRes = if (isZipQuery) R.string.empty_zip_results_title else R.string.empty_results_title
    val descRes = if (isZipQuery) R.string.empty_zip_results_description else R.string.empty_results_description
    EmptyState(
        title = stringResource(titleRes),
        description = stringResource(descRes),
        onResetRegion = onResetRegion,
    )
}

/**
 * AppError type을 strings.xml 리소스 키로 매핑한다.
 * ViewModel은 type만 보내고, 본 함수에서 사용자 가시 문자열을 결정해 i18n 시 strings-en.xml 추가만으로 EN 대응이 끝난다.
 */
internal fun errorMessageRes(error: AppError): Int =
    when (error) {
        is AppError.Network -> R.string.error_network
        is AppError.Unknown -> R.string.error_unknown
        is AppError.ApiBadResponse -> apiBadResponseMessageRes(error)
    }

private fun apiBadResponseMessageRes(error: AppError.ApiBadResponse): Int =
    when (error.kind) {
        ApiErrorKind.AUTH -> R.string.error_auth
        ApiErrorKind.TOO_BROAD -> R.string.error_query_too_broad
        ApiErrorKind.TOO_SHORT -> R.string.error_query_too_short
        ApiErrorKind.NUMERIC_ONLY -> R.string.error_numeric_only
        ApiErrorKind.INVALID_QUERY -> R.string.error_invalid_query
        ApiErrorKind.EMPTY -> R.string.error_empty_query
        ApiErrorKind.PATH -> R.string.error_path
        ApiErrorKind.OTHER -> R.string.error_api
    }

@Composable
private fun SearchHeader(
    state: SearchUiState,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        Icon(
            Icons.Rounded.Mail,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (state.query.isPostalCode()) {
            Text(
                stringResource(R.string.postal_nationwide),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            SidoAnchor(selected = state.selectedSido, onOpen = onOpen)
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Scaffold composes its content during layout. Request focus only once the field is attached.
    LaunchedEffect(Unit) {
        if (query.isNotEmpty()) {
            keyboard?.hide()
        } else if (!BuildConfig.STORE_SCREENSHOTS) {
            focus.requestFocus()
            keyboard?.show()
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(stringResource(R.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        singleLine = true,
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        shape = RoundedCornerShape(SEARCH_BAR_RADIUS),
        modifier = modifier.focusRequester(focus),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onQueryChange("")
                        focus.requestFocus()
                        keyboard?.show()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.clear_query_action),
                    )
                }
            }
        },
    )
}

/**
 * 화면 액션 콜백 묶음이다.
 * 헌법 §1.7 인자 4개 룰을 만족하기 위해 data class로 묶고, 각 자식 컴포저블이 필요한 것만 사용한다.
 */
private data class SearchCallbacks(
    val onQueryChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onCopyPostalCode: () -> Unit,
    val onCardClick: (Address) -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onOpenSheet: () -> Unit,
    val saved: SavedActions,
    val onResetRegion: () -> Unit,
)

@Composable
private fun SearchBody(
    state: SearchUiState,
    favorites: List<SavedFavorite>,
    recent: List<Address>,
    callbacks: SearchCallbacks,
) {
    val query = state.query
    when (val phase = state.phase) {
        SearchUiState.Phase.Idle ->
            if (favorites.isNotEmpty() || recent.isNotEmpty()) {
                HistoryFavoritesPanel(
                    actions = callbacks.saved,
                    favorites = favorites,
                    recent = recent,
                    onAddressClick = callbacks.onCardClick,
                )
            } else {
                EmptyState(
                    title = stringResource(R.string.empty_title),
                    description = stringResource(R.string.empty_description),
                )
            }
        SearchUiState.Phase.Loading ->
            // 매 입력마다 큰 스켈레톤 카드가 깜빡이면 노이즈가 된다. 작은 스피너로 대체한다.
            Column(
                modifier = Modifier.fillMaxWidth().padding(ZipkrSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
        SearchUiState.Phase.Empty ->
            EmptyResultPanel(
                query = query,
                onResetRegion = callbacks.onResetRegion.takeIf { state.selectedSido != null && !query.isPostalCode() },
            )
        is SearchUiState.Phase.Error ->
            ErrorView(
                message = stringResource(errorMessageRes(phase.error)),
                onRetry = callbacks.onRetry.takeIf { phase.error.canRetry },
            )
        is SearchUiState.Phase.Success ->
            SearchResultsList(
                phase = phase,
                query = query,
                onCopyPostalCode = callbacks.onCopyPostalCode,
                onCardClick = callbacks.onCardClick,
                onLoadMore = callbacks.onLoadMore,
            )
    }
}
