package com.example.wellness_phone.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary

/** Buton floating care readuce camera pe poziția utilizatorului. */
@Composable
fun RecenterButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.border(1.5.dp, NeonCyan, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        containerColor = SheetBackground,
        contentColor = NeonCyan,
    ) {
        Text("◎  Recenter", fontWeight = FontWeight.Bold)
    }
}

/** Progresul utilizatorului: câte quest-uri a completat din total. */
@Composable
fun QuestProgressBadge(completed: Int, total: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(SheetBackground.copy(alpha = 0.92f), RoundedCornerShape(16.dp))
            .border(1.dp, NeonMagenta.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text("$completed/$total", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("săli completate", color = TextSecondary, fontSize = 13.sp)
    }
}

/** Afișat când quest-urile nu s-au putut încărca. */
@Composable
fun RetryCard(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(SheetBackground, RoundedCornerShape(20.dp))
            .border(1.dp, NeonMagenta, RoundedCornerShape(20.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Quest-urile nu s-au încărcat", color = NeonMagenta, fontWeight = FontWeight.Bold)
        OutlinedButton(
            onClick = onRetry,
            border = BorderStroke(1.dp, NeonCyan),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            Text("Reîncearcă", color = NeonCyan)
        }
    }
}
