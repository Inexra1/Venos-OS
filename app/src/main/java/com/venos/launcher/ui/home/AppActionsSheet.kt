package com.venos.launcher.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.AppShortcutItem
import com.venos.launcher.domain.model.LauncherFolder
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.ui.components.AppIconView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(
  app: AppEntry,
  shortcuts: List<AppShortcutItem>,
  folders: List<LauncherFolder>,
  appsProvider: InstalledAppsProvider,
  onDismiss: () -> Unit,
  onOpenApp: () -> Unit,
  onToggleFavorite: () -> Unit,
  onRenameApp: (String?) -> Unit,
  onHideApp: () -> Unit,
  onOpenAppInfo: () -> Unit,
  onLaunchShortcut: (AppShortcutItem) -> Unit,
  onToggleFolderMembership: (LauncherFolder) -> Unit,
  onCreateFolderWithApp: (String) -> Unit,
) {
  var showRenameDialog by remember { mutableStateOf(false) }
  var showFolderPicker by remember { mutableStateOf(false) }
  var showNewFolderDialog by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        AppIconView(
          componentKey = app.componentKey,
          label = app.effectiveLabel,
          iconSize = 44.dp,
          appsProvider = appsProvider,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = app.effectiveLabel,
            style = MaterialTheme.typography.titleLarge,
          )
          if (app.customLabel != null) {
            Text(
              text = "Original: ${app.systemLabel}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Text(
              text = app.packageName,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

      SheetActionRow(
        icon = Icons.AutoMirrored.Outlined.OpenInNew,
        label = stringResource(R.string.action_open_app),
        onClick = onOpenApp,
        modifier = Modifier.testTag("sheet_action_open"),
      )
      SheetActionRow(
        icon = if (app.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline,
        label = stringResource(
          if (app.isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite
        ),
        onClick = onToggleFavorite,
        modifier = Modifier.testTag("sheet_action_favorite"),
      )
      SheetActionRow(
        icon = Icons.Outlined.Folder,
        label = stringResource(R.string.action_add_to_folder),
        onClick = { showFolderPicker = true },
        modifier = Modifier.testTag("sheet_action_folder"),
      )
      SheetActionRow(
        icon = Icons.Outlined.Edit,
        label = stringResource(R.string.action_rename_label),
        onClick = { showRenameDialog = true },
        modifier = Modifier.testTag("sheet_action_rename"),
      )
      SheetActionRow(
        icon = Icons.Outlined.VisibilityOff,
        label = stringResource(R.string.action_hide_app),
        onClick = onHideApp,
        modifier = Modifier.testTag("sheet_action_hide"),
      )
      SheetActionRow(
        icon = Icons.Outlined.Info,
        label = stringResource(R.string.action_app_info),
        onClick = onOpenAppInfo,
        modifier = Modifier.testTag("sheet_action_info"),
      )

      if (shortcuts.isNotEmpty()) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(
          text = stringResource(R.string.action_shortcuts_heading),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
        )
        shortcuts.forEach { shortcut ->
          SheetActionRow(
            icon = Icons.Outlined.Bolt,
            label = shortcut.longLabel ?: shortcut.shortLabel,
            onClick = { onLaunchShortcut(shortcut) },
          )
        }
      }
    }
  }

  if (showRenameDialog) {
    var draft by remember(app.componentKey) { mutableStateOf(app.effectiveLabel) }
    AlertDialog(
      onDismissRequest = { showRenameDialog = false },
      title = { Text(stringResource(R.string.action_rename_label)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            singleLine = true,
            label = { Text("Display name") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rename_app_input"),
          )
          if (app.customLabel != null) {
            TextButton(
              onClick = {
                onRenameApp(null)
                showRenameDialog = false
              },
            ) {
              Text(stringResource(R.string.action_reset_label))
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            onRenameApp(draft.trim().takeIf { it.isNotEmpty() && it != app.systemLabel })
            showRenameDialog = false
          },
          modifier = Modifier.testTag("rename_app_save"),
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showRenameDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  if (showFolderPicker) {
    AlertDialog(
      onDismissRequest = { showFolderPicker = false },
      title = { Text(stringResource(R.string.action_add_to_folder)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (folders.isEmpty()) {
            Text(
              text = "No folders created yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            folders.forEach { folder ->
              val isMember = folder.id in app.folderIds
              Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isMember) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onToggleFolderMembership(folder) },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = folder.name,
                    style = MaterialTheme.typography.bodyLarge,
                  )
                  Text(
                    text = if (isMember) "Added" else "Add",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          TextButton(
            onClick = {
              showFolderPicker = false
              showNewFolderDialog = true
            },
          ) {
            Icon(Icons.Outlined.CreateNewFolder, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.folder_create))
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showFolderPicker = false }) {
          Text(stringResource(R.string.done))
        }
      },
    )
  }

  if (showNewFolderDialog) {
    var folderName by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showNewFolderDialog = false },
      title = { Text(stringResource(R.string.folder_create)) },
      text = {
        OutlinedTextField(
          value = folderName,
          onValueChange = { folderName = it },
          singleLine = true,
          label = { Text(stringResource(R.string.folder_name_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          enabled = folderName.isNotBlank(),
          onClick = {
            onCreateFolderWithApp(folderName.trim())
            showNewFolderDialog = false
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewFolderDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 24.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
