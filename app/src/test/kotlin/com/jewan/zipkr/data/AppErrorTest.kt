package com.jewan.zipkr.data

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AppErrorTest {
    @Test
    fun `잘못된 검색어만 영문 주소 후보에서 제외한다`() {
        val inputs =
            mapOf(
                "E0005" to ApiErrorKind.EMPTY,
                "E0006" to ApiErrorKind.TOO_BROAD,
                "E0008" to ApiErrorKind.TOO_SHORT,
                "E0009" to ApiErrorKind.NUMERIC_ONLY,
                "E0010" to ApiErrorKind.INVALID_QUERY,
                "E0013" to ApiErrorKind.INVALID_QUERY,
            )
        inputs.forEach { (code, expected) ->
            val error = AppError.ApiBadResponse(code)
            assertThat(error.kind).isEqualTo(expected)
            assertThat(error.kind.isQueryError).isTrue()
            assertThat(error.canRetry).isFalse()
        }
    }

    @Test
    fun `인증 및 경로 오류에는 재시도를 표시하지 않는다`() {
        listOf("E0001", "E0002", "E0014", "E0003").forEach {
            val error = AppError.ApiBadResponse(it)
            assertThat(error.kind).isEqualTo(if (it == "E0003") ApiErrorKind.PATH else ApiErrorKind.AUTH)
            assertThat(error.kind.isQueryError).isFalse()
            assertThat(error.canRetry).isFalse()
        }
    }

    @Test
    fun `통신 오류와 미분류 오류는 다시 시도할 수 있다`() {
        val error = AppError.ApiBadResponse("E9999")
        assertThat(error.kind).isEqualTo(ApiErrorKind.OTHER)
        assertThat(error.kind.isQueryError).isFalse()
        assertThat(error.canRetry).isTrue()
        assertThat(AppError.Network().canRetry).isTrue()
        assertThat(AppError.Unknown().canRetry).isTrue()
    }
}
