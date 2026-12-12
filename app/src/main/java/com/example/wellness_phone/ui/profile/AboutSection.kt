package com.example.wellness_phone.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.components.Hairline

// Opened from the last rows of Profile: what is kept, what is sent, the version, and deleting everything.
// onVersionHeld: debug builds only; the version line gives no sign that it can be held.
@Composable
fun AboutScreen(
    versionName: String,
    onDeleteAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onVersionHeld: (() -> Unit)? = null,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    ProfileSubScreen(stringResource(R.string.profile_about_title), onBack, modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            InfoRow(stringResource(R.string.profile_about_stored_title), stringResource(R.string.profile_about_stored_text))
            InfoRow(stringResource(R.string.profile_about_sent_title), stringResource(R.string.profile_about_sent_text))
            InfoRow(stringResource(R.string.profile_about_version), versionName, Modifier.onHeld(onVersionHeld))
            Hairline(Modifier.padding(horizontal = PROFILE_INSET))
            ListItem(
                headlineContent = { Text(stringResource(R.string.profile_delete_title)) },
                supportingContent = { Text(stringResource(R.string.profile_delete_text)) },
                colors = profileRowColors(),
                modifier = Modifier.padding(horizontal = ROW_OUTSET).clickable(role = Role.Button) { confirming = true },
            )
        }
    }
    if (confirming) {
        DeleteAllDialog(onConfirm = { confirming = false; onDeleteAll() }, onDismiss = { confirming = false })
    }
}

@Composable
private fun InfoRow(headline: String, text: String, modifier: Modifier = Modifier) {
    ListItem(
        headlineContent = { Text(headline) },
        supportingContent = { Text(text) },
        colors = profileRowColors(),
        modifier = modifier.padding(horizontal = ROW_OUTSET),
    )
}

// A bare gesture, unlike combinedClickable: no ripple and no long-press action announced.
private fun Modifier.onHeld(onHeld: (() -> Unit)?): Modifier {
    if (onHeld == null) return this
    return pointerInput(onHeld) { detectTapGestures(onLongPress = { onHeld() }) }
}

@Composable
private fun DeleteAllDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_delete_dialog_title)) },
        text = { Text(stringResource(R.string.profile_delete_dialog_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.profile_delete_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.add_pref_cancel)) } },
    )
}
