package com.example.wellness_phone.ui.profile

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.example.wellness_phone.R

@Composable
fun AboutSection(versionName: String, onDeleteAll: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    ProfileSection(R.string.profile_about_title) {
        InfoRow(stringResource(R.string.profile_about_stored_title), stringResource(R.string.profile_about_stored_text))
        InfoRow(stringResource(R.string.profile_about_sent_title), stringResource(R.string.profile_about_sent_text))
        InfoRow(stringResource(R.string.profile_about_version), versionName)
        ListItem(
            headlineContent = { Text(stringResource(R.string.profile_delete_title)) },
            supportingContent = { Text(stringResource(R.string.profile_delete_text)) },
            colors = profileRowColors(),
            modifier = Modifier.clickable(role = Role.Button) { confirming = true },
        )
    }
    if (confirming) {
        DeleteAllDialog(onConfirm = { confirming = false; onDeleteAll() }, onDismiss = { confirming = false })
    }
}

@Composable
private fun InfoRow(headline: String, text: String) {
    ListItem(headlineContent = { Text(headline) }, supportingContent = { Text(text) }, colors = profileRowColors())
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
