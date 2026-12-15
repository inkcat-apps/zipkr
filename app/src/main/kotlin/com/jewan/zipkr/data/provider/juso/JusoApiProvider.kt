package com.jewan.zipkr.data.provider.juso

import com.jewan.zipkr.data.AddressPage
import com.jewan.zipkr.data.AppError
import com.jewan.zipkr.data.Result
import com.jewan.zipkr.data.provider.AddressProvider
import com.jewan.zipkr.di.DiQualifiers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named

/**
 * 행안부 도로명주소 API 기반 AddressProvider 구현체이다.
 * 호출 → DTO 매핑 → 도메인 에러 매핑까지 책임진다.
 */
class JusoApiProvider
    @Inject
    constructor(
        private val api: JusoApi,
        @Named(DiQualifiers.JUSO_API_KEY) private val apiKey: String,
    ) : AddressProvider {
        @Suppress("TooGenericExceptionCaught")
        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
        ): Result<AddressPage> =
            try {
                searchPages(query, page, pageSize)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (io: IOException) {
                Timber.w("Juso API network failure")
                Result.Failure(AppError.Network(io))
            } catch (t: Exception) {
                Timber.e("Juso API unknown failure")
                Result.Failure(AppError.Unknown(t))
            }

        private suspend fun searchPages(
            query: String,
            page: Int,
            pageSize: Int,
        ): Result<AddressPage> {
            require(page > 0 && pageSize > 0)
            var current = page
            var limit = Int.MAX_VALUE
            while (true) {
                currentCoroutineContext().ensureActive()
                val results = api.search(apiKey, query, current, pageSize).results
                val code = results.common.errorCode
                if (code != SUCCESS_CODE) return Result.Failure(AppError.ApiBadResponse(code))

                // 건물명에만 숫자가 일치하는 페이지는 건너뛰되 처음 받은 전체 건수까지만 확인한다.
                val result = results.toPage(query, current, limit)
                if (result.items.isNotEmpty() || !result.hasNext(pageSize)) return Result.Success(result)
                limit = result.totalCount
                current++
            }
        }

        private fun JusoResults.toPage(
            query: String,
            page: Int,
            limit: Int,
        ): AddressPage {
            val rows = if (query.matches(POSTAL_CODE)) juso.filter { it.zipNo == query } else juso
            val total = common.totalCount.toIntOrNull()?.coerceIn(0, limit) ?: 0
            return AddressPage(
                items = rows.map { it.toDomain() },
                currentPage = page,
                totalCount = if (juso.isEmpty() || (page == 1 && total == juso.size)) rows.size else total,
            )
        }

        private companion object {
            const val SUCCESS_CODE = "0"
            val POSTAL_CODE = Regex("""[0-9]{5}""")
        }
    }
