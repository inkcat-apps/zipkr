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
                val common = response.results.common
                val errorCode = common.errorCode
                val totalCount = common.totalCount.toIntOrNull() ?: 0
                if (errorCode == SUCCESS_CODE) {
                    // A numeric keyword can match a building name even when the postal code differs.
                    val rows = response.results.juso
                    val matches = if (query.matches(POSTAL_CODE)) rows.filter { it.zipNo == query } else rows
                    Result.Success(
                        AddressPage(
                            items = matches.map { it.toDomain() },
                            currentPage = page,
                            totalCount = if (page == 1 && totalCount == rows.size) matches.size else totalCount,
                        ),
                    )
                } else {
                    Result.Failure(AppError.ApiBadResponse(code = errorCode))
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

        private companion object {
            const val SUCCESS_CODE = "0"
            val POSTAL_CODE = Regex("""[0-9]{5}""")
        }
    }
