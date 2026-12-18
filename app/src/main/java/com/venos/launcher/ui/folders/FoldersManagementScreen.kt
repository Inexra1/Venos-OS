package com.venos.launcher.ui.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.LauncherFolder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersManagementScreen(
  folders: List<LauncherFolder>,
  allVisibleApps: List<AppEntry>,
  onCreateFolder: (String) -> Unit,
  onRenameFolder: (Long, String) -> Unit,
  onDeleteFolder: (Long) -> Unit,
  onReorderFolders: (List<Long>) -> Unit,
  onToggleAppInFolder: (LauncherFolder, AppEntry) -> Unit,
  onBack: () -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var renamingFolder by remember { mutableStateOf<LauncherFolder?>(null) }
  var editingAppsFolder by remember { mutableStateOf<LauncherFolder?>(null) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_manage_folders)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.onboarding_back))
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateDialog = true },
        modifier = Modifier.testTag("create_folder_fab"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.folder_create))
      }
    },
  ) { innerPadding ->
    Box(
      contentAlignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (folders.isEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("No folders yet", style = MaterialTheme.typography.titleLarge)
          Text(
            "Group related apps into tidy collections shown in your Favorites area.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        ) {
          itemsIndexed(
            items = folders,
            key = { _, folder -> folder.id },
          ) { index, folder ->
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              tonalElevation = 1.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                  Text(folder.name, style = MaterialTheme.typography.titleMedium)
                  Text(
                    "${folder.apps.size} apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  enabled = index > 0,
                  onClick = {
                    val ids = folders.map { it.id }.toMutableList()
                    val id = ids.removeAt(index)
                    ids.add(index - 1, id)
                    onReorderFolders(ids)
                  },
                ) {
                  Icon(Icons.Outlined.ArrowUpward, contentDescription = stringResource(R.string.move_up))
                }
                IconButton(
                  enabled = index < folders.lastIndex,
                  onClick = {
                    val ids = folders.map { it.id }.toMutableList()
                    val id = ids.removeAt(index)
                    ids.add(index + 1, id)
                    onReorderFolders(ids)
                  },
                ) {
                  Icon(Icons.Outlined.ArrowDownward, contentDescription = stringResource(R.string.move_down))
                }
                IconButton(onClick = { editingAppsFolder = folder }) {
                  Icon(Icons.Outlined.PlaylistAdd, contentDescription = stringResource(R.string.folder_manage_apps))
                }
                IconButton(onClick = { renamingFolder = folder }) {
                  Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.folder_rename))
                }
                IconButton(onClick = { onDeleteFolder(folder.id) }) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.folder_delete))
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(stringResource(R.string.folder_create)) },
      text = {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          singleLine = true,
          label = { Text(stringResource(R.string.folder_name_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          enabled = name.isNotBlank(),
          onClick = {
            onCreateFolder(name.trim())
            showCreateDialog = false
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }

  renamingFolder?.let { folder ->
    var draft by remember(folder.id) { mutableStateOf(folder.name) }
    AlertDialog(
      onDismissRequest = { renamingFolder = null },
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
            onRenameFolder(folder.id, draft.trim())
            renamingFolder = null
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { renamingFolder = null }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }

  editingAppsFolder?.let { staleFolder ->
    val liveFolder = folders.firstOrNull { it.id == staleFolder.id } ?: staleFolder
    val memberKeys = liveFolder.apps.map { it.componentKey }.toSet()
    AlertDialog(
      onDismissRequest = { editingAppsFolder = null },
      title = { Text("${liveFolder.name} apps") },
      text = {
        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
          items(allVisibleApps, key = { it.componentKey }) { app ->
            val checked = app.componentKey in memberKeys
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleAppInFolder(liveFolder, app) }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = { onToggleAppInFolder(liveFolder, app) },
              )
              Text(app.effectiveLabel, style = MaterialTheme.typography.bodyLarge)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { editingAppsFolder = null }) {
          Text(stringResource(R.string.done))
        }
      },
    )
  }
}
