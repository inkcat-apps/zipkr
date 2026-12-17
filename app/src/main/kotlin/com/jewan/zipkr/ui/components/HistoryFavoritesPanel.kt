package com.jewan.zipkr.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jewan.zipkr.R
import com.jewan.zipkr.data.Address
import com.jewan.zipkr.ui.theme.ZipkrMono
import com.jewan.zipkr.ui.theme.ZipkrSpacing

private val ACTION_ICON_SIZE = 18.dp
private val ACTION_SIZE = 48.dp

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
        modifier = Modifier.padding(top = ZipkrSpacing.sm, start = ZipkrSpacing.xs).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZipkrSpacing.sm),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(ACTION_ICON_SIZE),
        )
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddressRow(
    address: Address,
    onClick: () -> Unit,
    onCopy: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = ZipkrSpacing.md, end = ZipkrSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SavedRoadAddress(address.roadAddress, Modifier.weight(1f))
            PostalCode(address, onCopy)
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(ACTION_SIZE)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.saved_remove_recent, address.roadAddress),
                        modifier = Modifier.size(ACTION_ICON_SIZE),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedRoadAddress(
    full: String,
    modifier: Modifier,
) {
    BoxWithConstraints(
        modifier.heightIn(min = ACTION_SIZE).padding(vertical = ZipkrSpacing.sm),
        contentAlignment = Alignment.CenterStart,
    ) {
        val style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
        val measurer = rememberTextMeasurer()
        val road = full.substringBefore(" (")
        val local = road.substringAfter(' ')
        val display =
            listOf(full, road, local).firstOrNull {
                measurer.measure(it, style).size.width <= constraints.maxWidth
            } ?: local.substringAfter(' ').takeIf { ' ' in it } ?: local
        Text(
            text = display,
            modifier = Modifier.clearAndSetSemantics { contentDescription = full },
            style = style,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PostalCode(
    address: Address,
    onCopy: (() -> Unit)?,
) {
    val copy = if (onCopy != null) rememberAddressCopy(address) { onCopy() } else null
    val copied = copy?.copied == CopyField.Zip
    val colors = MaterialTheme.colorScheme
    Text(
        text = address.zipCode,
        modifier = Modifier.padding(start = ZipkrSpacing.sm).copyHighlight(copied),
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = ZipkrMono,
        fontWeight = FontWeight.Bold,
        color =
            when {
                copied -> colors.onSurface
                copy != null -> colors.primary
                else -> colors.onSurfaceVariant
            },
    )
    if (copy != null) {
        val copiedLabel = stringResource(R.string.result_copied)
        IconButton(
            onClick = { copy.onCopy(CopyField.Zip) },
            modifier = Modifier.size(ACTION_SIZE).semantics { if (copied) stateDescription = copiedLabel },
            enabled = address.zipCode.isNotBlank(),
        ) {
            Icon(
                imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.saved_copy_postal, address.zipCode),
                modifier = Modifier.size(ACTION_ICON_SIZE),
                tint = colors.primary,
            )
        }
    }
}
