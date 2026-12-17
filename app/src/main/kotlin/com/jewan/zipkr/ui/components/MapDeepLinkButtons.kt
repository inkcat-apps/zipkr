package com.jewan.zipkr.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.MapProvider
import com.jewan.zipkr.data.Coordinate
import com.jewan.zipkr.ui.theme.ZipkrColors
import com.jewan.zipkr.ui.theme.ZipkrSpacing
import com.jewan.zipkr.util.kakaoMapDeepLink
import com.jewan.zipkr.util.kakaoMapWebFallback
import com.jewan.zipkr.util.naverMapDeepLink
import com.jewan.zipkr.util.naverMapWebFallback

// 카카오 공식 브랜드 컬러 — 카카오 로그인 SDK 가이드 기준이다.
private val KAKAO_YELLOW = Color(0xFFFEE500)
private val KAKAO_TEXT = Color(0xFF191919)

// 네이버 공식 브랜드 컬러 — 네이버 그린.
private val NAVER_GREEN = Color(0xFF03C75A)

/**
 * 외부 지도 앱 진입 2 버튼이다.
 * - 카카오맵·네이버지도 deep link 시도 → 미설치 시 web fallback URL을 ACTION_VIEW로 연다.
 * - 좌표가 null이어도 주소 query 기반 fallback URL로 동작 (좌표 fetch 실패 시 graceful degradation).
 * - 각 버튼 배경은 해당 서비스의 공식 브랜드 컬러로 — "어디로 진입하는지"를 즉시 인지시킨다.
 */
@Composable
fun MapDeepLinkButtons(
    coord: Coordinate?,
    address: String,
    onMapSelected: (MapProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        BrandButton(
            label = stringResource(R.string.map_open_kakao),
            icon = R.drawable.map_kakao,
            container = KAKAO_YELLOW,
            content = KAKAO_TEXT,
            onClick = {
                onMapSelected(MapProvider.Kakao)
                openOrFallback(
                    context = context,
                    deepLink = kakaoMapDeepLink(coord, address),
                    webFallback = kakaoMapWebFallback(address),
                )
            },
            modifier = Modifier.weight(1f),
        )
        BrandButton(
            label = stringResource(R.string.map_open_naver),
            icon = R.drawable.map_naver,
            container = NAVER_GREEN,
            content = ZipkrColors.OnBrandDark,
            onClick = {
                onMapSelected(MapProvider.Naver)
                openOrFallback(
                    context = context,
                    deepLink = naverMapDeepLink(coord, address, context.packageName),
                    webFallback = naverMapWebFallback(address),
                )
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BrandButton(
    label: String,
    @DrawableRes icon: Int,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content,
            ),
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 15.sp),
        )
    }
}

private fun openOrFallback(
    context: Context,
    deepLink: String,
    webFallback: String,
) {
    val opened =
        openMapLinks(deepLink, webFallback) { url ->
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    if (!opened) Toast.makeText(context, R.string.map_load_failed, Toast.LENGTH_SHORT).show()
}

internal fun openMapLinks(
    deepLink: String,
    webFallback: String,
    launch: (String) -> Unit,
): Boolean =
    listOf(deepLink, webFallback).any { url ->
        try {
            launch(url)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
