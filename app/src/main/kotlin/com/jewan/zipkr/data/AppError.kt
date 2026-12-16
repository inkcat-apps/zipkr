package com.jewan.zipkr.data

/**
 * 도메인 에러 타입이다.
 * 사용자 응답에 내부 예외 원문은 노출하지 않으며 (헌법 §1.9),
 * UI는 type만 보고 친화 메시지를 매핑한다.
 *
 * Network/Unknown은 Throwable cause를 갖지만 data class로 두면 `equals()`가
 * Throwable identity 비교를 하게 되어 같은 메시지의 IOException 두 개가 다르게 취급된다.
 * 따라서 일반 class로 선언하고 cause는 디버깅 보조 필드로만 다룬다.
 */
sealed class AppError {
    abstract val cause: Throwable?

    val canRetry: Boolean
        get() = this !is ApiBadResponse || kind == ApiErrorKind.OTHER

    class Network(
        override val cause: Throwable? = null,
    ) : AppError() {
        override fun toString(): String = "AppError.Network(cause=$cause)"
    }

    data class ApiBadResponse(
        val code: String,
    ) : AppError() {
        override val cause: Throwable? = null

        internal val kind =
            when (code) {
                "E0001", "E0002", "E0014" -> ApiErrorKind.AUTH
                "E0003" -> ApiErrorKind.PATH
                "E0005" -> ApiErrorKind.EMPTY
                "E0006" -> ApiErrorKind.TOO_BROAD
                "E0008" -> ApiErrorKind.TOO_SHORT
                "E0009" -> ApiErrorKind.NUMERIC_ONLY
                "E0010", "E0013" -> ApiErrorKind.INVALID_QUERY
                else -> ApiErrorKind.OTHER
            }
    }

    class Unknown(
        override val cause: Throwable? = null,
    ) : AppError() {
        override fun toString(): String = "AppError.Unknown(cause=$cause)"
    }
}

internal enum class ApiErrorKind(
    val isQueryError: Boolean = false,
) {
    AUTH,
    PATH,
    EMPTY(true),
    TOO_BROAD(true),
    TOO_SHORT(true),
    NUMERIC_ONLY(true),
    INVALID_QUERY(true),
    OTHER,
}
