package com.example.wellness_phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.theme.ExtendedTheme

private val PillShape = RoundedCornerShape(50)
private val STATUS_ICON_SIZE = 16.dp
private val STATUS_GAP = 6.dp

// Wind-down makes the screen gray, so a state always has an icon and a label, never only a colour.
@Composable
fun TaskStatusPill(isCompleted: Boolean, modifier: Modifier = Modifier) {
    if (isCompleted) {
        StatusRow(
            icon = painterResource(R.drawable.ic_check_circle),
            text = stringResource(R.string.tasks_status_completed),
            tint = ExtendedTheme.colors.success,
            modifier = modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, PillShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    } else {
        StatusRow(
            icon = painterResource(R.drawable.ic_circle_outline),
            text = stringResource(R.string.tasks_status_active),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, PillShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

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
