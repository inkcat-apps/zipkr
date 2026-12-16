package com.jewan.zipkr.ui.components

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.data.SavedFavorite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SavedActionsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun savedActionsDoNotOpenAddressOrCopyNickname() {
        val address = Address("00000", "가상로 1", "", "", "", "", "", "")
        val recent = address.copy(roadAddress = "가상로 2")
        var opened: Address? = null
        var renamed: SavedFavorite? = null
        var removed: Address? = null
        var copies = 0
        compose.setContent {
            HistoryFavoritesPanel(
                favorites = listOf(SavedFavorite(address, "테스트")),
                recent = listOf(recent),
                onAddressClick = { opened = it },
                actions =
                    SavedActions(
                        onCopyPostalCode = { copies++ },
                        onRenameFavorite = { item, name -> renamed = SavedFavorite(item, name) },
                        onRemoveRecent = { removed = it },
                    ),
            )
        }

        val activity = compose.activity
        val copyLabel = activity.getString(R.string.saved_copy_postal, address.zipCode)
        compose.onNodeWithContentDescription(copyLabel).performClick()
        compose.runOnIdle {
            val clipboard = activity.getSystemService(ClipboardManager::class.java)
            val copied =
                clipboard.primaryClip
                    ?.getItemAt(0)
                    ?.text
                    ?.toString()
            assertEquals(address.zipCode, copied)
            assertEquals(1, copies)
        }
        compose.onNodeWithContentDescription(activity.getString(R.string.saved_remove_recent)).performClick()
        compose.onNodeWithContentDescription(activity.getString(R.string.saved_nickname)).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("새 별명")
        compose.onNodeWithText(activity.getString(R.string.saved_save)).performClick()
        compose.runOnIdle {
            assertEquals(recent, removed)
            assertEquals(SavedFavorite(address, "새 별명"), renamed)
            assertNull(opened)
        }
        compose.onNodeWithText(address.roadAddress).performClick()
        compose.runOnIdle { assertEquals(address, opened) }
    }
}
