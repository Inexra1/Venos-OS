package com.venos.launcher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.venos.launcher.R
import com.venos.launcher.domain.model.AppEntry
import com.venos.launcher.domain.model.BackgroundAtmosphere
import com.venos.launcher.domain.model.ClockTapAction
import com.venos.launcher.domain.model.DateTapAction
import com.venos.launcher.domain.model.FavoritesLayoutOption
import com.venos.launcher.domain.model.HomeDoubleTapAction
import com.venos.launcher.domain.model.IndexSideOption
import com.venos.launcher.domain.model.LauncherFolder
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.ListAlignmentOption
import com.venos.launcher.domain.model.SearchBarPosition
import com.venos.launcher.domain.model.TextCaseOption
import com.venos.launcher.domain.model.ThemeMode
import com.venos.launcher.platform.apps.InstalledAppsProvider
import com.venos.launcher.platform.widgets.VenosAppWidgetHost
import com.venos.launcher.ui.components.AppIconView
import com.venos.launcher.ui.components.VenosClockDisplay
import com.venos.launcher.ui.components.shapeForIcon
import com.venos.launcher.ui.folders.FolderDialog
import com.venos.launcher.ui.search.SearchOverlay
import com.venos.launcher.ui.theme.LocalReducedMotion
import com.venos.launcher.ui.widgets.WidgetAreaSection
import com.venos.launcher.util.TimeFormatUtils
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
  uiState: HomeUiState,
  appsProvider: InstalledAppsProvider,
  widgetHost: VenosAppWidgetHost,
  snackbarHostState: SnackbarHostState,
  onOpenSearch: () -> Unit,
  onCloseSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onLaunchApp: (AppEntry) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onDismissSheet: () -> Unit,
  onToggleFavorite: (AppEntry) -> Unit,
  onRenameApp: (AppEntry, String?) -> Unit,
  onHideApp: (AppEntry) -> Unit,
  onOpenAppInfo: (AppEntry) -> Unit,
  onLaunchShortcut: (com.venos.launcher.domain.model.AppShortcutItem) -> Unit,
  onToggleFolderMembership: (LauncherFolder, AppEntry) -> Unit,
  onCreateFolderWithApp: (String, AppEntry) -> Unit,
  onOpenFolder: (Long) -> Unit,
  onCloseFolder: () -> Unit,
  onRenameFolder: (Long, String) -> Unit,
  onDeleteFolder: (Long) -> Unit,
  onRemoveWidget: (Int) -> Unit,
  onRefreshApps: () -> Unit,
  onToggleTheme: (Boolean) -> Unit = {},
  onNavigateSettings: () -> Unit,
  onNavigateManageFavorites: () -> Unit,
  onNavigateManageWidgets: () -> Unit,
) {
  val prefs = uiState.preferences
  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalReducedMotion.current
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val systemDark = isSystemInDarkTheme()
  val currentlyDark = when (prefs.themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT, ThemeMode.SEPIA -> false
    ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.MIDNIGHT, ThemeMode.FOREST, ThemeMode.DUSK -> true
  }

  BackHandler(enabled = uiState.isSearchOpen || uiState.selectedAppForSheet != null || uiState.openedFolder != null) {
    when {
      uiState.selectedAppForSheet != null -> onDismissSheet()
      uiState.openedFolder != null -> onCloseFolder()
      uiState.isSearchOpen -> onCloseSearch()
    }
  }

  val density = LocalDensity.current
  val pullThresholdPx = with(density) { 64.dp.toPx() }
  var pullAccumulated by remember { mutableFloatStateOf(0f) }

  val pullToSearchConnection = remember(prefs.pullDownToSearch, prefs.hapticsEnabled, pullThresholdPx) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (!prefs.pullDownToSearch || source != NestedScrollSource.UserInput) return Offset.Zero
        val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        if (atTop && available.y > 0f) {
          pullAccumulated += available.y
          if (pullAccumulated >= pullThresholdPx) {
            pullAccumulated = 0f
            if (prefs.hapticsEnabled) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onOpenSearch()
          }
        } else if (available.y < 0f) {
          pullAccumulated = 0f
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        pullAccumulated = 0f
        return Velocity.Zero
      }
    }
  }

  val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
  val secondaryGlow = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.10f)
  val bgColor = MaterialTheme.colorScheme.background

  val atmosphereModifier = Modifier.drawBehind {
    drawRect(bgColor)
    when (prefs.backgroundAtmosphere) {
      BackgroundAtmosphere.SOLID -> Unit
      BackgroundAtmosphere.AURORA -> {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(primaryGlow, Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.12f),
            radius = size.maxDimension * 0.65f,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.12f),
          radius = size.maxDimension * 0.65f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(secondaryGlow, Color.Transparent),
            center = Offset(size.width * 0.15f, size.height * 0.72f),
            radius = size.maxDimension * 0.55f,
          ),
          center = Offset(size.width * 0.15f, size.height * 0.72f),
          radius = size.maxDimension * 0.55f,
        )
      }
      BackgroundAtmosphere.VIGNETTE -> {
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(primaryGlow.copy(alpha = 0.10f), Color.Transparent, secondaryGlow),
          )
        )
      }
    }
  }

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      if (prefs.searchBarPosition == SearchBarPosition.BOTTOM) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
          SearchTriggerPill(
            onClick = onOpenSearch,
            modifier = Modifier.widthIn(max = 640.dp),
          )
        }
      }
    },
    modifier = atmosphereModifier,
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .nestedScroll(pullToSearchConnection)
        .pointerInput(prefs.doubleTapAction, currentlyDark, prefs.hapticsEnabled) {
          if (prefs.doubleTapAction != HomeDoubleTapAction.NONE) {
            detectTapGestures(
              onDoubleTap = {
                if (prefs.hapticsEnabled) {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                when (prefs.doubleTapAction) {
                  HomeDoubleTapAction.NONE -> Unit
                  HomeDoubleTapAction.SEARCH -> onOpenSearch()
                  HomeDoubleTapAction.SETTINGS -> onNavigateSettings()
                  HomeDoubleTapAction.TOGGLE_THEME -> onToggleTheme(currentlyDark)
                }
              }
            )
          }
        },
    ) {
      val isWide = maxWidth >= 760.dp
      // The alphabet index only depends on list structure and the sections
      // inserted before it. Avoid rebuilding this map for theme, typography,
      // icon, or other preferences that cannot change item positions.
      val sectionStartIndices = remember(
        uiState.sections,
        isWide,
        prefs.showWidgetsSection,
        uiState.widgets.isNotEmpty(),
        prefs.showFavoritesSection,
        prefs.showRecentApps,
        uiState.recentApps.isNotEmpty(),
        prefs.showLetterHeadings,
      ) {
        computeSectionIndices(uiState, isWide)
      }

      val indexAlignment = if (prefs.alphabetIndexSide == IndexSideOption.RIGHT) {
        Alignment.CenterEnd
      } else {
        Alignment.CenterStart
      }

      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = prefs.sideMargin.horizontalDp.dp),
          horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
          LazyColumn(
            contentPadding = PaddingValues(top = prefs.homeTopPadding.topDp.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
              .weight(0.45f)
              .fillMaxHeight(),
          ) {
            item(key = "header_clock_wide") {
              HomeHeaderBlock(
                preferences = prefs,
                onOpenSearch = onOpenSearch,
                onOpenSettings = onNavigateSettings,
                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
              )
            }
            if (prefs.showWidgetsSection && uiState.widgets.isNotEmpty()) {
              item(key = "widgets_wide") {
                WidgetAreaSection(
                  widgets = uiState.widgets,
                  widgetHost = widgetHost,
                  onManageWidgets = onNavigateManageWidgets,
                  onRemoveWidget = onRemoveWidget,
                )
              }
            }
            if (prefs.showFavoritesSection) {
              item(key = "favorites_wide") {
                FavoritesAndFoldersBlock(
                  favorites = uiState.favoriteApps,
                  folders = uiState.folders,
                  preferences = prefs,
                  appsProvider = appsProvider,
                  onLaunchApp = onLaunchApp,
                  onLongPressApp = {
                    if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPressApp(it)
                  },
                  onOpenFolder = onOpenFolder,
                  onManageFavorites = onNavigateManageFavorites,
                )
              }
            }
            if (prefs.showRecentApps && uiState.recentApps.isNotEmpty()) {
              item(key = "recent_wide") {
                RecentAppsBlock(
                  recentApps = uiState.recentApps,
                  preferences = prefs,
                  appsProvider = appsProvider,
                  onLaunchApp = onLaunchApp,
                  onLongPressApp = onLongPressApp,
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(0.55f)
              .fillMaxHeight(),
          ) {
            AllAppsPane(
              uiState = uiState,
              listState = listState,
              appsProvider = appsProvider,
              includeHeaderItems = false,
              widgetHost = widgetHost,
              onOpenSearch = onOpenSearch,
              onOpenSettings = onNavigateSettings,
              onLaunchApp = onLaunchApp,
              onLongPressApp = {
                if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPressApp(it)
              },
              onOpenFolder = onOpenFolder,
              onManageFavorites = onNavigateManageFavorites,
              onManageWidgets = onNavigateManageWidgets,
              onRemoveWidget = onRemoveWidget,
              onRefreshApps = onRefreshApps,
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )

            if (prefs.showAlphabetIndex && uiState.indexLetters.isNotEmpty() && !uiState.isLoading) {
              AlphabetIndexRail(
                letters = uiState.indexLetters,
                side = prefs.alphabetIndexSide,
                popOutEnabled = prefs.alphabetPopOut,
                hapticsEnabled = prefs.hapticsEnabled,
                railSize = prefs.alphabetRailSize,
                onSelectLetter = { letter, animateScroll ->
                  sectionStartIndices[letter]?.let { idx ->
                    scope.launch {
                      if (animateScroll && !reduceMotion) {
                        listState.animateScrollToItem(idx)
                      } else {
                        listState.scrollToItem(idx)
                      }
                    }
                  }
                },
                modifier = Modifier.align(indexAlignment),
              )
            }
          }
        }
      } else {
        Box(
          contentAlignment = Alignment.TopCenter,
          modifier = Modifier.fillMaxSize(),
        ) {
          Box(
            modifier = Modifier
              .widthIn(max = 640.dp)
              .fillMaxSize(),
          ) {
            AllAppsPane(
              uiState = uiState,
              listState = listState,
              appsProvider = appsProvider,
              includeHeaderItems = true,
              widgetHost = widgetHost,
              onOpenSearch = onOpenSearch,
              onOpenSettings = onNavigateSettings,
              onLaunchApp = onLaunchApp,
              onLongPressApp = {
                if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPressApp(it)
              },
              onOpenFolder = onOpenFolder,
              onManageFavorites = onNavigateManageFavorites,
              onManageWidgets = onNavigateManageWidgets,
              onRemoveWidget = onRemoveWidget,
              onRefreshApps = onRefreshApps,
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )

            if (prefs.showAlphabetIndex && uiState.indexLetters.isNotEmpty() && !uiState.isLoading) {
              AlphabetIndexRail(
                letters = uiState.indexLetters,
                side = prefs.alphabetIndexSide,
                popOutEnabled = prefs.alphabetPopOut,
                hapticsEnabled = prefs.hapticsEnabled,
                railSize = prefs.alphabetRailSize,
                onSelectLetter = { letter, animateScroll ->
                  sectionStartIndices[letter]?.let { idx ->
                    scope.launch {
                      if (animateScroll && !reduceMotion) {
                        listState.animateScrollToItem(idx)
                      } else {
                        listState.scrollToItem(idx)
                      }
                    }
                  }
                },
                modifier = Modifier
                  .align(indexAlignment)
                  .padding(horizontal = 2.dp),
              )
            }
          }
        }
      }
    }
  }

  AnimatedVisibility(
    visible = uiState.isSearchOpen,
    enter = if (reduceMotion) fadeIn(tween(80))
    else fadeIn(tween(220, easing = FastOutSlowInEasing)) +
      scaleIn(initialScale = 0.97f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
      slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -it / 24 },
    exit = if (reduceMotion) fadeOut(tween(80))
    else fadeOut(tween(180, easing = FastOutSlowInEasing)) +
      scaleOut(targetScale = 0.98f, animationSpec = tween(180)) +
      slideOutVertically(animationSpec = tween(180)) { -it / 24 },
  ) {
    SearchOverlay(
      query = uiState.searchQuery,
      results = uiState.searchResults,
      resultsQuery = uiState.searchResultsQuery,
      preferences = prefs,
      appsProvider = appsProvider,
      onQueryChange = onSearchQueryChange,
      onLaunchApp = onLaunchApp,
      onLongPressApp = onLongPressApp,
      onClose = onCloseSearch,
    )
  }

  uiState.openedFolder?.let { folder ->
    FolderDialog(
      folder = folder,
      preferences = prefs,
      appsProvider = appsProvider,
      onLaunchApp = onLaunchApp,
      onLongPressApp = onLongPressApp,
      onRenameFolder = { newName -> onRenameFolder(folder.id, newName) },
      onDeleteFolder = { onDeleteFolder(folder.id) },
      onRemoveApp = { app -> onToggleFolderMembership(folder, app) },
      onDismiss = onCloseFolder,
    )
  }

  uiState.selectedAppForSheet?.let { selected ->
    AppActionsSheet(
      app = selected,
      shortcuts = uiState.selectedAppShortcuts,
      folders = uiState.folders,
      appsProvider = appsProvider,
      onDismiss = onDismissSheet,
      onOpenApp = { onLaunchApp(selected) },
      onToggleFavorite = { onToggleFavorite(selected) },
      onRenameApp = { newLabel -> onRenameApp(selected, newLabel) },
      onHideApp = { onHideApp(selected) },
      onOpenAppInfo = { onOpenAppInfo(selected) },
      onLaunchShortcut = onLaunchShortcut,
      onToggleFolderMembership = { folder -> onToggleFolderMembership(folder, selected) },
      onCreateFolderWithApp = { folderName -> onCreateFolderWithApp(folderName, selected) },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AllAppsPane(
  uiState: HomeUiState,
  listState: LazyListState,
  appsProvider: InstalledAppsProvider,
  includeHeaderItems: Boolean,
  widgetHost: VenosAppWidgetHost,
  onOpenSearch: () -> Unit,
  onOpenSettings: () -> Unit,
  onLaunchApp: (AppEntry) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onOpenFolder: (Long) -> Unit,
  onManageFavorites: () -> Unit,
  onManageWidgets: () -> Unit,
  onRemoveWidget: (Int) -> Unit,
  onRefreshApps: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val prefs = uiState.preferences
  val indexPad = when (prefs.alphabetRailSize) {
    com.venos.launcher.domain.model.IndexRailSizeOption.COMPACT -> 34.dp
    com.venos.launcher.domain.model.IndexRailSizeOption.STANDARD -> 40.dp
    com.venos.launcher.domain.model.IndexRailSizeOption.COMFORTABLE -> 46.dp
  }
  val sidePad = prefs.sideMargin.horizontalDp.dp
  val startPad = if (prefs.showAlphabetIndex && prefs.alphabetIndexSide == IndexSideOption.LEFT) indexPad else sidePad
  val endPad = if (prefs.showAlphabetIndex && prefs.alphabetIndexSide == IndexSideOption.RIGHT) indexPad else sidePad
  val topPad = if (includeHeaderItems) prefs.homeTopPadding.topDp.dp else 16.dp

  LazyColumn(
    state = listState,
    contentPadding = PaddingValues(
      start = startPad,
      end = endPad,
      top = topPad,
      bottom = 40.dp,
    ),
    modifier = Modifier
      .fillMaxSize()
      .testTag("home_apps_list"),
  ) {
    if (includeHeaderItems) {
      item(key = "home_header") {
        HomeHeaderBlock(
          preferences = prefs,
          onOpenSearch = onOpenSearch,
          onOpenSettings = onOpenSettings,
          onShowMessage = onShowMessage,
          modifier = Modifier.padding(bottom = 16.dp),
        )
      }

      if (prefs.showWidgetsSection && uiState.widgets.isNotEmpty()) {
        item(key = "home_widgets") {
          WidgetAreaSection(
            widgets = uiState.widgets,
            widgetHost = widgetHost,
            onManageWidgets = onManageWidgets,
            onRemoveWidget = onRemoveWidget,
            modifier = Modifier.padding(bottom = 18.dp),
          )
        }
      }

      if (prefs.showFavoritesSection) {
        item(key = "home_favorites") {
          FavoritesAndFoldersBlock(
            favorites = uiState.favoriteApps,
            folders = uiState.folders,
            preferences = prefs,
            appsProvider = appsProvider,
            onLaunchApp = onLaunchApp,
            onLongPressApp = onLongPressApp,
            onOpenFolder = onOpenFolder,
            onManageFavorites = onManageFavorites,
            modifier = Modifier.padding(bottom = 18.dp),
          )
        }
      }

      if (prefs.showRecentApps && uiState.recentApps.isNotEmpty()) {
        item(key = "home_recent") {
          RecentAppsBlock(
            recentApps = uiState.recentApps,
            preferences = prefs,
            appsProvider = appsProvider,
            onLaunchApp = onLaunchApp,
            onLongPressApp = onLongPressApp,
            modifier = Modifier.padding(bottom = 18.dp),
          )
        }
      }
    }

    when {
      uiState.isLoading -> {
        item(key = "apps_loading") {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator()
            Text(
              text = stringResource(R.string.apps_loading),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      uiState.errorMessage != null -> {
        item(key = "apps_error") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 16.dp),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.apps_error_title), style = MaterialTheme.typography.titleMedium)
              }
              Text(
                text = uiState.errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = onRefreshApps) {
                Text(stringResource(R.string.apps_retry))
              }
            }
          }
        }
      }

      uiState.sections.isEmpty() -> {
        item(key = "apps_empty") {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 16.dp),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = stringResource(R.string.apps_empty_title),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = stringResource(R.string.apps_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              OutlinedButton(onClick = onRefreshApps) {
                Text(stringResource(R.string.apps_retry))
              }
            }
          }
        }
      }

      else -> {
        item(key = "all_apps_title", contentType = "section_title") {
          Text(
            text = stringResource(R.string.section_all_apps),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .padding(top = 4.dp, bottom = 6.dp)
              .semantics { heading() },
          )
        }

        uiState.sections.forEach { section ->
          if (prefs.showLetterHeadings) {
            if (prefs.stickySectionHeaders) {
              stickyHeader(key = "header_${section.letter}", contentType = "section_header") {
                SectionLetterHeader(
                  letter = section.letter,
                  count = if (prefs.showSectionCounts) section.apps.size else null,
                  alignment = prefs.listAlignment,
                  sticky = true,
                )
              }
            } else {
              item(key = "header_${section.letter}", contentType = "section_header") {
                SectionLetterHeader(
                  letter = section.letter,
                  count = if (prefs.showSectionCounts) section.apps.size else null,
                  alignment = prefs.listAlignment,
                  sticky = false,
                )
              }
            }
          }

          items(
            items = section.apps,
            key = { it.componentKey },
            contentType = { "app_row" },
          ) { app ->
            Column(
              modifier = Modifier.animateItem(
                fadeInSpec = tween(180),
                fadeOutSpec = tween(140),
                placementSpec = spring(
                  dampingRatio = Spring.DampingRatioNoBouncy,
                  stiffness = Spring.StiffnessMediumLow,
                ),
              ),
            ) {
              AppListRow(
                app = app,
                preferences = prefs,
                appsProvider = appsProvider,
                onClick = { onLaunchApp(app) },
                onLongClick = { onLongPressApp(app) },
              )
              if (prefs.showRowDividers && !prefs.showSurfaceCards) {
                HorizontalDivider(
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                  modifier = Modifier.padding(horizontal = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeHeaderBlock(
  preferences: LauncherPreferences,
  onOpenSearch: () -> Unit,
  onOpenSettings: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var isScreenStarted by remember(lifecycleOwner) {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
  }
  var now by remember { mutableStateOf(LocalDateTime.now()) }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> isScreenStarted = true
        Lifecycle.Event.ON_STOP -> isScreenStarted = false
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  DisposableEffect(context, isScreenStarted) {
    if (!isScreenStarted) {
      onDispose {}
    } else {
      val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
          now = LocalDateTime.now()
        }
      }
      val filter = IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
      }
      ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
      onDispose {
        try {
          context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
      }
    }
  }

  LaunchedEffect(preferences.showClock, preferences.showClockSeconds, isScreenStarted) {
    if (!preferences.showClock || !isScreenStarted) return@LaunchedEffect
    while (true) {
      now = LocalDateTime.now()
      val delayMs = if (preferences.showClockSeconds) {
        1_000L - (System.currentTimeMillis() % 1_000L)
      } else {
        60_000L - (System.currentTimeMillis() % 60_000L)
      }
      delay(delayMs.coerceAtLeast(250L))
    }
  }

  val horizontalAlign = when (preferences.listAlignment) {
    ListAlignmentOption.START -> Alignment.Start
    ListAlignmentOption.CENTER -> Alignment.CenterHorizontally
    ListAlignmentOption.END -> Alignment.End
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize(),
    horizontalAlignment = horizontalAlign,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = horizontalAlign,
      ) {
        if (preferences.showGreeting) {
          val greeting = preferences.greetingText.trim().ifBlank { TimeFormatUtils.defaultGreeting(now) }
          Text(
            text = greeting,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("home_greeting"),
          )
        }
        if (preferences.showClock) {
          val formattedClock = TimeFormatUtils.formatClock(
            context = context,
            now = now,
            showSeconds = preferences.showClockSeconds,
            timeFormat = preferences.clockTimeFormat,
          )
          val is24 = TimeFormatUtils.resolveIs24Hour(context, preferences.clockTimeFormat)
          val clockModifier = Modifier
            .then(
              if (preferences.clockTapAction != ClockTapAction.NONE) {
                Modifier
                  .minimumInteractiveComponentSize()
                  .clip(MaterialTheme.shapes.small)
                  .clickable {
                    when (preferences.clockTapAction) {
                      ClockTapAction.NONE -> Unit
                      ClockTapAction.SEARCH -> onOpenSearch()
                      ClockTapAction.ALARM -> {
                        try {
                          val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                          context.startActivity(intent)
                        } catch (_: Exception) {
                          onShowMessage("No clock or alarms app found.")
                        }
                      }
                    }
                  }
              } else {
                Modifier
              }
            )
            .testTag("home_clock")

          VenosClockDisplay(
            now = now,
            formattedClock = formattedClock,
            is24Hour = is24,
            preferences = preferences,
            horizontalAlign = horizontalAlign,
            modifier = clockModifier,
          )
        }
        if (preferences.showDate) {
          val dateModifier = Modifier
            .then(
              if (preferences.dateTapAction != DateTapAction.NONE) {
                Modifier
                  .minimumInteractiveComponentSize()
                  .clip(MaterialTheme.shapes.small)
                  .clickable {
                    try {
                      val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      context.startActivity(intent)
                    } catch (_: Exception) {
                      onShowMessage("No calendar app found.")
                    }
                  }
              } else {
                Modifier
              }
            )
            .testTag("home_date")

          Text(
            text = TimeFormatUtils.formatDate(now, preferences.dateFormat),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = dateModifier,
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (preferences.searchBarPosition == SearchBarPosition.COMPACT) {
          IconButton(
            onClick = onOpenSearch,
            modifier = Modifier.testTag("home_search_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = stringResource(R.string.cd_search),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("home_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.cd_settings),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (preferences.searchBarPosition == SearchBarPosition.TOP) {
      Spacer(modifier = Modifier.height(2.dp))
      SearchTriggerPill(onClick = onOpenSearch)
    }
  }
}

@Composable
private fun SearchTriggerPill(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val reduceMotion = LocalReducedMotion.current
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && !reduceMotion) 0.98f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "search_pill_scale",
  )

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
    tonalElevation = 1.dp,
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(MaterialTheme.shapes.large)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
      )
      .testTag("home_search_button"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = stringResource(R.string.cd_search),
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = stringResource(R.string.search_apps_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun FavoritesAndFoldersBlock(
  favorites: List<AppEntry>,
  folders: List<LauncherFolder>,
  preferences: LauncherPreferences,
  appsProvider: InstalledAppsProvider,
  onLaunchApp: (AppEntry) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  onOpenFolder: (Long) -> Unit,
  onManageFavorites: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val favCount = favorites.size + folders.size
      Text(
        text = if (preferences.showSectionCounts && favCount > 0) {
          "${stringResource(R.string.section_favorites)} · $favCount"
        } else {
          stringResource(R.string.section_favorites)
        },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() },
      )
      if (favorites.isNotEmpty() || folders.isNotEmpty()) {
        TextButton(onClick = onManageFavorites) {
          Text(stringResource(R.string.favorites_manage))
        }
      }
    }

    if (favorites.isEmpty() && folders.isEmpty()) {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.StarOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.favorites_empty_title),
              style = MaterialTheme.typography.labelLarge,
            )
            Text(
              text = stringResource(R.string.favorites_empty_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      folders.forEach { folder ->
        val folderRowContent = @Composable {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.small)
              .clickable { onOpenFolder(folder.id) }
              .padding(
                horizontal = if (preferences.showSurfaceCards) 12.dp else 6.dp,
                vertical = preferences.listSpacing.verticalPaddingDp.dp,
              )
              .testTag("home_folder_${folder.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (preferences.showAppIcons) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(preferences.iconSizeDp.dp)
                  .clip(shapeForIcon(preferences.iconShape, preferences.iconSizeDp.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Folder,
                  contentDescription = stringResource(R.string.cd_folder_icon, folder.name),
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size((preferences.iconSizeDp * 0.55f).dp),
                )
              }
            }
            Text(
              text = formatDisplayLabel(folder.name, preferences.textCase),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "${folder.apps.size}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (preferences.showSurfaceCards) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            modifier = Modifier.padding(vertical = 2.dp),
          ) {
            folderRowContent()
          }
        } else {
          folderRowContent()
        }
      }

      if (preferences.favoritesLayout == FavoritesLayoutOption.CHIPS && favorites.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        ) {
          favorites.forEach { app ->
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              tonalElevation = 1.dp,
              modifier = Modifier
                .clip(MaterialTheme.shapes.large)
                .combinedClickable(
                  onClick = { onLaunchApp(app) },
                  onLongClick = { onLongPressApp(app) },
                )
                .testTag("favorite_app_${app.packageName}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (preferences.showAppIcons) {
                  AppIconView(
                    componentKey = app.componentKey,
                    label = app.effectiveLabel,
                    iconSize = (preferences.iconSizeDp * 0.75f).toInt().coerceAtLeast(20).dp,
                    iconShape = preferences.iconShape,
                    monochrome = preferences.monochromeIcons,
                    appsProvider = appsProvider,
                  )
                }
                Text(
                  text = formatDisplayLabel(app.effectiveLabel, preferences.textCase),
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      } else {
        favorites.forEach { app ->
          AppListRow(
            app = app,
            preferences = preferences,
            appsProvider = appsProvider,
            onClick = { onLaunchApp(app) },
            onLongClick = { onLongPressApp(app) },
            tagPrefix = "favorite_app",
          )
        }
      }
    }
  }
}

@Composable
private fun RecentAppsBlock(
  recentApps: List<AppEntry>,
  preferences: LauncherPreferences,
  appsProvider: InstalledAppsProvider,
  onLaunchApp: (AppEntry) -> Unit,
  onLongPressApp: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(bottom = 4.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.History,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = stringResource(R.string.section_recent),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { heading() },
      )
    }

    recentApps.forEach { app ->
      AppListRow(
        app = app,
        preferences = preferences,
        appsProvider = appsProvider,
        onClick = { onLaunchApp(app) },
        onLongClick = { onLongPressApp(app) },
        tagPrefix = "recent_app",
      )
    }
  }
}

@Composable
private fun SectionLetterHeader(
  letter: String,
  count: Int?,
  alignment: ListAlignmentOption,
  sticky: Boolean,
) {
  val textAlign = when (alignment) {
    ListAlignmentOption.START -> TextAlign.Start
    ListAlignmentOption.CENTER -> TextAlign.Center
    ListAlignmentOption.END -> TextAlign.End
  }
  val labelText = if (count != null) "$letter  ·  $count" else letter
  Surface(
    color = if (sticky) MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
    else Color.Transparent,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = labelText,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
      textAlign = textAlign,
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 4.dp)
        .semantics { heading() },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListRow(
  app: AppEntry,
  preferences: LauncherPreferences,
  appsProvider: InstalledAppsProvider,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
  tagPrefix: String = "app_row",
) {
  val reduceMotion = LocalReducedMotion.current
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && !reduceMotion) 0.975f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "row_scale",
  )

  val horizontalArrangement = when (preferences.listAlignment) {
    ListAlignmentOption.START -> Arrangement.Start
    ListAlignmentOption.CENTER -> Arrangement.Center
    ListAlignmentOption.END -> Arrangement.End
  }

  val rowContent = @Composable {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(MaterialTheme.shapes.small)
        .combinedClickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(),
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .padding(
          horizontal = if (preferences.showSurfaceCards) 12.dp else 6.dp,
          vertical = preferences.listSpacing.verticalPaddingDp.dp,
        )
        .testTag("${tagPrefix}_${app.packageName}"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = horizontalArrangement,
    ) {
      if (preferences.showAppIcons) {
        AppIconView(
          componentKey = app.componentKey,
          label = app.effectiveLabel,
          iconSize = preferences.iconSizeDp.dp,
          iconShape = preferences.iconShape,
          monochrome = preferences.monochromeIcons,
          appsProvider = appsProvider,
          modifier = Modifier.padding(end = 14.dp),
        )
      }
      Text(
        text = formatDisplayLabel(app.effectiveLabel, preferences.textCase),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }

  if (preferences.showSurfaceCards) {
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
      modifier = modifier.padding(vertical = 2.dp),
    ) {
      rowContent()
    }
  } else {
    Box(modifier = modifier) {
      rowContent()
    }
  }
}

private fun formatDisplayLabel(label: String, textCase: TextCaseOption): String = when (textCase) {
  TextCaseOption.NORMAL -> label
  TextCaseOption.LOWERCASE -> label.lowercase(Locale.getDefault())
  TextCaseOption.UPPERCASE -> label.uppercase(Locale.getDefault())
}

private fun computeSectionIndices(uiState: HomeUiState, isWide: Boolean): Map<String, Int> {
  val prefs = uiState.preferences
  var offset = 0
  if (!isWide) {
    offset += 1 // home_header
    if (prefs.showWidgetsSection && uiState.widgets.isNotEmpty()) offset += 1
    if (prefs.showFavoritesSection) offset += 1
    if (prefs.showRecentApps && uiState.recentApps.isNotEmpty()) offset += 1
  }
  if (uiState.sections.isNotEmpty()) {
    offset += 1 // all_apps_title
  }
  val map = linkedMapOf<String, Int>()
  for (section in uiState.sections) {
    map[section.letter] = offset
    if (prefs.showLetterHeadings) offset += 1
    offset += section.apps.size
  }
  return map
}
