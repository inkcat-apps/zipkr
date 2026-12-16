package com.jewan.zipkr.ui.components

import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.util.copyToClipboard
import com.jewan.zipkr.util.lightHaptic

private const val ZIP_WEIGHT = 1.4f
private const val ROAD_WEIGHT = 1.2f
private const val ROAD_TINT_ALPHA = 0.08f
private val SINGLE_ROW_WIDTH = 290.dp
private val MIN_TOUCH_HEIGHT = 48.dp
private val LABEL_SIZE = 13.sp

internal fun copyAddressText(
    view: View,
    label: String,
    text: String,
) {
    val context = view.context
    context.copyToClipboard(label, text)
    view.lightHaptic()
    // Android 13부터 시스템이 복사를 직접 안내한다.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, context.getString(R.string.copy_toast, label), Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun CopyBar(
    address: Address,
    onCopyPostalCode: () -> Unit,
    onCopied: (CopyField) -> Unit,
) {
    val view = LocalView.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Large sp values scale differently from labels on Android 14 and later.
        val compact = maxWidth < SINGLE_ROW_WIDTH * LocalDensity.current.fontScale
        val columns = if (compact) 2 else CopyField.entries.size
        Column {
            CopyField.entries.chunked(columns).forEachIndexed { index, fields ->
                if (index > 0) HorizontalDivider()
                CopyRow(fields, address) { field, label ->
                    copyAddressText(view, label, field.value(address))
                    if (field == CopyField.Zip) onCopyPostalCode()
                    onCopied(field)
                }
            }
        }
    }
}

@Composable
private fun CopyRow(
    fields: List<CopyField>,
    address: Address,
    onClick: (CopyField, String) -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        fields.forEach { field ->
            val label = stringResource(field.label)
            val weight =
                when (field) {
                    CopyField.Zip -> ZIP_WEIGHT
                    CopyField.Road -> ROAD_WEIGHT
                    else -> 1f
                }
            if (field == CopyField.Jibun) VerticalDivider()
            CopyButton(
                field = field,
                action = stringResource(R.string.result_copy_action, label),
                enabled = field.value(address).isNotBlank(),
                modifier = Modifier.weight(weight),
                onClick = { onClick(field, label) },
            )
        }
    }
}

@Composable
private fun CopyButton(
    field: CopyField,
    action: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background =
        when (field) {
            CopyField.Zip -> colors.primary
            CopyField.Road -> colors.primary.copy(alpha = ROAD_TINT_ALPHA)
            else -> Color.Transparent
        }
    val foreground =
        when {
            !enabled -> colors.outline
            field == CopyField.Zip -> colors.onPrimary
            field == CopyField.Road -> colors.primary
            else -> colors.onSurfaceVariant
        }
    Row(
        modifier =
            modifier
                .fillMaxHeight()
                .background(background)
                .clickable(enabled = enabled, onClickLabel = action, role = Role.Button, onClick = onClick)
                .heightIn(min = MIN_TOUCH_HEIGHT)
                .padding(vertical = ZipkrSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (field == CopyField.Zip) {
            Icon(Icons.Outlined.ContentCopy, null, Modifier.size(ZipkrSpacing.md), tint = foreground)
        }
        Text(
            text = stringResource(field.shortLabel),
            color = foreground,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            fontSize = LABEL_SIZE,
            textAlign = TextAlign.Center,
        )
    }
}
