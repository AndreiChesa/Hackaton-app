package com.example.wellness_phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary

private val ChipShape = RoundedCornerShape(50)
private val ChipHeight = 44.dp

/** O preferință: tap pe nume o activează / dezactivează, „×” o șterge. */
@Composable
fun PreferenceChip(
    item: PreferenceItem,
    enabled: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = item.isEnabled
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(ChipHeight)
            .clip(ChipShape)
            .background(if (selected) NeonCyan.copy(alpha = 0.14f) else SheetBackground)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) NeonCyan else TextSecondary.copy(alpha = 0.35f),
                shape = ChipShape,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxHeight()
                .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
                .padding(start = 16.dp, end = 6.dp),
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = item.name,
                color = if (selected) NeonCyan else Color.White,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .clickable(enabled = enabled, role = Role.Button, onClick = onDelete)
                .padding(start = 6.dp, end = 14.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Șterge ${item.name}",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Ultimul chip din listă: deschide dialogul pentru o preferință nouă. */
@Composable
fun AddPreferenceChip(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(ChipHeight)
            .clip(ChipShape)
            .border(1.dp, NeonMagenta.copy(alpha = if (enabled) 0.9f else 0.3f), ChipShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Adaugă preferință", color = NeonMagenta, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
