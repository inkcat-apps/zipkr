package com.jewan.zipkr.data

import com.jewan.zipkr.data.provider.AddressProvider
import com.jewan.zipkr.di.DiQualifiers
import javax.inject.Inject
import javax.inject.Named

/** 한글이 섞였거나 문자 없이 숫자만 입력하면 행안부, 그 외의 키워드는 카카오에서 검색한다. */
class AddressRepositoryImpl
    @Inject
    constructor(
        @Named(DiQualifiers.KOREAN_PROVIDER) private val koreanProvider: AddressProvider,
        @Named(DiQualifiers.ENGLISH_PROVIDER) private val englishProvider: AddressProvider,
    ) : AddressRepository {
        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
        ): Result<AddressPage> =
            if (query.usesKakaoSearch()) {
                englishProvider.search(query, page, pageSize)
            } else {
                koreanProvider.search(query, page, pageSize)
            }
    }
