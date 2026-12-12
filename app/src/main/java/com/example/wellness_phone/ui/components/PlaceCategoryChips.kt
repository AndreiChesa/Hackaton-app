package com.example.wellness_phone.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.PlaceCategory

/** The name of a kind of place the Map searches for; null for the kinds that only pick a pictogram. */
@StringRes
fun PlaceCategory.labelRes(): Int? = when (this) {
    PlaceCategory.GYM -> R.string.place_category_gym
    PlaceCategory.PARK -> R.string.place_category_park
    PlaceCategory.LIBRARY -> R.string.place_category_library
    PlaceCategory.CAFE -> R.string.place_category_cafe
    PlaceCategory.MUSEUM -> R.string.place_category_museum
    PlaceCategory.CINEMA -> R.string.place_category_cinema
    PlaceCategory.HACKATHON, PlaceCategory.OWN_PIN, PlaceCategory.GENERIC -> null
}

/** One chip per kind of place on the map; a shown kind is filled with a check, so the state survives gray. */
@Composable
fun PlaceCategoryChips(
    categories: List<PlaceCategory>,
    hidden: Set<PlaceCategory>,
    onToggle: (PlaceCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.horizontalScroll(rememberScrollState()),
    ) {
        categories.forEach { category ->
            val labelRes = category.labelRes() ?: return@forEach
            val shown = category !in hidden
            FilterChip(
                selected = shown,
                onClick = { onToggle(category) },
                label = { Text(stringResource(labelRes)) },
                leadingIcon = if (shown) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
                // The map is dark in both themes, so unselected chips get a solid surface to stay readable.
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
