package com.jewan.zipkr.data.provider.kakao

import com.google.common.truth.Truth.assertThat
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
