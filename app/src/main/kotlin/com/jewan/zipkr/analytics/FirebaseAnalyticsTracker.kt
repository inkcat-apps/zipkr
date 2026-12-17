package com.jewan.zipkr.analytics

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAnalyticsTracker
    @Inject
    constructor(
        private val firebaseAnalytics: FirebaseAnalytics,
    ) : AnalyticsTracker {
        override fun trackSearchAddress(
            queryType: SearchQueryType,
            sidoSelected: Boolean,
        ) {
            val params =
                Bundle().apply {
                    putString("query_type", queryType.analyticsValue)
                    putLong("sido_selected", if (sidoSelected) 1L else 0L)
                }
            firebaseAnalytics.logEvent("search_address", params)
        }

        override fun trackSearchResult(outcome: SearchOutcome) {
            logCategory("search_result", "outcome", outcome.name.lowercase())
        }

        override fun trackCopy(kind: CopyKind) {
            // Preserve the existing postal-code metric without counting a copy twice.
            if (kind == CopyKind.Zip) {
                firebaseAnalytics.logEvent("copy_postal_code", null)
            } else {
                logCategory("copy_address", "field", kind.name.lowercase())
            }
        }

        override fun trackDetailOpen() {
            firebaseAnalytics.logEvent("detail_open", null)
        }

        override fun trackMapSelected(provider: MapProvider) {
            logCategory("map_select", "provider", provider.name.lowercase())
        }

        override fun trackFavoriteChanged(added: Boolean) {
            logCategory("favorite_change", "action", if (added) "add" else "remove")
        }

        private fun logCategory(
            event: String,
            key: String,
            value: String,
        ) {
            firebaseAnalytics.logEvent(event, Bundle().apply { putString(key, value) })
        }
    }
