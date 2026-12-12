package com.example.wellness_phone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private val STATUS_ICON_SIZE = 18.dp
private val STATUS_GAP = 8.dp

// Wind-down makes the screen gray, so a state always has an icon and words, never only a colour.
@Composable
fun StatusRow(
    icon: Painter,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(STATUS_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(STATUS_ICON_SIZE))
        Text(text, color = tint, style = style)
    }
}
