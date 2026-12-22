package com.venos.launcher.app

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.venos.launcher.R
import com.venos.launcher.domain.model.WidgetProviderOption
import com.venos.launcher.platform.apps.DefaultLauncherHelper
import com.venos.launcher.ui.favorites.FavoritesManagementScreen
import com.venos.launcher.ui.folders.FoldersManagementScreen
import com.venos.launcher.ui.home.HomeScreen
import com.venos.launcher.ui.home.HomeViewModel
import com.venos.launcher.ui.onboarding.OnboardingScreen
import com.venos.launcher.ui.settings.CustomLabelsScreen
import com.venos.launcher.ui.settings.HiddenAppsScreen
import com.venos.launcher.ui.settings.SettingsScreen
import com.venos.launcher.ui.settings.SettingsViewModel
import com.venos.launcher.ui.theme.VenosTheme
import com.venos.launcher.ui.widgets.WidgetsManagementScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object VenosRoutes {
  const val ONBOARDING = "onboarding"
  const val HOME = "home"
  const val SETTINGS = "settings"
  const val FAVORITES = "favorites"
  const val FOLDERS = "folders"
  const val HIDDEN_APPS = "hidden_apps"
  const val CUSTOM_LABELS = "custom_labels"
  const val WIDGETS = "widgets"
}

class MainActivity : ComponentActivity() {

  private var pendingConfigureCallback: ((Boolean) -> Unit)? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val container = (application as VenosApplication).container

    setContent {
      val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container.repository))
      val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container.repository))

      val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
      val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
      val isDefaultLauncher by homeViewModel.isDefaultLauncher.collectAsStateWithLifecycle()

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_START -> container.widgetHost.startListening()
            Lifecycle.Event.ON_STOP -> container.widgetHost.stopListening()
            Lifecycle.Event.ON_RESUME -> {
              // InstalledAppsProvider observes package changes for the process
              // lifetime. Avoid rescanning every installed app whenever the
              // launcher resumes (for example, after returning from another app).
              homeViewModel.setDefaultLauncherStatus(
                DefaultLauncherHelper.isDefaultLauncher(this@MainActivity)
              )
            }
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      val defaultRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
      ) {
        homeViewModel.setDefaultLauncherStatus(
          DefaultLauncherHelper.isDefaultLauncher(this@MainActivity)
        )
      }

      VenosTheme(preferences = homeState.preferences) {
        if (!homeState.preferencesLoaded) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.background)
          )
        } else {
          VenosNavHost(
            activity = this@MainActivity,
            container = container,
            homeViewModel = homeViewModel,
            settingsViewModel = settingsViewModel,
            homeState = homeState,
            settingsState = settingsState,
            isDefaultLauncher = isDefaultLauncher,
            onRequestDefaultLauncher = {
              val intent = DefaultLauncherHelper.createDefaultLauncherIntent(this@MainActivity)
              defaultRoleLauncher.launch(intent)
            },
            onOpenHomeSettings = {
              startActivity(DefaultLauncherHelper.createHomeSettingsIntent(this@MainActivity))
            },
            onRegisterConfigureCallback = { callback ->
              pendingConfigureCallback = callback
            },
          )
        }
      }
    }
  }

  @Deprecated("Used for AppWidgetHost.startAppWidgetConfigureActivityForResult compatibility")
  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == REQUEST_CONFIGURE_WIDGET) {
      val callback = pendingConfigureCallback
      pendingConfigureCallback = null
      callback?.invoke(resultCode == Activity.RESULT_OK)
    }
  }

  companion object {
    const val REQUEST_CONFIGURE_WIDGET = 4102
  }
}

