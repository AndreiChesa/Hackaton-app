package com.example.wellness_phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.theme.Spacing
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.viewmodel.DwellProgress

private val BannerShape = RoundedCornerShape(16.dp)

@Composable
fun DwellProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { fraction },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        drawStopIndicator = {},
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
    )
}

@Composable
fun DwellBanner(
    gymName: String,
    progress: DwellProgress,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, BannerShape)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dwell_banner_header),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = gymName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.m))
            DwellTimer(progress)
        }
        DwellProgressBar(progress.fraction)
    }
}

@Composable
private fun DwellTimer(progress: DwellProgress) {
    Text(
        text = progress.elapsedLabel,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
    )
    Text(
        text = " / ${progress.requiredLabel}",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
    )
}

/** Debug-only chip switching dwell duration. Labels are derived from [DwellMode]; demo mode is the filled chip. */
@Composable
fun DwellModeChip(
    mode: DwellMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDemo = mode == DwellMode.DEMO
    val shape = RoundedCornerShape(50)
    val cd = stringResource(R.string.dwell_chip_cd_format, mode.chipLabel)
    val actionLabel = stringResource(R.string.dwell_chip_action_label)
    val look = if (isDemo) {
        Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
    } else {
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    }
    Text(
        text = mode.chipLabel,
        color = if (isDemo) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .clip(shape)
            .then(look)
            .clickable(role = Role.Switch, onClickLabel = actionLabel) { onToggle() }
            .semantics { contentDescription = cd }
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
    )
}
