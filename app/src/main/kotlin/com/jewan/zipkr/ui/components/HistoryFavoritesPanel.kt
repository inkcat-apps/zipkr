package com.jewan.zipkr.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing

private val ACTION_ICON_SIZE = 18.dp
private val ZIP_FONT_SIZE = 14.sp

@Composable
internal fun HistoryFavoritesPanel(
    favorites: List<Address>,
    recent: List<Address>,
    onAddressClick: (Address) -> Unit,
    actions: SavedActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        if (favorites.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.favorites_section_title), Icons.Filled.Star) }
            items(favorites, key = { "fav-${it.stableKey}" }) { address ->
                AddressRow(
                    address = address,
                    onClick = { onAddressClick(address) },
                    onCopy = actions.onCopyPostalCode,
                )
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.recent_section_title), Icons.Outlined.Schedule) }
            items(recent, key = { "rec-${it.stableKey}" }) { address ->
                AddressRow(
                    address = address,
                    onClick = { onAddressClick(address) },
                    onRemove = { actions.onRemoveRecent(address) },
                )
            }
        }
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
    onRemove: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = ZipkrSpacing.md, end = ZipkrSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = address.roadAddress,
                modifier = Modifier.weight(1f).padding(vertical = ZipkrSpacing.sm),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            PostalCode(address.zipCode, onCopy)
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.saved_remove_recent),
                        modifier = Modifier.size(ACTION_ICON_SIZE),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
