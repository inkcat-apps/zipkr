package com.jewan.zipkr.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.data.SavedFavorite
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing

private val ACTION_ICON_SIZE = 18.dp
private val ZIP_FONT_SIZE = 14.sp

@Composable
internal fun HistoryFavoritesPanel(
    favorites: List<SavedFavorite>,
    recent: List<Address>,
    onAddressClick: (Address) -> Unit,
    actions: SavedActions,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<SavedFavorite?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        if (favorites.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.favorites_section_title), Icons.Filled.Star) }
            items(favorites, key = { "fav-${it.address.stableKey}" }) { favorite ->
                AddressRow(
                    address = favorite.address,
                    nickname = favorite.nickname,
                    onClick = { onAddressClick(favorite.address) },
                    onCopy = actions.onCopyPostalCode,
                    onAction = { editing = favorite },
                )
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.recent_section_title), Icons.Outlined.Schedule) }
            items(recent, key = { "rec-${it.stableKey}" }) { address ->
                AddressRow(
                    address = address,
                    onClick = { onAddressClick(address) },
                    onAction = { actions.onRemoveRecent(address) },
                )
            }
        }
    }
    editing?.let { favorite ->
        FavoriteNameDialog(
            favorite = favorite,
            onDismiss = { editing = null },
            onSave = { name ->
                actions.onRenameFavorite(favorite.address, name)
                editing = null
            },
        )
    }
}

@Composable
private fun SectionTitle(
    text: String,
    icon: ImageVector,
) {
    Row(
        modifier = Modifier.padding(top = ZipkrSpacing.sm).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(ACTION_ICON_SIZE),
        )
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddressRow(
    address: Address,
    onClick: () -> Unit,
    onAction: () -> Unit,
    nickname: String = "",
    onCopy: (() -> Unit)? = null,
) {
    val favorite = onCopy != null
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = ZipkrSpacing.md, end = ZipkrSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = ZipkrSpacing.sm)) {
                if (nickname.isNotBlank()) {
                    Text(nickname, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = address.roadAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (nickname.isBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PostalCode(address.zipCode, onCopy)
            IconButton(onClick = onAction) {
                Icon(
                    imageVector = if (favorite) Icons.Outlined.Edit else Icons.Outlined.Close,
                    contentDescription =
                        stringResource(if (favorite) R.string.saved_nickname else R.string.saved_remove_recent),
                    modifier = Modifier.size(ACTION_ICON_SIZE),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PostalCode(
    code: String,
    onCopy: (() -> Unit)?,
) {
    if (onCopy == null) {
        Text(
            text = code,
            modifier = Modifier.padding(start = ZipkrSpacing.sm),
            fontFamily = ZipkrMono,
            fontSize = ZIP_FONT_SIZE,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val view = LocalView.current
    val label = stringResource(R.string.copy_zip_label)
    val description = stringResource(R.string.saved_copy_postal, code)
    TextButton(
        modifier = Modifier.semantics { contentDescription = description },
        onClick = {
            copyAddressText(view, label, code)
            onCopy()
        },
    ) {
        Text(code, fontFamily = ZipkrMono, fontSize = ZIP_FONT_SIZE, fontWeight = FontWeight.SemiBold)
        Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = null,
            modifier = Modifier.padding(start = ZipkrSpacing.xs).size(ZipkrSpacing.md),
        )
    }
}

@Composable
private fun FavoriteNameDialog(
    favorite: SavedFavorite,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(favorite) { mutableStateOf(favorite.nickname) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saved_nickname)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm)) {
                Text(favorite.address.roadAddress, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (favorite.nickname.isNotEmpty()) {
                    Text(stringResource(R.string.saved_clear_hint), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.trim() != favorite.nickname) {
                Text(stringResource(R.string.saved_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.saved_cancel)) }
        },
    )
}
