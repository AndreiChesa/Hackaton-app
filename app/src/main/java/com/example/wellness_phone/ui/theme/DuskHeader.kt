package com.example.wellness_phone.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R

private val DUSK_HEADER_MIN_HEIGHT = 56.dp
private val DUSK_HEADER_PADDING = 16.dp
private val DUSK_HEADER_ICON_SIZE = 20.dp

/**
 * The dusk band: a soft sunset gradient behind an icon and a label. The gradient is decoration only;
 * the icon and the words carry the meaning, so the band still reads when wind-down turns the screen gray.
 */
@Composable
fun DuskHeader(label: String, modifier: Modifier = Modifier, @DrawableRes icon: Int = R.drawable.ic_dark_mode) {
    val gradient = Brush.verticalGradient(ExtendedTheme.colors.duskGradient.map { it.copy(alpha = DUSK_GRADIENT_ALPHA) })
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .background(gradient)
            .heightIn(min = DUSK_HEADER_MIN_HEIGHT)
            .padding(DUSK_HEADER_PADDING),
        horizontalArrangement = Arrangement.spacedBy(DUSK_HEADER_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(DUSK_HEADER_ICON_SIZE),
        )
        Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
