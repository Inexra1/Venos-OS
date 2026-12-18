package com.venos.launcher.ui.folders

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.LauncherFolder
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.ui.components.AppIconView

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderDialog(
  folder: LauncherFolder,
  preferences: LauncherPreferences,
  appsProvider: InstalledAppsProvider,
  onLaunchApp: (AppEntry) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onRenameFolder: (String) -> Unit,
  onDeleteFolder: () -> Unit,
  onRemoveApp: (AppEntry) -> Unit,
  onDismiss: () -> Unit,
) {
  var showRename by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("folder_dialog"),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = folder.name,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
          )
          Row {
            IconButton(onClick = { showRename = true }) {
              Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.folder_rename))
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.folder_delete))
            }
            IconButton(onClick = onDismiss) {
              Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
            }
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        if (folder.apps.isEmpty()) {
          Text(
            text = stringResource(R.string.folder_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            folder.apps.forEach { app ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .combinedClickable(
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onLongPressApp(app) },
                  )
                  .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (preferences.showAppIcons) {
                  AppIconView(
                    componentKey = app.componentKey,
                    label = app.effectiveLabel,
                    iconSize = preferences.iconSizeDp.dp,
                    appsProvider = appsProvider,
                  )
                }
                Text(
                  text = app.effectiveLabel,
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onRemoveApp(app) }) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_remove_from_folder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showRename) {
    var draft by remember(folder.id) { mutableStateOf(folder.name) }
    AlertDialog(
      onDismissRequest = { showRename = false },
      title = { Text(stringResource(R.string.folder_rename)) },
      text = {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it },
          singleLine = true,
          label = { Text(stringResource(R.string.folder_name_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          enabled = draft.isNotBlank(),
          onClick = {
            onRenameFolder(draft.trim())
            showRename = false
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showRename = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text(stringResource(R.string.folder_delete)) },
      text = { Text("Delete folder “${folder.name}”? Apps inside will stay installed.") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteFolder()
            showDeleteConfirm = false
          },
        ) {
          Text(stringResource(R.string.delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}
