package com.example.wellness_phone.ui.monitoring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.components.Hairline
import com.example.wellness_phone.ui.theme.Spacing

private val STATUS_ICON_SIZE = 18.dp

// A line above the tabs, closed by a hairline: no box, and text actions so the tab keeps its one filled button.
@Composable
fun MonitoringOffNotice(onAllowAccess: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = Spacing.screen, end = Spacing.m, top = Spacing.m)) {
            // A neutral icon next to the words, not a warning colour: nothing is broken, a permission is missing.
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_circle_outline),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(STATUS_ICON_SIZE),
                )
                Text(text = stringResource(R.string.monitoring_off_message), style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.monitoring_off_dismiss)) }
                TextButton(onClick = onAllowAccess) { Text(stringResource(R.string.monitoring_off_allow)) }
            }
        }
        Hairline()
    }
}
