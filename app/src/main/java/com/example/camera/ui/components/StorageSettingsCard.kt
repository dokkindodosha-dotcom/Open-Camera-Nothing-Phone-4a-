package com.example.camera.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.camera.model.CameraSettingsState
import com.example.data.StorageHelper

@Composable
fun StorageSettingsCard(
    settings: CameraSettingsState,
    onSetSaveFolderUri: (String?) -> Unit,
    onSetSubfolder: (String) -> Unit,
    onSetPrefix: (String) -> Unit,
) {
    val context = LocalContext.current
    var subfolderDraft by remember(settings.saveSubfolder) { mutableStateOf(settings.saveSubfolder) }
    var prefixDraft by remember(settings.filenamePrefix) { mutableStateOf(settings.filenamePrefix) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            onSetSaveFolderUri(uri.toString())
        }
    }

    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.settings_section_storage),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Text(
                text = stringResource(R.string.settings_save_folder_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (settings.saveFolderUri.isNullOrBlank()) {
                    stringResource(R.string.settings_save_folder_default, settings.saveSubfolder)
                } else {
                    StorageHelper.formatTreeUriLabel(settings.saveFolderUri)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("setting_save_folder_label"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { folderPickerLauncher.launch(null) },
                    modifier = Modifier.testTag("setting_choose_folder_button"),
                ) {
                    Text(stringResource(R.string.settings_choose_folder))
                }
                if (!settings.saveFolderUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onSetSaveFolderUri(null) },
                        modifier = Modifier.testTag("setting_reset_folder_button"),
                    ) {
                        Text(stringResource(R.string.settings_reset_folder))
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            OutlinedTextField(
                value = subfolderDraft,
                onValueChange = { subfolderDraft = it.take(40) },
                label = { Text(stringResource(R.string.settings_subfolder_title)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setting_subfolder_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = prefixDraft,
                onValueChange = { prefixDraft = it.take(16) },
                label = { Text(stringResource(R.string.settings_prefix_title)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setting_prefix_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSetSubfolder(subfolderDraft)
                    onSetPrefix(prefixDraft)
                },
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("setting_save_naming_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}
