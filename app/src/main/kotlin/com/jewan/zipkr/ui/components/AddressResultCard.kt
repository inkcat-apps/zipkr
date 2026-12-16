package com.jewan.zipkr.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.ui.theme.ZipkrTheme
import com.jewan.zipkr.util.highlightQuery
import kotlinx.coroutines.delay

// CardBody 우편번호 점보 시각 토큰. Mono 폰트 + tracking으로 우체국 인쇄물 톤을 만든다.
private val ZIP_NUMBER_SIZE = 32.sp
private val ZIP_NUMBER_TRACKING = 2.sp

// 카드 본문 내부 padding — 정보 밀도를 높이기 위해 vertical만 축소한다 (좌우는 16 유지).
private val CARD_VPAD = 10.dp

// CardBody 줄 사이 간격 — 토큰(xs=4dp)보다 더 좁게 잡는다 (정보 밀도 우선).
private val CARD_LINE_GAP = 2.dp

// 본문 텍스트 highlight 시각 토큰 — CopyBar segment 누르면 해당 본문 줄이 brand 톤으로 잠깐 강조된다.
// 배경 tint + 텍스트 색 + scale 조합으로 강한 시각 인지를 만든다.
private const val HIGHLIGHT_DURATION_MS = 1200L
private const val HIGHLIGHT_TRANSITION_MS = 220
private const val HIGHLIGHT_BG_ALPHA = 0.18f
private const val HIGHLIGHT_SCALE = 1.04f

/**
 * 검색 결과 단일 카드 (Unified Copy Bar 디자인 — frontend-design 스킬 OPTION B).
 *
 * 구조:
 * 1. CardBody: 도로명·지번·우편번호 점보(monospace, brand red)·영문주소
 * 2. HorizontalDivider
 * 3. CopyBar: 4-segment 액션 — 영문 / 지번 / 도로명(brand tint) / 우편번호(filled primary)
 */
@Composable
fun AddressResultCard(
    address: Address,
    query: String,
    onCardClick: () -> Unit,
    onCopyPostalCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 사용자가 방금 복사한 항목 — 본문 텍스트가 brand 색으로 잠깐 highlight된다.
    var lastCopied by remember { mutableStateOf<CopyField?>(null) }
    LaunchedEffect(lastCopied) {
        if (lastCopied != null) {
            delay(HIGHLIGHT_DURATION_MS)
            lastCopied = null
        }
    }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onCardClick),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column {
            CardBody(address = address, query = query, lastCopied = lastCopied)
            HorizontalDivider()
            CopyBar(address, onCopyPostalCode) { lastCopied = it }
        }
    }
}

@Composable
private fun CardBody(
    address: Address,
    query: String,
    lastCopied: CopyField?,
) {
    val highlightStyle =
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
    val brand = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val roadColor by animatedHighlightColor(lastCopied == CopyField.Road, brand, onSurface)
    val jibunColor by animatedHighlightColor(lastCopied == CopyField.Jibun, brand, onSurfaceVariant)
    val englishColor by animatedHighlightColor(lastCopied == CopyField.English, brand, onSurfaceVariant)

    Column(
        modifier = Modifier.padding(horizontal = ZipkrSpacing.md, vertical = CARD_VPAD),
        verticalArrangement = Arrangement.spacedBy(CARD_LINE_GAP),
    ) {
        HighlightableLine(highlighted = lastCopied == CopyField.Road, brand = brand) {
            Text(
                text = highlightQuery(address.roadAddress, query, highlightStyle),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = roadColor,
            )
        }
        HighlightableLine(highlighted = lastCopied == CopyField.Jibun, brand = brand) {
            Text(
                text = highlightQuery(address.jibunAddress, query, highlightStyle),
                style = MaterialTheme.typography.bodySmall,
                color = jibunColor,
            )
        }
        HighlightableLine(highlighted = lastCopied == CopyField.Zip, brand = brand) {
            ZipJumbo(
                zipCode = address.zipCode,
                highlighted = lastCopied == CopyField.Zip,
                brand = brand,
            )
        }
        HighlightableLine(highlighted = lastCopied == CopyField.English, brand = brand) {
            // 영어 검색은 아직 지원하지 않으므로(행안부 API가 한글 매칭 전용) 영어 주소엔 highlight를 적용하지 않는다.
            Text(
                text = address.englishAddress,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = englishColor,
            )
        }
    }
}

/**
 * 한 텍스트 줄을 brand-soft 배경 + 살짝 scale로 wrapping한다.
 * highlighted=true 시 배경이 brand-soft alpha로 잠깐 들어갔다가 transparent로 사라지고,
 * scale 1.0 → HIGHLIGHT_SCALE → 1.0으로 부드러운 확대-원복.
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
        label = "highlight-bg",
    )
    val scale by animateFloatAsState(
        targetValue = if (highlighted) HIGHLIGHT_SCALE else 1f,
        animationSpec = tween(durationMillis = HIGHLIGHT_TRANSITION_MS),
        label = "highlight-scale",
    )
    androidx.compose.foundation.layout.Box(
        modifier =
            Modifier
                .scale(scale)
                .background(bg, RoundedCornerShape(8.dp))
                .padding(horizontal = ZipkrSpacing.xs, vertical = 2.dp),
    ) {
        content()
    }
}

/**
 * 우편번호 점보 텍스트만 노출한다 — "우편번호" 라벨은 의미 중복이라 빼고 mono 폰트의 시각 위계로 충분하다.
 */
@Composable
private fun ZipJumbo(
    zipCode: String,
    highlighted: Boolean,
    brand: Color,
) {
    Text(
        text = zipCode,
        fontSize = ZIP_NUMBER_SIZE,
        fontFamily = ZipkrMono,
        fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.Bold,
        letterSpacing = ZIP_NUMBER_TRACKING,
        color = brand,
    )
}

@Composable
private fun animatedHighlightColor(
    highlighted: Boolean,
    highlightColor: Color,
    baseColor: Color,
) = animateColorAsState(
    targetValue = if (highlighted) highlightColor else baseColor,
    animationSpec = tween(durationMillis = HIGHLIGHT_TRANSITION_MS),
    label = "card-body-highlight",
)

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
