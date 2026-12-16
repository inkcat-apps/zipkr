package com.jewan.zipkr.ads

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.view.descendants
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AdBannerTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun allRequestsUseChildDirectedTreatment() {
        val config = MobileAds.getRequestConfiguration()
        assertEquals(AgeRestrictedTreatment.CHILD, config.ageRestrictedTreatment)
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, config.maxAdContentRating)
    }

    @Test
    fun bannerFitsAfterHorizontalPaddingChanges() {
        val inset = mutableStateOf(16.dp)
        compose.setContent { AdBanner(Modifier.padding(horizontal = inset.value)) }

        fun checkBanner(): Int =
            compose.runOnIdle {
                val root = compose.activity.window.decorView as ViewGroup
                val banner = root.descendants.filterIsInstance<AdView>().single()
                val size = requireNotNull(banner.adSize)
                val expected = AdSize.getLargeAnchoredAdaptiveBannerAdSize(banner.context, size.width)
                assertEquals(expected.height, size.height)
                assertTrue(size.getWidthInPixels(banner.context) <= banner.width)
                assertTrue(size.getHeightInPixels(banner.context) <= banner.height)
                size.width
            }

        val original = checkBanner()
        compose.runOnIdle { inset.value = 24.dp }
        assertTrue(checkBanner() < original)
    }
}
