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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.formatDurationWords
import com.example.wellness_phone.viewmodel.DwellProgress

private val BannerShape = RoundedCornerShape(16.dp)
private val BannerBorder = Brush.horizontalGradient(listOf(NeonMagenta, NeonCyan))

@Composable
fun DwellProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { fraction },
        color = NeonMagenta,
        trackColor = Color.White.copy(alpha = 0.08f),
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(SheetBackground.copy(alpha = 0.94f), BannerShape)
            .border(1.5.dp, BannerBorder, BannerShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dwell_banner_header),
                    color = NeonMagenta,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = gymName,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = progress.elapsedLabel,
                color = NeonCyan,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = " / ${progress.requiredLabel}",
                color = TextSecondary,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        DwellProgressBar(progress.fraction)
    }
}

/** Debug-only chip switching dwell duration. Labels are derived from [DwellMode]. */
@Composable
fun DwellModeChip(
    mode: DwellMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDemo = mode == DwellMode.DEMO
    val color = if (isDemo) NeonMagenta else TextSecondary
    val shape = RoundedCornerShape(50)
    val cd = stringResource(
        R.string.dwell_chip_cd_format,
        mode.labelPrefix,
        formatDurationWords(mode.requiredMillis),
    )
    val actionLabel = stringResource(R.string.dwell_chip_action_label)
    Text(
        text = mode.chipLabel,
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .clip(shape)
            .background(SheetBackground.copy(alpha = 0.92f))
            .border(1.dp, color.copy(alpha = if (isDemo) 1f else 0.5f), shape)
            .clickable(role = Role.Switch, onClickLabel = actionLabel) { onToggle() }
            .semantics { contentDescription = cd }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}
