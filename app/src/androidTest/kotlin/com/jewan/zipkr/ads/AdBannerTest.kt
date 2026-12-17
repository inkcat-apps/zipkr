package com.jewan.zipkr.ads

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.descendants
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import org.junit.Assert.assertEquals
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
    fun fixedBannerOnlyAppearsWhenItFits() {
        val size = AdSize.BANNER
        val space = mutableStateOf(DpSize(size.width.dp, size.height.dp + 1.dp))
        compose.setContent { AdBanner(Modifier.size(space.value)) }

        fun checkBanner(visible: Boolean) {
            compose.runOnIdle {
                val root = compose.activity.window.decorView as ViewGroup
                val banners = root.descendants.filterIsInstance<AdView>().toList()
                assertEquals(if (visible) 1 else 0, banners.size)
                if (visible) {
                    val banner = banners.single()
                    assertEquals(size, banner.adSize)
                    assertEquals(size.getWidthInPixels(banner.context), banner.width)
                    assertEquals(size.getHeightInPixels(banner.context), banner.height)
                }
            }
        }

        checkBanner(visible = true)
        compose.runOnIdle { space.value = space.value.copy(width = size.width.dp - 1.dp) }
        checkBanner(visible = false)
        compose.runOnIdle { space.value = DpSize(size.width.dp, size.height.dp - 1.dp) }
        checkBanner(visible = false)
        compose.runOnIdle { space.value = DpSize(size.width.dp + 1.dp, size.height.dp + 1.dp) }
        checkBanner(visible = true)
    }
}
