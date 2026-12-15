package com.jewan.zipkr.ui.components

import android.content.ActivityNotFoundException
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.Test

class MapDeepLinkButtonsTest {
    @Test
    fun `지도 앱을 열면 브라우저를 추가로 열지 않는다`() {
        val opened = mutableListOf<String>()
        assertThat(openMapLinks("app", "web") { opened.add(it) }).isTrue()
        assertThat(opened).containsExactly("app")
    }

    @Test
    fun `지도 앱이 없으면 브라우저를 연다`() {
        val opened = mutableListOf<String>()
        val success =
            openMapLinks("app", "web") {
                if (it == "app") throw mockk<ActivityNotFoundException>()
                opened.add(it)
            }
        assertThat(success).isTrue()
        assertThat(opened).containsExactly("web")
    }

    @Test
    fun `지도 앱과 브라우저가 모두 없거나 차단돼도 종료되지 않는다`() {
        val success =
            openMapLinks("app", "web") {
                if (it == "app") throw SecurityException()
                throw mockk<ActivityNotFoundException>()
            }
        assertThat(success).isFalse()
    }
}
