package com.jewan.zipkr.data.provider.kakao

import com.google.common.truth.Truth.assertThat
import com.jewan.zipkr.data.AppError
import com.jewan.zipkr.data.Result
import com.jewan.zipkr.data.provider.juso.JusoAddressDto
import com.jewan.zipkr.data.provider.juso.JusoApi
import com.jewan.zipkr.data.provider.juso.JusoApiProvider
import com.jewan.zipkr.data.provider.juso.JusoCommon
import com.jewan.zipkr.data.provider.juso.JusoResults
import com.jewan.zipkr.data.provider.juso.JusoSearchResponse
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import timber.log.Timber
import java.io.IOException

class KakaoLocalProviderTest {
    private val kakao: KakaoLocalApi = mockk()
    private val juso: JusoApi = mockk()
    private val provider = KakaoLocalProvider(kakao, JusoApiProvider(juso, "DUMMY_KEY"))
    private val matches = KakaoKeywordResponse(listOf(KakaoPlace(roadAddressName = "DUMMY_ROAD")))

    @Test
    fun `중간에 잘못된 후보가 있어도 앞뒤의 정상 주소를 중복 없이 반환한다`() =
        runTest {
            val roads = listOf("가상로 1", "가상로 !", "가상로 2")
            coEvery { kakao.searchByKeyword(any()) } returns
                KakaoKeywordResponse(roads.map { KakaoPlace(roadAddressName = it) })
            val first = JusoAddressDto(roads.first(), "가상동", "Test", "04524")
            val last = first.copy(roadAddr = roads.last())
            coEvery { juso.search(any(), roads.first(), 1, 50) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "", "1"), listOf(first)))
            coEvery { juso.search(any(), roads[1], 1, 50) } returns
                JusoSearchResponse(JusoResults(JusoCommon("E0010", "")))
            coEvery { juso.search(any(), roads.last(), 1, 50) } returns
                JusoSearchResponse(JusoResults(JusoCommon("0", "", "2"), listOf(first, last)))

            val page = (provider.search("Station", 1, 50) as Result.Success).value

            assertThat(page.items).containsExactly(first.toDomain(), last.toDomain()).inOrder()
            assertThat(page.totalCount).isEqualTo(2)
        }

    @Test
    fun `모든 후보가 거절돼도 영문 입력을 고치라는 오류를 반환하지 않는다`() =
        runTest {
            coEvery { kakao.searchByKeyword(any()) } returns matches
            coEvery { juso.search(any(), any(), any(), any()) } returns
                JusoSearchResponse(JusoResults(JusoCommon("E0010", "")))

            val page = (provider.search("Station", 1, 50) as Result.Success).value

            assertThat(page.items).isEmpty()
        }

    @Test
    fun `행안부 인증 실패는 후보 오류로 무시하지 않는다`() =
        runTest {
            coEvery { kakao.searchByKeyword(any()) } returns matches
            coEvery { juso.search(any(), any(), any(), any()) } returns
                JusoSearchResponse(JusoResults(JusoCommon("E0014", "")))

            val result = provider.search("Station", 1, 50)

            assertThat(result).isEqualTo(Result.Failure(AppError.ApiBadResponse("E0014")))
        }

    @Test(expected = CancellationException::class)
    fun `행안부 검색 취소가 카카오 검색 호출자까지 전파된다`() =
        runTest {
            coEvery { kakao.searchByKeyword(any()) } returns matches
            coEvery { juso.search(any(), any(), any(), any()) } throws CancellationException()

            provider.search("DUMMY_QUERY", 1, 50)
        }

    @Test
    fun `검색어와 주소 및 오류 원문이 로그에 남지 않는다`() =
        runTest {
            val logs = mutableListOf<String>()
            val tree =
                object : Timber.Tree() {
                    override fun log(
                        priority: Int,
                        tag: String?,
                        message: String,
                        t: Throwable?,
                    ) {
                        logs += message
                        assertThat(t).isNull()
                    }
                }
            Timber.plant(tree)
            try {
                coEvery { kakao.searchByKeyword(any()) } returns matches
                coEvery { juso.search(any(), any(), any(), any()) } returns
                    JusoSearchResponse(JusoResults(JusoCommon("E0006", "DUMMY_RESPONSE")))
                provider.search("DUMMY_QUERY", 1, 50)

                coEvery { juso.search(any(), any(), any(), any()) } throws IOException("DUMMY_KEY")
                provider.search("DUMMY_QUERY", 1, 50)

                coEvery { kakao.searchByKeyword(any()) } throws IllegalStateException("DUMMY_KEY")
                provider.search("DUMMY_QUERY", 1, 50)
            } finally {
                Timber.uproot(tree)
            }
            assertThat(logs.joinToString()).doesNotContain("DUMMY_")
        }
}
