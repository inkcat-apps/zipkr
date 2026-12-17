package com.jewan.zipkr.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Sido
import com.jewan.zipkr.ui.theme.ZipkrTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SearchInputRowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun regionMatchesFieldBoundsAtEveryTextScale() {
        val scale = mutableStateOf(1f)
        val state = mutableStateOf(SearchUiState())
        compose.setContent {
            val density = Density(LocalDensity.current.density, scale.value)
            CompositionLocalProvider(LocalDensity provides density) {
                ZipkrTheme {
                    Box(Modifier.width(288.dp)) {
                        SearchInputRow(state.value, {}, {}, {})
                    }
                }
            }
        }
        val label = compose.activity.getString(R.string.sido_anchor_action)
        val region = compose.onNodeWithContentDescription(label)
        val field = compose.onNode(hasSetTextAction())
        for (size in listOf(1f, 1.3f, 2f)) {
            for (selection in listOf(null, Sido.SEOUL)) {
                compose.runOnIdle {
                    scale.value = size
                    state.value = SearchUiState(selectedSido = selection)
                }
                val left = region.fetchSemanticsNode().boundsInRoot
                val right = field.fetchSemanticsNode().boundsInRoot
                assertTrue(left.right < right.left)
                assertEquals(left.top, right.top, 0f)
                assertEquals(left.bottom, right.bottom, 0f)
                compose.runOnIdle { state.value = state.value.copy(query = "07235") }
                assertEquals(right.left, field.fetchSemanticsNode().boundsInRoot.left, 0f)
            }
        }
    }
}
