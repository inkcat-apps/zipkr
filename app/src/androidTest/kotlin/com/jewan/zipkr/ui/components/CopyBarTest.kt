package com.jewan.zipkr.ui.components

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.detail.DetailHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val COMPACT_WIDTH = 260.dp
private const val LARGE_TEXT_SCALE = 1.8f
private const val ONE_SECOND_MS = 1000L

class CopyBarTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun largeLabelsUseTwoRowsAtPhoneWidth() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        compose.setContent {
            val density = Density(LocalDensity.current.density, LARGE_TEXT_SCALE)
            CompositionLocalProvider(LocalDensity provides density) {
                Box(Modifier.width(360.dp)) {
                    CopyBar(rememberAddressCopy(address) {})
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
        val copies = mutableListOf<CopyKind>()
        compose.setContent {
            Box(Modifier.width(COMPACT_WIDTH)) {
                AddressResultCard(address, address.zipCode, { mapOpens++ }, { copies.add(it) })
            }
        }

        val lines = listOf(address.roadAddress, address.jibunAddress, address.zipCode, address.englishAddress)
        val bounds = lines.map { compose.onNodeWithText(it, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot }
        bounds.zipWithNext().forEach { (above, below) ->
            assertTrue(above.bottom <= below.top)
            assertEquals(above.left, below.left, 1f)
        }

        CopyField.entries.forEach { field ->
            compose
                .onNodeWithText(compose.activity.getString(field.shortLabel))
                .assertIsDisplayed()
                .performClick()
        }
        compose.runOnIdle {
            assertEquals(listOf(CopyKind.English, CopyKind.Jibun, CopyKind.Road, CopyKind.Zip), copies)
            assertEquals(0, mapOpens)
        }
        lines.forEach { line ->
            compose.onNodeWithText(line, useUnmergedTree = true).performTouchInput { click() }
        }
        compose.runOnIdle {
            assertEquals(lines.size, mapOpens)
            assertEquals(listOf(CopyKind.English, CopyKind.Jibun, CopyKind.Road, CopyKind.Zip), copies)
            val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
            val clip = requireNotNull(clipboard.primaryClip)
            assertEquals(address.zipCode, clip.getItemAt(0).text.toString())
        }
    }

    @Test
    fun detailTextHasNoCopyAction() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        compose.setContent {
            DetailHeader(rememberAddressCopy(address) {}, "Road", false) {}
        }
        CopyField.entries.forEach { field ->
            compose.onNodeWithText(field.value(address)).assertIsDisplayed().assertHasNoClickAction()
        }
    }

    @Test
    fun onlyLastCopyIsMarkedEvenForIdenticalAddressesAndRepeatedTapsRestartTimer() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        compose.setContent {
            CopyFeedbackHost {
                Column {
                    repeat(2) { CopyBar(rememberAddressCopy(address) {}) }
                }
            }
        }
        val buttons = compose.onAllNodesWithText(compose.activity.getString(R.string.copy_zip_short))
        val copied = hasStateDescription(compose.activity.getString(R.string.result_copied))
        compose.mainClock.autoAdvance = false
        buttons[0].performClick()
        compose.mainClock.advanceTimeByFrame()
        buttons[0].assert(copied)
        buttons[1].performClick()
        compose.mainClock.advanceTimeBy(ONE_SECOND_MS)
        buttons[0].assert(!copied)
        buttons[1].assert(copied)
        buttons[1].performClick()
        compose.mainClock.advanceTimeBy(ONE_SECOND_MS)
        buttons[1].assert(copied)
        compose.mainClock.advanceTimeBy(ONE_SECOND_MS)
        buttons[1].assert(!copied)
    }

    @Test
    fun copiesAndTracksEachFieldOnce() {
        val address = Address("04524", "가상로 1", "가상동 1", "Test Road 1", "", "", "", "")
        lateinit var state: AddressCopy
        val copies = mutableListOf<CopyKind>()
        compose.setContent {
            state = rememberAddressCopy(address) { copies.add(it) }
            CopyBar(state)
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
                assertEquals(field, state.copied)
            }
        }

        checkCopy(R.string.copy_english_short, CopyField.English, address.englishAddress)
        checkCopy(R.string.copy_jibun_short, CopyField.Jibun, address.jibunAddress)
        checkCopy(R.string.copy_road_short, CopyField.Road, address.roadAddress)
        checkCopy(R.string.copy_zip_short, CopyField.Zip, address.zipCode)
        assertEquals(listOf(CopyKind.English, CopyKind.Jibun, CopyKind.Road, CopyKind.Zip), copies)
    }
}
