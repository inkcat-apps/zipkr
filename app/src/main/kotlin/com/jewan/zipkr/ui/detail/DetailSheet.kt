package com.jewan.zipkr.ui.detail

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.jewan.zipkr.BuildConfig
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.analytics.MapProvider
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.components.CopyBar
import com.jewan.zipkr.ui.components.KakaoMapWebView
import com.jewan.zipkr.ui.components.MapDeepLinkButtons
import com.jewan.zipkr.ui.components.rememberAddressCopy
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val MAP_HEIGHT = 188.dp

/**
 * 주소 카드 탭 시 노출되는 상세 모달 시트이다.
 * 중간 단계를 건너뛰고 풀 높이까지 즉시 확장한다 (시·도 시트와 동일 패턴).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(
    address: Address,
    onDismiss: () -> Unit,
    query: String = "",
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    val onSaveFailure = { Toast.makeText(context, R.string.saved_change_failed, Toast.LENGTH_SHORT).show() }
    // The activity-scoped ViewModel can still hold the previous address on the first frame.
    var coordinatePhase by remember(address.roadAddress) { mutableStateOf<CoordinatePhase>(CoordinatePhase.Loading) }

    LaunchedEffect(address.roadAddress) {
        viewModel.fetchCoordinate(address.roadAddress)
        // v1.1k: 시트 진입을 "최근 본 주소" 누적 시그널로 사용한다.
        viewModel.rememberRecent(address, onSaveFailure)
        viewModel.coordinate.collect { coordinatePhase = it }
    }

    val favorite = remember(viewModel, address) { viewModel.isFavoriteFlow(address) }
    val isFavorite by favorite.collectAsState(initial = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ZipkrSpacing.lg, topEnd = ZipkrSpacing.lg),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { ClickableDragHandle(scope = scope, sheetState = sheetState, onDismiss = onDismiss) },
    ) {
        DetailSheetContent(
            address = address,
            query = query,
            coordinatePhase = coordinatePhase,
            isFavorite = isFavorite,
            onFavoriteToggle = { viewModel.toggleFavorite(address, onSaveFailure) },
            onRetry = { viewModel.fetchCoordinate(address.roadAddress) },
            onCopied = viewModel::trackCopy,
            onMapSelected = viewModel::trackMapSelected,
        )
    }
}

/**
 * 드래그 핸들 영역 가로 전체를 클릭 가능하게 wrap한다.
 * 사용자가 핸들 또는 그 주변을 톡 누르면 시트가 부드럽게 닫힌다 — 위로 스와이프 외에 빠른 dismiss 경로 제공.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClickableDragHandle(
    scope: CoroutineScope,
    sheetState: SheetState,
    onDismiss: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = stringResource(R.string.detail_close),
                    interactionSource = interactionSource,
                    // ripple 없이 — 핸들 자체의 시각만 유지한다.
                    indication = null,
                ) {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) onDismiss()
                    }
                },
    ) {
        BottomSheetDefaults.DragHandle()
    }
}

@Composable
private fun DetailSheetContent(
    address: Address,
    query: String,
    coordinatePhase: CoordinatePhase,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onRetry: () -> Unit,
    onCopied: (CopyKind) -> Unit,
    onMapSelected: (MapProvider) -> Unit,
) {
    val copy = rememberAddressCopy(address, onCopied)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = ZipkrSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        DetailHeader(
            copy = copy,
            query = query,
            isFavorite = isFavorite,
            onFavoriteToggle = onFavoriteToggle,
        )
        Surface(
            modifier = Modifier.padding(horizontal = ZipkrSpacing.md),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            CopyBar(copy)
        }
        MapArea(phase = coordinatePhase, onRetry = onRetry)
        MapDeepLinkButtons(
            coord = (coordinatePhase as? CoordinatePhase.Success)?.coordinate,
            address = address.roadAddress,
            onMapSelected = onMapSelected,
            modifier = Modifier.padding(horizontal = ZipkrSpacing.md),
        )
    }
}

@Composable
private fun MapArea(
    phase: CoordinatePhase,
    onRetry: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(MAP_HEIGHT)
                .padding(horizontal = ZipkrSpacing.md),
    ) {
        when (phase) {
            CoordinatePhase.Loading -> MapPlaceholder { CircularProgressIndicator() }
            is CoordinatePhase.Success ->
                key(phase.coordinate) {
                    var failed by remember { mutableStateOf(false) }
                    if (BuildConfig.KAKAO_JS_KEY.isBlank()) {
                        MapFailure(onRetry = null)
                    } else if (failed) {
                        MapFailure(onRetry = { failed = false })
                    } else {
                        KakaoMapWebView(
                            coord = phase.coordinate,
                            jsKey = BuildConfig.KAKAO_JS_KEY,
                            onFailure = { failed = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            is CoordinatePhase.Failure -> MapFailure(onRetry = onRetry)
        }
    }
}

@Composable
private fun MapFailure(onRetry: (() -> Unit)?) {
    MapPlaceholder {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.map_load_failed),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.map_load_retry))
                }
            }
        }
    }
}

@Composable
private fun MapPlaceholder(content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
