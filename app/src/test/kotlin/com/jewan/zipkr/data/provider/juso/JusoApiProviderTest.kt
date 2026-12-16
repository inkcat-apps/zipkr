package com.jewan.zipkr.data.provider.juso

import com.google.common.truth.Truth.assertThat
import com.jewan.zipkr.data.AddressPage
import com.jewan.zipkr.data.AppError
import com.jewan.zipkr.data.Result
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class JusoApiProviderTest {
    private val api: JusoApi = mockk()
    private val apiKey = "TEST_KEY"
    private val provider = JusoApiProvider(api = api, apiKey = apiKey)

    @Test
    fun `우편번호 검색에서 건물명에만 숫자가 일치하는 주소는 제외한다`() =
        runTest {
            val row = JusoAddressDto("가상로 1", "가상동 1", "Test", "04524", bdNm = "00000")
            coEvery { api.search(any(), any(), any(), any()) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "정상", "1"), listOf(row)))

            val wrong = provider.search("00000", 1, 50) as Result.Success
            val exact = provider.search("04524", 1, 50) as Result.Success

            assertThat(wrong.value.items).isEmpty()
            assertThat(wrong.value.totalCount).isEqualTo(0)
            assertThat(exact.value.items).containsExactly(row.toDomain())
        }

    @Test
    fun `공백이 있어도 우편번호를 다섯 자리로 요청하고 다른 번호를 제외한다`() =
        runTest {
            val exact = JusoAddressDto("가상로 1", "가상동", "Test", "04524")
            val rows = listOf(exact, exact.copy(zipNo = "11111"))
            coEvery { api.search(apiKey, "04524", 1, 50) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "정상", "2"), rows))

            val result = provider.search(" 04524 ", 1, 50) as Result.Success

            assertThat(result.value.items).containsExactly(exact.toDomain())
        }

    @Test
    fun `첫 50건이 모두 다른 우편번호이면 일치하는 다음 페이지까지만 읽는다`() =
        runTest {
            val wrong = JusoAddressDto("가상로 1", "가상동 1", "Test", "11111")
            val exact = wrong.copy(zipNo = "04524")
            val common = JusoCommon("0", "정상", "101")
            coEvery { api.search(apiKey, "04524", 1, 50) } returns
                JusoSearchResponse(JusoResults(common, List(50) { wrong }))
            coEvery { api.search(apiKey, "04524", 2, 50) } returns
                JusoSearchResponse(JusoResults(common, listOf(exact) + List(49) { wrong }))

            val page = (provider.search("04524", 1, 50) as Result.Success).value

            assertThat(page.items).containsExactly(exact.toDomain())
            assertThat(page.currentPage).isEqualTo(2)
            assertThat(page.hasNext(50)).isTrue()
            coVerify(exactly = 2) { api.search(any(), any(), any(), any()) }
        }

    @Test
    fun `일치한 주소가 없고 서버의 전체 건수가 늘어도 첫 응답의 마지막 페이지에서 멈춘다`() =
        runTest {
            val wrong = JusoAddressDto("가상로 1", "가상동 1", "Test", "11111")
            coEvery { api.search(apiKey, "04524", 1, 1) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "정상", "2"), listOf(wrong)))
            coEvery { api.search(apiKey, "04524", 2, 1) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "정상", "3"), listOf(wrong)))

            val page = (provider.search("04524", 1, 1) as Result.Success).value

            assertThat(page.items).isEmpty()
            assertThat(page.currentPage).isEqualTo(2)
            assertThat(page.hasNext(1)).isFalse()
        }

    @Test
    fun `서버가 건수만 보내고 주소 목록을 비워 보내면 계속 요청하지 않는다`() =
        runTest {
            coEvery { api.search(apiKey, "04524", 1, 50) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "정상", "101")))

            val page = (provider.search("04524", 1, 50) as Result.Success).value

            assertThat(page.items).isEmpty()
            assertThat(page.hasNext(50)).isFalse()
            coVerify(exactly = 1) { api.search(any(), any(), any(), any()) }
        }

    @Test(expected = CancellationException::class)
    fun `추가 페이지 검색 취소를 오류로 바꾸지 않는다`() =
        runTest {
            val wrong = JusoAddressDto("가상로 1", "가상동 1", "Test", "11111")
            coEvery { api.search(apiKey, "04524", 2, 1) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "정상", "3"), listOf(wrong)))
            coEvery { api.search(apiKey, "04524", 3, 1) } throws CancellationException()

            provider.search("04524", 2, 1)
        }

    @Test
    fun `정상 응답이면 AddressPage를 반환한다`() =
        runTest {
            coEvery { api.search(any(), any(), any(), any()) } returns
                JusoSearchResponse(
                    results =
                        JusoResults(
                            common = JusoCommon("0", "정상", totalCount = "25"),
                            juso =
                                listOf(
                                    JusoAddressDto("도로명1", "지번1", "Eng1", "11111"),
                                    JusoAddressDto("도로명2", "지번2", "Eng2", "22222"),
                                ),
                        ),
                )

            val result = provider.search("강남", page = 1, pageSize = 50)

            assertThat(result).isInstanceOf(Result.Success::class.java)
            val page = (result as Result.Success<AddressPage>).value
            assertThat(page.items).hasSize(2)
            assertThat(page.items.first().zipCode).isEqualTo("11111")
            // currentPage는 호출자가 전달한 page 인자가 보존되어야 한다.
            assertThat(page.currentPage).isEqualTo(1)
            // totalCount는 common.totalCount를 toIntOrNull로 파싱한 값이다.
            assertThat(page.totalCount).isEqualTo(25)
        }

    @Test
    fun `totalCount가 매핑되어 hasNext가 올바르게 동작한다`() =
        runTest {
            coEvery { api.search(any(), any(), any(), any()) } returns
                JusoSearchResponse(
                    results =
                        JusoResults(
                            common = JusoCommon("0", "정상", totalCount = "120"),
                            juso = listOf(JusoAddressDto("도로명", "지번", "Eng", "12345")),
                        ),
                )

            val result = provider.search("서울", page = 2, pageSize = 50)

            assertThat(result).isInstanceOf(Result.Success::class.java)
            val page = (result as Result.Success<AddressPage>).value
            assertThat(page.totalCount).isEqualTo(120)
            assertThat(page.currentPage).isEqualTo(2)
            // page 2, pageSize 50 → 100 < 120 이므로 hasNext = true이다.
            assertThat(page.hasNext(pageSize = 50)).isTrue()
        }

    @Test
    fun `errorCode가 0이 아니면 ApiBadResponse를 반환한다`() =
        runTest {
            coEvery { api.search(any(), any(), any(), any()) } returns
                JusoSearchResponse(
                    results =
                        JusoResults(
                            common = JusoCommon("E0006", "API 키 오류", totalCount = "0"),
                            juso = emptyList(),
                        ),
                )

            val result = provider.search("강남", page = 1, pageSize = 50)

            assertThat(result).isInstanceOf(Result.Failure::class.java)
            val error = (result as Result.Failure).error
            assertThat(error).isInstanceOf(AppError.ApiBadResponse::class.java)
            assertThat((error as AppError.ApiBadResponse).code).isEqualTo("E0006")
        }

    @Test
    fun `IOException이면 Network 에러를 반환한다`() =
        runTest {
            coEvery { api.search(any(), any(), any(), any()) } throws IOException("no internet")

            val result = provider.search("강남", page = 1, pageSize = 50)

            assertThat(result).isInstanceOf(Result.Failure::class.java)
            val error = (result as Result.Failure).error
            assertThat(error).isInstanceOf(AppError.Network::class.java)
        }

    @Test
    fun `기타 예외는 Unknown 에러를 반환한다`() =
        runTest {
            coEvery { api.search(any(), any(), any(), any()) } throws RuntimeException("boom")

            val result = provider.search("강남", page = 1, pageSize = 50)

            assertThat(result).isInstanceOf(Result.Failure::class.java)
            val error = (result as Result.Failure).error
            assertThat(error).isInstanceOf(AppError.Unknown::class.java)
        }
}
