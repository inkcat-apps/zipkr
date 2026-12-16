package com.jewan.zipkr.ads

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.jewan.zipkr.BuildConfig
import timber.log.Timber

@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (!BuildConfig.SHOW_ADS) return

    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val size = AdSize.BANNER
        if (size.width.dp > maxWidth || size.height.dp > maxHeight) return@BoxWithConstraints

        AndroidView(
            modifier = Modifier.size(size.width.dp, size.height.dp),
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(size)
                    adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
                    adListener =
                        object : AdListener() {
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                Timber.w("AdMob banner failed (code=%d)", error.code)
                            }
                        }
                    loadAd(AdRequest.Builder().build())
                }
            },
            onRelease = { it.destroy() },
        )
    }
}
