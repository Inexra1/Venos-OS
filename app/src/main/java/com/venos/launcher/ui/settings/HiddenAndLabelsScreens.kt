package com.venos.launcher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.ui.components.AppIconView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenAppsScreen(
  hiddenApps: List<AppEntry>,
  appsProvider: InstalledAppsProvider,
  onUnhideApp: (AppEntry) -> Unit,
  onBack: () -> Unit,
) {
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_hidden_apps)) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("hidden_apps_back")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.onboarding_back))
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      contentAlignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (hiddenApps.isEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("No hidden apps", style = MaterialTheme.typography.titleLarge)
          Text(
            "Long-press any app on the home screen and choose Hide app to keep it out of sight.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        ) {
          items(hiddenApps, key = { it.componentKey }) { app ->
            Surface(
              shape = RectangleShape,
              color = MaterialTheme.colorScheme.background,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AppIconView(
                  componentKey = app.componentKey,
                  label = app.effectiveLabel,
                  iconSize = 32.dp,
                  appsProvider = appsProvider,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(app.effectiveLabel, style = MaterialTheme.typography.titleMedium)
                  Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                OutlinedButton(
                  onClick = { onUnhideApp(app) },
                  modifier = Modifier.testTag("unhide_${app.packageName}"),
                ) {
                  Icon(Icons.Outlined.Visibility, contentDescription = null)
                  Text(" Unhide")
                }
              }
              if (app != hiddenApps.lastOrNull()) {
                HorizontalDivider(
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                  thickness = 0.7.dp,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomLabelsScreen(
  labeledApps: List<AppEntry>,
  appsProvider: InstalledAppsProvider,
  onResetLabel: (AppEntry) -> Unit,
  onBack: () -> Unit,
) {
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_custom_labels)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.onboarding_back))
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      contentAlignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (labeledApps.isEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("No custom display labels", style = MaterialTheme.typography.titleLarge)
          Text(
            "Long-press an app and choose Rename display label to customize its name inside Venos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        ) {
          items(labeledApps, key = { it.componentKey }) { app ->
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AppIconView(
                  componentKey = app.componentKey,
                  label = app.effectiveLabel,
                  iconSize = 36.dp,
                  appsProvider = appsProvider,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(app.effectiveLabel, style = MaterialTheme.typography.titleMedium)
                  Text(
                    "Original: ${app.systemLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { onResetLabel(app) }) {
                  Icon(Icons.Outlined.Restore, contentDescription = stringResource(R.string.action_reset_label))
                }
              }
            }
          }
        }
      }
    }
  }
}
