package com.jewan.zipkr.analytics

interface AnalyticsTracker {
    fun trackSearchAddress(
        queryType: SearchQueryType,
        sidoSelected: Boolean,
    )

    fun trackSearchResult(outcome: SearchOutcome)

    fun trackCopy(kind: CopyKind)

    fun trackDetailOpen()

    fun trackMapSelected(provider: MapProvider)

    fun trackFavoriteChanged(added: Boolean)
}

enum class SearchOutcome { Success, Empty, Error }

enum class CopyKind { Zip, Road, Jibun, English }

enum class MapProvider { Kakao, Naver }

enum class SearchQueryType(
    val analyticsValue: String,
) {
    Korean("korean"),
    English("english"),
    PostalCode("postal_code"),
}
