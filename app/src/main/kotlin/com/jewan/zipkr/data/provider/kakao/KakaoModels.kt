package com.jewan.zipkr.data.provider.kakao

import com.jewan.zipkr.data.Coordinate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val MAX_LONGITUDE = 180.0
private const val MAX_LATITUDE = 90.0

/**
 * 카카오 로컬 REST geocoding API 응답 DTO이다.
 * 응답 필드는 풍부하지만 좌표 변환에 필요한 documents.x/y만 추출한다.
 */
@Serializable
data class KakaoGeocodeResponse(
    val documents: List<KakaoDocument> = emptyList(),
)

@Serializable
data class KakaoDocument(
    val x: String,
    val y: String,
) {
    /**
     * String으로 오는 좌표를 Double로 파싱한다.
     * 잘못된 숫자면 NumberFormatException — 호출자(Repository)에서 catch하여 AppError로 wrap한다.
     */
    fun toCoordinate(): Coordinate {
        val longitude = x.toDouble()
        val latitude = y.toDouble()
        require(longitude in -MAX_LONGITUDE..MAX_LONGITUDE && latitude in -MAX_LATITUDE..MAX_LATITUDE)
        return Coordinate(longitude, latitude)
    }
}

/**
 * Kakao keyword search 응답 DTO이다.
 * 외국인의 영문 POI 검색을 한글 도로명주소로 매핑하기 위해 road_address_name만 활용한다.
 * place_name·address_name 등 다른 풍부한 필드는 ignoreUnknownKeys로 무시된다.
 */
@Serializable
data class KakaoKeywordResponse(
    val documents: List<KakaoPlace> = emptyList(),
)

@Serializable
data class KakaoPlace(
    @SerialName("place_name") val placeName: String = "",
    @SerialName("road_address_name") val roadAddressName: String = "",
    @SerialName("address_name") val addressName: String = "",
)
