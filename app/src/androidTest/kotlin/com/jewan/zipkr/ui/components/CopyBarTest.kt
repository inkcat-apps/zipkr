package com.jewan.zipkr.ui.components

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val COMPACT_WIDTH = 260.dp
private const val LARGE_TEXT_SCALE = 1.8f

class CopyBarTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun largeLabelsUseTwoRowsAtPhoneWidth() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        compose.setContent {
            val density = Density(LocalDensity.current.density, LARGE_TEXT_SCALE)
            CompositionLocalProvider(LocalDensity provides density) {
                Box(Modifier.width(360.dp)) {
                    CopyBar(address, onCopyPostalCode = {}, onCopied = {})
                }
            }
        }

        fun top(field: CopyField) =
            compose
                .onNodeWithText(compose.activity.getString(field.shortLabel))
                .assertIsDisplayed()
                .fetchSemanticsNode()
                .boundsInRoot
                .top

        assertEquals(top(CopyField.English), top(CopyField.Jibun), 0f)
        assertEquals(top(CopyField.Road), top(CopyField.Zip), 0f)
        assertTrue(top(CopyField.Road) > top(CopyField.English))
    }

    @Test
    fun compactCardKeepsCopyActionsSeparateFromMap() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        var mapOpens = 0
        var postalCopies = 0
        compose.setContent {
            Box(Modifier.width(COMPACT_WIDTH)) {
                AddressResultCard(address, address.zipCode, { mapOpens++ }, { postalCopies++ })
            }
        }

        CopyField.entries.forEach { field ->
            compose
                .onNodeWithText(compose.activity.getString(field.shortLabel))
                .assertIsDisplayed()
                .performClick()
        }
        compose.runOnIdle {
            assertEquals(1, postalCopies)
            assertEquals(0, mapOpens)
        }
        compose.onNodeWithText(compose.activity.getString(R.string.result_map_action)).performClick()
        compose.runOnIdle { assertEquals(1, mapOpens) }
    }

    @Test
    fun copiesEachFieldAndTracksOnlyPostalCode() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        var lastCopied: CopyField? = null
        var postalCopies = 0
        compose.setContent {
            CopyBar(address, onCopyPostalCode = { postalCopies++ }) { lastCopied = it }
        }

        fun checkCopy(
            label: Int,
            field: CopyField,
            expected: String,
        ) {
            compose.onNodeWithText(compose.activity.getString(label)).performClick()
            compose.runOnIdle {
                val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
                val clip = requireNotNull(clipboard.primaryClip)
                assertEquals(expected, clip.getItemAt(0).text.toString())
                assertEquals(field, lastCopied)
            }
        }

        checkCopy(R.string.copy_english_short, CopyField.English, address.englishAddress)
        checkCopy(R.string.copy_jibun_short, CopyField.Jibun, address.jibunAddress)
        checkCopy(R.string.copy_road_short, CopyField.Road, address.roadAddress)
        assertEquals(0, postalCopies)
        checkCopy(R.string.copy_zip_short, CopyField.Zip, address.zipCode)
        assertEquals(1, postalCopies)
    }
}
