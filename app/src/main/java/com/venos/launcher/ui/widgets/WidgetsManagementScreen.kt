package com.venos.launcher.ui.widgets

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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.venos.launcher.domain.model.LauncherWidgetItem
import com.venos.launcher.domain.model.WidgetProviderOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsManagementScreen(
  widgets: List<LauncherWidgetItem>,
  loadAvailableProviders: suspend () -> List<WidgetProviderOption>,
  onRequestAddWidget: (WidgetProviderOption) -> Unit,
  onReorderWidgets: (List<Int>) -> Unit,
  onUpdateHeight: (Int, Int) -> Unit,
  onRemoveWidget: (Int) -> Unit,
  onBack: () -> Unit,
) {
  var showPicker by remember { mutableStateOf(false) }
  var providers by remember { mutableStateOf<List<WidgetProviderOption>>(emptyList()) }

  LaunchedEffect(showPicker) {
    if (showPicker) {
      providers = loadAvailableProviders()
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.widgets_manage)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.onboarding_back))
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showPicker = true },
        modifier = Modifier.testTag("add_widget_fab"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_add_widget))
      }
    },
  ) { innerPadding ->
    Box(
      contentAlignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (widgets.isEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Widgets,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(R.string.section_widgets),
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = stringResource(R.string.widgets_empty),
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
            items = widgets,
            key = { _, item -> item.appWidgetId },
          ) { index, widget ->
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              tonalElevation = 1.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(widget.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = if (widget.isAvailable) "Height: ${widget.heightDp} dp"
                      else stringResource(R.string.widgets_unavailable),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row {
                    IconButton(
                      enabled = index > 0,
                      onClick = {
                        val ids = widgets.map { it.appWidgetId }.toMutableList()
                        val id = ids.removeAt(index)
                        ids.add(index - 1, id)
                        onReorderWidgets(ids)
                      },
                    ) {
                      Icon(Icons.Outlined.ArrowUpward, contentDescription = stringResource(R.string.move_up))
                    }
                    IconButton(
                      enabled = index < widgets.lastIndex,
                      onClick = {
                        val ids = widgets.map { it.appWidgetId }.toMutableList()
                        val id = ids.removeAt(index)
                        ids.add(index + 1, id)
                        onReorderWidgets(ids)
                      },
                    ) {
                      Icon(Icons.Outlined.ArrowDownward, contentDescription = stringResource(R.string.move_down))
                    }
                    IconButton(onClick = { onUpdateHeight(widget.appWidgetId, widget.heightDp - 32) }) {
                      Icon(Icons.Outlined.ExpandLess, contentDescription = stringResource(R.string.widgets_shorter))
                    }
                    IconButton(onClick = { onUpdateHeight(widget.appWidgetId, widget.heightDp + 32) }) {
                      Icon(Icons.Outlined.ExpandMore, contentDescription = stringResource(R.string.widgets_taller))
                    }
                    IconButton(onClick = { onRemoveWidget(widget.appWidgetId) }) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.widgets_remove))
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showPicker) {
    AlertDialog(
      onDismissRequest = { showPicker = false },
      title = { Text(stringResource(R.string.widgets_picker_title)) },
      text = {
        if (providers.isEmpty()) {
          Text(
            text = "No installed Android widgets found on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
            items(
              items = providers,
              key = { "${it.providerPackage}/${it.providerClass}" },
            ) { option ->
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    showPicker = false
                    onRequestAddWidget(option)
                  }
                  .padding(vertical = 10.dp),
              ) {
                Text(option.widgetLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = option.appLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              HorizontalDivider()
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showPicker = false }) {
          Text(stringResource(R.string.close))
        }
      },
    )
  }
}
