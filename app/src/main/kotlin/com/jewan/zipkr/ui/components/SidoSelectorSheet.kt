package com.jewan.zipkr.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Sido
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import kotlinx.coroutines.launch

// 시트 시각 토큰 — 차분한 minimal 톤
private val SHEET_HPAD = 20.dp
private val SHEET_TOP_PAD = 4.dp
private val SHEET_BOTTOM_PAD = 28.dp
private val GRID_GAP = 8.dp
private const val GRID_COLUMNS = 4
private val CHIP_HEIGHT = 48.dp

private val CHIP_RADIUS = 12.dp

/** 한 지역만 선택하며, 선택한 지역을 다시 누르면 전국으로 돌아간다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SidoSelectorSheet(
    selected: Sido?,
    onSelect: (Sido?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()

    val selectAndClose: (Sido?) -> Unit = { sido ->
        scope.launch {
            sheetState.hide()
            onSelect(sido)
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ZipkrSpacing.lg, topEnd = ZipkrSpacing.lg),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SHEET_HPAD)
                    .padding(top = SHEET_TOP_PAD, bottom = SHEET_BOTTOM_PAD),
        ) {
            SheetHeader(
                showReset = selected != null,
                onReset = { selectAndClose(null) },
            )
            SheetGrid(selected = selected, onSelect = selectAndClose)
        }
    }
}

@Composable
private fun SheetHeader(
    showReset: Boolean,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = ZipkrSpacing.xs, vertical = ZipkrSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.sido_sheet_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (showReset) {
            Text(
                text = stringResource(R.string.sido_sheet_reset),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .clickable(onClick = onReset)
                        .padding(horizontal = ZipkrSpacing.sm, vertical = ZipkrSpacing.xs),
            )
        }
    }
}

@Composable
private fun SheetGrid(
    selected: Sido?,
    onSelect: (Sido?) -> Unit,
) {
    val labels = Sido.ORDERED.associateWith { it.label() }
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    val widest = labels.values.maxOf { measurer.measure(it, style).size.width }
    val minWidth = with(LocalDensity.current) { widest.toDp() } + ZipkrSpacing.xs * 2
    BoxWithConstraints {
        val columns = ((maxWidth + GRID_GAP) / (minWidth + GRID_GAP)).toInt().coerceIn(1, GRID_COLUMNS)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            verticalArrangement = Arrangement.spacedBy(GRID_GAP),
            horizontalArrangement = Arrangement.spacedBy(GRID_GAP),
            contentPadding = PaddingValues(top = ZipkrSpacing.xs, bottom = ZipkrSpacing.xs),
        ) {
            items(items = Sido.ORDERED, key = { it.name }) { sido ->
                SidoCellChip(
                    label = labels.getValue(sido),
                    isActive = selected == sido,
                    onClick = { onSelect(if (selected == sido) null else sido) },
                )
            }
        }
    }
}

@Composable
private fun SidoCellChip(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isActive,
        onClick = onClick,
        shape = RoundedCornerShape(CHIP_RADIUS),
        color = if (isActive) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (isActive) colors.onPrimary else colors.onSurface,
        modifier = Modifier.heightIn(min = CHIP_HEIGHT),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = ZipkrSpacing.xs),
        ) {
            Text(
                text = label,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
