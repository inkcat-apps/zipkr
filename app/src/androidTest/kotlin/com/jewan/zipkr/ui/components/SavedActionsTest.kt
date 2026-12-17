package com.jewan.zipkr.ui.components

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SavedActionsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun clipboardText(): String {
        val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
        val clip = requireNotNull(clipboard.primaryClip)
        return clip.getItemAt(0).text.toString()
    }

    @Test
    fun longAddressKeepsOneRowAndOpensOriginal() {
        val first = Address("00001", "가상로 1", "", "", "", "", "", "")
        val second = first.copy(zipCode = "00002", roadAddress = "서울특별시 영등포구 여의공원로 13 (여의도동)")
        var opened: Address? = null
        compose.setContent {
            HistoryFavoritesPanel(
                favorites = emptyList(),
                recent = listOf(first, second),
                onAddressClick = { opened = it },
                actions = SavedActions(onCopyPostalCode = {}, onRemoveRecent = {}),
                modifier = Modifier.width(288.dp),
            )
        }
        val shortRow = compose.onNodeWithContentDescription(first.roadAddress)
        val longRow = compose.onNodeWithContentDescription(second.roadAddress)
        val height = shortRow.fetchSemanticsNode().boundsInRoot.height
        assertEquals(height, longRow.fetchSemanticsNode().boundsInRoot.height, 1f)
        longRow.performClick()
        compose.runOnIdle { assertEquals(second, opened) }
    }

    @Test
    fun copyAndRemoveDoNotOpenAddress() {
        val address = Address("00000", "가상로 1", "", "", "", "", "", "")
        val recent = address.copy(zipCode = "12345", roadAddress = "가상로 2")
        var opened: Address? = null
        var removed: Address? = null
        var copies = 0
        compose.setContent {
            HistoryFavoritesPanel(
                favorites = listOf(address),
                recent = listOf(recent),
                onAddressClick = { opened = it },
                actions =
                    SavedActions(
                        onCopyPostalCode = { copies++ },
                        onRemoveRecent = { removed = it },
                    ),
            )
        }

        val activity = compose.activity
        val copyLabel = activity.getString(R.string.saved_copy_postal, address.zipCode)

        fun bounds(code: String) =
            compose.onNodeWithText(code, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

        val favoriteCode = bounds(address.zipCode)
        val recentCode = bounds(recent.zipCode)
        assertEquals(favoriteCode.left, recentCode.left, 1f)
        assertEquals(favoriteCode.right, recentCode.right, 1f)
        assertEquals(favoriteCode.height, recentCode.height, 1f)
        val copyButton = compose.onNodeWithContentDescription(copyLabel)
        copyButton.performClick()
        copyButton.assert(hasStateDescription(activity.getString(R.string.result_copied)))
        compose.runOnIdle {
            assertEquals(address.zipCode, clipboardText())
            assertEquals(1, copies)
        }
        val removeLabel = activity.getString(R.string.saved_remove_recent, recent.roadAddress)
        compose.onNodeWithContentDescription(removeLabel).performClick()
        compose.runOnIdle {
            assertEquals(recent, removed)
            assertNull(opened)
        }
        listOf(address, recent).forEach { item ->
            compose.onNodeWithText(item.zipCode, useUnmergedTree = true).performTouchInput { click() }
            compose.runOnIdle {
                assertEquals(item, opened)
                assertEquals(1, copies)
                assertEquals(address.zipCode, clipboardText())
            }
        }
    }
}
