package com.jewan.zipkr.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HighlightedTextTest {
    private val style = SpanStyle(color = Color.Red)

    @Test
    fun `빈 query면 plain text 그대로 반환하고 span 없다`() {
        val result = highlightQuery("경기도 평택시 안중읍", "", style)
        assertThat(result.text).isEqualTo("경기도 평택시 안중읍")
        assertThat(result.spanStyles).isEmpty()
    }

    @Test
    fun `공백뿐인 query도 plain text 그대로 반환한다`() {
        val result = highlightQuery("경기도 평택시 안중읍", "   ", style)
        assertThat(result.spanStyles).isEmpty()
    }

    @Test
    fun `단일 토큰 매치 시 정확한 range에 span을 적용한다`() {
        val result = highlightQuery("경기도 평택시 안중읍", "안중", style)
        assertThat(result.spanStyles).hasSize(1)
        val span = result.spanStyles[0]
        assertThat(span.item).isEqualTo(style)
        assertThat(span.start).isEqualTo(8)
        assertThat(span.end).isEqualTo(10)
    }

    @Test
    fun `같은 토큰이 여러 번 나오면 모두 강조한다`() {
        val result = highlightQuery("경기도 평택시 안중읍 안중리", "안중", style)
        assertThat(result.spanStyles).hasSize(2)
        assertThat(result.spanStyles.map { it.start }).containsExactly(8, 12).inOrder()
    }

    @Test
    fun `여러 토큰을 공백으로 분리해 각각 강조한다`() {
        val result = highlightQuery("경기도 평택시 안중읍", "평택 안중", style)
        assertThat(result.spanStyles).hasSize(2)
        // 평택과 안중 각각 하나씩 span (시작 위치 무관, set 검증).
        val starts = result.spanStyles.map { it.start }.toSet()
        assertThat(starts).containsExactly(4, 8)
    }

    @Test
    fun `case insensitive 매칭 — 대소문자 다른 영문도 잡는다`() {
        val result = highlightQuery("Anjung-eup, Pyeongtaek-si, Gyeonggi-do", "anjung", style)
        assertThat(result.spanStyles).hasSize(1)
        assertThat(result.spanStyles[0].start).isEqualTo(0)
    }

    @Test
    fun `매칭 없으면 span 없다`() {
        val result = highlightQuery("경기도 평택시 안중읍", "서울", style)
        assertThat(result.spanStyles).isEmpty()
        assertThat(result.text).isEqualTo("경기도 평택시 안중읍")
    }

    @Test
    fun `공백 없는 query가 텍스트의 공백 포함 영역과 매칭된다`() {
        val text = "충북 충주시 안현로서7길 45"
        val result = highlightQuery(text, "안현로서7길45", style)

        // "안현로서7길 45" 영역 통째로 한 span (사이 공백 포함).
        val span = result.spanStyles.singleOrNull()
        assertThat(span).isNotNull()
        assertThat(span!!.start).isEqualTo(text.indexOf("안현"))
        assertThat(span.end).isEqualTo(text.length)
    }

    @Test
    fun `공백 있는 query와 공백 없는 query가 같은 영역을 cover한다`() {
        val text = "충북 충주시 안현로서7길 45"
        val withSpace = highlightQuery(text, "안현로서7길 45", style)
        val withoutSpace = highlightQuery(text, "안현로서7길45", style)

        val expected = (text.indexOf("안현") until text.length).toSet()
        val withSpaceCover = withSpace.spanStyles.flatMap { (it.start until it.end) }.toSet()
        val withoutSpaceCover = withoutSpace.spanStyles.flatMap { (it.start until it.end) }.toSet()
        assertThat(withSpaceCover).containsAtLeastElementsIn(expected)
        assertThat(withoutSpaceCover).containsAtLeastElementsIn(expected)
    }

    @Test
    fun `정확히 일치하는 토큰과 공백을 건너뛴 토큰을 한 번씩 강조한다`() {
        val result = highlightQuery("안중읍 안 중리", "안중", style)
        assertThat(result.spanStyles.map { result.text.substring(it.start, it.end) }).containsExactly("안중", "안 중")
    }

    @Test
    fun `여러 검색어 중 붙여 쓴 도로명과 건물번호도 함께 강조한다`() {
        val text = "서울특별시 강남구 테헤란로 123"
        val span = highlightQuery(text, "강남구 테헤란로123", style).spanStyles.single()
        assertThat(text.substring(span.start, span.end)).isEqualTo("강남구 테헤란로 123")
    }

    @Test
    fun `겹치는 검색어는 같은 글자에 강조를 중복하지 않는다`() {
        val text = "테헤란로 123"
        val span = highlightQuery(text, "테헤란로123 123", style).spanStyles.single()
        assertThat(text.substring(span.start, span.end)).isEqualTo(text)
    }
}
