package com.jewan.zipkr.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.data.isPostalCode
import com.jewan.zipkr.ui.components.copyAddressText
import com.jewan.zipkr.ui.theme.ZipkrSpacing

internal fun Address.roadWithPostalCode(): String? =
    if (zipCode.isPostalCode() && roadAddress.isNotBlank()) "(${zipCode.trim()}) ${roadAddress.trim()}" else null

internal fun Address.internationalAddress(): String? {
    if (!zipCode.isPostalCode() || englishAddress.isBlank()) return null
    return "${englishAddress.trim()} ${zipCode.trim()}\nREPUBLIC OF KOREA"
}

@Composable
internal fun ShippingActions(address: Address) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = ZipkrSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        ShippingCopyButton(
            title = stringResource(R.string.detail_copy_combined),
            label = stringResource(R.string.copy_road_label),
            text = address.roadWithPostalCode(),
            modifier = Modifier.weight(1f),
        )
        ShippingCopyButton(
            title = stringResource(R.string.detail_copy_international),
            label = stringResource(R.string.copy_english_label),
            text = address.internationalAddress(),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ShippingCopyButton(
    title: String,
    label: String,
    text: String?,
    modifier: Modifier,
) {
    val view = LocalView.current
    OutlinedButton(
        onClick = { if (text != null) copyAddressText(view, label, text) },
        modifier = modifier,
        enabled = text != null,
        shape = RoundedCornerShape(ZipkrSpacing.sm),
        contentPadding = PaddingValues(ZipkrSpacing.sm),
    ) {
        Text(title, textAlign = TextAlign.Center)
    }
}
