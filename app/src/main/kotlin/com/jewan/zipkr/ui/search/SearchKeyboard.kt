package com.jewan.zipkr.ui.search

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import com.jewan.zipkr.BuildConfig
import kotlinx.coroutines.flow.first

@Composable
internal fun rememberSearchFocusRequester(): FocusRequester {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val window = LocalWindowInfo.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    var visible by rememberSaveable { mutableStateOf(!BuildConfig.STORE_SCREENSHOTS) }

    LaunchedEffect(Unit) {
        // Wait for Android to restore input focus before restoring the keyboard.
        snapshotFlow { window.isWindowFocused }.first { it }
        if (visible) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
        snapshotFlow { ime.getBottom(density) > 0 }.collect { visible = it }
    }
    return focus
}
