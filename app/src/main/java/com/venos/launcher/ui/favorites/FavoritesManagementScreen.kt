package com.venos.launcher.ui.favorites

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.ui.components.AppIconView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesManagementScreen(
  favorites: List<AppEntry>,
  appsProvider: InstalledAppsProvider,
  onReorderFavorites: (List<String>) -> Unit,
  onRemoveFavorite: (AppEntry) -> Unit,
  onBack: () -> Unit,
) {
  var draggingIndex by remember { mutableIntStateOf(-1) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.settings_manage_favorites)) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("favorites_back_button")) {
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
      if (favorites.isEmpty()) {
        Column(
          modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(stringResource(R.string.favorites_empty_title), style = MaterialTheme.typography.titleLarge)
          Text(
            stringResource(R.string.favorites_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .testTag("favorites_manage_list"),
        ) {
          item(key = "hint") {
            Text(
              text = "Long-press and drag to reorder, or use the arrow buttons.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
          }
          itemsIndexed(
            items = favorites,
            key = { _, app -> app.componentKey },
          ) { index, app ->
            val isDragging = draggingIndex == index
            Surface(
              shape = RectangleShape,
              color = if (isDragging) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.background,
              tonalElevation = 0.dp,
              modifier = Modifier
                .fillMaxWidth()
                .zIndex(if (isDragging) 1f else 0f)
                .graphicsLayer {
                  translationY = if (isDragging) dragOffsetY else 0f
                }
                .pointerInput(favorites, index) {
                  detectDragGesturesAfterLongPress(
                    onDragStart = {
                      draggingIndex = index
                      dragOffsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      dragOffsetY += dragAmount.y
                      val stepPx = 76.dp.toPx()
                      if (dragOffsetY > stepPx && draggingIndex < favorites.lastIndex) {
                        val next = favorites.map { it.componentKey }.toMutableList()
                        val item = next.removeAt(draggingIndex)
                        next.add(draggingIndex + 1, item)
                        draggingIndex += 1
                        dragOffsetY -= stepPx
                        onReorderFavorites(next)
                      } else if (dragOffsetY < -stepPx && draggingIndex > 0) {
                        val next = favorites.map { it.componentKey }.toMutableList()
                        val item = next.removeAt(draggingIndex)
                        next.add(draggingIndex - 1, item)
                        draggingIndex -= 1
                        dragOffsetY += stepPx
                        onReorderFavorites(next)
                      }
                    },
                    onDragEnd = {
                      draggingIndex = -1
                      dragOffsetY = 0f
                    },
                    onDragCancel = {
                      draggingIndex = -1
                      dragOffsetY = 0f
                    },
                  )
                },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.DragHandle,
                  contentDescription = stringResource(R.string.drag_handle),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppIconView(
                  componentKey = app.componentKey,
                  label = app.effectiveLabel,
                  iconSize = 32.dp,
                  appsProvider = appsProvider,
                )
                Text(
                  text = app.effectiveLabel,
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  enabled = index > 0,
                  onClick = {
                    val next = favorites.map { it.componentKey }.toMutableList()
                    val item = next.removeAt(index)
                    next.add(index - 1, item)
                    onReorderFavorites(next)
                  },
                  modifier = Modifier.testTag("fav_move_up_$index"),
                ) {
                  Icon(Icons.Outlined.ArrowUpward, contentDescription = stringResource(R.string.move_up))
                }
                IconButton(
                  enabled = index < favorites.lastIndex,
                  onClick = {
                    val next = favorites.map { it.componentKey }.toMutableList()
                    val item = next.removeAt(index)
                    next.add(index + 1, item)
                    onReorderFavorites(next)
                  },
                  modifier = Modifier.testTag("fav_move_down_$index"),
                ) {
                  Icon(Icons.Outlined.ArrowDownward, contentDescription = stringResource(R.string.move_down))
                }
                IconButton(
                  onClick = { onRemoveFavorite(app) },
                  modifier = Modifier.testTag("fav_remove_$index"),
                ) {
                  Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_remove_favorite))
                }
              }
              if (index < favorites.lastIndex) {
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
