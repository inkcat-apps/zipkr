package com.jewan.zipkr.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.jewan.zipkr.R
import com.jewan.zipkr.ui.components.AddressCopy
import com.jewan.zipkr.ui.components.AddressLine
import com.jewan.zipkr.ui.components.CopyField
import com.jewan.zipkr.ui.components.PostalText
import com.jewan.zipkr.ui.theme.ZipkrSpacing

@Composable
internal fun DetailHeader(
    copy: AddressCopy,
    query: String,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = ZipkrSpacing.md, vertical = ZipkrSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(ZipkrSpacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PostalText(copy, Modifier.weight(1f), large = true)
            FavoriteToggle(isFavorite, onFavoriteToggle, MaterialTheme.colorScheme.primary)
        }
        AddressLine(copy, CopyField.Road, query)
        AddressLine(copy, CopyField.Jibun, query)
        AddressLine(copy, CopyField.English, query)
    }
}

@Composable
private fun FavoriteToggle(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    brand: Color,
) {
    val descriptionRes = if (isFavorite) R.string.favorite_remove else R.string.favorite_add
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(descriptionRes),
            tint = if (isFavorite) brand else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
