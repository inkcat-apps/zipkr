package com.jewan.zipkr.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.data.isPostalCode
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.ui.theme.ZipkrTheme
import com.jewan.zipkr.util.highlightQuery
import kotlinx.coroutines.delay

private val ZIP_SIZE = 26.sp
private val COMPACT_ZIP_SIZE = 16.sp
private val ROAD_FOCUS_SIZE = 18.sp
private val CARD_VPAD = 12.dp
private const val HIGHLIGHT_DURATION_MS = 1200L
private const val HIGHLIGHT_BG_ALPHA = 0.14f

@Composable
fun AddressResultCard(
    address: Address,
    query: String,
    onCardClick: () -> Unit,
    onCopyPostalCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastCopied by remember(address) { mutableStateOf<CopyField?>(null) }
    LaunchedEffect(lastCopied) {
        if (lastCopied != null) {
            delay(HIGHLIGHT_DURATION_MS)
            lastCopied = null
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        val mapLabel = stringResource(R.string.result_map_action)
        val byPostalCode = query.isPostalCode()
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = mapLabel, onClick = onCardClick)
                    .padding(horizontal = ZipkrSpacing.md, vertical = CARD_VPAD),
            verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs),
        ) {
            PostalHeader(address.zipCode, mapLabel, byPostalCode, lastCopied == CopyField.Zip)
            AddressLines(address, query, byPostalCode, lastCopied)
        }
        HorizontalDivider()
        CopyBar(address, onCopyPostalCode) { lastCopied = it }
    }
}

@Composable
private fun PostalHeader(
    zipCode: String,
    mapLabel: String,
    compact: Boolean,
    copied: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val size = if (compact) COMPACT_ZIP_SIZE else ZIP_SIZE
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = zipCode,
            modifier = Modifier.copyHighlight(copied),
            fontSize = size,
            lineHeight = size,
            fontFamily = ZipkrMono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.primary,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs),
        ) {
            Icon(Icons.Outlined.Place, null, Modifier.size(ZipkrSpacing.md), tint = colors.onSurfaceVariant)
            Text(mapLabel, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun AddressLines(
    address: Address,
    query: String,
    byPostalCode: Boolean,
    lastCopied: CopyField?,
) {
    val colors = MaterialTheme.colorScheme
    val highlightStyle = SpanStyle(color = colors.primary, fontWeight = FontWeight.Bold)
    val title = MaterialTheme.typography.titleMedium
    Text(
        text = highlightQuery(address.roadAddress, query, highlightStyle),
        modifier = Modifier.copyHighlight(lastCopied == CopyField.Road),
        style = title,
        fontSize = if (byPostalCode) ROAD_FOCUS_SIZE else title.fontSize,
        fontWeight = FontWeight.Bold,
        color = colors.onSurface,
    )
    if (address.jibunAddress.isNotBlank()) {
        Text(
            text = highlightQuery(address.jibunAddress, query, highlightStyle),
            modifier = Modifier.copyHighlight(lastCopied == CopyField.Jibun),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
    if (address.englishAddress.isNotBlank()) {
        Text(
            text = address.englishAddress,
            modifier = Modifier.copyHighlight(lastCopied == CopyField.English),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun Modifier.copyHighlight(copied: Boolean): Modifier {
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = HIGHLIGHT_BG_ALPHA)
    val color by animateColorAsState(if (copied) tint else Color.Transparent, label = "copy")
    return background(color, MaterialTheme.shapes.extraSmall)
}

@Preview(showBackground = true)
@Composable
private fun AddressResultCardPreview() {
    ZipkrTheme {
        AddressResultCard(
            address =
                Address(
                    zipCode = "06234",
                    roadAddress = "서울특별시 강남구 테헤란로 123",
                    jibunAddress = "역삼동 736-1",
                    englishAddress = "123, Teheran-ro, Gangnam-gu, Seoul",
                    buildingName = "",
                    sido = "",
                    sigungu = "",
                    eupmyeondong = "",
                ),
            query = "테헤란",
            onCardClick = {},
            onCopyPostalCode = {},
        )
    }
}
