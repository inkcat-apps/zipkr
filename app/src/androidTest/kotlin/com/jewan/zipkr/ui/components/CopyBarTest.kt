package com.jewan.zipkr.ui.components

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CopyBarTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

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
