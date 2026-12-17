package com.jewan.zipkr.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import com.jewan.zipkr.R
import com.jewan.zipkr.analytics.CopyKind
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.search.SearchViewModel
import kotlinx.coroutines.launch
import java.io.IOException

internal data class SavedActions(
    val onCopyPostalCode: () -> Unit,
    val onRemoveRecent: (Address) -> Unit,
)

@Composable
internal fun rememberSavedActions(
    viewModel: SearchViewModel,
    host: SnackbarHostState,
): SavedActions {
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.saved_change_failed)

    return remember(scope, host, viewModel, failed) {
        SavedActions(
            onCopyPostalCode = { viewModel.trackCopy(CopyKind.Zip) },
            onRemoveRecent = { address ->
                scope.launch {
                    try {
                        viewModel.removeRecent(address)
                    } catch (_: IOException) {
                        host.showSnackbar(failed)
                    }
                }
            },
        )
    }
}
