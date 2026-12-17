package com.jewan.zipkr.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 앱의 컬러 토큰이다.
 * - 브랜드 컬러(Brand·Subtle·Error 등)는 [ActivePalette]에서 derive된다 (Palettes.kt에서 한 줄 교체).
 * - 다크 모드의 Surface/OnSurface 등 universal 톤은 본 파일에서 직접 정의한다 (팔레트와 무관).
 * - Light/Dark 분기는 Theme.kt가 담당한다.
 */
internal object ZipkrColors {
    // Brand — ActivePalette에서 derive
    val BrandAccent: Color = ActivePalette.primary
    val BrandAccentDark: Color = ActivePalette.primaryDark
    val OnBrand: Color = ActivePalette.onPrimary
    val OnBrandDark = Color(0xFF2B2D42)

    // Surface — light는 팔레트에서, dark는 universal 어두운 톤
    val CardLight = ActivePalette.subtle
    val CardDark = Color(0xFF30334A)
    val OutlineLight = Color(0xFF78859B)
    val OutlineDark = Color(0xFF8D99AE)
    val BorderLight = Color(0xFFD4DBE4)
    val BorderDark = Color(0xFF4A5066)
    val SurfaceLight: Color = ActivePalette.surface
    val SurfaceDark: Color = Color(0xFF151722)
    val OnSurfaceLight: Color = OnBrandDark
    val OnSurfaceDark: Color = Color(0xFFF5F7FA)

    // Subtle — light는 팔레트에서, dark는 universal
    val SubtleLight: Color = ActivePalette.subtle
    val SubtleDark: Color = CardDark
    val OnSubtleLight: Color = Color(0xFF535E72)
    val OnSubtleDark: Color = Color(0xFFC3CADA)

    // Error — 팔레트에서, dark variant는 universal 핑크-레드
    val ErrorLight: Color = ActivePalette.error
    val ErrorDark: Color = Color(0xFFFFA7B0)
}
