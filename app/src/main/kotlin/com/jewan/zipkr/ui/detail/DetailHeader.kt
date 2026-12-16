package com.jewan.zipkr.ui.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.components.CopyField
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.util.highlightQuery

private val ZIP_JUMBO_SIZE = 32.sp
private val ZIP_JUMBO_TRACKING = 1.sp
private const val HIGHLIGHT_TRANSITION_MS = 220
private const val HIGHLIGHT_BG_ALPHA = 0.18f
private const val HIGHLIGHT_SCALE = 1.04f

@Composable
fun DetailHeader(
    address: Address,
    modifier: Modifier = Modifier,
    query: String = "",
    lastCopied: CopyField? = null,
    isFavorite: Boolean = false,
    onFavoriteToggle: (() -> Unit)? = null,
) {
    val brand = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val roadColor by highlightColor(lastCopied == CopyField.Road, brand, onSurface)
    val jibunColor by highlightColor(lastCopied == CopyField.Jibun, brand, onSurfaceVariant)
    val englishColor by highlightColor(lastCopied == CopyField.English, brand, onSurfaceVariant)

    Column(
        modifier = modifier.padding(horizontal = ZipkrSpacing.md, vertical = ZipkrSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs),
    ) {
        DetailHeaderBody(
            address = address,
            query = query,
            lastCopied = lastCopied,
            brand = brand,
            roadColor = roadColor,
            jibunColor = jibunColor,
            englishColor = englishColor,
            isFavorite = isFavorite,
            onFavoriteToggle = onFavoriteToggle,
        )
    }
}

@Composable
private fun DetailHeaderBody(
    address: Address,
    query: String,
    lastCopied: CopyField?,
    brand: Color,
    roadColor: Color,
    jibunColor: Color,
    englishColor: Color,
    isFavorite: Boolean,
    onFavoriteToggle: (() -> Unit)?,
) {
    val highlightStyle = SpanStyle(color = brand, fontWeight = FontWeight.SemiBold)
    ZipRow(
        address = address,
        zipHighlighted = lastCopied == CopyField.Zip,
        brand = brand,
        isFavorite = isFavorite,
        onFavoriteToggle = onFavoriteToggle,
    )
    HighlightableLine(highlighted = lastCopied == CopyField.Road, brand = brand) {
        Text(
            text = highlightQuery(address.roadAddress, query, highlightStyle),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = roadColor,
        )
    }
    if (address.jibunAddress.isNotBlank()) {
        HighlightableLine(highlighted = lastCopied == CopyField.Jibun, brand = brand) {
            Text(
                text = highlightQuery(address.jibunAddress, query, highlightStyle),
                style = MaterialTheme.typography.bodyMedium,
                color = jibunColor,
            )
        }
    }
    if (address.englishAddress.isNotBlank()) {
        HighlightableLine(highlighted = lastCopied == CopyField.English, brand = brand) {
            Text(
                text = highlightQuery(address.englishAddress, query, highlightStyle),
                style = MaterialTheme.typography.bodyMedium,
                color = englishColor,
            )
        }
    }
}

@Composable
private fun ZipRow(
    address: Address,
    zipHighlighted: Boolean,
    brand: Color,
    isFavorite: Boolean,
    onFavoriteToggle: (() -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) {
            HighlightableLine(highlighted = zipHighlighted, brand = brand) {
                Text(
                    text = address.zipCode,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = ZIP_JUMBO_SIZE),
                    fontFamily = ZipkrMono,
                    fontWeight = if (zipHighlighted) FontWeight.ExtraBold else FontWeight.Bold,
                    letterSpacing = ZIP_JUMBO_TRACKING,
                    color = brand,
                )
            }
        }
        ShareAddressButton(address)
        if (onFavoriteToggle != null) {
            FavoriteToggle(isFavorite = isFavorite, onToggle = onFavoriteToggle, brand = brand)
        }
    }
}

@Composable
private fun FavoriteToggle(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    brand: Color,
) {
    val descriptionRes = if (isFavorite) R.string.favorite_remove else R.string.favorite_add
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(descriptionRes),
            tint = if (isFavorite) brand else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun highlightColor(
    active: Boolean,
    highlightColor: Color,
    baseColor: Color,
) = animateColorAsState(
    targetValue = if (active) highlightColor else baseColor,
    animationSpec = tween(durationMillis = HIGHLIGHT_TRANSITION_MS),
    label = "detail-header-color",
)

/**
 * 한 텍스트 줄을 brand-soft 배경 + 살짝 scale로 wrapping한다.
 * AddressResultCard.HighlightableLine과 동일 패턴이지만 별도 파일이라 따로 둔다.
 */
@Composable
private fun HighlightableLine(
    highlighted: Boolean,
    brand: Color,
    content: @Composable () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (highlighted) brand.copy(alpha = HIGHLIGHT_BG_ALPHA) else Color.Transparent,
        animationSpec = tween(durationMillis = HIGHLIGHT_TRANSITION_MS),
        label = "detail-highlight-bg",
    )
    val scale by animateFloatAsState(
        targetValue = if (highlighted) HIGHLIGHT_SCALE else 1f,
        animationSpec = tween(durationMillis = HIGHLIGHT_TRANSITION_MS),
        label = "detail-highlight-scale",
    )
    Box(
        modifier =
            Modifier
                .scale(scale)
                .background(bg, RoundedCornerShape(8.dp))
                .padding(horizontal = ZipkrSpacing.xs, vertical = 2.dp),
    ) {
        content()
    }
}