@Composable
private fun VenosNavHost(
  activity: ComponentActivity,
  container: AppContainer,
  homeViewModel: HomeViewModel,
  settingsViewModel: SettingsViewModel,
  homeState: com.venos.launcher.ui.home.HomeUiState,
  settingsState: com.venos.launcher.ui.settings.SettingsUiState,
  isDefaultLauncher: Boolean,
  onRequestDefaultLauncher: () -> Unit,
  onOpenHomeSettings: () -> Unit,
  onRegisterConfigureCallback: ((Boolean) -> Unit) -> Unit,
) {
  val navController = rememberNavController()
  val scope = rememberCoroutineScope()
  val homeSnackbar = remember { SnackbarHostState() }
  val settingsSnackbar = remember { SnackbarHostState() }

  LaunchedEffect(homeViewModel) {
    homeViewModel.toastMessages.collect { msg ->
      homeSnackbar.showSnackbar(msg)
    }
  }

  LaunchedEffect(settingsViewModel) {
    settingsViewModel.messages.collect { msg ->
      settingsSnackbar.showSnackbar(msg)
    }
  }

  // Navigate directly to Home once onboarding is completed
  LaunchedEffect(homeState.preferences.onboardingCompleted) {
    if (homeState.preferences.onboardingCompleted &&
      navController.currentDestination?.route == VenosRoutes.ONBOARDING
    ) {
      navController.navigate(VenosRoutes.HOME) {
        popUpTo(VenosRoutes.ONBOARDING) { inclusive = true }
      }
    }
  }

  // SAF Export & Import
  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        try {
          withContext(Dispatchers.IO) {
            val json = settingsViewModel.exportBackupJson()
            val output = activity.contentResolver.openOutputStream(uri)
              ?: throw java.io.IOException("Could not open the selected backup destination.")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
              writer.write(json)
            }
          }
          settingsSnackbar.showSnackbar("Backup exported.")
        } catch (e: Exception) {
          settingsSnackbar.showSnackbar("Export failed: ${e.localizedMessage ?: "unknown error"}")
        }
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        try {
          val content = withContext(Dispatchers.IO) {
            val input = activity.contentResolver.openInputStream(uri)
              ?: throw java.io.IOException("Could not open the selected backup file.")
            input.use { stream ->
              com.venos.launcher.util.readBackupJson(stream)
            }
          }
          settingsViewModel.importBackupJson(content)
        } catch (e: Exception) {
          settingsSnackbar.showSnackbar("Could not read file: ${e.localizedMessage ?: "unknown error"}")
        }
      }
    }
  }

  // Widget Bind & Configure state preserved across configuration changes
  var pendingWidgetId by rememberSaveable { mutableIntStateOf(-1) }
  var pendingPkg by rememberSaveable { mutableStateOf("") }
  var pendingCls by rememberSaveable { mutableStateOf("") }
  var pendingLabel by rememberSaveable { mutableStateOf("") }
  var pendingHeightDp by rememberSaveable { mutableIntStateOf(160) }

  fun finalizeWidgetPlacement(widgetId: Int, pkg: String, cls: String, label: String, heightDp: Int) {
    scope.launch {
      container.repository.addWidgetPlacement(
        appWidgetId = widgetId,
        providerPackage = pkg,
        providerClass = cls,
        label = label,
        heightDp = heightDp,
      )
      settingsSnackbar.showSnackbar("Widget added.")
    }
  }

  fun launchWidgetConfigureOrSave(widgetId: Int, option: WidgetProviderOption) {
    val providerInfo = container.widgetHost.getBoundProviderInfo(widgetId)
      ?: container.widgetHost.findProviderInfo(option.providerPackage, option.providerClass)
    if (providerInfo?.configure != null) {
      onRegisterConfigureCallback { ok ->
        if (ok) {
          finalizeWidgetPlacement(
            widgetId,
            option.providerPackage,
            option.providerClass,
            option.widgetLabel,
            option.minHeightDp,
          )
        } else {
          container.widgetHost.deleteWidgetId(widgetId)
          scope.launch { settingsSnackbar.showSnackbar(activity.getString(R.string.widgets_config_cancelled)) }
        }
        pendingWidgetId = -1
      }
      try {
        container.widgetHost.startConfigureActivityForResult(
          activity = activity,
          appWidgetId = widgetId,
          requestCode = MainActivity.REQUEST_CONFIGURE_WIDGET,
        )
      } catch (_: Exception) {
        container.widgetHost.deleteWidgetId(widgetId)
        pendingWidgetId = -1
        scope.launch { settingsSnackbar.showSnackbar(activity.getString(R.string.widgets_unavailable)) }
      }
    } else {
      finalizeWidgetPlacement(
        widgetId,
        option.providerPackage,
        option.providerClass,
        option.widgetLabel,
        option.minHeightDp,
      )
      pendingWidgetId = -1
    }
  }

  val bindWidgetLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    val id = pendingWidgetId
    if (id == -1) return@rememberLauncherForActivityResult
    if (result.resultCode == Activity.RESULT_OK) {
      val option = WidgetProviderOption(
        providerPackage = pendingPkg,
        providerClass = pendingCls,
        appLabel = pendingLabel,
        widgetLabel = pendingLabel,
        minHeightDp = pendingHeightDp,
        hasConfigureActivity = false,
      )
      launchWidgetConfigureOrSave(id, option)
    } else {
      container.widgetHost.deleteWidgetId(id)
      pendingWidgetId = -1
      scope.launch { settingsSnackbar.showSnackbar(activity.getString(R.string.widgets_bind_denied)) }
    }
  }

  val startDestination = if (homeState.preferences.onboardingCompleted) {
    VenosRoutes.HOME
  } else {
    VenosRoutes.ONBOARDING
  }

  val reduceMotion = com.venos.launcher.ui.theme.LocalReducedMotion.current
  val navTween = remember(reduceMotion) {
    androidx.compose.animation.core.tween<Float>(
      durationMillis = if (reduceMotion) 0 else 260,
      easing = androidx.compose.animation.core.FastOutSlowInEasing,
    )
  }
  val navSlideTween = remember(reduceMotion) {
    androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(
      durationMillis = if (reduceMotion) 0 else 260,
      easing = androidx.compose.animation.core.FastOutSlowInEasing,
    )
  }
  NavHost(
    navController = navController,
    startDestination = startDestination,
    enterTransition = {
      if (reduceMotion) androidx.compose.animation.EnterTransition.None
      else androidx.compose.animation.fadeIn(navTween) +
        androidx.compose.animation.slideInHorizontally(navSlideTween) { it / 14 }
    },
    exitTransition = {
      if (reduceMotion) androidx.compose.animation.ExitTransition.None
      else androidx.compose.animation.fadeOut(navTween) +
        androidx.compose.animation.slideOutHorizontally(navSlideTween) { -it / 24 }
    },
    popEnterTransition = {
      if (reduceMotion) androidx.compose.animation.EnterTransition.None
      else androidx.compose.animation.fadeIn(navTween) +
        androidx.compose.animation.slideInHorizontally(navSlideTween) { -it / 24 }
    },
    popExitTransition = {
      if (reduceMotion) androidx.compose.animation.ExitTransition.None
      else androidx.compose.animation.fadeOut(navTween) +
        androidx.compose.animation.slideOutHorizontally(navSlideTween) { it / 14 }
    },
  ) {
    composable(VenosRoutes.ONBOARDING) {
      OnboardingScreen(
        preferences = homeState.preferences,
        isDefaultLauncher = isDefaultLauncher,
        onSelectTheme = homeViewModel::updateThemeMode,
        onSelectTextSize = homeViewModel::updateTextSize,
        onToggleIcons = homeViewModel::updateShowIcons,
        onRequestDefaultLauncher = onRequestDefaultLauncher,
        onOpenHomeSettings = onOpenHomeSettings,
        onCompleteOnboarding = {
          homeViewModel.completeOnboarding()
          navController.navigate(VenosRoutes.HOME) {
            popUpTo(VenosRoutes.ONBOARDING) { inclusive = true }
          }
        },
      )
    }

    composable(VenosRoutes.HOME) {
      HomeScreen(
        uiState = homeState,
        appsProvider = container.appsProvider,
        widgetHost = container.widgetHost,
        snackbarHostState = homeSnackbar,
        onOpenSearch = homeViewModel::openSearch,
        onCloseSearch = homeViewModel::closeSearch,
        onSearchQueryChange = homeViewModel::updateSearchQuery,
        onLaunchApp = homeViewModel::launchApp,
        onLongPressApp = homeViewModel::openAppSheet,
        onDismissSheet = homeViewModel::closeAppSheet,
        onToggleFavorite = homeViewModel::toggleFavorite,
        onRenameApp = homeViewModel::renameApp,
        onHideApp = { app -> homeViewModel.setAppHidden(app, true) },
        onOpenAppInfo = homeViewModel::openAppInfo,
        onLaunchShortcut = homeViewModel::launchShortcut,
        onToggleFolderMembership = homeViewModel::toggleAppInFolder,
        onCreateFolderWithApp = homeViewModel::createFolderAndAdd,
        onOpenFolder = homeViewModel::openFolder,
        onCloseFolder = homeViewModel::closeFolder,
        onRenameFolder = homeViewModel::renameFolder,
        onDeleteFolder = homeViewModel::deleteFolder,
        onRemoveWidget = homeViewModel::removeWidget,
        onRefreshApps = homeViewModel::refreshApps,
        onToggleTheme = homeViewModel::toggleLightDarkTheme,
        onNavigateSettings = { navController.navigate(VenosRoutes.SETTINGS) },
        onNavigateManageFavorites = { navController.navigate(VenosRoutes.FAVORITES) },
        onNavigateManageWidgets = { navController.navigate(VenosRoutes.WIDGETS) },
      )
    }

    composable(VenosRoutes.SETTINGS) {
      SettingsScreen(
        uiState = settingsState,
        isDefaultLauncher = isDefaultLauncher,
        snackbarHostState = settingsSnackbar,
        onUpdatePreferences = settingsViewModel::updatePreferences,
        onRequestDefaultLauncher = onRequestDefaultLauncher,
        onOpenManageFavorites = { navController.navigate(VenosRoutes.FAVORITES) },
        onOpenManageFolders = { navController.navigate(VenosRoutes.FOLDERS) },
        onOpenHiddenApps = { navController.navigate(VenosRoutes.HIDDEN_APPS) },
        onOpenCustomLabels = { navController.navigate(VenosRoutes.CUSTOM_LABELS) },
        onOpenManageWidgets = { navController.navigate(VenosRoutes.WIDGETS) },
        onClearRecentLaunches = settingsViewModel::clearRecentLaunches,
        onExportBackup = { exportLauncher.launch("venos-launcher-backup.json") },
        onImportBackup = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        onResetToDefaults = settingsViewModel::resetToDefaults,
        onBack = { navController.popBackStack() },
      )
    }

    composable(VenosRoutes.FAVORITES) {
      FavoritesManagementScreen(
        favorites = settingsState.favorites,
        appsProvider = container.appsProvider,
        onReorderFavorites = settingsViewModel::reorderFavorites,
        onRemoveFavorite = settingsViewModel::removeFavorite,
        onBack = { navController.popBackStack() },
      )
    }

    composable(VenosRoutes.FOLDERS) {
      FoldersManagementScreen(
        folders = settingsState.folders,
        allVisibleApps = settingsState.allVisibleApps,
        onCreateFolder = settingsViewModel::createFolder,
        onRenameFolder = settingsViewModel::renameFolder,
        onDeleteFolder = settingsViewModel::deleteFolder,
        onReorderFolders = settingsViewModel::reorderFolders,
        onToggleAppInFolder = settingsViewModel::toggleAppInFolder,
        onBack = { navController.popBackStack() },
      )
    }

    composable(VenosRoutes.HIDDEN_APPS) {
      HiddenAppsScreen(
        hiddenApps = settingsState.hiddenApps,
        appsProvider = container.appsProvider,
        onUnhideApp = settingsViewModel::unhideApp,
        onBack = { navController.popBackStack() },
      )
    }

    composable(VenosRoutes.CUSTOM_LABELS) {
      CustomLabelsScreen(
        labeledApps = settingsState.customLabeledApps,
        appsProvider = container.appsProvider,
        onResetLabel = settingsViewModel::resetCustomLabel,
        onBack = { navController.popBackStack() },
      )
    }

    composable(VenosRoutes.WIDGETS) {
      WidgetsManagementScreen(
        widgets = settingsState.widgets,
        loadAvailableProviders = settingsViewModel::loadWidgetProviders,
        onRequestAddWidget = { option ->
          val widgetId = container.widgetHost.allocateWidgetId()
          val component = ComponentName(option.providerPackage, option.providerClass)
          val bound = container.widgetHost.bindWidgetIfAllowed(widgetId, component)
          if (bound) {
            launchWidgetConfigureOrSave(widgetId, option)
          } else {
            pendingWidgetId = widgetId
            pendingPkg = option.providerPackage
            pendingCls = option.providerClass
            pendingLabel = option.widgetLabel
            pendingHeightDp = option.minHeightDp
            bindWidgetLauncher.launch(container.widgetHost.createBindIntent(widgetId, component))
          }
        },
        onReorderWidgets = settingsViewModel::reorderWidgets,
        onUpdateHeight = settingsViewModel::updateWidgetHeight,
        onRemoveWidget = settingsViewModel::removeWidget,
        onBack = { navController.popBackStack() },
      )
    }
  }
}
