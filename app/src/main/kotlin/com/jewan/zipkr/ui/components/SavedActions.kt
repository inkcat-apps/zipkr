package com.jewan.zipkr.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.search.SearchViewModel
import kotlinx.coroutines.launch
import java.io.IOException

internal data class SavedActions(
    val onCopyPostalCode: () -> Unit,
    val onRenameFavorite: (Address, String) -> Unit,
    val onRemoveRecent: (Address) -> Unit,
)

@Composable
internal fun rememberSavedActions(
    viewModel: SearchViewModel,
    host: SnackbarHostState,
): SavedActions {
    val scope = rememberCoroutineScope()
    val removed = stringResource(R.string.saved_recent_removed)
    val undo = stringResource(R.string.saved_undo)
    val failed = stringResource(R.string.saved_change_failed)

    fun edit(action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
            } catch (_: IOException) {
                host.showSnackbar(failed)
            }
        }
    }

    return remember(scope, host, viewModel, removed, undo, failed) {
        SavedActions(
            onCopyPostalCode = viewModel::trackCopyPostalCode,
            onRenameFavorite = { address, name -> edit { viewModel.renameFavorite(address, name) } },
            onRemoveRecent = { address ->
                edit {
                    val restore = viewModel.removeRecent(address) ?: return@edit
                    val result = host.showSnackbar(removed, undo, duration = SnackbarDuration.Short)
                    if (result == SnackbarResult.ActionPerformed && !restore()) host.showSnackbar(failed)
                }
            },
        )
    }
}
