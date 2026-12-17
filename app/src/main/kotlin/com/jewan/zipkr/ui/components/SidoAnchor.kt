package com.jewan.zipkr.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Sido
import com.jewan.zipkr.ui.theme.SearchFieldShape
import com.jewan.zipkr.ui.theme.ZipkrSpacing

private val ANCHOR_PADDING = 14.dp
private val MAX_ANCHOR_WIDTH = 120.dp
private val ARROW_SIZE = 16.dp

@Composable
fun SidoAnchor(
    selected: Sido?,
    nationwide: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val label = selected?.label() ?: stringResource(R.string.sido_anchor_default)
    val labelStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
    val nationwideLabel = stringResource(R.string.postal_nationwide)
    val measurer = rememberTextMeasurer()
    // Reserve the same space before and after the fifth digit, including large fonts.
    val statusStyle = MaterialTheme.typography.bodyMedium
    val labelWidth = measurer.measure(label, labelStyle).size.width
    val statusWidth = measurer.measure(nationwideLabel, statusStyle).size.width
    val trigger = with(LocalDensity.current) { labelWidth.toDp() } + ZipkrSpacing.xs + ARROW_SIZE
    val padding = if (trigger + ANCHOR_PADDING * 2 > MAX_ANCHOR_WIDTH) ZipkrSpacing.xs else ANCHOR_PADDING
    val status = with(LocalDensity.current) { statusWidth.toDp() }
    val width = maxOf(trigger + padding * 2, status).coerceAtMost(MAX_ANCHOR_WIDTH)
    val anchor = modifier.width(width).heightIn(min = 56.dp)
    val autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelStyle.fontSize)
    if (nationwide) {
        Text(
            nationwideLabel,
            modifier = anchor.wrapContentSize(),
            style = statusStyle,
            maxLines = 1,
            autoSize = autoSize,
            color = colors.onSurfaceVariant,
        )
        return
    }
    Surface(
        onClick = onOpen,
        shape = SearchFieldShape,
        border = if (selected == null) BorderStroke(1.dp, colors.outline) else null,
        color = if (selected == null) Color.Transparent else colors.primary,
        contentColor = if (selected == null) colors.onSurface else colors.onPrimary,
        modifier = anchor,
    ) {
        RegionLabel(label, labelStyle, autoSize, padding)
    }
}

@Composable
private fun RegionLabel(
    label: String,
    style: TextStyle,
    autoSize: TextAutoSize,
    padding: Dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs, Alignment.CenterHorizontally),
        modifier = Modifier.padding(horizontal = padding),
    ) {
        Text(
            label,
            style = style,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            autoSize = autoSize,
        )
        Icon(
            imageVector = Icons.Outlined.ExpandMore,
            contentDescription = stringResource(R.string.sido_anchor_action),
            modifier = Modifier.size(ARROW_SIZE),
        )
    }
}
