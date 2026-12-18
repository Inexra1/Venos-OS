package com.venos.launcher.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.TextCaseOption
import com.venos.launcher.domain.usecase.SearchMatchTier
import com.venos.launcher.domain.usecase.SearchResult
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.ui.components.AppIconView
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchOverlay(
  query: String,
  results: List<SearchResult>,
  resultsQuery: String = query,
  preferences: LauncherPreferences,
  appsProvider: InstalledAppsProvider,
  onQueryChange: (String) -> Unit,
  onLaunchApp: (AppEntry) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onClose: () -> Unit,
) {
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  val resultsAreCurrent = resultsQuery == query
  var previousQuery by remember { mutableStateOf(query) }
  var pendingAutoLaunchQuery by remember { mutableStateOf<String?>(null) }

  BackHandler {
    keyboardController?.hide()
    onClose()
  }

  LaunchedEffect(preferences.showKeyboardOnSearchOpen) {
    if (preferences.showKeyboardOnSearchOpen) {
      focusRequester.requestFocus()
    }
  }

  LaunchedEffect(query) {
    val grew = query.length > previousQuery.length
    previousQuery = query
    pendingAutoLaunchQuery = if (grew && query.length >= 2) query else null
  }

  // Search results are debounced. Wait until they correspond to the current query
  // before considering auto-launch, so an old one-result list cannot launch the
  // wrong app while the user is still typing.
  LaunchedEffect(
    resultsQuery,
    results,
    pendingAutoLaunchQuery,
    preferences.autoLaunchSingleSearchResult,
  ) {
    val pendingQuery = pendingAutoLaunchQuery
    if (preferences.autoLaunchSingleSearchResult &&
      pendingQuery != null &&
      resultsQuery == pendingQuery &&
      results.size == 1 &&
      results.first().matchTier.priority <= SearchMatchTier.PREFIX_LABEL.priority
    ) {
      pendingAutoLaunchQuery = null
      keyboardController?.hide()
      onLaunchApp(results.first().app)
    }
  }

  Surface(
    color = MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding(),
  ) {
    Box(
      contentAlignment = Alignment.TopCenter,
      modifier = Modifier.fillMaxSize(),
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 12.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          placeholder = { Text(stringResource(R.string.search_apps_hint)) },
          leadingIcon = {
            IconButton(
              onClick = {
                keyboardController?.hide()
                onClose()
              },
              modifier = Modifier.testTag("search_close_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.search_close),
              )
            }
          },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.testTag("search_clear_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = stringResource(R.string.search_clear),
                )
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
          keyboardActions = KeyboardActions(
            onGo = {
              if (resultsAreCurrent) {
                results.firstOrNull()?.let {
                  keyboardController?.hide()
                  onLaunchApp(it.app)
                }
              }
            },
            onSearch = {
              if (resultsAreCurrent) {
                results.firstOrNull()?.let {
                  keyboardController?.hide()
                  onLaunchApp(it.app)
                }
              }
            },
          ),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("search_input"),
        )

        if (!resultsAreCurrent && query.isNotBlank()) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 40.dp),
          ) {
            CircularProgressIndicator()
          }
        } else if (results.isEmpty() && query.isNotBlank()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 48.dp, start = 12.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.search_no_results, query),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = stringResource(R.string.search_no_results_hint),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
              .fillMaxSize()
              .testTag("search_results_list"),
          ) {
            items(
              items = results,
              key = { it.app.componentKey },
              contentType = { "search_result" },
            ) { result ->
              val app = result.app
              val displayLabel = when (preferences.textCase) {
                TextCaseOption.NORMAL -> app.effectiveLabel
                TextCaseOption.LOWERCASE -> app.effectiveLabel.lowercase(Locale.getDefault())
                TextCaseOption.UPPERCASE -> app.effectiveLabel.uppercase(Locale.getDefault())
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .animateItem(
                    fadeInSpec = tween(160),
                    fadeOutSpec = tween(120),
                    placementSpec = spring(
                      dampingRatio = Spring.DampingRatioNoBouncy,
                      stiffness = Spring.StiffnessMediumLow,
                    ),
                  )
                  .combinedClickable(
                    onClick = {
                      keyboardController?.hide()
                      onLaunchApp(app)
                    },
                    onLongClick = { onLongPressApp(app) },
                  )
                  .padding(
                    horizontal = 8.dp,
                    vertical = preferences.listSpacing.verticalPaddingDp.dp,
                  )
                  .semantics(mergeDescendants = true) {}
                  .testTag("search_result_${app.packageName}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                if (preferences.showAppIcons) {
                  AppIconView(
                    componentKey = app.componentKey,
                    label = app.effectiveLabel,
                    iconSize = preferences.iconSizeDp.dp,
                    iconShape = preferences.iconShape,
                    monochrome = preferences.monochromeIcons,
                    appsProvider = appsProvider,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  if (app.customLabel != null) {
                    Text(
                      text = app.systemLabel,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
