package com.jewan.zipkr.data

/**
 * 도메인 레포지토리 인터페이스이다.
 * UI/ViewModel은 이 계약만 알며, 내부 Provider 구현은 모른다.
 */
interface AddressRepository {
    suspend fun search(
        query: String,
        page: Int,
        pageSize: Int,
    ): Result<AddressPage>
}

private val POSTAL_CODE = Regex("""[0-9]{5}""")

internal fun String.isPostalCode(): Boolean = trim().matches(POSTAL_CODE)

// 숫자만 입력한 우편번호와 한글이 섞인 검색어는 행안부로 보낸다.
internal fun String.usesKakaoSearch(): Boolean = none { it in '가'..'힣' || it in 'ㄱ'..'ㆎ' } && any { it.isLetter() }
