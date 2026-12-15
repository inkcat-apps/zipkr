package com.jewan.zipkr.data.provider.juso

import com.jewan.zipkr.data.AddressPage
import com.jewan.zipkr.data.AppError
import com.jewan.zipkr.data.Result
import com.jewan.zipkr.data.provider.AddressProvider
import com.jewan.zipkr.di.DiQualifiers
import kotlinx.coroutines.CancellationException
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
                val response = api.search(apiKey = apiKey, keyword = query, currentPage = page, countPerPage = pageSize)
                val results = response.results
                if (results.common.errorCode == SUCCESS_CODE) {
                    Result.Success(results.toPage(query, page))
                } else {
                    Result.Failure(AppError.ApiBadResponse(code = results.common.errorCode))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (io: IOException) {
                Timber.w("Juso API network failure")
                Result.Failure(AppError.Network(io))
            } catch (t: Exception) {
                Timber.e("Juso API unknown failure")
                Result.Failure(AppError.Unknown(t))
            }

        private fun JusoResults.toPage(
            query: String,
            page: Int,
        ): AddressPage {
            // A numeric keyword can match a building name even when the postal code differs.
            val rows = if (query.matches(POSTAL_CODE)) juso.filter { it.zipNo == query } else juso
            val total = common.totalCount.toIntOrNull() ?: 0
            return AddressPage(
                items = rows.map { it.toDomain() },
                currentPage = page,
                totalCount = if (page == 1 && total == juso.size) rows.size else total,
            )
        }

        private companion object {
            const val SUCCESS_CODE = "0"
            val POSTAL_CODE = Regex("""[0-9]{5}""")
        }
    }
