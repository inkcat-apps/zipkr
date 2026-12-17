package com.jewan.zipkr.ui.components

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.util.copyToClipboard
import com.jewan.zipkr.util.lightHaptic
import kotlinx.coroutines.delay

private const val PRIMARY_WEIGHT = 1.4f
private const val ROAD_TINT_ALPHA = 0.08f
private val SINGLE_ROW_WIDTH = 290.dp
private val MIN_TOUCH_HEIGHT = 48.dp
private val LABEL_SIZE = 13.sp

private val COPY_ICON_SIZE = 16.dp
private const val FEEDBACK_MS = 1600L

internal class AddressCopy(
    val address: Address,
    val copied: CopyField?,
    val onCopy: (CopyField) -> Unit,
)

// A second tap on the same field restarts the confirmation timer.
private class CopyEvent(
    val owner: Any,
    val field: CopyField,
)

private val LocalCopyEvent = staticCompositionLocalOf<MutableState<CopyEvent?>?> { null }

@Composable
internal fun CopyFeedbackHost(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCopyEvent provides rememberCopyEvent(), content = content)
}

@Composable
private fun rememberCopyEvent(): MutableState<CopyEvent?> {
    val state = remember { mutableStateOf<CopyEvent?>(null) }
    val current = state.value
    LaunchedEffect(current) {
        if (current != null) {
            delay(FEEDBACK_MS)
            if (state.value === current) state.value = null
        }
    }
    return state
}

@Composable
internal fun rememberAddressCopy(
    address: Address,
    onCopied: (CopyKind) -> Unit,
): AddressCopy {
    val view = LocalView.current
    // A result and its detail sheet can show the same address at the same time.
    val owner = remember(address) { Any() }
    var event by LocalCopyEvent.current ?: rememberCopyEvent()
    val copied = event?.takeIf { it.owner === owner }?.field
    return AddressCopy(address, copied) { field ->
        val context = view.context
        val label = context.getString(field.label)
        val value = field.value(address)
        if (value.isNotBlank() && context.copyToClipboard(label, value)) {
            event = CopyEvent(owner, field)
            view.lightHaptic()
            onCopied(field.kind)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, context.getString(R.string.copy_toast, label), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun Modifier.copyField(
    copy: AddressCopy,
    field: CopyField,
): Modifier {
    val action = stringResource(R.string.result_copy_action, stringResource(field.label))
    val copied = stringResource(R.string.result_copied)
    return this
        .semantics { if (copy.copied == field) stateDescription = copied }
        .clickable(
            enabled = field.value(copy.address).isNotBlank(),
            onClickLabel = action,
            role = Role.Button,
        ) { copy.onCopy(field) }
}

@Composable
internal fun CopyBar(copy: AddressCopy) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Large sp values scale differently from labels on Android 14 and later.
        val compact = maxWidth < SINGLE_ROW_WIDTH * LocalDensity.current.fontScale
        val columns = if (compact) 2 else CopyField.entries.size
        Column {
            CopyField.entries.chunked(columns).forEachIndexed { index, fields ->
                if (index > 0) HorizontalDivider()
                CopyRow(fields, copy)
            }
        }
    }
}

@Composable
private fun CopyRow(
    fields: List<CopyField>,
    copy: AddressCopy,
) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        fields.forEachIndexed { index, field ->
            val weight =
                when (field) {
                    CopyField.Road, CopyField.Zip -> PRIMARY_WEIGHT
                    else -> 1f
                }
            if (index > 0 && field != CopyField.Zip) VerticalDivider()
            CopyButton(
                field = field,
                copy = copy,
                modifier = Modifier.weight(weight),
            )
        }
    }
}

@Composable
private fun CopyButton(
    field: CopyField,
    copy: AddressCopy,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val selected = field == (copy.copied ?: CopyField.Zip)
    val background =
        when {
            selected -> colors.primary
            field == CopyField.Road -> colors.primary.copy(alpha = ROAD_TINT_ALPHA)
            else -> Color.Transparent
        }
    val foreground =
        when {
            field.value(copy.address).isBlank() -> colors.outline
            selected -> colors.onPrimary
            else -> colors.primary
        }
    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .background(background)
                .copyField(copy, field)
                .heightIn(min = MIN_TOUCH_HEIGHT)
                .padding(vertical = ZipkrSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        CopyLabel(field, foreground, copy.copied == field)
    }
}

@Composable
private fun CopyLabel(
    field: CopyField,
    color: Color,
    copied: Boolean,
) {
    val zip = field == CopyField.Zip
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs),
    ) {
        if (zip || copied) {
            Icon(
                if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(COPY_ICON_SIZE),
                tint = color,
            )
        }
        Text(
            text = stringResource(field.shortLabel),
            color = color,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (copied) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = LABEL_SIZE,
            maxLines = 1,
            autoSize = if (copied) TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = LABEL_SIZE) else null,
            textAlign = TextAlign.Center,
        )
    }
}
