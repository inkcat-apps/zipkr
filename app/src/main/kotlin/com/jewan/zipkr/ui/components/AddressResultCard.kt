package com.jewan.zipkr.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.ui.theme.ZipkrTheme
import com.jewan.zipkr.util.highlightQuery

private val ZIP_SIZE = 32.sp
private val CARD_VPAD = 10.dp
private const val COPY_BG_ALPHA = 0.2f

@Composable
fun AddressResultCard(
    address: Address,
    query: String,
    onCardClick: () -> Unit,
    onCopied: (CopyKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = rememberAddressCopy(address, onCopied)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.result_map_action), onClick = onCardClick)
                    .padding(horizontal = ZipkrSpacing.md, vertical = CARD_VPAD),
            verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs),
        ) {
            AddressLine(copy, CopyField.Road, query)
            AddressLine(copy, CopyField.Jibun, query)
            PostalText(copy)
            AddressLine(copy, CopyField.English, query)
        }
        HorizontalDivider()
        CopyBar(copy)
    }
}

@Composable
internal fun AddressLine(
    copy: AddressCopy,
    field: CopyField,
    query: String,
) {
    val text = field.value(copy.address)
    if (text.isBlank()) return
    val colors = MaterialTheme.colorScheme
    val road = field == CopyField.Road
    val style = if (road) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val copied = copy.copied == field
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val highlight =
        SpanStyle(
            color = if (copied) colors.onSurface else colors.primary,
            fontWeight = FontWeight.Bold,
        )
    Text(
        text = highlightQuery(text, query, highlight),
        modifier = Modifier.padding(vertical = 2.dp).copyHighlight(copied) { layout },
        onTextLayout = { layout = it },
        style = style,
        fontWeight = if (road) FontWeight.SemiBold else FontWeight.Normal,
        color = if (road || copied) colors.onSurface else colors.onSurfaceVariant,
    )
}

@Composable
internal fun PostalText(
    copy: AddressCopy,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val copied = copy.copied == CopyField.Zip
    Text(
        text = copy.address.zipCode,
        modifier = modifier.copyHighlight(copied),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = if (large) 36.sp else ZIP_SIZE),
        fontFamily = ZipkrMono,
        fontWeight = if (copied) FontWeight.ExtraBold else FontWeight.Bold,
        letterSpacing = 2.sp,
        color = if (copied) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun Modifier.copyHighlight(
    copied: Boolean,
    textLayout: () -> TextLayoutResult? = { null },
): Modifier {
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = COPY_BG_ALPHA)
    val color by animateColorAsState(if (copied) tint else Color.Transparent, label = "copy")
    return wrapContentWidth(Alignment.Start).drawBehind {
        if (color.alpha == 0f) return@drawBehind
        val layout = textLayout()
        val horizontal = 6.dp.toPx()
        val vertical = 2.dp.toPx()
        // Draw once so overlapping lines keep the same tint.
        val path = Path()
        repeat(layout?.lineCount ?: 1) { line ->
            path.addRoundRect(
                RoundRect(
                    left = (layout?.getLineLeft(line) ?: 0f) - horizontal,
                    top = (layout?.getLineTop(line) ?: 0f) - vertical,
                    right = (layout?.getLineRight(line) ?: size.width) + horizontal,
                    bottom = (layout?.getLineBottom(line) ?: size.height) + vertical,
                    cornerRadius = CornerRadius(6.dp.toPx()),
                ),
            )
        }
        drawPath(path, color)
    }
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
            onCopied = {},
        )
    }
}
