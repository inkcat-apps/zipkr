package com.jewan.zipkr

import android.content.pm.ActivityInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SearchOrientationTest {
    @Test
    fun compactPhoneStaysInPortrait() {
        assertThat(searchOrientation(411, hasHinge = false)).isEqualTo(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
        assertThat(searchOrientation(599, hasHinge = false)).isEqualTo(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
    }

    @Test
    fun tabletFollowsSystemRotationFrom600Dp() {
        assertThat(searchOrientation(600, hasHinge = false)).isEqualTo(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
    }

    @Test
    fun foldableFollowsSystemRotationEvenOnCompactScreen() {
        assertThat(searchOrientation(411, hasHinge = true)).isEqualTo(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
    }
}
