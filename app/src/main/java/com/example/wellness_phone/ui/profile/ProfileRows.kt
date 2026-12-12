package com.example.wellness_phone.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.wellness_phone.ui.theme.Spacing

// Headings and text blocks sit at the screen padding.
val PROFILE_INSET = Spacing.screen

// List rows bring their own 16 dp inset; this outer padding adds up to the screen padding, so rows line up with text.
val ROW_OUTSET = Spacing.screen - Spacing.m

/** A heading, at most one short sentence, then the section's rows. */
@Composable
fun ProfileSection(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Column {
        Column(Modifier.padding(horizontal = PROFILE_INSET), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        content()
    }
}

/** A row that opens a sub-screen: a list row with a trailing chevron, not a button. */
@Composable
fun NavigationRow(headline: String, supporting: @Composable (() -> Unit)?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(headline) },
        supportingContent = supporting,
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = profileRowColors(),
        modifier = Modifier.padding(horizontal = ROW_OUTSET).clickable(role = Role.Button, onClick = onClick),
    )
}

// The rows sit on the screen background, not on a lighter surface strip.
@Composable
fun profileRowColors() = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background)
