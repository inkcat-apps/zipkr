package com.jewan.zipkr.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Sido
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SidoSelectorSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tappingSelectedRegionClearsFilter() {
        var selection: Sido? = Sido.SEOUL
        compose.setContent {
            SidoSelectorSheet(selected = selection, onSelect = { selection = it }, onDismiss = {})
        }
        compose.onNodeWithText(compose.activity.getString(R.string.sido_seoul)).assertIsSelected().performClick()
        compose.runOnIdle { assertNull(selection) }
    }
}
