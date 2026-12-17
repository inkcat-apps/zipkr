package com.jewan.zipkr

import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.jewan.zipkr.ui.components.CopyFeedbackHost
import com.jewan.zipkr.ui.search.SearchScreen
import com.jewan.zipkr.ui.theme.ZipkrTheme
import dagger.hilt.android.AndroidEntryPoint

private const val TABLET_MIN_WIDTH_DP = 600

internal fun searchOrientation(
    smallestWidthDp: Int,
    hasHinge: Boolean,
): Int =
    if (smallestWidthDp >= TABLET_MIN_WIDTH_DP || hasHinge) {
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    } else {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash Screen API는 super.onCreate 전에 install해야 system splash가 본 launch theme로 정확히 그려진다.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val orientation = searchOrientation(resources.configuration.smallestScreenWidthDp, hasHinge())
        if (requestedOrientation != orientation) requestedOrientation = orientation
        // Let the search field restore the IME after focus, without a second system restore.
        if (savedInstanceState != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        }
        enableEdgeToEdge()
        if (BuildConfig.STORE_SCREENSHOTS) {
            hideSystemBarsForStoreScreenshots()
        }
        setContent {
            ZipkrTheme {
                CopyFeedbackHost { SearchScreen() }
            }
        }
    }

    private fun hasHinge(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        // Some devices expose the hinge sensor without declaring the package feature.
        return packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE) ||
            getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE) != null
    }

    private fun hideSystemBarsForStoreScreenshots() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
