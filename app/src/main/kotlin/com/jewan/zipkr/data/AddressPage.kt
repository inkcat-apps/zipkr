package com.jewan.zipkr.data

/**
 * 페이징 결과 wrapper이다.
 * items는 현재까지 로드된 누적 결과가 아니라 이번 page만 담는다 (누적은 ViewModel 책임).
 */
data class AddressPage(
    val items: List<Address>,
    val currentPage: Int,
    val totalCount: Int,
) {
    // 영문 검색은 여러 도로명의 결과를 합쳐 한 번에 pageSize보다 많이 반환할 수 있다.
    fun hasNext(pageSize: Int): Boolean = items.size < totalCount && currentPage.toLong() * pageSize < totalCount
}
