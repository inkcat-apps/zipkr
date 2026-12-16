package com.jewan.zipkr.ui.detail

import com.google.common.truth.Truth.assertThat
import com.jewan.zipkr.data.Address
import org.junit.Test

class ShippingAddressTest {
    private val address =
        Address(
            zipCode = " 01234 ",
            roadAddress = " 가상로 1 ",
            jibunAddress = "가상동 2",
            englishAddress = " 1, Gasang-ro, Seoul ",
            buildingName = "가상빌딩",
            sido = "",
            sigungu = "",
            eupmyeondong = "",
        )

    @Test
    fun `국내 복사와 공유는 우편번호와 도로명주소만 포함한다`() {
        assertThat(address.roadWithPostalCode()).isEqualTo("(01234) 가상로 1")
    }

    @Test
    fun `해외 배송은 영문주소와 앞자리가 0인 우편번호를 유지하고 국가를 줄바꿈한다`() {
        assertThat(address.internationalAddress()).isEqualTo("1, Gasang-ro, Seoul 01234\nREPUBLIC OF KOREA")
    }

    @Test
    fun `우편번호가 잘못된 경우 주소를 조합하지 않는다`() {
        val incomplete = address.copy(zipCode = "1234")
        assertThat(incomplete.roadWithPostalCode()).isNull()
        assertThat(incomplete.internationalAddress()).isNull()
    }

    @Test
    fun `누락된 주소를 다른 필드로 채우지 않는다`() {
        assertThat(address.copy(roadAddress = " ").roadWithPostalCode()).isNull()
        assertThat(address.copy(englishAddress = "").internationalAddress()).isNull()
    }
}
